package com.example.projecttrackerappforadmin;

import android.app.DatePickerDialog; // Import for date selection dialog
import android.content.Intent; // Import for navigating between activities
import android.graphics.Color; // Import for setting text/view colors
import android.os.Bundle; // Import for state management
import android.widget.ArrayAdapter; // Import for dropdown menu adapters
import android.widget.AutoCompleteTextView; // Import for dropdown selection views
import android.widget.EditText; // Import for user text input
import android.widget.ImageButton; // Import for image-based buttons
import android.widget.MultiAutoCompleteTextView; // Import for multi-selection views
import android.widget.TextView; // Import for displaying text
import android.widget.Toast; // Import for short popup messages

import androidx.activity.result.ActivityResultLauncher; // Import for activity result handling
import androidx.activity.result.contract.ActivityResultContracts; // Import for result contracts
import androidx.appcompat.app.AppCompatActivity; // Base class for activities

import com.example.projecttrackerappforadmin.repository.ProjectRepository; // Repository for DB operations
import com.example.projecttrackerappforadmin.models.User; // Model for User data
import com.google.android.material.button.MaterialButton; // Material design button component

import java.text.ParseException; // For handling date parsing errors
import java.text.SimpleDateFormat; // For formatting dates
import java.util.Calendar; // For date calculations
import java.util.Locale; // For localization settings

public class AddProjectActivity extends AppCompatActivity {

    // Declare UI components for input fields
    private EditText etProjectId, etName, etDescription, etBudget, etStartDate, etEndDate, etClientName, etSpecialReq;
    private MultiAutoCompleteTextView etTeamMembers; // For adding multiple members
    private AutoCompleteTextView autoManager, autoStatus; // For dropdown selections
    private String selectedPriority = "HIGH"; // Default priority level
    private MaterialButton btnReview; // Button to proceed to review screen
    private ImageButton btnClose; // Button to close current screen
    private TextView tvLow, tvMedium, tvHigh, tvUrgent; // Priority selection text views
    
    // Calendar instances for date storage
    private final Calendar startCalendar = Calendar.getInstance();
    private final Calendar endCalendar = Calendar.getInstance();
    // Date formatter for display
    private final SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);

    // Launcher to handle returning from Review screen
    private final ActivityResultLauncher<Intent> reviewLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) { // If review was confirmed
                    setResult(RESULT_OK, result.getData()); // Pass success back to Home
                    finish(); // Close this activity
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); // Call super class method
        setContentView(R.layout.activity_add_project); // Set the layout file

        initViews(); // Link variables to XML IDs
        generateAutoProjectId(); // Create unique ID for the project
        setupPrioritySelection(); // Add click listeners for priority pills
        setupDatePickers(); // Initialize date selection logic
        setupButtons(); // Set click listeners for buttons
        setupDropdowns(); // Populate manager and status lists
    }

    private void initViews() {
        // Link all UI variables to their respective IDs in XML
        etProjectId = findViewById(R.id.et_project_id_new);
        etName = findViewById(R.id.et_project_name_new);
        etDescription = findViewById(R.id.et_project_desc_new);
        etStartDate = findViewById(R.id.et_start_date_new);
        etEndDate = findViewById(R.id.et_end_date_new);
        autoManager = findViewById(R.id.auto_manager_new);
        etTeamMembers = findViewById(R.id.et_team_members_new);
        autoStatus = findViewById(R.id.auto_status_new);

        tvLow = findViewById(R.id.tv_prio_low);
        tvMedium = findViewById(R.id.tv_prio_medium);
        tvHigh = findViewById(R.id.tv_prio_high);
        tvUrgent = findViewById(R.id.tv_prio_urgent);
        
        etBudget = findViewById(R.id.et_budget_new);
        etClientName = findViewById(R.id.et_client_name_new);
        etSpecialReq = findViewById(R.id.et_special_req_new);
        
        btnReview = findViewById(R.id.btn_review_details);
        btnClose = findViewById(R.id.btn_close_project);
    }

    private void generateAutoProjectId() {
        // Fetch current project count to generate next sequential ID
        new ProjectRepository(this).getProjectCount(count -> {
            // Format: PJ - MonthYear - Sequence Number
            String monthYear = new SimpleDateFormat("MMyy", Locale.US).format(Calendar.getInstance().getTime());
            String sequence = String.format(Locale.US, "%04d", count + 1);
            String autoId = "PJ-" + monthYear + "-" + sequence;
            
            etProjectId.setText(autoId); // Display the ID
            etProjectId.setEnabled(false); // Lock it from manual editing
            etProjectId.setTextColor(Color.parseColor("#1A73E8")); // Set consistent color
        });
    }

    private void setupPrioritySelection() {
        // Add click listeners for each priority pill
        tvLow.setOnClickListener(v -> updatePriority("LOW", tvLow));
        tvMedium.setOnClickListener(v -> updatePriority("MEDIUM", tvMedium));
        tvHigh.setOnClickListener(v -> updatePriority("HIGH", tvHigh));
        tvUrgent.setOnClickListener(v -> updatePriority("URGENT", tvUrgent));
    }

    private void updatePriority(String priority, TextView selectedView) {
        selectedPriority = priority; // Store the selection
        TextView[] views = {tvLow, tvMedium, tvHigh, tvUrgent}; // Array of all pills
        for (TextView v : views) { // Reset all pills to default grey
            v.setBackground(null);
            v.setTextColor(Color.parseColor("#757575"));
        }
        // Highlight the selected one
        selectedView.setBackgroundResource(R.drawable.bg_pill_priority_high);
        selectedView.setTextColor(Color.WHITE);
    }

    private void setupDatePickers() {
        // Set click listeners to show date dialogs
        etStartDate.setOnClickListener(v -> showDatePicker(true));
        etEndDate.setOnClickListener(v -> showDatePicker(false));
        // Set initial dates (Today for start, +1 month for end)
        etStartDate.setText(sdf.format(startCalendar.getTime()));
        endCalendar.add(Calendar.MONTH, 1);
        etEndDate.setText(sdf.format(endCalendar.getTime()));
    }

    private void showDatePicker(boolean isStart) {
        Calendar cal = isStart ? startCalendar : endCalendar; // Decide which calendar to update
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            cal.set(Calendar.YEAR, year); // Set selected year
            cal.set(Calendar.MONTH, month); // Set selected month
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth); // Set selected day
            if (isStart) etStartDate.setText(sdf.format(cal.getTime())); // Update start field
            else etEndDate.setText(sdf.format(cal.getTime())); // Update end field
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show(); // Show dialog
    }

    private void setupDropdowns() {
        // Fetch users with "Manager" role for the manager dropdown
        new ProjectRepository(this).getUsersByRole("Manager", users -> {
            runOnUiThread(() -> {
                ArrayAdapter<User> managerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, users);
                autoManager.setAdapter(managerAdapter);
            });
        });

        // Fetch all users for the team member multi-select
        new ProjectRepository(this).getAllUsers(users -> {
            runOnUiThread(() -> {
                ArrayAdapter<User> teamAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, users);
                etTeamMembers.setAdapter(teamAdapter);
                etTeamMembers.setTokenizer(new MultiAutoCompleteTextView.CommaTokenizer()); // Separate by comma
                etTeamMembers.setThreshold(1); // Show suggestions after 1 character
            });
        });

        // Setup static status list
        String[] statuses = {"Active", "On Hold", "Completed", "Canceled"};
        autoStatus.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, statuses));
        autoStatus.setText("Active", false); // Default to Active
    }

    private void setupButtons() {
        btnClose.setOnClickListener(v -> finish()); // Go back on close
        btnReview.setOnClickListener(v -> {
            if (validateForm()) goToReview(); // Only proceed if validation passes
        });
    }

    private void goToReview() {
        // Prepare intent with all form data
        Intent intent = new Intent(this, ReviewProjectActivity.class);
        intent.putExtra("project_id", etProjectId.getText().toString());
        intent.putExtra("name", etName.getText().toString());
        intent.putExtra("description", etDescription.getText().toString());
        intent.putExtra("budget", etBudget.getText().toString());
        intent.putExtra("start_date", etStartDate.getText().toString());
        intent.putExtra("end_date", etEndDate.getText().toString());
        intent.putExtra("manager", autoManager.getText().toString());
        intent.putExtra("team", etTeamMembers.getText().toString());
        intent.putExtra("status", autoStatus.getText().toString());
        intent.putExtra("priority", selectedPriority);
        intent.putExtra("client", etClientName.getText().toString());
        intent.putExtra("special_req", etSpecialReq.getText().toString());
        reviewLauncher.launch(intent); // Launch review screen
    }

    private boolean validateForm() {
        // Reset errors
        etProjectId.setError(null);
        etName.setError(null);
        etDescription.setError(null);
        etStartDate.setError(null);
        etEndDate.setError(null);
        autoManager.setError(null);
        autoStatus.setError(null);
        etBudget.setError(null);

        // Fetch values
        String projectId = etProjectId.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String startDateText = etStartDate.getText().toString().trim();
        String endDateText = etEndDate.getText().toString().trim();
        String manager = autoManager.getText().toString().trim();
        String status = autoStatus.getText().toString().trim();
        String budgetText = etBudget.getText().toString().trim();

        // Validation logic for required fields
        if (projectId.isEmpty()) {
            etProjectId.setError("Project ID is required");
            etProjectId.requestFocus();
            return false;
        }

        if (etName.getText().toString().trim().isEmpty()) {
            etName.setError("Project name is required");
            return false;
        }

        if (description.isEmpty()) {
            etDescription.setError("Project description is required");
            etDescription.requestFocus();
            return false;
        }

        if (startDateText.isEmpty()) {
            etStartDate.setError("Start date is required");
            etStartDate.requestFocus();
            return false;
        }

        if (endDateText.isEmpty()) {
            etEndDate.setError("End date is required");
            etEndDate.requestFocus();
            return false;
        }

        // Date range validation
        long startMillis = parseDateSafely(startDateText);
        long endMillis = parseDateSafely(endDateText);
        if (startMillis <= 0 || endMillis <= 0) {
            String message = "Please select valid dates";
            etEndDate.setError(message);
            etEndDate.requestFocus();
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            return false;
        }
        if (endMillis < startMillis) {
            String message = "End date must be after start date";
            etEndDate.setError(message);
            etEndDate.requestFocus();
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            return false;
        }

        if (manager.isEmpty()) {
            autoManager.setError("Project manager is required");
            autoManager.requestFocus();
            return false;
        }

        if (status.isEmpty()) {
            autoStatus.setError("Project status is required");
            autoStatus.requestFocus();
            return false;
        }

        if (budgetText.isEmpty()) {
            etBudget.setError("Project budget is required");
            etBudget.requestFocus();
            return false;
        }

        // Numeric validation for budget
        try {
            double budget = Double.parseDouble(budgetText);
            if (budget <= 0) {
                etBudget.setError("Budget must be greater than 0");
                etBudget.requestFocus();
                return false;
            }
        } catch (NumberFormatException ex) {
            etBudget.setError("Please enter a valid budget");
            etBudget.requestFocus();
            return false;
        }

        return true; // All checks passed
    }

    private long parseDateSafely(String dateText) {
        // Utility to convert string date to milliseconds
        try {
            return sdf.parse(dateText).getTime();
        } catch (ParseException | NullPointerException ignored) {
            return -1L; // Return error code if parsing fails
        }
    }
}
