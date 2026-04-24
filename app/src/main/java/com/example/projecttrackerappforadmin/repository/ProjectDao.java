package com.example.projecttrackerappforadmin.repository;

import androidx.room.Dao; // Room Data Access Object annotation
import androidx.room.Insert; // Annotation for insert operations
import androidx.room.OnConflictStrategy; // Conflict resolution strategy
import androidx.room.Query; // Annotation for custom SQL queries
import com.example.projecttrackerappforadmin.models.Project; // Data model
import java.util.List; // List interface

/**
 * Interface for database operations related to the Project entity.
 */
@Dao
public interface ProjectDao {

    // --- Write Operations ---

    /**
     * Inserts or replaces a project record. 
     * REPLACE strategy ensures updates happen for existing Project IDs.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertProject(Project project);

    /**
     * Soft Delete: Marks a project as deleted without removing the row.
     * Records the deletion timestamp for cloud sync reference.
     */
    @Query("UPDATE projects SET isDeleted = 1, isSynced = 0, lastUpdated = :timestamp WHERE projectId = :id")
    void softDeleteById(String id, long timestamp);

    /**
     * Hard Delete: Permanently removes a project record from the local database.
     * Called after successful deletion from Cloud.
     */
    @Query("DELETE FROM projects WHERE projectId = :id")
    void hardDeleteById(String id);

    /**
     * Completely wipes all data from the projects table.
     */
    @Query("DELETE FROM projects")
    void deleteAllProjects();

    // --- Read Operations ---

    /**
     * Fetches all projects that are NOT marked for deletion.
     */
    @Query("SELECT * FROM projects WHERE isDeleted = 0 ORDER BY lastUpdated DESC")
    List<Project> getAllProjects();

    /**
     * Fetches ALL records including those marked for deletion.
     * Used for cloud synchronization (Push).
     */
    @Query("SELECT * FROM projects ORDER BY lastUpdated DESC")
    List<Project> getAllProjectsIncludingDeleted();

    /**
     * Finds a specific project by its ID.
     */
    @Query("SELECT * FROM projects WHERE projectId = :id LIMIT 1")
    Project getProjectById(String id);

    /**
     * Retrieves all projects that have local changes pending upload to Cloud.
     */
    @Query("SELECT * FROM projects WHERE isSynced = 0")
    List<Project> getUnsyncedProjects();

    // --- Aggregation Operations ---

    /**
     * Returns the total count of projects in the database.
     */
    @Query("SELECT COUNT(*) FROM projects")
    int getProjectCount();

    /**
     * Returns the count of projects modified since the last successful sync.
     */
    @Query("SELECT COUNT(*) FROM projects WHERE lastUpdated > :lastSyncTime")
    int getUnsyncedProjectCount(long lastSyncTime);
}
