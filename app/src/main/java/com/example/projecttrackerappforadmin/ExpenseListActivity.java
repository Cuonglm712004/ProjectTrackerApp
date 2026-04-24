package com.example.projecttrackerappforadmin;

import android.os.Bundle; // State management
import android.view.View; // Base view class
import android.widget.TextView; // Text display

import androidx.appcompat.app.AppCompatActivity; // Base activity class
import androidx.appcompat.widget.Toolbar; // Toolbar component
import androidx.recyclerview.widget.LinearLayoutManager; // Vertical list manager
import androidx.recyclerview.widget.RecyclerView; // List renderer

import com.example.projecttrackerappforadmin.adapters.ExpenseAdapter; // Expense list adapter
import com.example.projecttrackerappforadmin.models.Expense; // Data model
import com.example.projecttrackerappforadmin.repository.ProjectRepository; // DB interaction

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList; // Dynamic list
import java.util.Date;
import java.util.List; // List interface
import java.util.Locale;

/**
 * Activity showing all expenses for a specific project.
 */
public class ExpenseListActivity extends AppCompatActivity {

    // UI declarations matching activity_expense_list.xml
    private RecyclerView rvExpenses; // Main list container
    private TextView tvEmpty; // Message shown when no data exists
    private ExpenseAdapter adapter; // Link between data and UI
    private ProjectRepository repository; // Database entry point
    private final List<Expense> expenseList = new ArrayList<>(); // Data holder
    private String projectId; // Current project context

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); // Call super constructor
        setContentView(R.layout.activity_expense_list); // Inflate layout

        // Retrieve project ID from intent extras
        projectId = getIntent().getStringExtra("project_id");
        repository = new ProjectRepository(this); // Init database layer
        
        initViews(); // Bind XML components and setup toolbar
        setupRecyclerView(); // Initialize list component
        loadExpenses(); // Fetch data from local storage
    }

    private void initViews() {
        // Link UI components to IDs defined in activity_expense_list.xml
        rvExpenses = findViewById(R.id.rv_all_expenses);
        tvEmpty = findViewById(R.id.tv_empty_expenses);
        
        // Setup Toolbar and Back Navigation
        Toolbar toolbar = findViewById(R.id.toolbar_expense_list);
        setSupportActionBar(toolbar); // Enable action bar features
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true); // Show back arrow
        }
        toolbar.setNavigationOnClickListener(v -> finish()); // Handle back arrow click
    }

    private void setupRecyclerView() {
        // Configure list with adapter and vertical scrolling
        adapter = new ExpenseAdapter(expenseList, expense -> showExpenseDetailDialog(expense));
        rvExpenses.setLayoutManager(new LinearLayoutManager(this));
        rvExpenses.setAdapter(adapter);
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

    private void loadExpenses() {
        if (projectId == null) return; // Stop if no project context
        
        // Query database via repository for expenses matching this projectId
        repository.getExpensesForProject(projectId, data -> {
            expenseList.clear(); // Wipe old items
            expenseList.addAll(data); // Add new data from DB
            
            // Toggle visibility based on result count
            if (expenseList.isEmpty()) {
                tvEmpty.setVisibility(View.VISIBLE); // Show "No expenses yet"
                rvExpenses.setVisibility(View.GONE);
            } else {
                tvEmpty.setVisibility(View.GONE); // Hide empty message
                rvExpenses.setVisibility(View.VISIBLE); // Show result list
            }
            
            adapter.notifyDataSetChanged(); // Refresh the list UI
        });
    }
}
