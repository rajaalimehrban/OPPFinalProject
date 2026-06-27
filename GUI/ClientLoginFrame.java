// GUI/ClientLoginFrame.java
package GUI;

import Client.ChatClient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

class ClientLoginFrame extends JFrame {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private ChatClient client;
    private String serverIP;
    private int port;
    private boolean waitingForResponse;

    private static final Color WHATSAPP_GREEN = new Color(37, 211, 102);
    private static final Color WHATSAPP_DARK_GREEN = new Color(0, 128, 105);
    private static final Color BACKGROUND_COLOR = new Color(236, 239, 241);
    private static final Color PANEL_COLOR = Color.WHITE;
    private static final Color TEXT_COLOR = new Color(84, 101, 111);

    // Constructor with connected client
    public ClientLoginFrame(ChatClient client, String serverIP, int port) {
        this.client = client;
        this.serverIP = serverIP;
        this.port = port;
        setupMessageListener();
        initializeUI();
    }

    // Default constructor (for backward compatibility)
    public ClientLoginFrame() {
        this.client = new ChatClient();
        this.serverIP = "localhost";
        this.port = 6001;
        setupMessageListener();
        initializeUI();
    }

    private void initializeUI() {
        setTitle("MAT ChatApp - Login");
        setSize(400, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);


        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());
        mainPanel.setBackground(BACKGROUND_COLOR);

        JPanel topPanel = new JPanel();
        topPanel.setBackground(WHATSAPP_DARK_GREEN);
        topPanel.setPreferredSize(new Dimension(400, 180));
        topPanel.setLayout(new BorderLayout());

        JLabel logoLabel = new JLabel("💬", SwingConstants.CENTER);
        logoLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 80));
        logoLabel.setForeground(Color.WHITE);
        topPanel.add(logoLabel, BorderLayout.CENTER);

        JLabel appNameLabel = new JLabel("MAT ChatApp", SwingConstants.CENTER);
        appNameLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        appNameLabel.setForeground(Color.WHITE);
        appNameLabel.setBorder(new EmptyBorder(0, 0, 20, 0));
        topPanel.add(appNameLabel, BorderLayout.SOUTH);

        mainPanel.add(topPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new GridBagLayout());
        centerPanel.setBackground(BACKGROUND_COLOR);
        centerPanel.setBorder(new EmptyBorder(30, 40, 30, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);

        JLabel welcomeLabel = new JLabel("Welcome Back!");
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        welcomeLabel.setForeground(TEXT_COLOR);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 5, 0);
        centerPanel.add(welcomeLabel, gbc);

        // Connection info label
        JLabel connectionLabel = new JLabel("Connected to: " + serverIP + ": " + port);
        connectionLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        connectionLabel.setForeground(WHATSAPP_DARK_GREEN);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 20, 0);
        centerPanel.add(connectionLabel, gbc);

        JLabel userLabel = new JLabel("Username");
        userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        userLabel.setForeground(TEXT_COLOR);
        gbc.gridy = 2;
        gbc.insets = new Insets(8, 0, 4, 0);
        centerPanel.add(userLabel, gbc);

        usernameField = createStyledTextField();
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 15, 0);
        centerPanel.add(usernameField, gbc);

        JLabel passLabel = new JLabel("Password");
        passLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        passLabel.setForeground(TEXT_COLOR);
        gbc.gridy = 4;
        gbc.insets = new Insets(8, 0, 4, 0);
        centerPanel.add(passLabel, gbc);

        passwordField = createStyledPasswordField();
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 25, 0);
        centerPanel.add(passwordField, gbc);

        JButton loginButton = createStyledButton("Login", WHATSAPP_GREEN);
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 12, 0);
        centerPanel.add(loginButton, gbc);

        JButton signupButton = createStyledButton("Create New Account", WHATSAPP_DARK_GREEN);
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 0, 0);
        centerPanel.add(signupButton, gbc);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        loginButton.addActionListener(e -> handleLogin());
        signupButton.addActionListener(e -> {
            new ClientSignupFrame(client).setVisible(true);
            this.dispose();
        });

        passwordField.addActionListener(e -> handleLogin());

        setContentPane(mainPanel);
        setVisible(true);
    }

    private void setupMessageListener() {
        client.setMessageListener(new ChatClient.MessageListener() {
            @Override
            public void onMessageReceived(String message) {
                SwingUtilities.invokeLater(() -> handleServerMessage(message));
            }

            @Override
            public void onDisconnected() {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(ClientLoginFrame.this,
                            "Disconnected from server", "Connection Lost",
                            JOptionPane.ERROR_MESSAGE);
                    new ClientConnectionFrame().setVisible(true);
                    dispose();
                });
            }
        });
    }

    private void handleServerMessage(String message) {
        if (!waitingForResponse) return;

        if (message.equals("LOGIN_SUCCESS")) {
            waitingForResponse = false;
            String username = usernameField.getText().trim();
            new ClientChatMainFrame(client, username).setVisible(true);
            this.dispose();
        } else if (message.startsWith("LOGIN_FAILED")) {
            waitingForResponse = false;
            String[] parts = message.split("\\|");
            String errorMsg = parts.length > 1 ? parts[1] : "Login failed";
            JOptionPane.showMessageDialog(this, errorMsg, "Login Failed",
                    JOptionPane.ERROR_MESSAGE);
            passwordField.setText("");
        }
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please fill all fields", "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!client.isConnected()) {

            if (!client.connect(serverIP, port)) {
                JOptionPane.showMessageDialog(this,
                        "Cannot connect to server at " + serverIP + ":" + port,
                        "Connection Error", JOptionPane.ERROR_MESSAGE);
                new ClientConnectionFrame().setVisible(true);
                this.dispose();
                return;
            }
        }

        waitingForResponse = true;
        client.login(username, password);
    }

    private JTextField createStyledTextField() {
        JTextField field = new JTextField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
                new EmptyBorder(10, 12, 10, 12)
        ));
        field.setBackground(PANEL_COLOR);
        return field;
    }

    private JPasswordField createStyledPasswordField() {
        JPasswordField field = new JPasswordField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
                new EmptyBorder(10, 12, 10, 12)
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
        button.setPreferredSize(new Dimension(280, 45));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor.darker());
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor);
            }
        });

        return button;
    }
}