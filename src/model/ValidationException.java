package model;

// Custom exception for invalid user input
public class ValidationException extends Exception {
    public ValidationException(String message) {
        super(message);
    }
}
