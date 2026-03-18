package com.discord.interview.models;

import java.io.Serializable;

public class User implements Serializable {

    private String username;

    private String lastChatRoom;

    public User(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getLastChatRoom() {
        return lastChatRoom;
    }

    public void setLastChatRoom(String lastChatRoom) {
        this.lastChatRoom = lastChatRoom;
    }
}
