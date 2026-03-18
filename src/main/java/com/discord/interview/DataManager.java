package com.discord.interview;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import com.discord.interview.models.ChatRoom;

public class DataManager {

    private static final String CHAT_ROOMS_FILE = "data/chat_rooms.dat";

    public static void saveData(List<ChatRoom> chatRooms) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(CHAT_ROOMS_FILE))) {
            oos.writeObject(chatRooms);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static List<ChatRoom> loadData() {
        List<ChatRoom> chatRooms = new ArrayList<>();
        File dataFile = new File(CHAT_ROOMS_FILE);
        if (dataFile.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(dataFile))) {
                chatRooms = (List<ChatRoom>) ois.readObject();
            } catch (IOException | ClassNotFoundException e) {
                e.printStackTrace();
            }
        }
        return chatRooms;
    }
}
