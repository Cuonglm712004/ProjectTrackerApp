package com.example.projecttrackerappforadmin.adapters;

import android.content.Context; // To access resources and themes
import android.content.res.ColorStateList; // For complex coloring
import android.view.LayoutInflater; // To create view objects from XML
import android.view.View; // Base view class
import android.view.ViewGroup; // Parent container class
import android.widget.ImageView; // Image display component
import android.widget.TextView; // Text display component

import androidx.annotation.NonNull; // Parameter annotation
import androidx.core.content.ContextCompat; // Context-aware resource loading
import androidx.recyclerview.widget.RecyclerView; // List framework

import com.example.projecttrackerappforadmin.R; // R class for IDs
import com.example.projecttrackerappforadmin.models.Project; // Data model
import com.google.android.material.progressindicator.LinearProgressIndicator; // Material progress bar

import java.text.NumberFormat; // Currency formatter
import java.util.List; // List interface
import java.util.Locale; // Localization settings

public class ProjectAdapter extends RecyclerView.Adapter<ProjectAdapter.ProjectViewHolder> {

    private List<Project> projectList; // Data source
    private Context context; // Component context
    private OnProjectClickListener listener; // Click callback reference

    // Interface defining the click contract
    public interface OnProjectClickListener {
        void onProjectClick(Project project);
    }

    public ProjectAdapter(List<Project> projectList, OnProjectClickListener listener) {
        this.projectList = projectList; // Assign data
        this.listener = listener; // Assign listener
    }

    @NonNull
    @Override
    public ProjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext(); // Save context
        // Inflate the single project item layout
        View view = LayoutInflater.from(context).inflate(R.layout.item_project, parent, false);
        return new ProjectViewHolder(view); // Return new holder
    }

    @Override
    public void onBindViewHolder(@NonNull ProjectViewHolder holder, int position) {
        Project project = projectList.get(position); // Get data at index

        // --- 1. Basic Info ---
        holder.tvId.setText("#" + project.getProjectId()); // Display ID
        holder.tvName.setText(project.getProjectName()); // Display Name
        holder.tvManager.setText("Manager: " + project.getProjectManager()); // Display Manager
        
        // --- 2. Status Logic ---
        String status = project.getStatus() != null ? project.getStatus() : "Active"; // Default status
        holder.tvStatus.setText(status.toUpperCase()); // Set text to uppercase
        holder.tvStatus.setTextColor(getStatusTextColor(status)); // Set status-specific color

        // --- 3. Priority Strip ---
        int priorityColor = getPriorityColor(project.getPriority()); // Resolve color
        holder.viewPriority.setBackgroundColor(priorityColor); // Set side indicator color

        // --- 4. Budget Calculation ---
        double spent = project.getTotalSpent(); // Amount spent
        double budget = project.getTotalBudget(); // Total limit
        int progress = budget > 0 ? (int) ((spent / budget) * 100) : 0; // Usage percentage

        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US); // Format for $
        holder.tvFinancials.setText(currencyFormat.format(spent) + " / " + currencyFormat.format(budget)); // Display spent/total
        holder.progressBudget.setProgress(Math.min(progress, 100)); // Clamp progress to 100%

        // --- 5. Overbudget Alert ---
        if (spent > budget) {
            // Error coloring if over budget
            holder.tvFinancials.setTextColor(ContextCompat.getColor(context, R.color.status_over_budget));
            holder.progressBudget.setIndicatorColor(ContextCompat.getColor(context, R.color.status_over_budget));
            holder.tvOverbudgetLabel.setVisibility(View.VISIBLE); // Show "OVERBUDGET" label
        } else {
            // Normal coloring based on status
            holder.tvFinancials.setTextColor(ContextCompat.getColor(context, R.color.text_title));
            if (status.equalsIgnoreCase("Completed")) {
                holder.progressBudget.setIndicatorColor(ContextCompat.getColor(context, R.color.status_completed));
            } else if (status.equalsIgnoreCase("On Hold")) {
                holder.progressBudget.setIndicatorColor(ContextCompat.getColor(context, R.color.status_on_hold));
            } else {
                holder.progressBudget.setIndicatorColor(ContextCompat.getColor(context, R.color.primary_blue));
            }
            holder.tvOverbudgetLabel.setVisibility(View.GONE); // Hide alert
        }

        // --- 6. Last Updated ---
        holder.tvLastUpdated.setText("Updated: " + formatTimestamp(project.getLastUpdated()));

        // Handle item click
        holder.itemView.setOnClickListener(v -> listener.onProjectClick(project));
    }

    private int getPriorityColor(String priority) {
        // Map priority levels to color resources
        if (priority == null) return ContextCompat.getColor(context, R.color.priority_low);
        switch (priority.toLowerCase()) {
            case "urgent": return ContextCompat.getColor(context, R.color.priority_urgent);
            case "high": return ContextCompat.getColor(context, R.color.priority_high);
            case "medium": return ContextCompat.getColor(context, R.color.priority_medium);
            default: return ContextCompat.getColor(context, R.color.priority_low);
        }
    }

    private int getStatusTextColor(String status) {
        // Map statuses to color resources
        if (status == null) return ContextCompat.getColor(context, R.color.text_hint);
        switch (status.toLowerCase()) {
            case "active": return ContextCompat.getColor(context, R.color.status_active);
            case "on hold": return ContextCompat.getColor(context, R.color.status_on_hold);
            case "completed": return ContextCompat.getColor(context, R.color.status_completed);
            default: return ContextCompat.getColor(context, R.color.text_hint);
        }
    }

    private String formatTimestamp(long timestamp) {
        // Utility for readable time
        return android.text.format.DateFormat.format("MMM dd", timestamp).toString();
    }

    @Override
    public int getItemCount() {
        return projectList.size(); // Total count of items
    }

    // Inner class holding view references for caching
    public static class ProjectViewHolder extends RecyclerView.ViewHolder {
        View viewPriority;
        TextView tvId, tvName, tvManager, tvStatus, tvFinancials, tvLastUpdated, tvOverbudgetLabel;
        LinearProgressIndicator progressBudget;

        public ProjectViewHolder(@NonNull View itemView) {
            super(itemView);
            // Cache view references by ID
            viewPriority = itemView.findViewById(R.id.view_priority_indicator);
            tvId = itemView.findViewById(R.id.tv_project_id);
            tvName = itemView.findViewById(R.id.tv_project_name);
            tvManager = itemView.findViewById(R.id.tv_manager_name);
            tvStatus = itemView.findViewById(R.id.tv_status_badge);
            tvFinancials = itemView.findViewById(R.id.tv_financials);
            tvOverbudgetLabel = itemView.findViewById(R.id.tv_overbudget_label);
            tvLastUpdated = itemView.findViewById(R.id.tv_last_updated);
            progressBudget = itemView.findViewById(R.id.progress_budget);
        }
    }
}
