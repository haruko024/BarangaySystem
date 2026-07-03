package codes;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import org.opencv.core.*;
import org.opencv.videoio.VideoCapture;

@SuppressWarnings("unused")
public class CameraWindow {

    static {
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
    }

    // 🔥 CALLBACK INTERFACE
    public interface ImageCallback {
        void onCapture(byte[] imageBytes);
    }

    class CameraDevice {
        int index;
        String name;

        CameraDevice(int index, String name) {
            this.index = index;
            this.name = name;
        }

        public String toString() {
            return name;
        }
    }

    private JFrame frame;
    private JLabel cameraLabel;
    private JLabel lblCounttimer;

    private JComboBox<CameraDevice> cameraList;
    private JComboBox<String> timerList;

    private VideoCapture camera;
    private Thread cameraThread;

    private volatile boolean paused = false;
    private Mat lastFrame = new Mat();

    private volatile int countdown = -1;

    private int cameraIndex = 0;

    private ImageCallback callback; // 🔥 store callback

    // ✅ CONSTRUCTOR WITH CALLBACK
    public CameraWindow(JLabel previewTarget, ImageCallback callback) {
        this.callback = callback;
        initUI(previewTarget);
        loadCameras();
        startCamera(cameraIndex);
    }

    private void initUI(JLabel previewTarget) {

        frame = new JFrame("Smart Camera Pro");
        frame.setIconImage(Toolkit.getDefaultToolkit().getImage(CameraWindow.class.getResource("/assets/logo.png")));
        frame.setSize(980, 720);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setLayout(null);

        JPanel top = new JPanel();
        top.setBounds(0, 0, 980, 50);
        top.setBackground(new Color(0, 125, 33));
        top.setLayout(new FlowLayout(FlowLayout.LEFT, 15, 10));

        cameraList = new JComboBox<>();
        timerList = new JComboBox<>();

        timerList.addItem("No Timer");
        timerList.addItem("3 Seconds");
        timerList.addItem("5 Seconds");
        timerList.addItem("10 Seconds");

        styleCombo(cameraList);
        styleCombo(timerList);

        JButton switchCam = new JButton("Switch");
        JButton capture = new JButton("Capture");
        JButton retake = new JButton("Retake");
        JButton use = new JButton("Use");
        JButton close = new JButton("Close");

        styleButton(switchCam, new Color(90, 90, 90));
        styleButton(capture, new Color(0, 0, 140));
        styleButton(retake, new Color(0, 0, 140));
        styleButton(use, new Color(0, 0, 140));
        styleButton(close, new Color(0, 0, 140));

        retake.setEnabled(false);
        use.setEnabled(false);

        cameraLabel = new JLabel("", SwingConstants.CENTER);
        cameraLabel.setBounds(40, 60, 880, 550);
        cameraLabel.setOpaque(true);
        cameraLabel.setBackground(Color.BLACK);

        JPanel bottom = new JPanel();
        bottom.setBounds(0, 630, 980, 60);
        bottom.setBackground(new Color(240, 240, 240));
        bottom.setLayout(new FlowLayout(FlowLayout.CENTER, 20, 10));

        top.add(cameraList);
        top.add(timerList);
        top.add(switchCam);

        bottom.add(capture);
        bottom.add(retake);
        bottom.add(use);
        bottom.add(close);
        
                lblCounttimer = new JLabel("", SwingConstants.CENTER);
                lblCounttimer.setForeground(Color.WHITE);
                lblCounttimer.setFont(new Font("Segoe UI", Font.BOLD, 110));
                lblCounttimer.setBounds(0, 250, 980, 150);
                frame.getContentPane().add(lblCounttimer);

        frame.getContentPane().add(top);
        frame.getContentPane().add(bottom);
        frame.getContentPane().add(cameraLabel);

        // SWITCH CAMERA
        switchCam.addActionListener(e -> {
            CameraDevice cam = (CameraDevice) cameraList.getSelectedItem();
            if (cam != null) {
                cameraIndex = cam.index;
                restartCamera(cameraIndex);
            }
        });

        // CAPTURE
        capture.addActionListener(e -> {
            String timer = (String) timerList.getSelectedItem();

            if ("3 Seconds".equals(timer)) startCountdown(3, capture, retake, use);
            else if ("5 Seconds".equals(timer)) startCountdown(5, capture, retake, use);
            else if ("10 Seconds".equals(timer)) startCountdown(10, capture, retake, use);
            else {
                paused = true;
                capture.setEnabled(false);
                retake.setEnabled(true);
                use.setEnabled(true);
            }
        });

        // RETAKE
        retake.addActionListener(e -> {
            paused = false;
            countdown = -1;
            lblCounttimer.setText("");

            capture.setEnabled(true);
            retake.setEnabled(false);
            use.setEnabled(false);
        });

        // 🔥 USE IMAGE (IMPORTANT FIX)
        use.addActionListener(e -> {
            if (!lastFrame.empty()) {
                MatOfByte buffer = new MatOfByte();
                org.opencv.imgcodecs.Imgcodecs.imencode(".jpg", lastFrame, buffer);

                byte[] bytes = buffer.toArray();

                // preview update
                ImageIcon icon = new ImageIcon(bytes);
                Image img = icon.getImage().getScaledInstance(
                        previewTarget.getWidth(),
                        previewTarget.getHeight(),
                        Image.SCALE_SMOOTH
                );
                previewTarget.setIcon(new ImageIcon(img));

                // 🔥 SEND BACK TO PANEL
                if (callback != null) {
                    callback.onCapture(bytes);
                }
            }

            closeCamera();
            frame.dispose();
        });

        // CLOSE
        close.addActionListener(e -> {
            closeCamera();
            frame.dispose();
        });

        frame.setVisible(true);
    }

    private void styleButton(JButton btn, Color color) {
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(color.brighter());
            }

            public void mouseExited(MouseEvent e) {
                btn.setBackground(color);
            }
        });
    }

    private void styleCombo(JComboBox<?> box) {
        box.setBackground(new Color(45, 45, 45));
        box.setForeground(Color.WHITE);
    }

    private void startCountdown(int seconds, JButton capture, JButton retake, JButton use) {

        new Thread(() -> {
            try {
                for (int i = seconds; i > 0; i--) {
                    countdown = i;

                    SwingUtilities.invokeLater(() ->
                            lblCounttimer.setText(String.valueOf(countdown))
                    );

                    Thread.sleep(1000);
                }

                countdown = -1;
                paused = true;

                SwingUtilities.invokeLater(() -> {
                    lblCounttimer.setText("");
                    capture.setEnabled(false);
                    retake.setEnabled(true);
                    use.setEnabled(true);
                });

            } catch (Exception ignored) {}
        }).start();
    }

    private void startCamera(int index) {

        closeCamera();

        camera = new VideoCapture();

        if (!camera.open(index)) {
            JOptionPane.showMessageDialog(null, "Camera not available");
            return;
        }

        cameraThread = new Thread(() -> {
            Mat mat = new Mat();

            while (camera != null && camera.isOpened()) {

                if (!paused) {
                    if (camera.read(mat) && !mat.empty()) {
                        lastFrame = mat.clone();
                        updateView(mat);
                    }
                }

                try { Thread.sleep(30); } catch (Exception ignored) {}
            }
        });

        cameraThread.start();
    }

    private void updateView(Mat mat) {

        Image img = matToBufferedImage(mat);

        Image scaled = img.getScaledInstance(
                cameraLabel.getWidth(),
                cameraLabel.getHeight(),
                Image.SCALE_SMOOTH
        );

        SwingUtilities.invokeLater(() ->
                cameraLabel.setIcon(new ImageIcon(scaled))
        );
    }

    private Image matToBufferedImage(Mat mat) {

        Mat rgb = new Mat();
        org.opencv.imgproc.Imgproc.cvtColor(mat, rgb, org.opencv.imgproc.Imgproc.COLOR_BGR2RGB);

        BufferedImage image = new BufferedImage(rgb.width(), rgb.height(), BufferedImage.TYPE_3BYTE_BGR);

        byte[] data = new byte[rgb.width() * rgb.height() * (int) rgb.elemSize()];
        rgb.get(0, 0, data);

        image.getRaster().setDataElements(0, 0, rgb.width(), rgb.height(), data);

        return image;
    }

    private void loadCameras() {

        cameraList.removeAllItems();

        for (int i = 0; i < 2; i++) { // only check 0 and 1
            VideoCapture temp = new VideoCapture();

            if (temp.open(i)) {
                cameraList.addItem(new CameraDevice(i, "Camera " + i));
                temp.release();
            }
        }

        if (cameraList.getItemCount() == 0) {
            JOptionPane.showMessageDialog(null, "No camera detected!");
        }
    }

    private void restartCamera(int index) {
        closeCamera();
        startCamera(index);
    }

    private void closeCamera() {
        if (camera != null) {
            camera.release();
            camera = null;
        }
    }
}