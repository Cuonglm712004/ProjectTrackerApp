package com.example.projecttrackerappforadmin;

import android.content.Intent; // For starting activities
import android.os.Bundle; // For state management

import androidx.activity.result.ActivityResultLauncher; // For modern result handling
import androidx.activity.result.contract.ActivityResultContracts; // Contract for results
import androidx.appcompat.app.AlertDialog; // For popup alerts
import androidx.appcompat.app.AppCompatActivity; // Standard activity base
import androidx.appcompat.widget.PopupMenu; // For anchor-based menus
import androidx.fragment.app.Fragment; // Base class for fragments
import androidx.fragment.app.FragmentManager; // For fragment transactions

import com.example.projecttrackerappforadmin.models.Project; // Project data model
import com.example.projecttrackerappforadmin.repository.ProjectRepository; // Repository access
import com.google.android.material.bottomnavigation.BottomNavigationView; // Navigation bar

import java.util.List; // List interface

public class MainActivity extends AppCompatActivity {

    // Declare bottom navigation component
    private BottomNavigationView bottomNavView;
    
    // Instantiate all main fragments (keep them in memory for faster switching)
    private final HomeFragment homeFragment = new HomeFragment();
    private final SearchFragment searchFragment = new SearchFragment();
    private final CloudSyncFragment cloudSyncFragment = new CloudSyncFragment();
    // Track the currently visible fragment
    private Fragment activeFragment = homeFragment;

    // Generic launcher to refresh UI after returning from adding/editing projects
    private final ActivityResultLauncher<Intent> genericLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                refreshActiveFragment(); // Reload data in the current fragment
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); // Call super constructor
        setContentView(R.layout.activity_main); // Inflate main layout

        // Initialize mock data if DB is empty
        new ProjectRepository(this).populateMockUsers();
        initViews(); // Bind XML components
        setupFragments(); // Initialize fragment container
        setupFab(); // Setup the Floating Action Button
        setupBottomNav(); // Setup navigation bar logic
    }

    private void initViews() {
        // Link bottom navigation view to XML ID
        bottomNavView = findViewById(R.id.bottom_nav_view);
    }

    private void setupFragments() {
        FragmentManager fm = getSupportFragmentManager(); // Access fragment manager
        // Add all fragments to container but hide others, only show Home initially
        fm.beginTransaction().add(R.id.fragment_container, cloudSyncFragment, "3").hide(cloudSyncFragment).commit();
        fm.beginTransaction().add(R.id.fragment_container, searchFragment, "2").hide(searchFragment).commit();
        fm.beginTransaction().add(R.id.fragment_container, homeFragment, "1").commit();
    }

    public void openAddProject() {
        // Utility method to start project creation screen
        Intent intent = new Intent(this, AddProjectActivity.class);
        genericLauncher.launch(intent);
    }

    public void selectHomeTab() {
        // Programmatically select the home tab in bottom nav
        bottomNavView.setSelectedItemId(R.id.nav_home);
    }

    private void setupFab() {
        // Setup Floating Action Button (+) click logic
        findViewById(R.id.fab_add).setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, v); // Anchor menu to the FAB
            popup.getMenuInflater().inflate(R.menu.menu_fab_options, popup.getMenu()); // Inflate menu
            popup.setOnMenuItemClickListener(item -> { // Menu item handler
                int id = item.getItemId();
                if (id == R.id.action_add_project) {
                    openAddProject(); // Action for new project
                    return true;
                } else if (id == R.id.action_add_expense) {
                    showProjectSelectionDialog(); // Action for new expense
                    return true;
                }
                return false;
            });
            popup.show(); // Display the menu
        });
    }

    private void showProjectSelectionDialog() {
        ProjectRepository repository = new ProjectRepository(this); // Access DB
        repository.getAllProjects(projects -> { // Fetch projects
            if (projects == null || projects.isEmpty()) { // Check for zero projects
                new AlertDialog.Builder(this) // Alert user to create project first
                        .setTitle("No Projects Found")
                        .setMessage("Please create a project first before adding expenses.")
                        .setPositiveButton("OK", null)
                        .show();
                return;
            }

            // Create array of project labels for the selection list
            String[] projectNames = new String[projects.size()];
            for (int i = 0; i < projects.size(); i++) {
                projectNames[i] = projects.get(i).getProjectId() + " - " + projects.get(i).getProjectName();
            }

            // Show selection dialog
            new AlertDialog.Builder(this)
                    .setTitle("Select Project for Expense")
                    .setItems(projectNames, (dialog, which) -> {
                        Project selectedProject = projects.get(which);
                        openAddExpense(selectedProject); // Proceed to add expense for selected project
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void openAddExpense(Project project) {
        // Open Add Expense activity with project context
        Intent intent = new Intent(this, AddExpenseActivity.class);
        intent.putExtra("project_data", project);
        genericLauncher.launch(intent);
    }

    private void setupBottomNav() {
        // Listen for navigation tab changes
        bottomNavView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) switchFragment(homeFragment); // Switch to Home
            else if (id == R.id.nav_search) switchFragment(searchFragment); // Switch to Search
            else if (id == R.id.nav_cloud) switchFragment(cloudSyncFragment); // Switch to Cloud
            return true;
        });
    }

    private void switchFragment(Fragment fragment) {
        // Logic to hide active fragment and show target fragment
        getSupportFragmentManager().beginTransaction().hide(activeFragment).show(fragment).commit();
        activeFragment = fragment; // Update pointer
        refreshActiveFragment(); // Reload data for the newly shown fragment
    }

    private void refreshActiveFragment() {
        // Generic refresh trigger based on fragment type
        if (activeFragment instanceof HomeFragment) ((HomeFragment) activeFragment).refreshData();
        else if (activeFragment instanceof SearchFragment) ((SearchFragment) activeFragment).refreshData();
        else if (activeFragment instanceof CloudSyncFragment) ((CloudSyncFragment) activeFragment).refreshData();
    }

    public void openProjectDetails(Project project) {
        // Utility for fragments to open full project details screen
        Intent intent = new Intent(this, ProjectDetailsActivity.class);
        intent.putExtra("project_data", project);
        genericLauncher.launch(intent);
    }
}
