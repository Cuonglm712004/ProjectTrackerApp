package com.example.projecttrackerappforadmin;

import android.os.Bundle; // For state and bundle management
import android.view.LayoutInflater; // For inflating fragment layouts
import android.view.View; // Base view class
import android.view.ViewGroup; // View container

import androidx.annotation.NonNull; // Parameter annotation
import androidx.annotation.Nullable; // Parameter annotation
import androidx.fragment.app.Fragment; // Base fragment class
import androidx.recyclerview.widget.LinearLayoutManager; // Vertical list manager
import androidx.recyclerview.widget.RecyclerView; // For efficient list rendering

import com.example.projecttrackerappforadmin.adapters.ProjectAdapter; // List adapter
import com.example.projecttrackerappforadmin.models.Project; // Data model
import com.example.projecttrackerappforadmin.repository.ProjectRepository; // Repository access
import com.google.android.material.chip.ChipGroup; // For filter chips

import java.util.ArrayList; // Dynamic list implementation
import java.util.List; // List interface

public class HomeFragment extends Fragment implements ProjectAdapter.OnProjectClickListener {

    // UI and data declarations
    private RecyclerView rvProjects; // Project list view
    private ProjectAdapter adapter; // Bridges data and list view
    private List<Project> allProjects = new ArrayList<>(); // Master project list
    private List<Project> filteredList = new ArrayList<>(); // Currently displayed list
    private ChipGroup filterChipGroup; // Status filter chips
    private ProjectRepository repository; // Database access helper

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate the home fragment layout
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        repository = new ProjectRepository(requireContext()); // Init repo
        initViews(view); // Bind UI elements
        setupRecyclerView(); // Configure the list
        setupFilters(); // Add filter chip listeners
        return view; // Return root view
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        refreshData(); // Fetch fresh data from DB on load
    }

    private void initViews(View view) {
        // Bind UI components to variables using XML IDs
        rvProjects = view.findViewById(R.id.rv_projects);
        filterChipGroup = view.findViewById(R.id.chip_group_filter);
        
        // Setup "New Project" button action
        view.findViewById(R.id.btn_new_project_home).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openAddProject(); // Delegate to host activity
            }
        });
    }

    private void setupRecyclerView() {
        // Initialize adapter with filtered list and click listener
        adapter = new ProjectAdapter(filteredList, this);
        rvProjects.setLayoutManager(new LinearLayoutManager(getContext())); // Vertical scrolling
        rvProjects.setAdapter(adapter); // Bind adapter to list
    }

    private void setupFilters() {
        // Listener for changes in selected chips
        filterChipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                filterList(""); // Show all if no filter selected
                return;
            }

            int checkedId = checkedIds.get(0); // Get first selected chip
            String statusFilter = "";

            // Map chip ID to status string
            if (checkedId == R.id.chip_active) statusFilter = "Active";
            else if (checkedId == R.id.chip_on_hold) statusFilter = "On Hold";
            else if (checkedId == R.id.chip_completed) statusFilter = "Completed";
            else if (checkedId == R.id.chip_canceled) statusFilter = "Canceled";

            filterList(statusFilter); // Apply filtering
        });
    }

    public void refreshData() {
        if (repository != null) {
            // Fetch all projects from database
            repository.getAllProjects(data -> {
                allProjects.clear(); // Clear master list
                allProjects.addAll(data); // Add new data
                filterList(""); // Initial display of all items
            });
        }
    }

    private void filterList(String status) {
        filteredList.clear(); // Wipe displayed list
        if (status.isEmpty()) {
            filteredList.addAll(allProjects); // Show all
        } else {
            for (Project p : allProjects) { // Loop master list
                if (p.getStatus() != null && p.getStatus().equalsIgnoreCase(status)) {
                    filteredList.add(p); // Add matching items
                }
            }
        }
        if (adapter != null) adapter.notifyDataSetChanged(); // Trigger UI refresh
    }

    @Override
    public void onProjectClick(Project project) {
        // Handle list item click
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openProjectDetails(project); // Delegate to host
        }
    }
}
