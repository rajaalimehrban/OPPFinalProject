// Server/ServerDataManager.java
package Server;

import java.io.*;
import java.util.*;

public class ServerDataManager {
    private static final String DATA_DIR = "server_data";
    private static final String USERS_FILE = DATA_DIR + "/users.txt";
    private static final String GROUPS_FILE = DATA_DIR + "/groups.txt";
    private static final String PRIVATE_MESSAGES_FILE = DATA_DIR + "/private_messages.txt";
    private static final String GROUP_MESSAGES_FILE = DATA_DIR + "/group_messages.txt";

    private Map<String, String> users; // username -> password
    private Map<String, List<String>> groups; // groupName -> list of members
    private List<PrivateMessageData> privateMessages;
    private List<GroupMessageData> groupMessages;

    public ServerDataManager() {
        users = new HashMap<>();
        groups = new HashMap<>();
        privateMessages = new ArrayList<>();
        groupMessages = new ArrayList<>();

        // Create data directory if it doesn't exist
        File dataDir = new File(DATA_DIR);
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }
    }

    public void loadData() {
        loadUsers();
        loadGroups();
        loadPrivateMessages();
        loadGroupMessages();

        System.out.println("Data loaded successfully:");
        System.out.println("  - Users: " + users.size());
        System.out.println("  - Groups: " + groups.size());
        System.out.println("  - Private messages: " + privateMessages.size());
        System.out.println("  - Group messages: " + groupMessages.size());
    }

    public void loadUsers() {
        File file = new File(USERS_FILE);
        if (!file.exists()) return;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\|");
                if (parts.length == 2) {
                    users.put(parts[0], parts[1]);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void loadGroups() {
        File file = new File(GROUPS_FILE);
        if (!file.exists()) return;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\|");
                if (parts.length >= 1) {
                    String groupName = parts[0];
                    List<String> members = new ArrayList<>();
                    for (int i = 1; i < parts.length; i++) {
                        members.add(parts[i]);
                    }
                    groups.put(groupName, members);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void loadPrivateMessages() {
        File file = new File(PRIVATE_MESSAGES_FILE);
        if (!file.exists()) return;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\|", 4);
                if (parts.length == 4) {
                    privateMessages.add(new PrivateMessageData(
                            parts[0], parts[1], parts[2], parts[3]
                    ));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void loadGroupMessages() {
        File file = new File(GROUP_MESSAGES_FILE);
        if (!file.exists()) return;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\|", 4);
                if (parts.length == 4) {
                    groupMessages.add(new GroupMessageData(
                            parts[0], parts[1], parts[2], parts[3]
                    ));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public synchronized void addUser(String username, String password) {
        users.put(username, password);
        saveUsers();
    }

    public synchronized boolean userExists(String username) {
        return users.containsKey(username);
    }

    public synchronized boolean validateUser(String username, String password) {
        return users.containsKey(username) && users.get(username).equals(password);
    }

    public synchronized List<String> getAllUsers() {
        return new ArrayList<>(users.keySet());
    }

    public synchronized void createGroup(String groupName, String creator) {
        List<String> members = new ArrayList<>();
        members.add(creator);
        groups.put(groupName, members);
        saveGroups();
    }

    public synchronized boolean groupExists(String groupName) {
        return groups.containsKey(groupName);
    }

    public synchronized void addGroupMember(String groupName, String username) {
        if (groups.containsKey(groupName)) {
            List<String> members = groups.get(groupName);
            if (!members.contains(username)) {
                members.add(username);
                saveGroups();
            }
        }
    }

    public synchronized void createGroup(String groupName, List<String> members) {
        groups.put(groupName, new ArrayList<>(members));
        saveGroups();
    }


    public synchronized List<String> getGroupMembers(String groupName) {
        return groups.getOrDefault(groupName, new ArrayList<>());
    }

    public synchronized List<String> getAllGroups() {
        return new ArrayList<>(groups.keySet());
    }

    public synchronized void addPrivateMessage(String sender, String recipient,
                                               String content, String timestamp) {
        privateMessages.add(new PrivateMessageData(sender, recipient, content, timestamp));
        savePrivateMessages();
    }

    public synchronized void addGroupMessage(String groupName, String sender,
                                             String content, String timestamp) {
        groupMessages.add(new GroupMessageData(groupName, sender, content, timestamp));
        saveGroupMessages();
    }

    public synchronized List<String> getPrivateMessages(String user1, String user2) {
        List<String> messages = new ArrayList<>();
        for (PrivateMessageData msg : privateMessages) {
            if ((msg.sender.equals(user1) && msg.recipient.equals(user2)) ||
                    (msg.sender.equals(user2) && msg.recipient.equals(user1))) {
                messages.add(msg.sender + "|" + msg.recipient + "|" +
                        msg.content + "|" + msg.timestamp);
            }
        }
        return messages;
    }

    public synchronized List<String> getGroupMessages(String groupName) {
        List<String> messages = new ArrayList<>();
        for (GroupMessageData msg : groupMessages) {
            if (msg.groupName.equals(groupName)) {
                messages.add(msg.sender + "|" + msg.content + "|" + msg.timestamp);
            }
        }
        return messages;
    }

    private void saveUsers() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(USERS_FILE))) {
            for (Map.Entry<String, String> entry : users.entrySet()) {
                pw.println(entry.getKey() + "|" + entry.getValue());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveGroups() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(GROUPS_FILE))) {
            for (Map.Entry<String, List<String>> entry : groups.entrySet()) {
                StringBuilder sb = new StringBuilder(entry.getKey());
                for (String member : entry.getValue()) {
                    sb.append("|").append(member);
                }
                pw.println(sb.toString());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void savePrivateMessages() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(PRIVATE_MESSAGES_FILE))) {
            for (PrivateMessageData msg : privateMessages) {
                pw.println(msg.sender + "|" + msg.recipient + "|" +
                        msg.content + "|" + msg.timestamp);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveGroupMessages() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(GROUP_MESSAGES_FILE))) {
            for (GroupMessageData msg : groupMessages) {
                pw.println(msg.groupName + "|" + msg.sender + "|" +
                        msg.content + "|" + msg.timestamp);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Inner classes for data structures
    private static class PrivateMessageData {
        String sender;
        String recipient;
        String content;
        String timestamp;

        PrivateMessageData(String sender, String recipient, String content, String timestamp) {
            this.sender = sender;
            this.recipient = recipient;
            this.content = content;
            this.timestamp = timestamp;
        }
    }

    private static class GroupMessageData {
        String groupName;
        String sender;
        String content;
        String timestamp;

        GroupMessageData(String groupName, String sender, String content, String timestamp) {
            this.groupName = groupName;
            this.sender = sender;
            this.content = content;
            this.timestamp = timestamp;
        }
    }
}