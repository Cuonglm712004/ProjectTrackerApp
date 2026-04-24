package com.example.projecttrackerappforadmin.models;

import androidx.annotation.NonNull; // To enforce non-null fields
import androidx.room.Entity; // Room annotation for database table
import androidx.room.PrimaryKey; // Room annotation for unique key

import java.io.Serializable; // To allow object passing between activities
import java.util.ArrayList; // Dynamic list implementation
import java.util.List; // List interface

/**
 * Data Model for Project Entity.
 * Represents the "projects" table in Room database.
 */
@Entity(tableName = "projects")
public class Project implements Serializable {
    
    @PrimaryKey
    @NonNull
    private String projectId; 
    
    private String projectName; // Full title of the project
    private String description; // Detailed description of project scope
    private long startDate; // Starting timestamp (ms)
    private long endDate; // Deadline timestamp (ms)
    private String projectManager; // Primary owner of the project
    private String status; // Current state (Active, On Hold, etc.)
    private String priority; // Level of importance (High, Low, etc.)
    private double totalBudget; // Financial limit for the project
    private double totalSpent; // Sum of all approved expenses
    private String clientInfo; // Name of the client/entity
    private String clientEmail; // Contact email for client
    private String specialRequirements; // Extra notes or conditions
    private String imageUrl; // Reference link for project image
    private long lastUpdated; // Timestamp of the last local modification
    private int memberCount; // Total number of people assigned
    private boolean isDeleted; // Soft-delete flag (for cloud sync logic)
    private boolean isSynced; // Synchronization status with Firebase
    
    private List<String> teamMemberNames; // List of assigned personnel names
    private List<String> teamMemberRoles; // List of roles (e.g. Lead, Member)

    /**
     * Default constructor for Room database instantiation.
     */
    public Project() {
        this.teamMemberNames = new ArrayList<>(); // Initialize lists to prevent NPE
        this.teamMemberRoles = new ArrayList<>();
    }

    /**
     * Parameterized constructor for manual instantiation in the app.
     */
    public Project(@NonNull String projectId, String projectName, String description, long startDate, long endDate, 
                   String projectManager, String status, String priority, double totalBudget, 
                   String clientInfo, String clientEmail, String specialRequirements, String imageUrl, long lastUpdated) {
        this.projectId = projectId; // Assign ID
        this.projectName = projectName; // Assign Name
        this.description = description; // Assign Desc
        this.startDate = startDate; // Assign Start
        this.endDate = endDate; // Assign End
        this.projectManager = projectManager; // Assign Manager
        this.status = status; // Assign Status
        this.priority = priority; // Assign Prio
        this.totalBudget = totalBudget; // Assign Budget
        this.totalSpent = 0.0; // Default spent to zero
        this.clientInfo = clientInfo; // Assign Client Name
        this.clientEmail = clientEmail; // Assign Client Email
        this.specialRequirements = specialRequirements; // Assign Requirements
        this.imageUrl = imageUrl; // Assign Image
        this.lastUpdated = lastUpdated; // Set initial update time
        this.memberCount = 1; // Default count includes manager
        this.teamMemberNames = new ArrayList<>(); // Initialize names list
        this.teamMemberRoles = new ArrayList<>(); // Initialize roles list
    }

    // --- Standard Getter and Setter methods for all fields ---

    @NonNull
    public String getProjectId() { return projectId; }
    public void setProjectId(@NonNull String projectId) { this.projectId = projectId; }

    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getStartDate() { return startDate; }
    public void setStartDate(long startDate) { this.startDate = startDate; }

    public long getEndDate() { return endDate; }
    public void setEndDate(long endDate) { this.endDate = endDate; }

    public String getProjectManager() { return projectManager; }
    public void setProjectManager(String projectManager) { this.projectManager = projectManager; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public double getTotalBudget() { return totalBudget; }
    public void setTotalBudget(double totalBudget) { this.totalBudget = totalBudget; }

    public double getTotalSpent() { return totalSpent; }
    public void setTotalSpent(double totalSpent) { this.totalSpent = totalSpent; }

    public String getClientInfo() { return clientInfo; }
    public void setClientInfo(String clientInfo) { this.clientInfo = clientInfo; }

    public String getClientEmail() { return clientEmail; }
    public void setClientEmail(String clientEmail) { this.clientEmail = clientEmail; }

    public String getSpecialRequirements() { return specialRequirements; }
    public void setSpecialRequirements(String specialRequirements) { this.specialRequirements = specialRequirements; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public long getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(long lastUpdated) { this.lastUpdated = lastUpdated; }

    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; }

    public List<String> getTeamMemberNames() { return teamMemberNames; }
    public void setTeamMemberNames(List<String> teamMemberNames) { this.teamMemberNames = teamMemberNames; }

    public List<String> getTeamMemberRoles() { return teamMemberRoles; }
    public void setTeamMemberRoles(List<String> teamMemberRoles) { this.teamMemberRoles = teamMemberRoles; }

    public boolean isDeleted() { return isDeleted; } // Check if marked for deletion
    public void setDeleted(boolean deleted) { isDeleted = deleted; }

    public boolean isSynced() { return isSynced; } // Check if synchronized with cloud
    public void setSynced(boolean synced) { isSynced = synced; }
}
