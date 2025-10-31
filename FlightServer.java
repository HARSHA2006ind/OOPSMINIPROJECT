import java.io.*;
import java.net.*;
import java.sql.*;

public class FlightServer {
    public static void main(String[] args) {
        int port = 9999; // You can change if busy
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("✅ Flight Server running on port " + port);

            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection conn = DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/flight_system", "root", "2211");

            while (true) {
                Socket socket = serverSocket.accept();
                new ClientHandler(socket, conn).start();
            }
        } catch (BindException e) {
            System.out.println("❌ Port already in use! Try another port.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

class ClientHandler extends Thread {
    private Socket socket;
    private Connection conn;

    public ClientHandler(Socket socket, Connection conn) {
        this.socket = socket;
        this.conn = conn;
    }

    public void run() {
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            String input;
            while ((input = in.readLine()) != null) {
                if (input.startsWith("SEARCH")) {
                    handleSearch(input, out);
                } else if (input.startsWith("BOOK")) {
                    handleBooking(input, out);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleSearch(String input, PrintWriter out) throws SQLException {
        String[] parts = input.split(" ");
        if (parts.length < 3) {
            out.println("ERROR Invalid search command");
            return;
        }

        String source = parts[1];
        String dest = parts[2];
        String query = "SELECT * FROM flight_details WHERE LOWER(source)=LOWER(?) AND LOWER(destination)=LOWER(?)";
        PreparedStatement ps = conn.prepareStatement(query);
        ps.setString(1, source);
        ps.setString(2, dest);
        ResultSet rs = ps.executeQuery();

        StringBuilder response = new StringBuilder();
        while (rs.next()) {
            response.append(rs.getString("flight_no")).append(",")
                    .append(rs.getString("source")).append(",")
                    .append(rs.getString("destination")).append(",")
                    .append(rs.getInt("price")).append(",")
                    .append(rs.getInt("seats_available")).append(";");
        }

        if (response.length() == 0)
            out.println("NORESULT");
        else
            out.println(response.toString());
    }

    private void handleBooking(String input, PrintWriter out) throws SQLException {
        String[] parts = input.split(" ");
        if (parts.length < 2) {
            out.println("ERROR Invalid booking command");
            return;
        }

        String flightNo = parts[1];
        PreparedStatement ps = conn.prepareStatement("SELECT * FROM flight_details WHERE flight_no=?");
        ps.setString(1, flightNo);
        ResultSet rs = ps.executeQuery();

        if (rs.next()) {
            int seats = rs.getInt("seats_available");
            if (seats > 0) {
                ps = conn.prepareStatement("UPDATE flight_details SET seats_available=? WHERE flight_no=?");
                ps.setInt(1, seats - 1);
                ps.setString(2, flightNo);
                ps.executeUpdate();
                out.println("BOOKED " + flightNo);
            } else {
                out.println("NOSEATS " + flightNo);
            }
        } else {
            out.println("INVALID");
        }
    }
}
