package com.askmydocs.exceptions;

public class ConversationNotFoundException extends RuntimeException {

    public ConversationNotFoundException() {
        super("Conversation not found.");
    }
}
