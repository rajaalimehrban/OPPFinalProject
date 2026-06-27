// GUI/ClientConnectionFrame.java
package GUI;

import Client.ChatClient;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ClientConnectionFrame extends JFrame {
    private JTextField serverIPField;
    private JTextField portField;
    private JButton connectButton;
    private JLabel statusLabel;

    private static final Color WHATSAPP_GREEN = new Color(37, 211, 102);
    private static final Color WHATSAPP_TEAL = new Color(7, 94, 84);
    private static final Color BACKGROUND_COLOR = new Color(236, 239, 241);
    private static final Color PANEL_COLOR = Color.WHITE;
    private static final Color TEXT_COLOR = new Color(84, 101, 111);
    private static final Color LIGHT_GRAY = new Color(200, 200, 200);

    public ClientConnectionFrame() {
        setTitle("MAT ChatApp - Connect to Server");
        setSize(450, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());
        mainPanel.setBackground(BACKGROUND_COLOR);

        // Top Panel with Logo
        JPanel topPanel = new JPanel();
        topPanel.setBackground(WHATSAPP_TEAL);
        topPanel.setPreferredSize(new Dimension(450, 200));
        topPanel.setLayout(new BorderLayout());

        JPanel logoPanel = new JPanel();
        logoPanel.setBackground(WHATSAPP_TEAL);
        logoPanel.setLayout(new BoxLayout(logoPanel, BoxLayout.Y_AXIS));

        JLabel logoLabel = new JLabel("🌐", SwingConstants.CENTER);
        logoLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 90));
        logoLabel.setForeground(Color.WHITE);
        logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoLabel.setBorder(new EmptyBorder(15, 0, 0, 0));

        JLabel appNameLabel = new JLabel("MAT ChatApp");
        appNameLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        appNameLabel.setForeground(Color.WHITE);
        appNameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        appNameLabel.setBorder(new EmptyBorder(15, 0, 0, 0));

        logoPanel.add(Box.createVerticalGlue());
        logoPanel.add(logoLabel);
        logoPanel.add(appNameLabel);
        logoPanel.add(Box.createVerticalGlue());

        topPanel.add(logoPanel, BorderLayout.CENTER);
        mainPanel.add(topPanel, BorderLayout.NORTH);

        // Center Panel with Connection Form
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new GridBagLayout());
        centerPanel.setBackground(BACKGROUND_COLOR);
        centerPanel.setBorder(new EmptyBorder(40, 40, 40, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);

        // Welcome Label
        JLabel welcomeLabel = new JLabel("Connect to Server");
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        welcomeLabel.setForeground(TEXT_COLOR);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 10, 0);
        centerPanel.add(welcomeLabel, gbc);

        // Subtitle
        JLabel subtitleLabel = new JLabel("Enter server connection details");
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitleLabel.setForeground(TEXT_COLOR);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 25, 0);
        centerPanel.add(subtitleLabel, gbc);

        // Server IP Label
        JLabel serverLabel = new JLabel("Server IP Address");
        serverLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        serverLabel.setForeground(TEXT_COLOR);
        gbc.gridy = 2;
        gbc.insets = new Insets(8, 0, 4, 0);
        centerPanel.add(serverLabel, gbc);

        // Server IP Field
        serverIPField = createStyledTextField();
        serverIPField.setText("localhost");
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 15, 0);
        centerPanel.add(serverIPField, gbc);

        // Port Label
        JLabel portLabel = new JLabel("Port Number");
        portLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        portLabel.setForeground(TEXT_COLOR);
        gbc.gridy = 4;
        gbc.insets = new Insets(8, 0, 4, 0);
        centerPanel.add(portLabel, gbc);

        // Port Field
        portField = createStyledTextField();
        portField.setText("6001");
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 25, 0);
        centerPanel.add(portField, gbc);

        // Status Label
        statusLabel = new JLabel(" ");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(Color.RED);
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 15, 0);
        centerPanel.add(statusLabel, gbc);

        // Connect Button
        connectButton = createStyledButton("Connect to Server", WHATSAPP_GREEN);
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 0, 0);
        centerPanel.add(connectButton, gbc);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // Action Listeners
        connectButton.addActionListener(e -> handleConnect());
        serverIPField.addActionListener(e -> portField.requestFocus()); // send the cursor to portField
        portField.addActionListener(e -> handleConnect());

        setContentPane(mainPanel);
        setVisible(true);
    }

    private void handleConnect() {
        String serverIP = serverIPField.getText().trim();
        String portText = portField.getText().trim();

        // Validation
        if (serverIP.isEmpty()) {
            showStatus("Please enter a server IP address", Color.RED);
            return;
        }

        if (portText.isEmpty()) {
            showStatus("Please enter a port number", Color.RED);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portText);
            if (port < 1 || port > 65535) {
                showStatus("Port must be between 1 and 65535", Color.RED);
                return;
            }
        } catch (NumberFormatException e) {
            showStatus("Invalid port number", Color.RED);
            return;
        }

        // Disable button and show connecting status
        connectButton.setEnabled(false);
        connectButton.setText("Connecting...");
        showStatus("Connecting to server...", new Color(255, 140, 0));

        // Attempt connection in a separate thread
        new Thread(() -> {
            ChatClient client = new ChatClient();
            boolean connected = client.connect(serverIP, port);

            SwingUtilities.invokeLater(() -> {
                if (connected) {
                    showStatus("Connected successfully!", WHATSAPP_GREEN);

                    // Wait a brief moment to show success message
                    Timer timer = new Timer(500, evt -> {
                        new ClientLoginFrame(client, serverIP, port).setVisible(true);
                        dispose();
                    });
                    timer.setRepeats(false);
                    timer.start();
                } else {
                    showStatus("Failed to connect to server", Color.RED);
                    connectButton.setEnabled(true);
                    connectButton.setText("Connect to Server");
                }
            });
        }).start();
    }

    private void showStatus(String message, Color color) {
        statusLabel.setText(message);
        statusLabel.setForeground(color);
    }

    private JTextField createStyledTextField() {
        JTextField field = new JTextField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LIGHT_GRAY, 1),
                new EmptyBorder(12, 14, 12, 14)
        ));
        field.setBackground(PANEL_COLOR);
        return field;
    }

    private JButton createStyledButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(bgColor);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setPreferredSize(new Dimension(320, 48));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                if (button.isEnabled()) {
                    button.setBackground(bgColor.darker());
                }
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                if (button.isEnabled()) {
                    button.setBackground(bgColor);
                }
            }
        });

       return button;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ClientConnectionFrame());
    }
}