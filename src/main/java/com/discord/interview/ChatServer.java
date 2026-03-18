package com.discord.interview;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import com.discord.interview.models.ChatRoom;

public class ChatServer {

    private static final int PORT = 12345;
    private static List<ClientHandler> clients = new ArrayList<>();

    private static List<ChatRoom> chatRooms = new ArrayList<>();

    public static void main(String[] args) throws IOException {
        chatRooms = DataManager.loadData();
        if (chatRooms.isEmpty()) {
            chatRooms.add(new ChatRoom("general"));
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            DataManager.saveData(chatRooms);
            System.out.println("Chat data saved.");
        }));

        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("Chat Server started on port " + PORT);

        while (true) {
            Socket clientSocket = serverSocket.accept();
            System.out.println("New client connected: " + clientSocket);
            ClientHandler clientHandler = new ClientHandler(clientSocket);
            clients.add(clientHandler);
            // restrict the max number of clients
            new Thread(clientHandler).start();
        }
    }

    public static List<ClientHandler> getClients() {
        return clients;
    }

    public static void createChatRoom(String roomName) {
        chatRooms.add(new ChatRoom(roomName));
    }

    public static ChatRoom getChatRoom(String roomName) {
        for (ChatRoom room : chatRooms) {
            if (room.getName().equals(roomName)) {
                return room;
            }
        }
        return null;
    }

    public static List<ChatRoom> getChatRooms() {
        return chatRooms;
    }
}
