package newx1;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class FlightClientGUI extends JFrame {
    private JTextField sourceField, destField;
    private JButton searchBtn, bookBtn;
    private JTable table;
    private DefaultTableModel model;

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    public FlightClientGUI() {
        setTitle("✈️ Flight Booking System");
        setSize(700, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // --- Top panel ---
        JPanel topPanel = new JPanel();
        topPanel.add(new JLabel("Source:"));
        sourceField = new JTextField(10);
        topPanel.add(sourceField);
        topPanel.add(new JLabel("Destination:"));
        destField = new JTextField(10);
        topPanel.add(destField);
        searchBtn = new JButton("Search Flights");
        topPanel.add(searchBtn);
        add(topPanel, BorderLayout.NORTH);

        // --- Table ---
        model = new DefaultTableModel(new String[]{"Flight No", "Source", "Destination", "Price", "Seats"}, 0);
        table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // --- Bottom panel ---
        JPanel bottomPanel = new JPanel();
        bookBtn = new JButton("Book Selected Flight");
        bottomPanel.add(bookBtn);
        add(bottomPanel, BorderLayout.SOUTH);

        // --- Connect to server ---
        try {
            socket = new Socket("localhost", 9999);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Cannot connect to server!", "Error", JOptionPane.ERROR_MESSAGE);
            System.exit(0);
        }

        // --- Button actions ---
        searchBtn.addActionListener(e -> searchFlights());
        bookBtn.addActionListener(e -> bookFlight());
    }

    private void searchFlights() {
        String source = sourceField.getText().trim();
        String dest = destField.getText().trim();

        if (source.isEmpty() || dest.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both source and destination!");
            return;
        }

        out.println("SEARCH " + source + " " + dest);

        try {
            String response = in.readLine();
            model.setRowCount(0); // clear table

            if (response.equals("NORESULT")) {
                JOptionPane.showMessageDialog(this, "No flights found!");
            } else {
                String[] flights = response.split(";");
                for (String f : flights) {
                    String[] parts = f.split(",");
                    if (parts.length == 5)
                        model.addRow(parts);
                }
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Error reading from server!");
        }
    }

    private void bookFlight() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Select a flight to book!");
            return;
        }

        String flightNo = (String) model.getValueAt(selectedRow, 0);
        out.println("BOOK " + flightNo);

        try {
            String response = in.readLine();
            if (response.startsWith("BOOKED")) {
                JOptionPane.showMessageDialog(this, "✅ Flight " + flightNo + " booked successfully!");
                searchFlights(); // refresh seats
            } else if (response.startsWith("NOSEATS")) {
                JOptionPane.showMessageDialog(this, "❌ No seats available for " + flightNo);
            } else {
                JOptionPane.showMessageDialog(this, "Invalid flight number!");
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Error communicating with server!");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new FlightClientGUI().setVisible(true));
    }
}
