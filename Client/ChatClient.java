// Client/ChatClient.java
package Client;

import java.io.*;
import java.net.*;

public class ChatClient {
    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;
    private MessageListener messageListener;
    private boolean connected;

    public interface MessageListener {
        void onMessageReceived(String message);
        void onDisconnected();
    }

    public ChatClient() {
        connected = false;
    }

    public boolean connect(String serverIP, int port) {
        try {
            socket = new Socket(serverIP, port);
            in = new DataInputStream(socket.getInputStream());
            out = new DataOutputStream(socket.getOutputStream());
            connected = true;

            // Start listening for messages
            Thread listenerThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    listenForMessages();
                }
            });
            listenerThread.start();

            System.out.println("Connected to server at " + serverIP + ":" + port);
            return true;
        } catch (IOException e) {
            System.err.println("Failed to connect to server: " + e.getMessage());
            return false;
        }
    }

    public void setMessageListener(MessageListener listener) {
        this.messageListener = listener;
    }

    private void listenForMessages() {
        try {
            while (connected) {
                String message = in.readUTF(); // this receives the message from server
                if (messageListener != null) {
                    messageListener.onMessageReceived(message);
                }
            }
        } catch (IOException e) {
            System.err.println("Connection lost: " + e.getMessage());
            connected = false;
            if (messageListener != null) {
                messageListener.onDisconnected();
            }
        }
    }

    public void sendMessage(String message) {
        if (!connected) {
            System.err.println("Not connected to server");
            return;
        }

        try {
            out.writeUTF(message); // this sends the message to clientHandlers run method
        } catch (IOException e) {
            System.err.println("Failed to send message: " + e.getMessage());
            connected = false;
        }
    }

    public void signup(String username, String password) {
        sendMessage("SIGNUP|" + username + "|" + password);
    }

    public void login(String username, String password) {
        sendMessage("LOGIN|" + username + "|" + password);
    }

    public void requestUserList() {
        sendMessage("GET_USERS");
    }

    public void requestGroupList() {
        sendMessage("GET_GROUPS");
    }

    public void sendPrivateMessage(String recipient, String content) {
        sendMessage("PRIVATE_MSG|" + recipient + "|" + content);
    }


    public void createGroupWithMembers(String groupName, java.util.List<String> members) {
        String memberList = String.join(",", members);
        sendMessage("CREATE_GROUP_WITH_MEMBERS|" + groupName + "|" + memberList);
    }


    public void sendGroupMessage(String groupName, String content) {
        sendMessage("GROUP_MSG|" + groupName + "|" + content);
    }

    public void requestPrivateHistory(String otherUser) {
        sendMessage("GET_PRIVATE_HISTORY|" + otherUser);
    }

    public void requestGroupHistory(String groupName) {
        sendMessage("GET_GROUP_HISTORY|" + groupName);
    }

    public void disconnect() {
        connected = false;
        try {
            if (socket != null) socket.close();
            if (in != null) in.close();
            if (out != null) out.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public boolean isConnected() {
        return connected;
    }
}
