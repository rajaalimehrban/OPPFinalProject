// Server/ChatServer.java
package Server;

import java.io.*;
import java.net.*;
import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ChatServer {
    private static final int PORT = 6001;
    private static Map<String, ClientHandler> activeClients = new HashMap<>();
    private static ServerDataManager dataManager = new ServerDataManager();

    public static void main(String[] args) {
        System.out.println("=================================");
        System.out.println("ChatApp Server Starting...");
        System.out.println("=================================");

        // Load existing data
        dataManager.loadData();

        System.out.println("Server started on port " + PORT);
        System.out.println("Waiting for clients...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) { //try with resources : automatically close serverSocket  when done
            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("New client connected from: " + socket.getInetAddress());
                new Thread(new ClientHandler(socket, dataManager, activeClients)).start();
            }
        } catch (Exception e) {
            System.err.println("Server error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

class ClientHandler implements Runnable {
    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;
    private String username;
    private ServerDataManager dataManager;
    private Map<String, ClientHandler> activeClients;

    public ClientHandler(Socket socket, ServerDataManager dataManager,
                         Map<String, ClientHandler> activeClients) {
        this.socket = socket;
        this.dataManager = dataManager;
        this.activeClients = activeClients;

        try {
            in = new DataInputStream(socket.getInputStream());
            out = new DataOutputStream(socket.getOutputStream());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        try {
            while (true) {
                String message = in.readUTF(); // the message from sendMessage() arrives here
                handleMessage(message);
            }
        } catch (Exception e) {
            System.out.println("Client disconnected: " + username);
            if (username != null) {
                activeClients.remove(username);
            }
        }
    }

    private void handleMessage(String message) throws IOException {
        String[] parts = message.split("\\|", 4);
        String command = parts[0];

        switch (command) {
            case "SIGNUP":
                handleSignup(parts[1], parts[2]);
                break;

            case "LOGIN":
                handleLogin(parts[1], parts[2]);
                break;

            case "GET_USERS":
                sendUserList();
                break;

            case "GET_GROUPS":
                sendGroupList();
                break;

            case "CREATE_GROUP":
                handleCreateGroup(parts[1]);
                break;

            case "CREATE_GROUP_WITH_MEMBERS":
                handleCreateGroupWithMembers(parts[1], parts[2]);
                break;


            case "ADD_MEMBER":
                handleAddMembersToGroup(parts[1], parts[2]);
                break;


            case "PRIVATE_MSG":
                handlePrivateMessage(parts[1], parts[2]);
                break;

            case "GROUP_MSG":
                handleGroupMessage(parts[1], parts[2]);
                break;

            case "GET_PRIVATE_HISTORY":
                sendPrivateHistory(parts[1]);
                break;

            case "GET_GROUP_HISTORY":
                sendGroupHistory(parts[1]);
                break;
        }
    }

    private void handleSignup(String username, String password) throws IOException {
        if (dataManager.userExists(username)) {
            out.writeUTF("SIGNUP_FAILED|Username already exists");
        } else {
            dataManager.addUser(username, password);
            out.writeUTF("SIGNUP_SUCCESS");
            System.out.println("New user registered: " + username);
        }
    }

    private void handleLogin(String username, String password) throws IOException {
        if (dataManager.validateUser(username, password)) {
            this.username = username;
            activeClients.put(username, this);
            out.writeUTF("LOGIN_SUCCESS");
            System.out.println("User logged in: " + username);
        } else {
            out.writeUTF("LOGIN_FAILED|Invalid credentials");
        }
    }

    private void sendUserList() throws IOException {
        List<String> users = dataManager.getAllUsers();
        StringBuilder sb = new StringBuilder("USER_LIST");
        for (String user : users) {
            if (!user.equals(username)) {
                sb.append("|").append(user);
            }
        }
        out.writeUTF(sb.toString());
    }

    private void sendGroupList() throws IOException {
        // Get ALL groups from the system
        List<String> allGroups = dataManager.getAllGroups(); // list of all groups
        List<String> userGroups = new ArrayList<>(); // empty list that will hold groups that the user is part of

        // Filter groups to include only those where the current user is a member
        for (String group : allGroups) {
            // Check if current user is in this group's member list
            List<String> groupMembers = dataManager.getGroupMembers(group);
            if (groupMembers != null && groupMembers.contains(username)) {
                userGroups.add(group);
            }
        }

        // Send only the groups this user belongs to
        StringBuilder sb = new StringBuilder("GROUP_LIST");
        for (String group : userGroups) {
            sb.append("|").append(group);
        }
        out.writeUTF(sb.toString());
    }

    private void handleCreateGroup(String groupName) throws IOException {
        if (dataManager.groupExists(groupName)) {
            out.writeUTF("CREATE_GROUP_FAILED|Group already exists");
        } else {
            dataManager.createGroup(groupName, username); // current user is added as a member of the group
            out.writeUTF("CREATE_GROUP_SUCCESS|" + groupName);
            System.out.println("Group created: " + groupName + " by " + username);
            }
    }


    private void handleAddMembersToGroup(String groupName, String memberList) throws IOException {
        if (!dataManager.groupExists(groupName)) {
            out.writeUTF("ADD_MEMBER_FAILED|Group does not exist");
            return;
        }

        List<String> members = Arrays.asList(memberList.split(","));
        List<String> addedMembers = new ArrayList<>();

        for (String member : members) {
            if (dataManager.userExists(member) && !dataManager.getGroupMembers(groupName).contains(member)) {
                dataManager.addGroupMember(groupName, member);
                addedMembers.add(member);
            }
        }

        if (!addedMembers.isEmpty()) {
            out.writeUTF("ADD_MEMBER_SUCCESS|" + String.join(",", addedMembers));
            System.out.println("Added members " + addedMembers + " to group " + groupName);

            // Notify online members of the group about new members
            List<String> allMembers = dataManager.getGroupMembers(groupName);
            for (String member : allMembers) {
                ClientHandler memberHandler = activeClients.get(member);
                if (memberHandler != null) {
                    memberHandler.out.writeUTF("NEW_MEMBERS|" + groupName + "|" + String.join(",", addedMembers));
                }
            }
        } else {
            out.writeUTF("ADD_MEMBER_FAILED|No valid members to add");
        }
    }

    private void handlePrivateMessage(String recipient, String content) throws IOException {
        String timestamp = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        dataManager.addPrivateMessage(username, recipient, content, timestamp);

        // Send to recipient if online
        ClientHandler recipientHandler = activeClients.get(recipient);
        if (recipientHandler != null) {
            recipientHandler.out.writeUTF("PRIVATE_MSG|" + username + "|" + content + "|" + timestamp);
        }

        // Confirm to sender
        out.writeUTF("MSG_SENT");
    }

    private void handleGroupMessage(String groupName, String content) throws IOException {
        String timestamp = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        dataManager.addGroupMessage(groupName, username, content, timestamp);

        // Send to all group members who are online
        List<String> members = dataManager.getGroupMembers(groupName);
        for (String member : members) {
            ClientHandler memberHandler = activeClients.get(member);
            if (memberHandler != null) {
                memberHandler.out.writeUTF("GROUP_MSG|" + groupName + "|" + username + "|" + content + "|" + timestamp);
            }
        }

        out.writeUTF("MSG_SENT");
    }

    private void sendPrivateHistory(String otherUser) throws IOException {
        List<String> messages = dataManager.getPrivateMessages(username, otherUser);

        out.writeUTF("PRIVATE_HISTORY_START|" + otherUser);
        for (String msg : messages) {
            out.writeUTF("PRIVATE_HISTORY|" + msg);
        }
        out.writeUTF("PRIVATE_HISTORY_END");
    }

    private void sendGroupHistory(String groupName) throws IOException {
        List<String> messages = dataManager.getGroupMessages(groupName);

        out.writeUTF("GROUP_HISTORY_START|" + groupName);
        for (String msg : messages) {
            out.writeUTF("GROUP_HISTORY|" + msg);
        }
        out.writeUTF("GROUP_HISTORY_END");
    }

    private void handleCreateGroupWithMembers(String groupName, String memberList) throws IOException {
        if (dataManager.groupExists(groupName)) {
            out.writeUTF("CREATE_GROUP_FAILED|Group already exists");
            return;
        }

        // Split the member list
        List<String> members = Arrays.asList(memberList.split(","));

        // Add the creator automatically
        List<String> fullMembers = new ArrayList<>(members);
        fullMembers.add(username);

        // Save group in data manager
        dataManager.createGroup(groupName, fullMembers);

        out.writeUTF("CREATE_GROUP_SUCCESS|" + groupName);
        System.out.println("Group created: " + groupName + " by " + username);

        // Notify all clients
        // notifyAllClients("NEW_GROUP|" + groupName);
        for (String member : fullMembers) {
            ClientHandler memberHandler = activeClients.get(member);
            if (memberHandler != null) {
                // Send group list update to each member
                memberHandler.sendGroupList();
            }
        }

        // Also update your notification format for group creation
        for (String member : fullMembers) {
            ClientHandler memberHandler = activeClients.get(member);
            if (memberHandler != null && !member.equals(username)) {
                memberHandler.out.writeUTF("ADDED_TO_GROUP|" + groupName + "|" + username);
            }
        }
    }
}