package com.example.projecttrackerappforadmin.models;

import androidx.annotation.NonNull; // Constraint annotation
import androidx.room.Entity; // Room entity annotation
import androidx.room.PrimaryKey; // Primary key annotation
import java.io.Serializable; // Serialization support

/**
 * Data Model for User Entity.
 * Represents personnel involved in projects (Managers/Members).
 */
@Entity(tableName = "users") // Maps class to "users" table
public class User implements Serializable {

    @PrimaryKey // User email serves as the unique ID
    @NonNull // Email cannot be null
    private String email;
    
    private String name; // Full display name
    private String role; // e.g., Manager, Team Member, Admin
    private String avatarUrl; // Optional link to profile image

    // Default constructor for Room
    public User() {}

    // Parameterized constructor
    public User(@NonNull String email, String name, String role, String avatarUrl) {
        this.email = email;
        this.name = name;
        this.role = role;
        this.avatarUrl = avatarUrl;
    }

    // --- Standard Getters and Setters with English logic comments ---

    @NonNull
    public String getEmail() { return email; } // Get user email ID
    public void setEmail(@NonNull String email) { this.email = email; }

    public String getName() { return name; } // Get user display name
    public void setName(String name) { this.name = name; }

    public String getRole() { return role; } // Get user organizational role
    public void setRole(String role) { this.role = role; }

    public String getAvatarUrl() { return avatarUrl; } // Get image URL
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    @NonNull
    @Override
    public String toString() {
        return name; // Used by Spinners and AutoCompleteTextViews to show name
    }
}
