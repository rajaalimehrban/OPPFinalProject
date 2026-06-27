// GUI/ClientSignupFrame.java
package GUI;

import Client.ChatClient;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

class ClientSignupFrame extends JFrame {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JPasswordField confirmPasswordField;
    private ChatClient client;
    private boolean waitingForResponse;

    private static final Color WHATSAPP_GREEN = new Color(37, 211, 102);
    private static final Color WHATSAPP_DARK_GREEN = new Color(0, 128, 105);
    private static final Color BACKGROUND_COLOR = new Color(236, 239, 241);
    private static final Color PANEL_COLOR = Color.WHITE;
    private static final Color TEXT_COLOR = new Color(84, 101, 111);
    private static final Color LIGHT_GRAY = new Color(200, 200, 200);

    public ClientSignupFrame(ChatClient client) {
        this.client = client;
        setupMessageListener();

        setTitle("MAT ChatApp - Sign Up");
        setSize(400, 630);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());
        mainPanel.setBackground(BACKGROUND_COLOR);

        JPanel topPanel = new JPanel();
        topPanel.setBackground(WHATSAPP_DARK_GREEN);
        topPanel.setPreferredSize(new Dimension(400, 160));
        topPanel.setLayout(new BorderLayout());

        JPanel logoPanel = new JPanel();
        logoPanel.setBackground(WHATSAPP_DARK_GREEN);
        logoPanel.setLayout(new BoxLayout(logoPanel, BoxLayout.Y_AXIS));

        JLabel logoLabel = new JLabel("✨", SwingConstants.CENTER);
        logoLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 70));
        logoLabel.setForeground(Color.WHITE);
        logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoLabel.setBorder(new EmptyBorder(15, 0, 0, 0));

        JLabel appNameLabel = new JLabel("Create Account");
        appNameLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        appNameLabel.setForeground(Color.WHITE);
        appNameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        logoPanel.add(Box.createVerticalGlue());
        logoPanel.add(logoLabel);
        logoPanel.add(appNameLabel);
        logoPanel.add(Box.createVerticalGlue());

        topPanel.add(logoPanel,BorderLayout.CENTER);

        mainPanel.add(topPanel, BorderLayout.NORTH);



        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new GridBagLayout());
        centerPanel.setBackground(BACKGROUND_COLOR);
        centerPanel.setBorder(new EmptyBorder(30, 40, 30, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);

        JLabel welcomeLabel = new JLabel("Join ChatApp Today!");
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        welcomeLabel.setForeground(TEXT_COLOR);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 5, 0);
        centerPanel.add(welcomeLabel, gbc);

        JLabel subtitleLabel = new JLabel("Create your account to get started");
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitleLabel.setForeground(TEXT_COLOR);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 20, 0);
        centerPanel.add(subtitleLabel, gbc);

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
        gbc.insets = new Insets(0, 0, 15, 0);
        centerPanel.add(passwordField, gbc);

        JLabel confirmLabel = new JLabel("Confirm Password");
        confirmLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        confirmLabel.setForeground(TEXT_COLOR);
        gbc.gridy = 6;
        gbc.insets = new Insets(8, 0, 4, 0);
        centerPanel.add(confirmLabel, gbc);

        confirmPasswordField = createStyledPasswordField();
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 25, 0);
        centerPanel.add(confirmPasswordField, gbc);

        JButton signupButton = createStyledButton("Create Account", WHATSAPP_GREEN);
        gbc.gridy = 8;
        gbc.insets = new Insets(0, 0, 12, 0);
        centerPanel.add(signupButton, gbc);

        JButton backButton = createStyledButton("Back to Login", LIGHT_GRAY);
        backButton.setForeground(TEXT_COLOR);
        gbc.gridy = 9;
        gbc.insets = new Insets(0, 0, 0, 0);
        centerPanel.add(backButton, gbc);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        signupButton.addActionListener(e -> handleSignup());
        backButton.addActionListener(e -> {
            new ClientLoginFrame().setVisible(true);
            this.dispose();
        });

        confirmPasswordField.addActionListener(e -> handleSignup());

        setVisible(true);
        setContentPane(mainPanel);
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
                    JOptionPane.showMessageDialog(ClientSignupFrame.this,
                            "Disconnected from server", "Connection Lost",
                            JOptionPane.ERROR_MESSAGE);
                });
            }
        });
    }

    private void handleServerMessage(String message) {
        if (!waitingForResponse) return;

        if (message.equals("SIGNUP_SUCCESS")) {
            waitingForResponse = false;
            JOptionPane.showMessageDialog(this,
                    "Account created successfully! You can now login.",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            new ClientLoginFrame().setVisible(true);
            this.dispose();
        } else if (message.startsWith("SIGNUP_FAILED")) {
            waitingForResponse = false;
            String[] parts = message.split("\\|");
            String errorMsg = parts.length > 1 ? parts[1] : "Signup failed";
            JOptionPane.showMessageDialog(this, errorMsg, "Signup Failed",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleSignup() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());

        if (username.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "All fields are required. Please fill in all fields.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (username.length() < 3) {
            JOptionPane.showMessageDialog(this,
                    "Username must be at least 3 characters long.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!username.matches("[a-zA-Z]+")) {
            JOptionPane.showMessageDialog(this,
                    "Username must contain only letters (no numbers or special characters).",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (password.length() < 6) {
            JOptionPane.showMessageDialog(this,
                    "Password must be at least 6 characters long.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!password.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(this,
                    "Passwords do not match. Please try again.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            confirmPasswordField.setText("");
            return;
        }

        waitingForResponse = true;
        client.signup(username, password);
    }

    private JTextField createStyledTextField() {
        JTextField field = new JTextField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LIGHT_GRAY, 1),
                new EmptyBorder(10, 12, 10, 12)
        ));
        field.setBackground(PANEL_COLOR);
        return field;
    }

    private JPasswordField createStyledPasswordField() {
        JPasswordField field = new JPasswordField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LIGHT_GRAY, 1),
                new EmptyBorder(10, 12, 10, 12)
        ));
        field.setBackground(PANEL_COLOR);
        return field;
    }

    private JButton createStyledButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setForeground(bgColor.equals(LIGHT_GRAY) ? TEXT_COLOR : Color.WHITE);
        button.setBackground(bgColor);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setPreferredSize(new Dimension(280, 45));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            Color originalColor = bgColor;
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor.darker());
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(originalColor);
            }
        });

        return button;
    }
}
