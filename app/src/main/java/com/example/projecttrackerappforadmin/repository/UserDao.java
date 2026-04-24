package com.example.projecttrackerappforadmin.repository;

import androidx.room.Dao; // DAO annotation
import androidx.room.Insert; // Insert annotation
import androidx.room.OnConflictStrategy; // Conflict resolution
import androidx.room.Query; // SQL Query annotation
import com.example.projecttrackerappforadmin.models.User; // Data model
import java.util.List; // List interface

/**
 * Data Access Object for User (Personnel) table.
 */
@Dao
public interface UserDao {

    /**
     * Inserts a single user or updates if email already exists.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertUser(User user);

    /**
     * Bulk insert for lists of users (e.g., initial setup).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertUsers(List<User> users);

    /**
     * Fetches all registered users sorted alphabetically.
     */
    @Query("SELECT * FROM users ORDER BY name ASC")
    List<User> getAllUsers();

    /**
     * Retrieves a single user object by their email address.
     */
    @Query("SELECT * FROM users WHERE email = :email")
    User getUserByEmail(String email);

    /**
     * Fetches only the names of all users.
     */
    @Query("SELECT name FROM users")
    List<String> getAllUserNames();

    /**
     * Filters users based on their job role (e.g., Manager).
     */
    @Query("SELECT * FROM users WHERE role = :role ORDER BY name ASC")
    List<User> getUsersByRole(String role);

    /**
     * Deletes all users from the local database.
     */
    @Query("DELETE FROM users")
    void deleteAllUsers();
}
