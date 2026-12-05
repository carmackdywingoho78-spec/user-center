package org.example.common;

public class ClientException extends RuntimeException {
    public ClientException(String message) {
        super(message);
    }
}