package com.example.projecttrackerappforadmin;

import android.os.Bundle; // State and lifecycle management
import android.text.Editable; // Text editing interface
import android.text.TextWatcher; // Listener for text changes
import android.view.LayoutInflater; // Layout inflator
import android.view.View; // Base view class
import android.view.ViewGroup; // Container view group
import android.widget.EditText; // User input field
import android.widget.TextView; // Text display

import androidx.annotation.NonNull; // Parameter annotation
import androidx.annotation.Nullable; // Parameter annotation
import androidx.fragment.app.Fragment; // Fragment base class
import androidx.recyclerview.widget.LinearLayoutManager; // Layout manager for list
import androidx.recyclerview.widget.RecyclerView; // Recycler view framework

import com.example.projecttrackerappforadmin.adapters.ProjectAdapter; // Click interface
import com.example.projecttrackerappforadmin.adapters.SearchResultAdapter; // Search adapter
import com.example.projecttrackerappforadmin.models.Project; // Data model
import com.example.projecttrackerappforadmin.repository.ProjectRepository; // DB interaction

import java.util.ArrayList; // Dynamic list
import java.util.List; // List interface

/**
 * SearchFragment: Handles advanced search logic within the project list.
 */
public class SearchFragment extends Fragment implements ProjectAdapter.OnProjectClickListener {

    // UI View declarations
    private EditText etSearch; // Search input box
    private RecyclerView rvResults; // List for showing results
    private TextView tvCount; // Label showing result count
    private SearchResultAdapter adapter; // Bridges data to list
    private ProjectRepository repository; // DB access layer
    
    // Filter states
    private String currentStatusFilter = "All";
    
    // UI components for Chips
    private TextView chipAll, chipActive, chipOnHold, chipCompleted, chipCanceled;
    
    // Data list declarations
    private final List<Project> allProjects = new ArrayList<>(); // Master project cache
    private final List<Project> filteredList = new ArrayList<>(); // Currently filtered list

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate fragment XML and return the view
        View view = inflater.inflate(R.layout.fragment_search, container, false);
        repository = new ProjectRepository(requireContext()); // Initialize database access
        initViews(view); // Bind UI variables to layout IDs
        setupRecyclerView(); // Configure recycler view
        setupSearchLogic(); // Add character-by-character search listener
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        refreshData(); // Fetch all projects on fragment load
    }

    private void initViews(View view) {
        // Link Java variables to XML components
        etSearch = view.findViewById(R.id.et_search_input); 
        rvResults = view.findViewById(R.id.rv_search_results);
        tvCount = view.findViewById(R.id.tv_search_results_count);
        
        // Link Chip Views
        chipAll = view.findViewById(R.id.tv_chip_all);
        chipActive = view.findViewById(R.id.tv_chip_active);
        chipOnHold = view.findViewById(R.id.tv_chip_on_hold);
        chipCompleted = view.findViewById(R.id.tv_chip_completed);
        chipCanceled = view.findViewById(R.id.tv_chip_canceled);
        
        setupChipListeners();
        
        // Setup clear search button logic
        view.findViewById(R.id.iv_clear_search).setOnClickListener(v -> {
            etSearch.setText(""); // Clear the text input
        });
        
        // Setup reset filters button logic
        view.findViewById(R.id.tv_reset_filters).setOnClickListener(v -> {
            etSearch.setText(""); // Reset input
            updateStatusFilter("All"); // Reset chips
        });
    }

    private void setupChipListeners() {
        chipAll.setOnClickListener(v -> updateStatusFilter("All"));
        chipActive.setOnClickListener(v -> updateStatusFilter("Active"));
        chipOnHold.setOnClickListener(v -> updateStatusFilter("On Hold"));
        chipCompleted.setOnClickListener(v -> updateStatusFilter("Completed"));
        chipCanceled.setOnClickListener(v -> updateStatusFilter("Canceled"));
    }

    private void updateStatusFilter(String status) {
        currentStatusFilter = status;
        
        // Update UI visuals for chips
        TextView[] chips = {chipAll, chipActive, chipOnHold, chipCompleted, chipCanceled};
        String[] statuses = {"All", "Active", "On Hold", "Completed", "Canceled"};
        
        for (int i = 0; i < chips.length; i++) {
            if (statuses[i].equals(status)) {
                chips[i].setBackgroundResource(R.drawable.bg_pill_priority_high); // Active color (Blue)
                chips[i].setTextColor(0xFFFFFFFF); // White text
            } else {
                chips[i].setBackgroundResource(R.drawable.bg_input_grey); // Inactive color
                chips[i].setTextColor(0xFF5F6368); // Grey text
            }
        }
        
        performSearch(etSearch.getText().toString());
    }

    private void setupRecyclerView() {
        // Initialize adapter with filtered list and self as click listener
        adapter = new SearchResultAdapter(filteredList, this);
        rvResults.setLayoutManager(new LinearLayoutManager(getContext())); // Set vertical layout
        rvResults.setAdapter(adapter); // Bind adapter to the recycler view
    }

    private void setupSearchLogic() {
        // Listen for typing events to perform "Live Search"
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                performSearch(s.toString()); // Execute search logic as user types
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    public void refreshData() {
        if (repository == null) return;
        // Fetch fresh copy of all projects from local database
        repository.getAllProjects(projects -> {
            allProjects.clear(); // Wipe old master data
            allProjects.addAll(projects); // Update master cache
            if (etSearch != null) {
                performSearch(etSearch.getText().toString()); // Refresh current filter
            }
        });
    }

    private void performSearch(String query) {
        filteredList.clear(); // Clear previous filtered results
        String lowerQuery = query.toLowerCase().trim();

        for (Project p : allProjects) {
            // Check status filter first
            boolean matchesStatus = currentStatusFilter.equals("All") || 
                    (p.getStatus() != null && p.getStatus().equalsIgnoreCase(currentStatusFilter));
            
            if (!matchesStatus) continue;

            // Check query filter
            if (lowerQuery.isEmpty()) {
                filteredList.add(p);
            } else {
                if (p.getProjectId().toLowerCase().contains(lowerQuery) || 
                    p.getProjectName().toLowerCase().contains(lowerQuery)) {
                    filteredList.add(p);
                }
            }
        }
        
        // Update result count label
        if (tvCount != null) {
            tvCount.setText(filteredList.size() + " RESULTS FOUND");
        }
        
        // Refresh the recycler view display
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    @Override
    public void onProjectClick(Project project) {
        // Navigate to Project Details screen when an item is clicked
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openProjectDetails(project);
        }
    }
}
