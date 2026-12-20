package com.example.finalexam2026.model;

import java.util.Date;

/**
 * A library user. Stored in Firestore at users/{uid}.
 * role is either "member" (default for everyone who registers) or "admin" (set manually in the console).
 */
public class User {
    private String uid;
    private String name;
    private String email;
    private String role;
    private String memberId;
    private Date createdAt;

    /** Empty constructor required by Firestore's toObject(). */
    public User() {
    }

    public User(String uid, String name, String email, String role, String memberId, Date createdAt) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.role = role;
        this.memberId = memberId;
        this.createdAt = createdAt;
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}
