// Client/ClientDataManager.java
package Client;

import java.io.*;
import java.util.*;

public class ClientDataManager {
    private static final String DATA_DIR = "client_data";
    private String username;
    private String messagesFile;

    private List<MessageData> allMessages;

    public ClientDataManager(String username) {
        this.username = username;
        this.messagesFile = DATA_DIR + "/" + username + "_messages.txt";
        this.allMessages = new ArrayList<>();

        // Create data directory if it doesn't exist
        File dataDir = new File(DATA_DIR);
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }

        loadMessages();
    }

    /**
     * Load all messages from file
     */
    public void loadMessages() {
        File file = new File(messagesFile);
        if (!file.exists()) {
            System.out.println("No previous messages found for user: " + username);
            return;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\|", 6);
                if (parts.length == 6) {
                    MessageData msg = new MessageData(
                            parts[0], // type (PRIVATE or GROUP)
                            parts[1], // contact (username or group name)
                            parts[2], // sender
                            parts[3], // content
                            parts[4], // timestamp
                            Boolean.parseBoolean(parts[5]) // isSent
                    );
                    allMessages.add(msg);
                }
            }
            System.out.println("Loaded " + allMessages.size() + " messages for user: " + username);
        } catch (IOException e) {
            System.err.println("Error loading messages: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
      Save a single message to file
     */
    public synchronized void saveMessage(String type, String contact, String sender,
                                         String content, String timestamp, boolean isSent) {
        MessageData msg = new MessageData(type, contact, sender, content, timestamp, isSent);
        allMessages.add(msg);

        try (PrintWriter pw = new PrintWriter(new FileWriter(messagesFile, true))) {
            pw.println(msg.toFileString());
        } catch (IOException e) {
            System.err.println("Error saving message: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Get private messages with a specific user
     */
    public List<MessageData> getPrivateMessages(String otherUser) {
        List<MessageData> messages = new ArrayList<>();
        for (MessageData msg : allMessages) {
            if (msg.type.equals("PRIVATE") && msg.contact.equals(otherUser)) {
                messages.add(msg);
            }
        }
        return messages;
    }

    /**
     * Get group messages for a specific group
     */
    public List<MessageData> getGroupMessages(String groupName) {
        List<MessageData> messages = new ArrayList<>();
        for (MessageData msg : allMessages) {
            if (msg.type.equals("GROUP") && msg.contact.equals(groupName)) {
                messages.add(msg);
            }
        }
        return messages;
    }

    /**
     * Get all contacts (users and groups) that have message history
     */
    public Set<String> getAllContacts() {
        Set<String> contacts = new HashSet<>();
        for (MessageData msg : allMessages) {
            contacts.add(msg.contact);
        }
        return contacts;
    }

    /**
     * Get the last message for a contact (for preview)
     */
    public MessageData getLastMessage(String contact) {
        MessageData lastMsg = null;
        for (MessageData msg : allMessages) {
            if (msg.contact.equals(contact)) {
                lastMsg = msg;
            }
        }
        return lastMsg;
    }

    /**
     * Clear all messages for this user (useful for logout/reset)
     */
    public void clearAllMessages() {
        allMessages.clear();
        File file = new File(messagesFile);
        if (file.exists()) {
            file.delete();
        }
    }

    /**
     * Inner class to represent a message
     */
    public static class MessageData {
        public String type;      // "PRIVATE" or "GROUP"
        public String contact;   // username for private, group name for group
        public String sender;    // who sent the message
        public String content;   // message content
        public String timestamp; // when it was sent
        public boolean isSent;   // true if current user sent it

        public MessageData(String type, String contact, String sender,
                           String content, String timestamp, boolean isSent) {
            this.type = type;
            this.contact = contact;
            this.sender = sender;
            this.content = content;
            this.timestamp = timestamp;
            this.isSent = isSent;
        }

        public String toFileString() {
            return type + "|" + contact + "|" + sender + "|" +
                    content + "|" + timestamp + "|" + isSent;
        }
    }
}