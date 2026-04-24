package com.example.projecttrackerappforadmin;

import android.app.DatePickerDialog; // UI component for selecting dates
import android.os.Bundle; // State management
import android.widget.ArrayAdapter; // Data adapter for dropdowns
import android.widget.AutoCompleteTextView; // Dropdown input field
import android.widget.EditText; // Basic text input field
import android.widget.Toast; // Popup notification

import androidx.appcompat.app.AppCompatActivity; // Standard activity base

import com.example.projecttrackerappforadmin.models.Expense; // Expense data entity
import com.example.projecttrackerappforadmin.repository.ProjectRepository; // DB operations handler
import com.google.android.material.button.MaterialButton; // Material-styled button

import java.text.SimpleDateFormat; // For date-to-string formatting
import java.util.Calendar; // For time calculations
import java.util.Locale; // For localization settings

/**
 * Activity for creating and saving a new expense entry linked to a project.
 */
public class AddExpenseActivity extends AppCompatActivity {

    // View component declarations
    private EditText etAmount, etDescription, etDate;
    private AutoCompleteTextView autoCategory, autoPaymentStatus, autoClaimant, autoPaymentMethod;
    private MaterialButton btnSave;
    
    private String projectId; // Reference ID for the linked project
    private final Calendar calendar = Calendar.getInstance(); // Store selected date
    private final SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US); // Date display format

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); // Call super
        setContentView(R.layout.activity_add_expense); // Set layout

        // Extract metadata from Intent
        projectId = getIntent().getStringExtra("project_id");

        initViews(); // Link variables to XML IDs
        setupDropdowns(); // Populate choice lists (Categories, Status, Claimant, Method)
        setupDatePicker(); // Add date selection logic
        
        // Handle "Complete Entry" button click
        btnSave.setOnClickListener(v -> saveExpense());
        
        // Handle "Close" (X) icon click
        findViewById(R.id.btn_close).setOnClickListener(v -> finish());
    }

    private void initViews() {
        // Match Java variables to XML IDs in activity_add_expense.xml
        etAmount = findViewById(R.id.et_expense_amount);
        etDescription = findViewById(R.id.et_expense_description);
        etDate = findViewById(R.id.et_expense_date);
        
        // Categorization Dropdowns
        autoCategory = findViewById(R.id.auto_expense_type);
        autoPaymentStatus = findViewById(R.id.auto_status);
        
        // Attribution & Payment Dropdowns
        autoClaimant = findViewById(R.id.auto_claimant);
        autoPaymentMethod = findViewById(R.id.auto_payment_method);
        
        btnSave = findViewById(R.id.btn_complete_entry);
        
        // Initialize date field with today's date
        etDate.setText(sdf.format(calendar.getTime()));
    }

    private void setupDropdowns() {
        // 1. Setup Categories
        String[] categories = {"Hardware", "Software", "Travel", "Salary", "Legal", "Marketing", "Other"};
        autoCategory.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categories));
        autoCategory.setText("Select Type", false);

        // 2. Setup Payment Status
        String[] statuses = {"Paid", "Pending", "Rejected"};
        autoPaymentStatus.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, statuses));
        autoPaymentStatus.setText("Pending", false); // Default status

        // 3. Setup Claimant Name (Fetching from users in DB or using static list)
        String[] claimants = {"Admin", "Project Manager", "Team Lead", "Internal Dept"};
        autoClaimant.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, claimants));
        autoClaimant.setText("Select Claimant", false);

        // 4. Setup Payment Method
        String[] methods = {"Cash", "Credit Card", "Bank Transfer", "PayPal"};
        autoPaymentMethod.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, methods));
        autoPaymentMethod.setText("Credit Card", false); // Default method
    }

    private void setupDatePicker() {
        // Trigger calendar dialog when date input is clicked
        etDate.setOnClickListener(v -> {
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                calendar.set(year, month, dayOfMonth); // Update calendar object
                etDate.setText(sdf.format(calendar.getTime())); // Update display
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
        });
    }

    private void saveExpense() {
        // Retrieve and trim user input
        String amountStr = etAmount.getText().toString().trim();
        String desc = etDescription.getText().toString().trim();
        String category = autoCategory.getText().toString();
        String status = autoPaymentStatus.getText().toString();
        String claimant = autoClaimant.getText().toString();
        String method = autoPaymentMethod.getText().toString();

        // Validation: Ensure amount is provided
        if (amountStr.isEmpty()) {
            etAmount.setError("Amount is required");
            etAmount.requestFocus();
            return;
        }

        // Validation: Ensure description is provided
        if (desc.isEmpty()) {
            etDescription.setError("Description is required");
            etDescription.requestFocus();
            return;
        }

        try {
            // Parse text amount to numeric double
            double amount = Double.parseDouble(amountStr);
            // Create a unique ID for this expense using timestamp
            String expenseId = "EXP_" + System.currentTimeMillis();
            
            // Build the data object with all fields
            Expense expense = new Expense(expenseId, projectId, desc, amount, category, 
                    calendar.getTimeInMillis(), status, claimant, method);
            
            // Persist to database via repository
            new ProjectRepository(this).insertExpense(expense, () -> {
                Toast.makeText(this, "Expense recorded successfully!", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK); // Signal success
                finish(); // Close activity
            });
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter a valid numeric amount.", Toast.LENGTH_SHORT).show();
        }
    }
}
