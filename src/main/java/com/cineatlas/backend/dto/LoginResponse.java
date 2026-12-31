package com.cineatlas.backend.dto;

public class LoginResponse {

    private Integer userId;
    private String username;
    private String fullName;
    private String email;
    private String role;
    private String message;

    public LoginResponse(Integer userId,
                         String username,
                         String fullName,
                         String email,
                         String role,
                         String message) {

        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.message = message;
    }

    public Integer getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public String getMessage() {
        return message;
    }
}