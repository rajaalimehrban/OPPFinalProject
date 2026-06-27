package GUI;

import Client.ChatClient;
import Client.ClientDataManager;
import Client.ClientDataManager.MessageData;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;




public class ClientChatMainFrame extends JFrame {
    private ChatClient client;
    private ClientDataManager dataManager;
    private String username;
    private DefaultListModel<String> contactListModel;
    private JList<String> contactList;
    private JPanel chatPanel;
    private JScrollPane chatScrollPane;
    private JTextField messageField;
    private JTextField searchField;
    private JLabel chatHeaderLabel;
    private String currentSelectedContact;
    private Map<String, List<ChatMessage>> chatHistoryCache;
    private boolean loadingHistory;

    private static final Color WHATSAPP_GREEN = new Color(37, 211, 102);
    private static final Color WHATSAPP_DARK_GREEN = new Color(0, 128, 105);
    private static final Color WHATSAPP_TEAL = new Color(7, 94, 84);
    private static final Color BACKGROUND_COLOR = new Color(236, 239, 241);
    private static final Color CHAT_BACKGROUND = new Color(230, 221, 212);
    private static final Color PANEL_COLOR = Color.WHITE;
    private static final Color TEXT_COLOR = new Color(84, 101, 111);
    private static final Color BORDER_COLOR = new Color(210, 210, 210);

    public ClientChatMainFrame(ChatClient client, String username) {
        this.client = client;
        this.username = username;
        this.dataManager = new ClientDataManager(username);
        this.chatHistoryCache = new HashMap<>();
        this.loadingHistory = false;

        setupMessageListener();

        setTitle("ChatApp - " + username);
        setSize(1000, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(BACKGROUND_COLOR);

        JPanel leftPanel = createLeftPanel();
        leftPanel.setPreferredSize(new Dimension(320, 650));

        JPanel rightPanel = createRightPanel();

        mainPanel.add(leftPanel, BorderLayout.WEST);
        mainPanel.add(rightPanel, BorderLayout.CENTER);

        add(mainPanel);
        setVisible(true);

        // Request initial data
        client.requestUserList();
        client.requestGroupList();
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
                    JOptionPane.showMessageDialog(ClientChatMainFrame.this,
                            "Disconnected from server", "Connection Lost",
                            JOptionPane.ERROR_MESSAGE);
                    new ClientLoginFrame().setVisible(true);
                    dispose();
                });
            }
        });
    }




    private void handleServerMessage(String message) {
        String[] parts = message.split("\\|");
        String command = parts[0];

        switch (command) {
            case "USER_LIST":
                updateUserList(parts);
                break;
            case "GROUP_LIST":
                updateGroupList(parts);
                break;
            case "NEW_GROUP":
                if (parts.length > 1) {
                    addGroupToList(parts[1]);
                }
                break;
            case "CREATE_GROUP_SUCCESS":
                if (parts.length > 1)
                    addGroupToList(parts[1]);
                break;
            case "PRIVATE_MSG":
                handleIncomingPrivateMessage(parts);
                break;
            case "GROUP_MSG":
                handleIncomingGroupMessage(parts);
                break;
            case "PRIVATE_HISTORY_START":
                loadingHistory = true;
                break;
            case "PRIVATE_HISTORY":
                if (parts.length > 1) {
                    cachePrivateHistoryMessage(parts[1]);
                }
                break;
            case "PRIVATE_HISTORY_END":
                loadingHistory = false;
                mergeAndDisplayHistory();
                break;
            case "GROUP_HISTORY_START":
                loadingHistory = true;
                break;
            case "GROUP_HISTORY":
                if (parts.length > 1) {
                    cacheGroupHistoryMessage(parts[1]);
                }
                break;
            case "GROUP_HISTORY_END":
                loadingHistory = false;
                mergeAndDisplayHistory();
                break;
            case "MSG_SENT":
                // Message sent confirmation
                break;
        }
    }

    private void updateUserList(String[] parts) {
        for (int i = 1; i < parts.length; i++) {
            String user = parts[i];
            if (!contactListModel.contains(user)) {
                contactListModel.addElement(user);
            }
        }
    }

    private void addGroupToList(String groupName) {
        String groupEntry = "[Group] " + groupName;
        if (!contactListModel.contains(groupEntry)) {
            contactListModel.addElement(groupEntry);
        }
    }

    private void handleIncomingPrivateMessage(String[] parts) {
        if (parts.length >= 4) {
            String sender = parts[1];
            String content = parts[2];
            String timestamp = parts[3];

            // Save to local storage
            dataManager.saveMessage("PRIVATE", sender, sender, content, timestamp, false);

            if (currentSelectedContact != null && currentSelectedContact.equals(sender)) {
                addMessageBubble(content, false, formatTime(timestamp), null);
            }
        }
    }

    private void handleIncomingGroupMessage(String[] parts) {
        if (parts.length >= 5) {
            String groupName = parts[1];
            String sender = parts[2];
            String content = parts[3];
            String timestamp = parts[4];

            // Save to local storage
            boolean isSent = sender.equals(username);
            dataManager.saveMessage("GROUP", "[Group] " + groupName, sender, content, timestamp, isSent);

            if (currentSelectedContact != null &&
                    currentSelectedContact.equals("[Group] " + groupName)) {
                addMessageBubble(content, isSent, formatTime(timestamp),
                        isSent ? null : sender);
            }
        }
    }

    private void cachePrivateHistoryMessage(String data) {
        String[] parts = data.split("\\|");
        if (parts.length >= 4) {
            String sender = parts[0];
            String recipient = parts[1];
            String content = parts[2];
            String timestamp = parts[3];

            String key = currentSelectedContact;
            chatHistoryCache.putIfAbsent(key, new ArrayList<>());

            boolean isSent = sender.equals(username);

            // Check for duplicates before adding
            boolean isDuplicate = false;
            for (ChatMessage msg : chatHistoryCache.get(key)) {
                if (msg.content.equals(content) && msg.timestamp.equals(timestamp) && msg.isSent == isSent) {
                    isDuplicate = true;
                    break;
                }
            }

            if (!isDuplicate) {
                chatHistoryCache.get(key).add(new ChatMessage(content, isSent, timestamp, null));
            }
        }
    }

    private void cacheGroupHistoryMessage(String data) {
        String[] parts = data.split("\\|");
        if (parts.length >= 3) {
            String sender = parts[0];
            String content = parts[1];
            String timestamp = parts[2];

            String key = currentSelectedContact;
            chatHistoryCache.putIfAbsent(key, new ArrayList<>());

            boolean isSent = sender.equals(username);

            // Check for duplicates before adding
            boolean isDuplicate = false;
            for (ChatMessage msg : chatHistoryCache.get(key)) {
                if (msg.content.equals(content) && msg.timestamp.equals(timestamp) && msg.isSent == isSent) {
                    isDuplicate = true;
                    break;
                }
            }

            if (!isDuplicate) {
                chatHistoryCache.get(key).add(new ChatMessage(content, isSent, timestamp,
                        isSent ? null : sender));
            }
        }
    }

    private void mergeAndDisplayHistory() {
        // chatHistoryCache now contains server messages
        // No need to reload since we don't clear on START anymore
        chatPanel.removeAll();

        if (chatHistoryCache.containsKey(currentSelectedContact)) {
            for (ChatMessage msg : chatHistoryCache.get(currentSelectedContact)) {
                addMessageBubble(msg.content, msg.isSent, formatTime(msg.timestamp), msg.sender);
            }
        }

        chatPanel.add(Box.createVerticalGlue());
        chatPanel.revalidate();
        chatPanel.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = chatScrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    private JPanel createLeftPanel() {
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(PANEL_COLOR);
        leftPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_COLOR));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(WHATSAPP_TEAL);
        headerPanel.setPreferredSize(new Dimension(320, 60));
        headerPanel.setBorder(new EmptyBorder(10, 15, 10, 15));

        JPanel userInfoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        userInfoPanel.setBackground(WHATSAPP_TEAL);

        JLabel profileIcon = new JLabel("👤");
        profileIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 28));
        profileIcon.setForeground(Color.WHITE);
        profileIcon.setBorder(new EmptyBorder(2,0,0,0));

        JLabel usernameLabel = new JLabel(username);
        usernameLabel.setFont(new Font("Segoe UI Emoji", Font.BOLD, 15));
        usernameLabel.setForeground(Color.WHITE);

        userInfoPanel.add(profileIcon);
        userInfoPanel.add(usernameLabel);

        JButton logoutButton = new JButton("Logout");
        logoutButton.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 12));
        logoutButton.setForeground(Color.WHITE);
        logoutButton.setBackground(new Color(220, 53, 69));
        logoutButton.setFocusPainted(false);
        logoutButton.setBorderPainted(false);
        logoutButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutButton.setPreferredSize(new Dimension(80, 35));
        logoutButton.addActionListener(e -> handleLogout());

        headerPanel.add(userInfoPanel, BorderLayout.WEST);
        headerPanel.add(logoutButton, BorderLayout.EAST);

        JPanel searchPanel = new JPanel(new BorderLayout());
        searchPanel.setBackground(PANEL_COLOR);
        searchPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        searchField = new JTextField();
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                new EmptyBorder(8, 35, 8, 10)
        ));
        searchField.setBackground(new Color(242, 242, 242));

        JPanel searchContainer = new JPanel(null);
        searchContainer.setPreferredSize(new Dimension(300, 40));
        searchField.setBounds(0, 0, 300, 40);
        searchContainer.add(searchField);

        searchPanel.add(searchContainer, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        actionPanel.setBackground(PANEL_COLOR);
        actionPanel.setBorder(new EmptyBorder(0, 10, 5, 10));

        JButton createGroupButton = createActionButton("Create Group");
        JButton addMemberButton = createActionButton("Add Member");

        actionPanel.add(createGroupButton);
        actionPanel.add(addMemberButton);

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setBackground(PANEL_COLOR);
        topSection.add(searchPanel, BorderLayout.NORTH);
        topSection.add(actionPanel, BorderLayout.CENTER);

        contactListModel = new DefaultListModel<>();
        contactList = new JList<>(contactListModel);
        contactList.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        contactList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        contactList.setBackground(PANEL_COLOR);
        contactList.setFixedCellHeight(60);
        contactList.setCellRenderer(new ContactListRenderer());

        JScrollPane scrollPane = new JScrollPane(contactList);
        scrollPane.setBorder(null);

        JPanel northContainer = new JPanel(new BorderLayout());
        northContainer.add(headerPanel, BorderLayout.NORTH);
        northContainer.add(topSection, BorderLayout.SOUTH);

        leftPanel.add(northContainer, BorderLayout.NORTH);
        leftPanel.add(scrollPane, BorderLayout.CENTER);

        createGroupButton.addActionListener(e -> createGroup());
        addMemberButton.addActionListener(e -> addMemberToGroup());
        contactList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                displayChatHistory();
            }
        });

        return leftPanel;
    }

    private JButton createActionButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 12));
        button.setForeground(WHATSAPP_DARK_GREEN);
        button.setBackground(new Color(220, 248, 198));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(130, 32));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(new Color(200, 228, 178));
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(new Color(220, 248, 198));
            }
        });

        return button;
    }

    private JPanel createRightPanel() {
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(CHAT_BACKGROUND);

        JPanel chatHeader = new JPanel(new BorderLayout());
        chatHeader.setBackground(WHATSAPP_TEAL);
        chatHeader.setPreferredSize(new Dimension(680, 60));
        chatHeader.setBorder(new EmptyBorder(10, 15, 10, 15));

        chatHeaderLabel = new JLabel("Select a chat to start messaging");
        chatHeaderLabel.setFont(new Font("Segoe UI Emoji", Font.BOLD, 16));
        chatHeaderLabel.setForeground(Color.WHITE);
        chatHeader.add(chatHeaderLabel, BorderLayout.WEST);

        chatPanel = new JPanel();
        chatPanel.setLayout(new BoxLayout(chatPanel, BoxLayout.Y_AXIS));
        chatPanel.setBackground(CHAT_BACKGROUND);
        chatPanel.setBorder(new EmptyBorder(10, 10, 10, 10));


        chatScrollPane = new JScrollPane(chatPanel);
        chatScrollPane.setBorder(null);
        chatScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        chatScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        JPanel inputPanel = new JPanel(new BorderLayout(10, 0));
        inputPanel.setBackground(PANEL_COLOR);
        inputPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        messageField = new JTextField();
        messageField.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        messageField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                new EmptyBorder(10, 12, 10, 12)
        ));
        messageField.addActionListener(e -> sendMessage());

        JButton sendButton = new JButton("Send");
        sendButton.setFont(new Font("Segoe UI Emoji", Font.BOLD, 18));
        sendButton.setForeground(Color.WHITE);
        sendButton.setBackground(WHATSAPP_GREEN);
        sendButton.setFocusPainted(false);
        sendButton.setBorderPainted(false);
        sendButton.setPreferredSize(new Dimension(55, 45));
        sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        sendButton.addActionListener(e -> sendMessage());

        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        rightPanel.add(chatHeader, BorderLayout.NORTH);
        rightPanel.add(chatScrollPane, BorderLayout.CENTER);
        rightPanel.add(inputPanel, BorderLayout.SOUTH);

        return rightPanel;
    }

    class ContactListRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index,
                    isSelected, cellHasFocus);
            String contact = (String) value;

            label.setBorder(new EmptyBorder(10, 15, 10, 15));

            if (contact.startsWith("[Group]")) {
                label.setText("👥 " + contact.substring(8));
            } else {
                label.setText("👤 " + contact);
            }
            label.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));

            if (isSelected) {
                label.setBackground(new Color(245, 245, 245));
                label.setForeground(TEXT_COLOR);
            } else {
                label.setBackground(PANEL_COLOR);
                label.setForeground(TEXT_COLOR);
            }

            return label;
        }
    }

    private void createGroup() {
        String groupName = JOptionPane.showInputDialog(
                this, "Enter group name:", "Create Group",
                JOptionPane.PLAIN_MESSAGE
        );

        if (groupName == null || groupName.trim().isEmpty()) return;

        List<String> users = new ArrayList<>();
        for (int i = 0; i < contactListModel.size(); i++) {
            String contact = contactListModel.get(i);
            if (!contact.startsWith("[Group]") && !contact.equals(username)) {
                users.add(contact);
            }
        }

        if (users.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No users available.");
            return;
        }

        JList<String> list = new JList<>(users.toArray(new String[0]));
        list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        int res = JOptionPane.showConfirmDialog(
                this, new JScrollPane(list),
                "Select group members",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (res != JOptionPane.OK_OPTION) return;

        List<String> selected = list.getSelectedValuesList();
        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select at least one member.");
            return;
        }

        client.createGroupWithMembers(groupName.trim(), selected);
    }

    private void addMemberToGroup() {
        String selected = contactList.getSelectedValue();
        if (selected == null || !selected.startsWith("[Group]")) {
            JOptionPane.showMessageDialog(this, "Please select a group first.",
                    "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String groupName = selected.substring(8);

        List<String> users = new ArrayList<>();
        for (int i = 0; i < contactListModel.size(); i++) {
            String contact = contactListModel.getElementAt(i);
            if (!contact.startsWith("[Group]")) {
                users.add(contact);
            }
        }

        if (users.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No users available.",
                    "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JList<String> list = new JList<>(users.toArray(new String[0]));
        list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        int res = JOptionPane.showConfirmDialog(
                this,
                new JScrollPane(list),
                "Select members to add to " + groupName,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (res != JOptionPane.OK_OPTION) return;

        List<String> selectedUsers = list.getSelectedValuesList();

        if (selectedUsers.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select at least one user.");
            return;
        }

        JOptionPane.showMessageDialog(this,
                "Added " + selectedUsers.size() + " member(s) to " + groupName,
                "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private void sendMessage() {
        String content = messageField.getText().trim();
        if (content.isEmpty()) return;

        String selected = contactList.getSelectedValue();
        if (selected == null) {
            JOptionPane.showMessageDialog(this,
                    "Please select a user or group to chat with.",
                    "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String timestamp = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        if (selected.startsWith("[Group]")) {
            String groupName = selected.substring(8);
            client.sendGroupMessage(groupName, content);

            // Save to local storage
            dataManager.saveMessage("GROUP", selected, username, content, timestamp, true);
        } else {
            client.sendPrivateMessage(selected, content);

            // Save to local storage
            dataManager.saveMessage("PRIVATE", selected, username, content, timestamp, true);

            addMessageBubble(content, true, formatTime(timestamp), null);
        }

        messageField.setText("");
    }

    private void displayChatHistory() {
        String selected = contactList.getSelectedValue();
        if (selected == null) return;

        currentSelectedContact = selected;

        // Clear cache and prepare for loading
        chatHistoryCache.remove(currentSelectedContact);
        chatPanel.removeAll();
        chatPanel.add(Box.createVerticalGlue());
        chatPanel.revalidate();
        chatPanel.repaint();

        if (selected.startsWith("[Group]")) {
            String groupName = selected.substring(8);
            chatHeaderLabel.setText("👥 " + groupName);

            // Load local history into cache (don't display yet)
            loadLocalHistoryToCache(selected, true);

            // Request from server (will merge and then display)
            client.requestGroupHistory(groupName);
        } else {
            chatHeaderLabel.setText("👤 " + selected);

            // Load local history into cache (don't display yet)
            loadLocalHistoryToCache(selected, false);

            // Request from server (will merge and then display)
            client.requestPrivateHistory(selected);
        }
    }

    private void loadLocalHistoryToCache(String contact, boolean isGroup) {
        List<MessageData> messages;

        if (isGroup) {
            messages = dataManager.getGroupMessages(contact);
        } else {
            messages = dataManager.getPrivateMessages(contact);
        }

        // Initialize cache list for this contact
        chatHistoryCache.putIfAbsent(contact, new ArrayList<>());

        // Add local messages to cache
        for (MessageData msg : messages) {
            chatHistoryCache.get(contact).add(new ChatMessage(
                    msg.content,
                    msg.isSent,
                    msg.timestamp,
                    msg.isSent ? null : msg.sender
            ));
        }
    }

    private void handleLogout() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to logout?",
                "Confirm Logout", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            client.disconnect();
            //new ClientLoginFrame().setVisible(true);
            this.dispose();
        }
    }

    private void addMessageBubble(String message, boolean isSent, String timestamp, String senderName) {
        JPanel messagePanel = new JPanel();
        messagePanel.setLayout(new BoxLayout(messagePanel, BoxLayout.Y_AXIS));
        messagePanel.setOpaque(false);

        String formattedMessage = "<html><p style=\"width: 250px\">" +
                message.replace("\n", "<br>") + "</p></html>";

        JLabel messageLabel = new JLabel(formattedMessage);
        messageLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        messageLabel.setBackground(isSent ? new Color(220, 248, 198) : Color.WHITE);
        messageLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        isSent ? WHATSAPP_GREEN.darker() : Color.LIGHT_GRAY, 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        messageLabel.setOpaque(true);

        String timeText;
        if (!isSent && senderName != null && !senderName.isEmpty()) {
            timeText = "<html><div style='width: 250px; text-align: left; " +
                    "font-size: 10px; color: gray; padding: 2px 12px;'>" +
                    senderName + " • " + timestamp + "</div></html>";
        } else {
            timeText = "<html><div style='width: 250px; text-align: " +
                    (isSent ? "right" : "left") +
                    "; font-size: 10px; color: gray; padding: 2px 12px;'>" +
                    timestamp + "</div></html>";
        }

        JLabel timeLabel = new JLabel(timeText);
        timeLabel.setOpaque(false);

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);
        contentPanel.add(messageLabel);
        contentPanel.add(timeLabel);


        JPanel alignPanel;
        if (isSent) {
            alignPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            alignPanel.setOpaque(false);
            alignPanel.add(contentPanel);
        } else {
            alignPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            alignPanel.setOpaque(false);
            alignPanel.add(contentPanel);
        }





        // FIRST: Remove the glue if it exists
        int componentCount = chatPanel.getComponentCount();
        if (componentCount > 0) {
            Component lastComponent = chatPanel.getComponent(componentCount - 1);
            if (lastComponent instanceof Box.Filler) {
                chatPanel.remove(componentCount - 1);
            }
        }


        // Set alignment to prevent vertical stretching
        messagePanel.setAlignmentY(Component.TOP_ALIGNMENT);

        messagePanel.add(alignPanel);

        // KEY FIX: Restrict the maximum height
        messagePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, messagePanel.getPreferredSize().height));


        // Add the message
        chatPanel.add(messagePanel);
        chatPanel.add(Box.createRigidArea(new Dimension(0, 3)));

        // Add glue back at the end
        chatPanel.add(Box.createVerticalGlue());

        chatPanel.revalidate();
        chatPanel.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = chatScrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    private String formatTime(String timestamp) {
        try {
            LocalDateTime dt = LocalDateTime.parse(timestamp,
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            return dt.format(DateTimeFormatter.ofPattern("HH:mm"));
        } catch (Exception e) {
            return timestamp;
        }
    }

    private static class ChatMessage {
        String content;
        boolean isSent;
        String timestamp;
        String sender;

        ChatMessage(String content, boolean isSent, String timestamp, String sender) {
            this.content = content;
            this.isSent = isSent;
            this.timestamp = timestamp;
            this.sender = sender;
        }
    }

    private void updateGroupList(String[] parts) {
        for (int i = 1; i < parts.length; i++) {
            String group = "[Group] " + parts[i];
            if (!contactListModel.contains(group)) {
                contactListModel.addElement(group);
            }
        }
    }
}