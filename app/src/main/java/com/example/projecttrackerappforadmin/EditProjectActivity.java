package com.example.projecttrackerappforadmin;

import android.app.DatePickerDialog; // UI for date selection
import android.content.Intent; // Navigation component
import android.graphics.Color; // Coloring component
import android.os.Bundle; // State bundle
import android.widget.ArrayAdapter; // Dropdown adapter
import android.widget.AutoCompleteTextView; // Dropdown selection view
import android.widget.EditText; // Text input component
import android.widget.ImageButton; // Button with image
import android.widget.TextView; // Text display component
import android.widget.Toast; // Popup notification

import androidx.appcompat.app.AppCompatActivity; // Standard activity

import com.example.projecttrackerappforadmin.models.Project; // Data model
import com.example.projecttrackerappforadmin.models.User; // User model
import com.example.projecttrackerappforadmin.repository.ProjectRepository; // DB handler

import java.text.SimpleDateFormat; // Formatting dates
import java.util.Calendar; // Date manipulation
import java.util.Locale; // Localization

public class EditProjectActivity extends AppCompatActivity {

    // Declare UI elements for input and display
    private TextView tvProjectId, tvSave;
    private EditText etName, etDescription, etStartDate, etEndDate, etBudget, etClientInfo, etSpecialReq;
    private AutoCompleteTextView autoManager;
    private ImageButton btnClose;
    private TextView tvLow, tvMedium, tvHigh, tvUrgent;

    // Logic variables
    private String selectedPriority = "HIGH"; // Default selection
    private final Calendar startCalendar = Calendar.getInstance(); // Track start date
    private final Calendar endCalendar = Calendar.getInstance(); // Track end date
    private final SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US); // Date format
    private Project project; // Local copy of the project being edited

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); // Call super constructor
        setContentView(R.layout.activity_edit_project); // Set layout resource

        initViews(); // Bind XML IDs to variables
        
        // Retrieve project data passed via Intent
        project = (Project) getIntent().getSerializableExtra("project_data");
        if (project != null) populateData(project); // Pre-fill form if data exists

        setupListeners(); // Link actions to buttons
        setupDropdown(); // Load manager list from DB
    }

    private void initViews() {
        // Find and link all UI components
        btnClose = findViewById(R.id.btn_close_edit);
        tvSave = findViewById(R.id.tv_save_project);
        tvProjectId = findViewById(R.id.tv_edit_project_id);
        etName = findViewById(R.id.et_edit_project_name);
        etDescription = findViewById(R.id.et_edit_project_desc);
        etStartDate = findViewById(R.id.et_edit_start_date);
        etEndDate = findViewById(R.id.et_edit_end_date);
        autoManager = findViewById(R.id.auto_edit_manager);
        tvLow = findViewById(R.id.tv_edit_prio_low);
        tvMedium = findViewById(R.id.tv_edit_prio_medium);
        tvHigh = findViewById(R.id.tv_edit_prio_high);
        tvUrgent = findViewById(R.id.tv_edit_prio_urgent);
        etBudget = findViewById(R.id.et_edit_budget);
        etClientInfo = findViewById(R.id.et_edit_client_info);
        etSpecialReq = findViewById(R.id.et_edit_special_req);
    }

    private void populateData(Project p) {
        // Pre-fill fields with existing project data
        tvProjectId.setText(String.format("#%s", p.getProjectId()));
        etName.setText(p.getProjectName());
        etDescription.setText(p.getDescription());
        
        // Sync calendars with project timestamps
        startCalendar.setTimeInMillis(p.getStartDate());
        endCalendar.setTimeInMillis(p.getEndDate());
        
        // Display formatted dates
        etStartDate.setText(sdf.format(startCalendar.getTime()));
        etEndDate.setText(sdf.format(endCalendar.getTime()));
        
        // Pre-set dropdown and numeric values
        autoManager.setText(p.getProjectManager(), false);
        etBudget.setText(String.valueOf(p.getTotalBudget()));
        etClientInfo.setText(p.getClientInfo());
        etSpecialReq.setText(p.getSpecialRequirements());
        
        // Highlight correct priority level
        updatePriorityUI(p.getPriority());
    }

    private void setupDropdown() {
        // Fetch valid managers from DB to populate dropdown list
        new ProjectRepository(this).getUsersByRole("Manager", users -> {
            runOnUiThread(() -> {
                ArrayAdapter<User> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, users);
                autoManager.setAdapter(adapter);
            });
        });
    }

    private void setupListeners() {
        btnClose.setOnClickListener(v -> finish()); // Exit without saving
        tvSave.setOnClickListener(v -> saveProject()); // Execute save logic
        // Date click listeners
        etStartDate.setOnClickListener(v -> showDatePicker(true));
        etEndDate.setOnClickListener(v -> showDatePicker(false));
        // Priority pill listeners
        tvLow.setOnClickListener(v -> updatePriorityUI("LOW"));
        tvMedium.setOnClickListener(v -> updatePriorityUI("MEDIUM"));
        tvHigh.setOnClickListener(v -> updatePriorityUI("HIGH"));
        tvUrgent.setOnClickListener(v -> updatePriorityUI("URGENT"));
    }

    private void updatePriorityUI(String priority) {
        selectedPriority = priority.toUpperCase(Locale.ROOT); // Standardize string
        TextView[] views = {tvLow, tvMedium, tvHigh, tvUrgent}; // Array of pills
        for (TextView v : views) { // Reset styles for all
            v.setBackground(null);
            v.setTextColor(Color.parseColor("#757575")); // Grey text
        }
        
        // Identify which pill was selected
        TextView selected = null;
        switch (selectedPriority) {
            case "LOW": selected = tvLow; break;
            case "MEDIUM": selected = tvMedium; break;
            case "HIGH": selected = tvHigh; break;
            case "URGENT": selected = tvUrgent; break;
        }
        
        // Highlight the active selection
        if (selected != null) {
            selected.setBackgroundColor(Color.parseColor("#0052CC")); // Blue bg
            selected.setTextColor(Color.WHITE); // White text
        }
    }

    private void showDatePicker(boolean isStart) {
        Calendar cal = isStart ? startCalendar : endCalendar; // Reference target calendar
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            // Update calendar with user selection
            cal.set(Calendar.YEAR, year);
            cal.set(Calendar.MONTH, month);
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            // Sync text view with selection
            if (isStart) etStartDate.setText(sdf.format(cal.getTime()));
            else etEndDate.setText(sdf.format(cal.getTime()));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void saveProject() {
        // Validation check for empty name
        if (etName.getText().toString().isEmpty()) {
            Toast.makeText(this, "Project name is required.", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Apply UI values back to the project object
        project.setProjectName(etName.getText().toString());
        project.setDescription(etDescription.getText().toString());
        project.setStartDate(startCalendar.getTimeInMillis());
        project.setEndDate(endCalendar.getTimeInMillis());
        project.setProjectManager(autoManager.getText().toString());
        project.setPriority(selectedPriority);
        
        // Handle numeric conversion for budget
        try { 
            project.setTotalBudget(Double.parseDouble(etBudget.getText().toString())); 
        } catch (Exception ignored) {
            // Default to previous value if invalid
        }
        
        project.setClientInfo(etClientInfo.getText().toString());
        project.setSpecialRequirements(etSpecialReq.getText().toString());
        project.setLastUpdated(System.currentTimeMillis()); // Update timestamp
        project.setSynced(false); // Mark as unsynced so it gets pushed to cloud
        
        // Persistence: Insert back into Room (ID match triggers REPLACE conflict strategy)
        new ProjectRepository(this).insertProject(project);
        
        // Prepare result intent to notify calling activity
        Intent resultIntent = new Intent();
        resultIntent.putExtra("updated_project", project);
        setResult(RESULT_OK, resultIntent);
        finish(); // Return to previous screen
    }
}
