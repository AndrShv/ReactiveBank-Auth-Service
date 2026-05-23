package com.example.auth.exceptions;

public class EmailSendingExeption extends  RuntimeException {
    public EmailSendingExeption(String message, Throwable cause) {
        super(message, cause);
    }
}
