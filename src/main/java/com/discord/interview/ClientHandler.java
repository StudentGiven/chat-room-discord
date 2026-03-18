package com.discord.interview;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import com.discord.interview.models.ChatRoom;
import com.discord.interview.models.Message;
import com.discord.interview.models.User;

public class ClientHandler implements Runnable {

    private Socket clientSocket;
    private BufferedReader in;
    private PrintWriter out;

    private User user;

    private ChatRoom currentRoom;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    public ClientHandler(Socket socket) {
        this.clientSocket = socket;
    }

    private User findOrCreateUser(String username) {
        for (ChatRoom room : ChatServer.getChatRooms()) {
            for (User user : room.getUsers()) {
                if (user.getUsername().equals(username)) {
                    return user;
                }
            }
        }
        User newUser = new User(username);
        return newUser;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            out = new PrintWriter(clientSocket.getOutputStream(), true);

            out.println("Enter your username:");
            String username = in.readLine();
            this.user = findOrCreateUser(username);

            if (user.getLastChatRoom() != null) {
                this.currentRoom = ChatServer.getChatRoom(user.getLastChatRoom());
            } else {
                this.currentRoom = ChatServer.getChatRoom("general");
            }
            if (!this.currentRoom.getUsers().contains(user)) {
                this.currentRoom.addUser(user);
            }

            out.println("Welcome back, " + user.getUsername() + "!");
            out.println("You are in the '" + currentRoom.getName() + "' chat room.");

            List<Message> messages = currentRoom.getMessages();
            int messageCount = messages.size();
            int startIndex = Math.max(0, messageCount - 10);
            // bulk batch write of stale message to some persistence instead of throwing it away - cold data to resume 
            List<Message> lastTenMessages = messages.subList(startIndex, messageCount);

                if (!lastTenMessages.isEmpty()) {
                    out.println("------ Last 10 messages ------");
                    for (Message msg : lastTenMessages) {
                        out.println("[" + formatTimestamp(msg) + "] " + msg.getAuthor().getUsername() + ": " + msg.getContent());
                    }
                    out.println("-----------------------------");
                }

            out.println("Type /help to see a list of commands.");

            String inputLine;
            while ((inputLine = in.readLine()) != null) {
                if (inputLine.startsWith("/")) {
                    handleCommand(inputLine);
                } else {
                    broadcastMessage(inputLine);
                }
            }

        } catch (IOException e) {
            System.out.println("Client disconnected: " + clientSocket);
        } finally {
            if (user != null) {
                user.setLastChatRoom(currentRoom.getName());
                currentRoom.removeUser(user);
            }
            ChatServer.getClients().remove(this);
            try {
                in.close();
                out.close();
                clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void handleCommand(String command) {
        String[] parts = command.split(" ");
        String commandName = parts[0];

        switch (commandName) {
            case "/help":
                out.println("Available commands:");
                out.println("/help - Show this help message");
                out.println("/users - List all connected users");
                out.println("/changename <new_username> - Change your username");
                out.println("/rooms - List all available chat rooms");
                out.println("/join <room_name> - Join a chat room");
                out.println("/create <room_name> - Create a new chat room");
                out.println("/last10 - Show the last 10 messages in the room");
                out.println("/quit - Quit the chat server");
                break;
            case "/users":
                out.println("Users in this room:");
                for (User user : currentRoom.getUsers()) {
                    out.println(user.getUsername());
                }
                break;
            case "/changename":
                if (parts.length == 2) {
                    String newUsername = parts[1];
                    user.setUsername(newUsername);
                    out.println("Username changed to: " + newUsername);
                } else {
                    out.println("Usage: /changename <new_username>");
                }
                break;
            case "/rooms":
                out.println("Available chat rooms:");
                for (ChatRoom room : ChatServer.getChatRooms()) {
                    out.println(room.getName());
                }
                break;
            case "/join":
                if (parts.length == 2) {
                    String roomName = parts[1];
                    ChatRoom roomToJoin = ChatServer.getChatRoom(roomName);
                    if (roomToJoin != null) {
                        currentRoom.removeUser(user);
                        currentRoom = roomToJoin;
                        currentRoom.addUser(user);
                        user.setLastChatRoom(roomName);
                        out.println("Joined room: " + roomName);
                    } else {
                        out.println("Room not found: " + roomName);
                    }
                } else {
                    out.println("Usage: /join <room_name>");
                }
                break;
            case "/create":
                if (parts.length == 2) {
                    String roomName = parts[1];
                    if (ChatServer.getChatRoom(roomName) == null) {
                        ChatServer.createChatRoom(roomName);
                        out.println("Room created: " + roomName);
                    } else {
                        out.println("Room already exists: " + roomName);
                    }
                } else {
                    out.println("Usage: /create <room_name>");
                }
                break;
            case "/last10":
                List<Message> messages = currentRoom.getMessages();
                int messageCount = messages.size();
                int startIndex = Math.max(0, messageCount - 10);
                List<Message> lastTenMessages = messages.subList(startIndex, messageCount);

                if (!lastTenMessages.isEmpty()) {
                    out.println("------ Last 10 messages ------");
                    for (Message msg : lastTenMessages) {
                        out.println("[" + formatTimestamp(msg) + "] " + msg.getAuthor().getUsername() + ": " + msg.getContent());
                    }
                    out.println("-----------------------------");
                } else {
                    out.println("No messages in this room yet.");
                }
                break;
            case "/quit":
                try {
                    clientSocket.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
                break;
            default:
                out.println("Unknown command: " + commandName);
        }
    }

    private void broadcastMessage(String message) {
        Message chatMessage = new Message(message, user);
        currentRoom.addMessage(chatMessage);
        String formattedMessage = "[" + formatTimestamp(chatMessage) + "] " + user.getUsername() + ": " + message;
        for (ClientHandler client : ChatServer.getClients()) {
            if (client.currentRoom.equals(currentRoom)) {
                client.out.println(formattedMessage);
            }
        }
    }

    private String formatTimestamp(Message msg) {
        LocalDateTime timestamp = msg.getTimestamp();
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
        return timestamp.format(TIME_FORMATTER);
    }

    public User getUser() {
        return user;
    }
}
