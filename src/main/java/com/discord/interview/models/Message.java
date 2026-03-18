package com.discord.interview.models;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Message implements Serializable {

    private String content;
    private User author;
    private transient LocalDateTime timestamp;

    public Message(String content, User author) {
        this.content = content;
        this.author = author;
        this.timestamp = LocalDateTime.now();
    }

    public String getContent() {
        return content;
    }

    public User getAuthor() {
        return author;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
