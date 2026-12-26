package com.healthcare.dto;

public class AuthResponse {

    private Long id;
    private String username;
    private String role;
    private Long patientId;
    private String message;

    public AuthResponse() {
    }

    public AuthResponse(Long id, String username, String role, String message) {
        this(id, username, role, null, message);
    }

    public AuthResponse(Long id, String username, String role, Long patientId, String message) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.patientId = patientId;
        this.message = message;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
