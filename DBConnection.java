package codes;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    public static Connection getConnection() {

        Properties props = new Properties();

        try (InputStream input = DBConnection.class
                .getClassLoader()
                .getResourceAsStream("config.properties")) {

            if (input == null) {
                throw new IOException("config.properties file not found");
            }

            props.load(input);

            String url = props.getProperty("db.url");
            String userName = props.getProperty("db.user");
            String pword = props.getProperty("db.pass");

            if (url == null || userName == null || pword == null) {
                throw new IllegalArgumentException(
                        "Database configuration values are missing");
            }

            Connection con = DriverManager.getConnection(url, userName, pword);

            System.out.println("Database Connected!");

            return con;

        } catch (IOException e) {

            System.out.println("Error reading config.properties file");
            e.printStackTrace();

        } catch (SQLException e) {

            System.out.println("Database connection failed");
            e.printStackTrace();

        } catch (IllegalArgumentException e) {

            System.out.println("Invalid database configuration");
            e.printStackTrace();

        } catch (Exception e) {

            System.out.println("Unexpected error occurred");
            e.printStackTrace();
        }

        return null;
    }
}