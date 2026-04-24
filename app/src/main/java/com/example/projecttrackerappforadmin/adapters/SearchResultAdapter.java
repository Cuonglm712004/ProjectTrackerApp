package com.example.projecttrackerappforadmin.adapters;

import android.content.Context; // Context for layout inflation and colors
import android.view.LayoutInflater; // XML to View converter
import android.view.View; // Base view class
import android.view.ViewGroup; // Parent container
import android.widget.TextView; // Text display

import androidx.annotation.NonNull; // Parameter check
import androidx.core.content.ContextCompat; // Resource accessor
import androidx.recyclerview.widget.RecyclerView; // List framework

import com.example.projecttrackerappforadmin.R; // Resource IDs
import com.example.projecttrackerappforadmin.models.Project; // Data model
import com.google.android.material.progressindicator.LinearProgressIndicator; // Progress bar

import java.text.NumberFormat; // For currency formatting
import java.util.List; // List interface
import java.util.Locale; // Localization

public class SearchResultAdapter extends RecyclerView.Adapter<SearchResultAdapter.SearchViewHolder> {

    private List<Project> projectList; // Filtered results
    private Context context; // View context
    private ProjectAdapter.OnProjectClickListener listener; // Click callback

    public SearchResultAdapter(List<Project> projectList, ProjectAdapter.OnProjectClickListener listener) {
        this.projectList = projectList; // Set results
        this.listener = listener; // Set listener
    }

    @NonNull
    @Override
    public SearchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext(); // Store context
        // Inflate search item layout
        View view = LayoutInflater.from(context).inflate(R.layout.item_search_result, parent, false);
        return new SearchViewHolder(view); // Create holder
    }

    @Override
    public void onBindViewHolder(@NonNull SearchViewHolder holder, int position) {
        Project project = projectList.get(position); // Get item

        // Bind basic project text fields
        holder.tvId.setText("#" + project.getProjectId());
        holder.tvName.setText(project.getProjectName());
        holder.tvManager.setText("Mgr: " + project.getProjectManager());
        
        // Handle potentially null descriptions
        String desc = project.getDescription() != null ? project.getDescription().trim() : "";
        holder.tvDescription.setText(desc.isEmpty() ? "No description provided." : desc);
        
        // Handle status display and coloring
        String status = project.getStatus() != null ? project.getStatus() : "Active";
        holder.tvStatus.setText(status.toUpperCase());
        holder.tvStatus.setTextColor(getStatusColor(status));

        // Logic for budget progress
        double spent = project.getTotalSpent();
        double budget = project.getTotalBudget();
        int progress = budget > 0 ? (int) ((spent / budget) * 100) : 0;

        // Currency formatting for US Locale
        NumberFormat formatter = NumberFormat.getCurrencyInstance(Locale.US);
        holder.tvFinancials.setText(formatter.format(spent) + " / " + formatter.format(budget));
        holder.progressBudget.setProgress(Math.min(progress, 100));

        // Visual alert for overbudget projects
        if (spent > budget) {
            holder.tvFinancials.setTextColor(ContextCompat.getColor(context, R.color.status_over_budget));
            holder.progressBudget.setIndicatorColor(ContextCompat.getColor(context, R.color.status_over_budget));
        } else {
            holder.tvFinancials.setTextColor(ContextCompat.getColor(context, R.color.text_title));
            holder.progressBudget.setIndicatorColor(ContextCompat.getColor(context, R.color.primary_blue));
        }

        // Set click listener on the entire item
        holder.itemView.setOnClickListener(v -> listener.onProjectClick(project));
    }

    private int getStatusColor(String status) {
        // Map status strings to color resources
        switch (status.toLowerCase()) {
            case "active": return ContextCompat.getColor(context, R.color.status_active);
            case "on hold": return ContextCompat.getColor(context, R.color.status_on_hold);
            case "completed": return ContextCompat.getColor(context, R.color.status_completed);
            default: return ContextCompat.getColor(context, R.color.text_hint);
        }
    }

    @Override
    public int getItemCount() {
        return projectList.size(); // Count of matching results
    }

    // Static ViewHolder pattern to cache UI references
    public static class SearchViewHolder extends RecyclerView.ViewHolder {
        TextView tvId, tvName, tvManager, tvDescription, tvStatus, tvFinancials;
        LinearProgressIndicator progressBudget;

        public SearchViewHolder(@NonNull View itemView) {
            super(itemView);
            // Map XML components to holder variables
            tvId = itemView.findViewById(R.id.tv_search_item_id);
            tvName = itemView.findViewById(R.id.tv_search_item_name);
            tvManager = itemView.findViewById(R.id.tv_search_item_manager);
            tvDescription = itemView.findViewById(R.id.tv_search_item_description);
            tvStatus = itemView.findViewById(R.id.tv_search_item_status);
            tvFinancials = itemView.findViewById(R.id.tv_search_item_financials);
            progressBudget = itemView.findViewById(R.id.progress_search_item_budget);
        }
    }
}
