package com.example.projecttrackerappforadmin.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.example.projecttrackerappforadmin.models.Project;
import com.example.projecttrackerappforadmin.models.Expense;
import com.example.projecttrackerappforadmin.models.User;

/**
 * Repository class that abstracts access to multiple data sources (Room DB).
 * It handles data operations and provides a clean API to the rest of the app.
 */
public class ProjectRepository {
    private final ProjectDao projectDao;
    private final ExpenseDao expenseDao;
    private final UserDao userDao;
    
    // Background thread pool for database and network operations
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    
    // Handler to post results back to the Main (UI) Thread
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ProjectRepository(Context context) {
        // Initialize Database instance and DAOs
        AppDatabase db = AppDatabase.getInstance(context);
        projectDao = db.projectDao();
        expenseDao = db.expenseDao();
        userDao = db.userDao();
    }

    // --- Project Operations ---

    /**
     * Inserts or updates a project in the local database asynchronously.
     */
    public void insertProject(Project project) {
        executor.execute(() -> projectDao.insertProject(project));
    }

    /**
     * Fetches all non-deleted projects and returns them via callback on the UI thread.
     */
    public void getAllProjects(DataCallback<List<Project>> callback) {
        executor.execute(() -> {
            List<Project> projects = projectDao.getAllProjects();
            mainHandler.post(() -> callback.onDataLoaded(projects));
        });
    }

    /**
     * Marks a project as deleted (Soft Delete) and records the timestamp.
     */
    public void deleteProject(String projectId) {
        executor.execute(() -> projectDao.softDeleteById(projectId, System.currentTimeMillis()));
    }

    /**
     * Gets the total number of projects in the database.
     */
    public void getProjectCount(DataCallback<Integer> callback) {
        executor.execute(() -> {
            int count = projectDao.getProjectCount();
            mainHandler.post(() -> callback.onDataLoaded(count));
        });
    }

    /**
     * Logic to identify unsynced changes to show in the "Pending Queue".
     */
    public void getPendingChangesStrings(DataCallback<List<String>> callback) {
        executor.execute(() -> {
            List<String> changes = new ArrayList<>();
            // Get projects that haven't been pushed to Cloud
            List<Project> unsyncedProjects = projectDao.getUnsyncedProjects();
            // Get expenses that haven't been pushed to Cloud
            List<Expense> unsyncedExpenses = expenseDao.getUnsyncedExpenses();

            // Map expenses by Project ID for easier lookup
            Map<String, List<Expense>> expenseMap = new HashMap<>();
            for (Expense e : unsyncedExpenses) {
                String pid = e.getProjectId();
                if (!expenseMap.containsKey(pid)) expenseMap.put(pid, new ArrayList<>());
                expenseMap.get(pid).add(e);
            }

            // Identify projects with basic info changes or deletions
            for (Project p : unsyncedProjects) {
                String status = p.isDeleted() ? "Delete" : "Edit/New";
                changes.add(p.getProjectName() + " - " + status);
            }

            // Identify projects where only expenses were updated
            for (String pid : expenseMap.keySet()) {
                boolean alreadyInList = false;
                for (Project p : unsyncedProjects) {
                    if (p.getProjectId().equals(pid)) {
                        alreadyInList = true;
                        break;
                    }
                }
                if (!alreadyInList) {
                    Project p = projectDao.getProjectById(pid);
                    if (p != null) {
                        changes.add(p.getProjectName() + " - Expense Updated");
                    }
                }
            }

            // Post the formatted strings back to the Fragment
            mainHandler.post(() -> callback.onDataLoaded(changes));
        });
    }

    // --- Expense Operations ---

    public void insertExpense(Expense expense, Runnable onComplete) {
        executor.execute(() -> {
            expenseDao.insertExpense(expense);
            updateProjectFinancials(expense.getProjectId());
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    private void updateProjectFinancials(String projectId) {
        if (projectId == null) return;
        List<Expense> expenses = expenseDao.getExpensesForProject(projectId);
        double totalPaid = 0;
        for (Expense e : expenses) {
            if ("Paid".equalsIgnoreCase(e.getPaymentStatus())) {
                totalPaid += e.getAmount();
            }
        }
        Project p = projectDao.getProjectById(projectId);
        if (p != null && p.getTotalSpent() != totalPaid) {
            p.setTotalSpent(totalPaid);
            p.setSynced(false);
            p.setLastUpdated(System.currentTimeMillis());
            projectDao.insertProject(p);
        }
    }

    public void getExpensesForProject(String projectId, DataCallback<List<Expense>> callback) {
        executor.execute(() -> {
            List<Expense> expenses = expenseDao.getExpensesForProject(projectId);
            mainHandler.post(() -> callback.onDataLoaded(expenses));
        });
    }

    /**
     * Completely wipes local data. Used for testing or clean resync.
     */
    public void resetAllData(Runnable onComplete) {
        executor.execute(() -> {
            expenseDao.deleteAllExpenses();
            projectDao.deleteAllProjects();
            userDao.deleteAllUsers();
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    // --- User Operations ---

    public void getUsersByRole(String role, DataCallback<List<User>> callback) {
        executor.execute(() -> {
            List<User> users = userDao.getUsersByRole(role);
            mainHandler.post(() -> callback.onDataLoaded(users));
        });
    }

    public void getAllUsers(DataCallback<List<User>> callback) {
        executor.execute(() -> {
            List<User> users = userDao.getAllUsers();
            mainHandler.post(() -> callback.onDataLoaded(users));
        });
    }

    /**
     * Injects dummy data if the database is empty on first run.
     */
    public void populateMockUsers() {
        executor.execute(() -> {
            if (userDao.getAllUsers().isEmpty()) {
                List<User> mockUsers = new ArrayList<>();
                mockUsers.add(new User("admin@manager.com", "Vinh Hoang", "Manager", null));
                mockUsers.add(new User("member@team.com", "Le Cuong", "Member", null));
                userDao.insertUsers(mockUsers);
            }
        });
    }

    /**
     * Generic interface for data loading callbacks.
     */
    public interface DataCallback<T> {
        void onDataLoaded(T data);
    }
}
