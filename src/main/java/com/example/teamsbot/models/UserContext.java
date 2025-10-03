package com.example.teamsbot.models;

import com.microsoft.bot.schema.ConversationReference;
import java.time.Instant;

public class UserContext {
    private String userId;
    private String userName;
    private ConversationReference conversationReference;
    private Instant lastUpdated;

    public UserContext(String userId, String userName, ConversationReference convRef) {
        this.userId = userId;
        this.userName = userName;
        this.conversationReference = convRef;
        this.lastUpdated = Instant.now();
    }

    public String getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public ConversationReference getConversationReference() {
        return conversationReference;
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }
}