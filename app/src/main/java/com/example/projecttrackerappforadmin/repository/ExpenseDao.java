package com.example.projecttrackerappforadmin.repository;

import androidx.room.Dao; // Room DAO annotation
import androidx.room.Delete; // Annotation for delete
import androidx.room.Insert; // Annotation for insert
import androidx.room.OnConflictStrategy; // Conflict resolution
import androidx.room.Query; // For custom SQL
import androidx.room.Update; // Annotation for updates
import com.example.projecttrackerappforadmin.models.Expense; // Data model
import java.util.List; // List interface

/**
 * Data Access Object for Expense table operations.
 */
@Dao
public interface ExpenseDao {

    // --- Insert Operations ---

    /**
     * Inserts a single expense or replaces if ID matches.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertExpense(Expense expense);

    // --- Update Operations ---

    /**
     * Updates an existing expense record.
     */
    @Update
    void updateExpense(Expense expense);

    /**
     * Sets sync flag to 1 (true) for all expenses in the DB.
     */
    @Query("UPDATE expenses SET isSynced = 1")
    void markAllExpensesSynced();

    // --- Delete Operations ---

    /**
     * Deletes a specific expense instance.
     */
    @Delete
    void deleteExpense(Expense expense);

    /**
     * Wipes all data from the expenses table.
     */
    @Query("DELETE FROM expenses")
    void deleteAllExpenses();

    // --- Read Operations ---

    /**
     * Returns all expenses sorted by date.
     */
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    List<Expense> getAllExpenses();

    /**
     * Returns expenses belonging to a specific project.
     */
    @Query("SELECT * FROM expenses WHERE projectId = :projectId ORDER BY date DESC")
    List<Expense> getExpensesForProject(String projectId);

    /**
     * Retrieves all expenses that have local changes pending upload.
     */
    @Query("SELECT * FROM expenses WHERE isSynced = 0")
    List<Expense> getUnsyncedExpenses();
}
