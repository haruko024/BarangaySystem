package codes;

import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.JProgressBar;
import java.awt.Color;
import java.awt.Font;

public class Splash {

	private JFrame frmSplash;

	/**
	 * Launch the application.
	 */
	public static void main(String[] args) {
		EventQueue.invokeLater(new Runnable() {
			public void run() {
				try {
					Splash window = new Splash();
					window.frmSplash.setVisible(true);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		});
	}

	/**
	 * Create the application.
	 */
	public Splash() {
		initialize();
	}

	/**
	 * Initialize the contents of the frame.
	 */
	private void initialize() {
		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		int x = (screenSize.width - 600) / 2;
		int y = (screenSize.height - 400) / 2;
		
		frmSplash = new JFrame();
		frmSplash.setUndecorated(true);
		frmSplash.setTitle("Splash");
		frmSplash.setBounds(x, y, 600, 400);
		frmSplash.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frmSplash.getContentPane().setLayout(null);
		
		ImageIcon icon = new ImageIcon(getClass().getResource("/assets/splash_image.jpg"));
		Image img = icon.getImage().getScaledInstance(frmSplash.getWidth(), frmSplash.getHeight(), Image.SCALE_SMOOTH);
		ImageIcon scaledIcon = new ImageIcon(img);
		
		ImageIcon icon_logo = new ImageIcon(getClass().getResource("/assets/logo.png"));
		JLabel lblLogo = new JLabel("");
		lblLogo.setBounds(474, 0, 126, 114);
		Image img_logo = icon_logo.getImage().getScaledInstance(lblLogo.getWidth(), lblLogo.getHeight(), Image.SCALE_SMOOTH);
		ImageIcon new_img = new ImageIcon(img_logo);
		lblLogo.setIcon(new_img);
		frmSplash.getContentPane().add(lblLogo);
		
		JLabel lblStarting = new JLabel("Starting Application...");
		lblStarting.setBackground(new Color(0, 128, 0));
		lblStarting.setForeground(Color.BLACK);
		lblStarting.setFont(new Font("Arial", Font.PLAIN, 12));
		lblStarting.setBounds(10, 345, 114, 21);
		frmSplash.getContentPane().add(lblStarting);
		
		JProgressBar progressBar = new JProgressBar();
		progressBar.setBackground(new Color(255, 182, 193));
		progressBar.setStringPainted(true);
		progressBar.setForeground(new Color(0, 125, 33));
		progressBar.setBounds(10, 368, 580, 21);
		frmSplash.getContentPane().add(progressBar);
		
		progressBar.setMinimum(0);
		progressBar.setMaximum(100);
		
		JLabel lblNewLabel = new JLabel(scaledIcon);
		lblNewLabel.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel.setBounds(0, 0, 600, 400);
		frmSplash.getContentPane().add(lblNewLabel);
		frmSplash.setVisible(true);
		
		int delay = 30; // update every 30 ms
		int duration = 3000; // total time = 3 seconds
		int steps = duration / delay;

		Timer timer = new Timer(delay, null);

		timer.addActionListener(new ActionListener() {
		    int value = 0;

		    @Override
		    public void actionPerformed(ActionEvent e) {
		        value++;
		        progressBar.setValue((value * 100) / steps);

		        if (value >= steps) {
		            timer.stop();
		            frmSplash.dispose();

		            // Open LoginForm
		            LoginForm login = new LoginForm();
		            login.setVisible(true);
		        }
		    }
		});

		timer.start();
	}
}
