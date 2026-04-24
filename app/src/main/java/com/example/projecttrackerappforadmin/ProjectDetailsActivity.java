package com.example.projecttrackerappforadmin;

import android.content.Intent; // For starting new activities and receiving results
import android.os.Bundle; // For managing activity state
import android.view.View; // Base class for UI components
import android.widget.LinearLayout; // For managing member views dynamically
import android.widget.TextView; // For displaying textual information
import android.widget.Toast; // For brief feedback popups

import androidx.activity.result.ActivityResultLauncher; // Modern way to handle activity results
import androidx.activity.result.contract.ActivityResultContracts; // Standard result contracts
import androidx.appcompat.app.AppCompatActivity; // Standard activity base class
import androidx.recyclerview.widget.LinearLayoutManager; // For vertical expense lists
import androidx.recyclerview.widget.RecyclerView; // For displaying expense data efficiently

import com.example.projecttrackerappforadmin.adapters.ExpenseAdapter; // Custom adapter for expenses
import com.example.projecttrackerappforadmin.models.Expense; // Expense data model
import com.example.projecttrackerappforadmin.models.Project; // Project data model
import com.example.projecttrackerappforadmin.repository.ProjectRepository; // DB interaction layer
import com.google.android.material.progressindicator.LinearProgressIndicator; // Budget progress bar
import com.google.android.material.appbar.MaterialToolbar; // Toolbar component

import java.text.NumberFormat; // For currency formatting
import java.text.SimpleDateFormat; // For date formatting
import java.util.ArrayList; // Dynamic list implementation
import java.util.Date; // Date object representation
import java.util.List; // List interface
import java.util.Locale; // Localization settings (US for currency)

public class ProjectDetailsActivity extends AppCompatActivity {

    // UI elements declaration
    private TextView tvId, tvName, tvStatus, tvPriority, tvDates, tvBudget, tvSpent, tvRemaining, tvPercentage, tvSpecialReq;
    private LinearLayout containerMembers; // To host dynamic member list
    private TextView tvClientName, tvClientEmail;
    private LinearProgressIndicator progressBudget; // Visual budget tracker
    private RecyclerView rvExpenses; // Expense list container
    private ExpenseAdapter expenseAdapter; // Adapter linking data to view
    private final List<Expense> expenseList = new ArrayList<>(); // Data list for expenses
    private Project project; // The project being viewed
    private ProjectRepository repository; // Database access helper

    // Result launcher for adding a new expense
    private final ActivityResultLauncher<Intent> addExpenseLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
        if (result.getResultCode() == RESULT_OK) {
            loadExpensesFromDb(); // Refresh expense data on success
        }
    });

    // Result launcher for viewing/modifying all expenses
    private final ActivityResultLauncher<Intent> viewAllExpensesLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadExpensesFromDb(); // Refresh expense data on return
                }
            }
    );

    // Result launcher for editing project info
    private final ActivityResultLauncher<Intent> editProjectLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
            Project p = (Project) result.getData().getSerializableExtra("updated_project"); // Get new project data
            if (p != null) {
                this.project = p; // Update local reference
                displayProjectDetails(project); // Update UI
                setResult(RESULT_OK, new Intent().putExtra("updated_project", project)); // Inform Home fragment
            }
        }
    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); // Call super constructor
        setContentView(R.layout.activity_project_details); // Set layout
        repository = new ProjectRepository(this); // Init repository
        initViews(); // Link XML views
        project = (Project) getIntent().getSerializableExtra("project_data"); // Receive data from Intent
        if (project != null) {
            displayProjectDetails(project); // Initial UI population
            loadExpensesFromDb(); // Fetch expenses from database
        }
        setupClickListeners(); // Initialize user interactions
    }

    private void initViews() {
        // Find and assign all view variables to their XML counterparts
        tvId = findViewById(R.id.tv_detail_id);
        tvName = findViewById(R.id.tv_detail_name);
        tvStatus = findViewById(R.id.tv_detail_status);
        tvPriority = findViewById(R.id.tv_detail_priority);
        tvDates = findViewById(R.id.tv_detail_dates);
        tvBudget = findViewById(R.id.tv_detail_budget);
        tvSpent = findViewById(R.id.tv_detail_spent);
        tvRemaining = findViewById(R.id.tv_detail_remaining);
        tvPercentage = findViewById(R.id.tv_detail_percentage);
        tvClientName = findViewById(R.id.tv_detail_client_name);
        tvClientEmail = findViewById(R.id.tv_detail_client_email);
        tvSpecialReq = findViewById(R.id.tv_detail_special_req);
        progressBudget = findViewById(R.id.progress_detail_budget);
        containerMembers = findViewById(R.id.container_members);
        rvExpenses = findViewById(R.id.rv_expenses);
        // Set back button functionality on toolbar icon
        findViewById(R.id.toolbar_details).setOnClickListener(v -> finish());
    }

    private void displayProjectDetails(Project p) {
        tvId.setText(String.format("#%s", p.getProjectId())); // Show ID with hash
        tvName.setText(p.getProjectName()); // Set name
        tvStatus.setText(p.getStatus().toUpperCase(Locale.ROOT)); // Set uppercase status
        tvPriority.setText(String.format("%s PRIORITY", p.getPriority().toUpperCase(Locale.ROOT))); // Set uppercase priority
        
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US); // Date format
        String dateRange = sdf.format(new Date(p.getStartDate())) + " - " + sdf.format(new Date(p.getEndDate())); // Create range string
        tvDates.setText(dateRange); // Display date range

        NumberFormat fmt = NumberFormat.getCurrencyInstance(Locale.US); // Currency formatter
        tvBudget.setText(fmt.format(p.getTotalBudget())); // Show total budget
        tvSpent.setText(fmt.format(p.getTotalSpent())); // Show total spent
        tvRemaining.setText(fmt.format(p.getTotalBudget() - p.getTotalSpent())); // Calculate and show remaining
        
        containerMembers.removeAllViews(); // Clear existing member rows
        if (p.getTeamMemberNames() != null) {
            for (int i = 0; i < p.getTeamMemberNames().size(); i++) {
                View v = getLayoutInflater().inflate(R.layout.item_member, containerMembers, false); // Inflate row
                ((TextView) v.findViewById(R.id.tv_member_name)).setText(p.getTeamMemberNames().get(i)); // Set name
                // Set role (default to "Member" if missing)
                ((TextView) v.findViewById(R.id.tv_member_role)).setText(p.getTeamMemberRoles() != null && i < p.getTeamMemberRoles().size() ? p.getTeamMemberRoles().get(i) : "Member");
                containerMembers.addView(v); // Add to container
            }
        }

        if (expenseAdapter == null) { // Setup RecyclerView once
            expenseAdapter = new ExpenseAdapter(expenseList, expense -> showExpenseDetailDialog(expense)); // Create adapter
            rvExpenses.setLayoutManager(new LinearLayoutManager(this)); // Vertical layout
            rvExpenses.setAdapter(expenseAdapter); // Bind adapter
        }

        // Calculate budget usage percentage
        int prog = p.getTotalBudget() > 0 ? (int) ((p.getTotalSpent() / p.getTotalBudget()) * 100) : 0;
        tvPercentage.setText(String.format(Locale.US, "%d%%", prog)); // Update text
        progressBudget.setProgress(prog); // Update progress bar
        if (p.getTotalSpent() > p.getTotalBudget()) { // Visual alert if over budget
            tvSpent.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            progressBudget.setIndicatorColor(getResources().getColor(android.R.color.holo_red_dark));
        } else {
            tvSpent.setTextColor(getResources().getColor(R.color.primary_blue));
            progressBudget.setIndicatorColor(getResources().getColor(R.color.primary_blue));
        }

        // Logic for client display (handles empty fields gracefully)
        boolean hasName = p.getClientInfo() != null && !p.getClientInfo().trim().isEmpty();
        boolean hasEmail = p.getClientEmail() != null && !p.getClientEmail().trim().isEmpty();

        if (!hasName && !hasEmail) {
            tvClientName.setText("None"); // Default text
            tvClientEmail.setVisibility(View.GONE); // Hide email field
            findViewById(R.id.btn_send_email).setVisibility(View.GONE); // Hide email button
        } else {
            tvClientName.setText(hasName ? p.getClientInfo() : "None"); // Show name or None
            if (hasEmail) {
                tvClientEmail.setText(p.getClientEmail()); // Show email
                tvClientEmail.setVisibility(View.VISIBLE); // Make visible
                findViewById(R.id.btn_send_email).setVisibility(View.VISIBLE); // Show email button
            } else {
                tvClientEmail.setVisibility(View.GONE); // Hide email if missing
                findViewById(R.id.btn_send_email).setVisibility(View.GONE); // Hide button if missing
            }
        }

        // Handle special requirements display
        tvSpecialReq.setText(p.getSpecialRequirements() != null && !p.getSpecialRequirements().trim().isEmpty() ? p.getSpecialRequirements() : "None");
    }

    private void setupClickListeners() {
        // Button actions with informational toasts
        findViewById(R.id.btn_send_email).setOnClickListener(v -> Toast.makeText(this, "Email client feature coming soon.", Toast.LENGTH_SHORT).show());
        findViewById(R.id.btn_invite).setOnClickListener(v -> Toast.makeText(this, "Invitation sent to email.", Toast.LENGTH_SHORT).show());
        // Open Add Expense activity
        findViewById(R.id.btn_add_expense_small).setOnClickListener(v -> addExpenseLauncher.launch(new Intent(this, AddExpenseActivity.class).putExtra("project_id", project.getProjectId()).putExtra("current_expense_count", expenseList.size())));
        // Open full expense list
        findViewById(R.id.tv_view_all_expenses).setOnClickListener(v -> {
            Intent intent = new Intent(this, ExpenseListActivity.class);
            intent.putExtra("project_id", project.getProjectId());
            viewAllExpensesLauncher.launch(intent);
        });
        setupToolbarMenu(); // Link toolbar actions
    }

    private void loadExpensesFromDb() {
        if (project == null || repository == null) return; // Guard clause

        repository.getExpensesForProject(project.getProjectId(), expenses -> {
            expenseList.clear(); // Clear existing data
            expenseList.addAll(expenses); // Add fresh data
            if (expenseAdapter != null) {
                expenseAdapter.notifyDataSetChanged(); // Notify UI update
            }

            double paidTotal = 0.0; // Counter for budget calculation
            for (Expense expense : expenses) {
                if ("Paid".equalsIgnoreCase(expense.getPaymentStatus())) { // Only count paid items
                    paidTotal += expense.getAmount();
                }
            }

            if (project.getTotalSpent() != paidTotal) {
                project.setTotalSpent(paidTotal); // Sync calculated value to project object
                project.setSynced(false); // Mark project for cloud update
                project.setLastUpdated(System.currentTimeMillis());
                repository.insertProject(project); // Update local database
                displayProjectDetails(project); // Refresh the header UI
            }
        });
    }

    private void showExpenseDetailDialog(Expense expense) {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US);
        String details = "Amount: " + NumberFormat.getCurrencyInstance(Locale.US).format(expense.getAmount()) + "\n" +
                "Date: " + sdf.format(new Date(expense.getDate())) + "\n" +
                "Category: " + expense.getCategory() + "\n" +
                "Status: " + expense.getPaymentStatus() + "\n" +
                "Claimant: " + expense.getClaimantName() + "\n" +
                "Method: " + expense.getPaymentMethod() + "\n\n" +
                "Description: " + expense.getDescription();

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Expense Details")
                .setMessage(details)
                .setPositiveButton("Close", null)
                .show();
    }

    private void setupToolbarMenu() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar_details); // Access toolbar
        toolbar.setOnMenuItemClickListener(item -> { // Menu item handler
            int id = item.getItemId();
            if (id == R.id.action_edit) editProjectLauncher.launch(new Intent(this, EditProjectActivity.class).putExtra("project_data", project));
            else if (id == R.id.action_delete) showDeleteDialog(); // Show confirmation before delete
            return true;
        });
    }

    private void showDeleteDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this) // Builder pattern for dialog
                .setTitle("Delete Project") // Set title
                .setMessage("Are you sure you want to delete this project? This action cannot be undone.") // Warning text
                .setPositiveButton("Delete", (d, w) -> { // Action button
                    new ProjectRepository(this).deleteProject(project.getProjectId()); // Call repository to mark for deletion
                    setResult(99, new Intent().putExtra("deleted_project_id", project.getProjectId())); // Signal deletion to home
                    finish(); // Close screen
                })
                .setNegativeButton("Cancel", null) // Dismiss button
                .show(); // Display dialog
    }
}
