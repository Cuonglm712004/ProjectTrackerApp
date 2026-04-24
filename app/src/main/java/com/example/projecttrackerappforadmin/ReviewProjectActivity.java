package com.example.projecttrackerappforadmin;

import android.content.Intent; // Navigation component
import android.os.Bundle; // State management
import android.view.LayoutInflater; // For dynamic view creation
import android.view.View; // Base view class
import android.widget.ImageButton; // Button with icon
import android.widget.LinearLayout; // Dynamic container
import android.widget.TextView; // Text display
import android.widget.Toast; // Notifications

import androidx.appcompat.app.AppCompatActivity; // Activity base

import com.example.projecttrackerappforadmin.models.Project; // Data model
import com.example.projecttrackerappforadmin.repository.ProjectRepository; // DB handler
import com.google.android.material.button.MaterialButton; // Material button

import java.text.ParseException; // Parsing error handler
import java.text.SimpleDateFormat; // Formatting dates
import java.util.ArrayList; // Dynamic list
import java.util.List; // List interface
import java.util.Locale; // Localization

/**
 * ReviewProjectActivity: Acts as a confirmation step where Admin reviews data before final DB insert.
 */
public class ReviewProjectActivity extends AppCompatActivity {

    // UI elements declaration for review summary
    private TextView tvToolbarId, tvName, tvStatus, tvDesc, tvPriority, tvStartDate, tvEndDate, tvBudget, tvClient, tvSpecialReq;
    private LinearLayout llTeamList; // Container for member rows
    private ImageButton btnBack, btnEdit;
    private MaterialButton btnConfirm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); // Call super constructor
        setContentView(R.layout.activity_review_project); // Inflate layout

        initViews(); // Link variables to XML IDs
        displayData(); // Extract data from Intent and show on UI
        setupListeners(); // Link actions to buttons
    }

    private void initViews() {
        // Find and link view variables to their XML counterparts
        tvToolbarId = findViewById(R.id.tv_toolbar_project_id);
        tvName = findViewById(R.id.tv_review_name);
        tvStatus = findViewById(R.id.tv_review_status);
        tvDesc = findViewById(R.id.tv_review_desc);
        tvPriority = findViewById(R.id.tv_review_priority);
        tvStartDate = findViewById(R.id.tv_review_start_date);
        tvEndDate = findViewById(R.id.tv_review_end_date);
        tvBudget = findViewById(R.id.tv_review_budget);
        tvClient = findViewById(R.id.tv_review_client);
        tvSpecialReq = findViewById(R.id.tv_review_special_req);
        llTeamList = findViewById(R.id.ll_team_list);

        btnBack = findViewById(R.id.btn_back_review);
        btnEdit = findViewById(R.id.btn_edit_back);
        btnConfirm = findViewById(R.id.btn_confirm_save);
    }

    private void displayData() {
        Bundle extras = getIntent().getExtras(); // Get bundle from AddProjectActivity
        if (extras != null) {
            // Set basic textual information
            tvToolbarId.setText(extras.getString("project_id", "PJ-0000"));
            tvName.setText(extras.getString("name", "New Project"));
            tvStatus.setText(String.format("● %s Status", extras.getString("status", "Draft")));
            tvDesc.setText(extras.getString("description", "No description provided."));
            tvPriority.setText(String.format("%s Priority", extras.getString("priority", "Medium")));
            tvStartDate.setText(extras.getString("start_date", "N/A"));
            tvEndDate.setText(extras.getString("end_date", "N/A"));
            tvBudget.setText(String.format("$%s", extras.getString("budget", "0")));
            
            // Format client info display
            String client = extras.getString("client", "");
            tvClient.setText(client.isEmpty() ? "Not Specified" : client);
            
            // Format special requirements display
            String specialReq = extras.getString("special_req", "");
            tvSpecialReq.setText(specialReq.isEmpty() ? "None" : specialReq);

            // Dynamically add the manager to the member list
            addTeamMember(extras.getString("manager", "Manager"), "Project Manager", true);
            
            // Split comma-separated team string and add rows for each member
            String teamStr = extras.getString("team", "");
            if (!teamStr.isEmpty()) {
                for (String member : teamStr.split(",")) {
                    if (!member.trim().isEmpty()) addTeamMember(member.trim(), "Team Member", false);
                }
            }
        }
    }

    private void addTeamMember(String name, String role, boolean isLead) {
        // Inflate a standard simple list row
        View memberView = LayoutInflater.from(this).inflate(android.R.layout.simple_list_item_2, llTeamList, false);
        TextView text1 = memberView.findViewById(android.R.id.text1);
        TextView text2 = memberView.findViewById(android.R.id.text2);
        
        // Style name text
        text1.setText(name);
        text1.setTextSize(14);
        text1.setTypeface(null, android.graphics.Typeface.BOLD);
        
        // Style role text
        text2.setText(isLead ? role + " (Lead)" : role);
        text2.setTextColor(android.graphics.Color.GRAY);
        
        // Add view to container
        llTeamList.addView(memberView);
    }

    private void setupListeners() {
        // Handle navigation and save actions
        btnBack.setOnClickListener(v -> finish());
        btnEdit.setOnClickListener(v -> finish());
        btnConfirm.setOnClickListener(v -> saveProject()); // Call core save logic
    }

    private void saveProject() {
        Bundle extras = getIntent().getExtras(); // Get bundle
        if (extras == null) return;
        try {
            // Re-extract raw fields for the data model
            String id = extras.getString("project_id", "PJ-0000");
            String name = extras.getString("name", "New Project");
            double budget = Double.parseDouble(extras.getString("budget", "0").replaceAll("[^\\d.]", ""));
            
            // Date formatting logic for persistence
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
            long startMillis = 0, endMillis = 0;
            try {
                String s = extras.getString("start_date", ""), e = extras.getString("end_date", "");
                if (!s.isEmpty()) startMillis = sdf.parse(s).getTime();
                if (!e.isEmpty()) endMillis = sdf.parse(e).getTime();
            } catch (ParseException ignored) {}

            // Instantiate final Project Object
            Project newProject = new Project(id, name, extras.getString("description", ""), 
                    startMillis, endMillis, extras.getString("manager", "Admin"), 
                    extras.getString("status", "Draft"), extras.getString("priority", "Medium"), 
                    budget, extras.getString("client", ""), "", // Client Info and empty email
                    extras.getString("special_req", ""), "", System.currentTimeMillis());
            
            // Init metadata flags
            newProject.setSynced(false);
            newProject.setDeleted(false);
            
            // Construct team members list for the project
            List<String> teamNames = new ArrayList<>();
            teamNames.add(extras.getString("manager", "Admin")); // Always include manager
            String teamStr = extras.getString("team", "");
            if (!teamStr.isEmpty()) {
                for (String m : teamStr.split(",")) {
                    if (!m.trim().isEmpty()) teamNames.add(m.trim());
                }
            }
            newProject.setTeamMemberNames(teamNames); // Save names list
            newProject.setMemberCount(teamNames.size()); // Save total count

            // --- Database Operation: Repository handles thread switching ---
            new ProjectRepository(this).insertProject(newProject);

            // User notification and navigation
            Toast.makeText(this, "Project Saved Successfully!", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK); // Signal success to Home
            finish(); // Exit current flow
        } catch (Exception e) {
            // Error notification
            Toast.makeText(this, "Error: Failed to save project. Please check input.", Toast.LENGTH_SHORT).show();
        }
    }
}
