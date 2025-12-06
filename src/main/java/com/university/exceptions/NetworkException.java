package com.university.exceptions;

/**
 * استثناء خاص بأخطاء الشبكة
 */
public class NetworkException extends Exception {
    public NetworkException(String message) {
        super(message);
    }
    
    public NetworkException(String message, Throwable cause) {
        super(message, cause);
    }
}