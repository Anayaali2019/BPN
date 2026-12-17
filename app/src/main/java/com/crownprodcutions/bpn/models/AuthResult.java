package com.crownprodcutions.bpn.models;

/**
 * Result of an authentication operation.
 * Carries either a successful User object or an error message,
 * so UI classes can react without Firebase knowledge.
 */
public class AuthResult {

    public enum Status {
        SUCCESS,
        ERROR,
        CANCELLED,
        NETWORK_FAILURE
    }

    private final Status status;
    private final User user;
    private final String errorMessage;

    private AuthResult(Status status, User user, String errorMessage) {
        this.status = status;
        this.user = user;
        this.errorMessage = errorMessage;
    }

    public Status getStatus() {
        return status;
    }

    public User getUser() {
        return user;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public static AuthResult success(User user) {
        return new AuthResult(Status.SUCCESS, user, null);
    }

    public static AuthResult error(String message) {
        return new AuthResult(Status.ERROR, null, message);
    }

    public static AuthResult cancelled() {
        return new AuthResult(Status.CANCELLED, null, "Authentication cancelled");
    }

    public static AuthResult networkFailure(String message) {
        return new AuthResult(Status.NETWORK_FAILURE, null, message);
    }

    public boolean isSuccessful() {
        return status == Status.SUCCESS;
    }
}
