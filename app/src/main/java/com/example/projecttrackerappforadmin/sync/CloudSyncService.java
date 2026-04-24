package com.example.projecttrackerappforadmin.sync;

import android.content.Context; // To access application context
import android.os.Handler; // For posting to main thread
import android.os.Looper; // To get the main looper

import com.example.projecttrackerappforadmin.models.Expense; // Expense model
import com.example.projecttrackerappforadmin.models.Project; // Project model
import com.example.projecttrackerappforadmin.models.User; // User model
import com.example.projecttrackerappforadmin.repository.AppDatabase; // Database instance
import com.google.gson.Gson; // JSON serialization/deserialization
import com.google.gson.reflect.TypeToken; // Generic type handling for Gson

import java.io.OutputStream; // For writing to HTTP connection
import java.net.HttpURLConnection; // Java standard for HTTP requests
import java.net.URL; // URL object
import java.net.URLEncoder; // Encoding URL parameters
import java.nio.charset.StandardCharsets; // Charset constants
import java.util.ArrayList; // Dynamic list implementation
import java.util.HashMap; // Map implementation
import java.util.List; // List interface
import java.util.Map; // Map interface
import java.util.concurrent.ExecutorService; // Threading manager
import java.util.concurrent.Executors; // Factory for executor services

/**
 * Core synchronization logic using REST API.
 * This class handles pulling from and pushing to Firebase Realtime Database.
 */
public class CloudSyncService {

    // Callback interface for UI notification
    public interface SyncCallback {
        void onSuccess(int count); // Called when operation completes successfully
        void onError(String errorMessage); // Called when operation fails
    }

    private final Context context; // Application context
    private final ExecutorService executor = Executors.newSingleThreadExecutor(); // Background worker
    private final Handler mainHandler = new Handler(Looper.getMainLooper()); // Main thread messenger
    private final Gson gson = new Gson(); // JSON engine

    public CloudSyncService(Context context) {
        this.context = context.getApplicationContext(); // Prevent memory leaks
    }

    /**
     * Downloads all data from Firebase and updates local Room DB.
     */
    public void pullFromCloud(String databaseUrl, SyncCallback callback) {
        executor.execute(() -> { // Run on background thread
            try {
                AppDatabase db = AppDatabase.getInstance(context); // Get DB instance
                
                // --- 1. Pull User Data ---
                String usersEndpoint = trimTrailingSlash(databaseUrl) + "/users.json"; // Build URL
                String usersJson = getJson(usersEndpoint); // Fetch raw JSON string
                if (usersJson != null && !usersJson.equals("null")) { // Check if data exists
                    parseAndSaveUsers(db, usersJson); // Save users to local DB
                }

                // --- 2. Pull Project Data ---
                String getEndpoint = trimTrailingSlash(databaseUrl) + "/projects.json"; // Build URL
                String cloudJson = getJson(getEndpoint); // Fetch raw JSON
                
                int count = 0; // Success counter
                if (cloudJson != null && !cloudJson.equals("null")) { // Verify response
                    count = parseAndSaveCloudData(db, cloudJson); // Save projects and expenses
                }
                
                final int finalCount = count; // Finalize count for callback
                mainHandler.post(() -> callback.onSuccess(finalCount)); // Report success on UI thread
            } catch (Exception ex) { // Catch any networking or parsing errors
                mainHandler.post(() -> callback.onError("Cloud Pull Failed: " + ex.getMessage())); // Report error
            }
        });
    }

    /**
     * Uploads local changes (New, Edited, Deleted) to Cloud.
     */
    public void pushToCloud(String databaseUrl, SyncCallback callback) {
        executor.execute(() -> { // Start background task
            try {
                AppDatabase db = AppDatabase.getInstance(context); // Access database
                
                // --- 1. Push Users ---
                List<User> localUsers = db.userDao().getAllUsers(); // Get all local users
                Map<String, User> userUploadMap = new HashMap<>(); // Create map for Firebase
                for (User u : localUsers) { // Iterate users
                    String safeKey = u.getEmail().replace(".", "_"); // Firebase keys cannot contain '.'
                    userUploadMap.put(safeKey, u); // Map safe key to user object
                }
                putJson(trimTrailingSlash(databaseUrl) + "/users.json", gson.toJson(userUploadMap)); // Overwrite Cloud users

                // --- 2. Mirror Sync (Handle Deletions from Cloud) ---
                String getEndpoint = trimTrailingSlash(databaseUrl) + "/projects.json"; // Cloud URL
                String cloudJson = getJson(getEndpoint); // Fetch current cloud state
                
                List<Project> localProjects = db.projectDao().getAllProjectsIncludingDeleted(); // Get all local projects
                Map<String, Project> localMap = new HashMap<>(); // Local lookup map
                for (Project p : localProjects) localMap.put(p.getProjectId(), p); // Fill map

                if (cloudJson != null && !cloudJson.equals("null")) { // If cloud has data
                    TypeToken<Map<String, Object>> typeToken = new TypeToken<Map<String, Object>>() {}; // Map type
                    Map<String, Object> cloudData = gson.fromJson(cloudJson, typeToken.getType()); // Parse cloud keys
                    for (String cloudId : cloudData.keySet()) { // Iterate cloud IDs
                        if (!localMap.containsKey(cloudId)) { // If it doesn't exist locally
                            String deleteUrl = trimTrailingSlash(databaseUrl) + "/projects/" + URLEncoder.encode(cloudId, "UTF-8") + ".json";
                            deleteJson(deleteUrl); // Send DELETE request to Cloud
                        }
                    }
                }

                // --- 3. Push Local Changes ---
                List<Expense> allExpenses = db.expenseDao().getAllExpenses(); // Fetch all expenses
                Map<String, List<Expense>> expensesByProject = new HashMap<>(); // Group expenses by project
                for (Expense expense : allExpenses) { // Sort expenses into project buckets
                    String pid = expense.getProjectId() == null ? "" : expense.getProjectId();
                    if (!expensesByProject.containsKey(pid)) expensesByProject.put(pid, new ArrayList<>());
                    expensesByProject.get(pid).add(expense);
                }

                int pushedCount = 0; // Success counter
                for (Project project : localProjects) { // Loop through all local projects
                    String projectId = project.getProjectId(); // Get unique ID
                    String encodedId = URLEncoder.encode(projectId, StandardCharsets.UTF_8.toString()); // Encode ID for URL
                    String endpoint = trimTrailingSlash(databaseUrl) + "/projects/" + encodedId + ".json"; // Build entry endpoint

                    if (project.isDeleted()) { // Check for soft-delete flag
                        int statusCode = deleteJson(endpoint); // Request cloud deletion
                        if (statusCode >= 200 && statusCode < 300 || statusCode == 404) { // On success or already missing
                            db.projectDao().hardDeleteById(projectId); // Permanently remove from local DB
                        }
                    } else { // Normal project upload
                        List<Expense> expenses = expensesByProject.get(projectId); // Get project's expenses
                        if (expenses == null) expenses = new ArrayList<>(); // Default to empty list
                        for (Expense e : expenses) e.setSynced(true); // Pre-mark expenses as synced

                        Map<String, Object> payload = new HashMap<>(); // Build object for Firebase
                        payload.put("project", project); // Project data
                        payload.put("expenses", expenses); // List of expenses
                        payload.put("syncedAt", System.currentTimeMillis()); // Timestamp

                        int statusCode = putJson(endpoint, gson.toJson(payload)); // Send PUT request
                        if (statusCode >= 200 && statusCode < 300) { // On success
                            project.setSynced(true); // Set local flag
                            db.projectDao().insertProject(project); // Update local database record
                            pushedCount++; // Increment counter
                        }
                    }
                }

                db.expenseDao().markAllExpensesSynced(); // Finalize expense sync flags
                final int finalCount = pushedCount; // Capture count for UI
                mainHandler.post(() -> callback.onSuccess(finalCount)); // Report completion
            } catch (Exception ex) { // Catch push errors
                mainHandler.post(() -> callback.onError("Cloud Push Failed: " + ex.getMessage())); // Notify UI
            }
        });
    }

    /**
     * Utility method to perform HTTP GET.
     */
    private String getJson(String endpoint) throws Exception {
        HttpURLConnection connection = null; // Declare connection
        try {
            URL url = new URL(endpoint); // Create URL object
            connection = (HttpURLConnection) url.openConnection(); // Open connection
            connection.setRequestMethod("GET"); // Set method
            connection.setConnectTimeout(15000); // 15s timeout
            connection.setReadTimeout(20000); // 20s read timeout

            if (connection.getResponseCode() == 200) { // Check for HTTP 200 OK
                java.util.Scanner s = new java.util.Scanner(connection.getInputStream()).useDelimiter("\\A"); // Read stream
                return s.hasNext() ? s.next() : ""; // Return content or empty string
            }
            return null; // Return null if failed
        } finally { // Always close connection
            if (connection != null) connection.disconnect();
        }
    }

    /**
     * Saves user data received from JSON.
     */
    private void parseAndSaveUsers(AppDatabase db, String json) {
        TypeToken<Map<String, User>> typeToken = new TypeToken<Map<String, User>>() {}; // Define map type
        Map<String, User> usersMap = gson.fromJson(json, typeToken.getType()); // Deserialize JSON
        if (usersMap != null) { // Validate result
            for (User user : usersMap.values()) { // Loop users
                db.userDao().insertUser(user); // Insert into local DB
            }
        }
    }

    /**
     * Parses the Firebase structure into Projects and Expenses.
     */
    private int parseAndSaveCloudData(AppDatabase db, String json) {
        TypeToken<Map<String, Map<String, Object>>> typeToken = new TypeToken<Map<String, Map<String, Object>>>() {}; // Root map type
        Map<String, Map<String, Object>> cloudData = gson.fromJson(json, typeToken.getType()); // Deserialize

        if (cloudData == null) return 0; // Guard clause
        int count = 0; // Success tracker

        for (Map.Entry<String, Map<String, Object>> entry : cloudData.entrySet()) { // Iterate entries
            Map<String, Object> projectWrapper = entry.getValue(); // Get entry value
            
            // --- 1. Extract Project ---
            String projectJson = gson.toJson(projectWrapper.get("project")); // Get project part
            Project project = gson.fromJson(projectJson, Project.class); // Deserialize to model
            if (project != null) { // Validate
                project.setSynced(true); // Mark as synced
                db.projectDao().insertProject(project); // Save to local DB
                count++; // Increment
            }

            // --- 2. Extract Expenses ---
            Object expensesObj = projectWrapper.get("expenses"); // Get list part
            if (expensesObj != null) { // Check for existence
                String expensesJson = gson.toJson(expensesObj); // Convert to string
                TypeToken<List<Expense>> expenseListType = new TypeToken<List<Expense>>() {}; // Define list type
                List<Expense> expenses = gson.fromJson(expensesJson, expenseListType.getType()); // Deserialize
                if (expenses != null) { // Validate
                    for (Expense e : expenses) { // Loop expenses
                        e.setSynced(true); // Mark as synced
                        db.expenseDao().insertExpense(e); // Save to local DB
                    }
                }
            }
        }
        return count; // Return total projects processed
    }

    /**
     * Utility method to perform HTTP PUT with JSON body.
     */
    private int putJson(String endpoint, String jsonBody) throws Exception {
        HttpURLConnection connection = null; // Connection reference
        try {
            URL url = new URL(endpoint); // URL instantiation
            connection = (HttpURLConnection) url.openConnection(); // Open
            connection.setRequestMethod("PUT"); // Use PUT for overwrite
            connection.setConnectTimeout(15000); // Timeout config
            connection.setDoOutput(true); // Enable writing to body
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8"); // Header

            byte[] payload = jsonBody.getBytes(StandardCharsets.UTF_8); // Convert to bytes
            try (OutputStream os = connection.getOutputStream()) { // Open output stream
                os.write(payload); // Write payload
            }
            return connection.getResponseCode(); // Return response status
        } finally { // Cleanup
            if (connection != null) connection.disconnect();
        }
    }

    /**
     * Utility method to perform HTTP DELETE.
     */
    private int deleteJson(String endpoint) throws Exception {
        HttpURLConnection connection = null; // Connection ref
        try {
            URL url = new URL(endpoint); // URL ref
            connection = (HttpURLConnection) url.openConnection(); // Open
            connection.setRequestMethod("DELETE"); // Set method to DELETE
            connection.setConnectTimeout(10000); // 10s timeout
            return connection.getResponseCode(); // Return code
        } finally { // Cleanup
            if (connection != null) connection.disconnect();
        }
    }

    private String trimTrailingSlash(String url) {
        // Utility to ensure URLs don't have double slashes
        if (url == null) return "";
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
