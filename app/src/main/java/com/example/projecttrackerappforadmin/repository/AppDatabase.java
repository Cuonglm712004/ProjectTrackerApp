package com.example.projecttrackerappforadmin.repository;

import android.content.Context; // To access application files
import androidx.room.Database; // Main Room annotation
import androidx.room.Room; // Room builder
import androidx.room.RoomDatabase; // Base class
import androidx.room.TypeConverters; // Annotation for converters
import com.example.projecttrackerappforadmin.models.Expense; // Entity
import com.example.projecttrackerappforadmin.models.Project; // Entity
import com.example.projecttrackerappforadmin.models.User; // Entity

/**
 * Singleton class representing the main application database.
 * Includes Project, Expense, and User tables.
 */
@Database(entities = {Project.class, Expense.class, User.class}, version = 7, exportSchema = false)
@TypeConverters({Converters.class}) // Register JSON converters
public abstract class AppDatabase extends RoomDatabase {
    
    private static AppDatabase instance; // Single static instance

    // Abstract methods to retrieve DAOs
    public abstract ProjectDao projectDao();
    public abstract ExpenseDao expenseDao();
    public abstract UserDao userDao();

    /**
     * Singleton pattern to ensure only one database instance exists.
     */
    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) { // Create if not exists
            instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "project_tracker_db")
                    .fallbackToDestructiveMigration() // Wipe and rebuild if version changes
                    .build();
        }
        return instance; // Return instance
    }
}
