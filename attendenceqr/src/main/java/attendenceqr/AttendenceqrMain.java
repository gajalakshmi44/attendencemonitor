package attendenceqr;

import java.sql.*;
import java.io.InputStream;
import java.util.Properties;
import java.util.Scanner;

public class AttendenceqrMain {

    public static void main(String[] args) {
        Properties props = new Properties();
        try (InputStream input = AttendenceqrMain.class.getResourceAsStream("/db.properties")) {
            if (input == null) {
                throw new RuntimeException("db.properties not found!");
            }
            props.load(input);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load db.properties", e);
        }

        String url = props.getProperty("db.url");
        String user = props.getProperty("db.user");
        String pass = props.getProperty("db.pass");

        try (Connection conn = DriverManager.getConnection(url, user, pass);
             Scanner sc = new Scanner(System.in)) {

            System.out.println("✅ Connected to MySQL successfully!\n");

            while (true) {
                System.out.println("==== ATTENDANCE MONITORING MENU ====");
                System.out.println("1. Register User (Generate QR Code ID)");
                System.out.println("2. Mark Attendance (Scan/Enter QR Code)");
                System.out.println("3. View Attendance Logs");
                System.out.println("4. View Registered Users");
                System.out.println("5. Exit");
                System.out.print("Enter your choice: ");
                int choice = sc.nextInt();
                sc.nextLine(); // consume newline

                switch (choice) {
                    case 1:
                        registerUser(conn, sc);
                        break;
                    case 2:
                        markAttendance(conn, sc);
                        break;
                    case 3:
                        viewAttendanceLogs(conn);
                        break;
                    case 4:
                        viewUsers(conn);
                        break;
                    case 5:
                        System.out.println("Exiting... 👋");
                        return;
                    default:
                        System.out.println("❌ Invalid choice. Try again.");
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ---------- REGISTER USER ----------
    private static void registerUser(Connection conn, Scanner sc) throws SQLException {
        System.out.print("Enter name: ");
        String name = sc.nextLine();
        System.out.print("Enter QR Code ID: ");
        String qrCode = sc.nextLine();

        String sql = "INSERT INTO users (name, qr_code) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, qrCode);
            int rows = ps.executeUpdate();
            System.out.println("✅ Registered " + rows + " user(s).");
        }
    }

    // ---------- MARK ATTENDANCE ----------
    private static void markAttendance(Connection conn, Scanner sc) throws SQLException {
        System.out.print("Enter scanned QR Code ID: ");
        String qrCode = sc.nextLine();

        // Check if user exists
        String findUser = "SELECT id, name FROM users WHERE qr_code = ?";
        try (PreparedStatement ps = conn.prepareStatement(findUser)) {
            ps.setString(1, qrCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int userId = rs.getInt("id");
                    String userName = rs.getString("name");

                    // Insert attendance record
                    String insertAttendance = "INSERT INTO attendance (user_id, timestamp) VALUES (?, NOW())";
                    try (PreparedStatement ps2 = conn.prepareStatement(insertAttendance)) {
                        ps2.setInt(1, userId);
                        ps2.executeUpdate();
                        System.out.println("✅ Attendance marked for " + userName);
                    }

                } else {
                    System.out.println("⚠️ No user found for that QR code.");
                }
            }
        }
    }

    // ---------- VIEW ATTENDANCE LOGS ----------
    private static void viewAttendanceLogs(Connection conn) throws SQLException {
        String sql = "SELECT a.id, u.name, a.timestamp " +
                     "FROM attendance a JOIN users u ON a.user_id = u.id " +
                     "ORDER BY a.timestamp DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n------ Attendance Logs ------");
            while (rs.next()) {
                System.out.printf("%d | %s | %s%n",
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getTimestamp("timestamp"));
            }
            System.out.println("------------------------------\n");
        }
    }

    // ---------- VIEW USERS ----------
    private static void viewUsers(Connection conn) throws SQLException {
        String sql = "SELECT id, name, qr_code FROM users";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n------ Registered Users ------");
            while (rs.next()) {
                System.out.printf("%d | %s | QR: %s%n",
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("qr_code"));
            }
            System.out.println("-------------------------------\n");
        }
    }
}
