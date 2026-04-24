package com.example.projecttrackerappforadmin.models;

import androidx.annotation.NonNull; // To mark non-null constraints
import androidx.room.Entity; // Room database entity annotation
import androidx.room.PrimaryKey; // Room primary key annotation
import java.io.Serializable; // Allows object to be passed via Intent

/**
 * Data Model for Expense Entity.
 * Represents a single financial transaction linked to a project.
 */
@Entity(tableName = "expenses") // Maps this class to the "expenses" table
public class Expense implements Serializable {

    @PrimaryKey // Unique identifier for each expense
    @NonNull // Cannot be null in database
    private String id; 
    
    private String projectId; // Foreign key linking to a Project
    private String description; // What the money was spent on
    private double amount; // The monetary value
    private String category; // e.g., Hardware, Software, Travel
    private long date; // Timestamp of when the expense occurred
    private String paymentStatus; // e.g., Paid, Pending, Rejected
    private String claimantName; // Person who claimed the expense
    private String paymentMethod; // e.g., Cash, Credit Card
    private boolean isSynced; // Cloud sync flag

    // Default constructor for Room
    public Expense() {}

    // Full constructor for manual instantiation
    public Expense(@NonNull String id, String projectId, String description, double amount, String category, long date, String paymentStatus, String claimantName, String paymentMethod) {
        this.id = id;
        this.projectId = projectId;
        this.description = description;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.paymentStatus = paymentStatus;
        this.claimantName = claimantName;
        this.paymentMethod = paymentMethod;
        this.isSynced = false; // Initially marked as not synced
    }

    // --- Getters and Setters ---

    @NonNull
    public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public long getDate() { return date; }
    public void setDate(long date) { this.date = date; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getClaimantName() { return claimantName; }
    public void setClaimantName(String claimantName) { this.claimantName = claimantName; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public boolean isSynced() { return isSynced; }
    public void setSynced(boolean synced) { isSynced = synced; }
}
