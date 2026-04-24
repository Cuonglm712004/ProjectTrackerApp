package com.example.projecttrackerappforadmin;

import android.content.Context; // To access application context
import android.content.SharedPreferences; // For storing local settings like last sync time
import android.net.ConnectivityManager; // For checking internet connectivity
import android.net.Network; // Network object representation
import android.net.NetworkCapabilities; // To check if network has internet access
import android.os.Bundle; // For state management
import android.view.LayoutInflater; // To inflate fragment XML
import android.view.View; // Base class for UI
import android.view.ViewGroup; // Container for fragment views
import android.widget.TextView; // To show status and counts
import android.widget.Toast; // For user notifications

import androidx.annotation.NonNull; // To mark non-null parameters
import androidx.annotation.Nullable; // To mark nullable parameters
import androidx.fragment.app.Fragment; // Base class for fragments

import com.example.projecttrackerappforadmin.repository.ProjectRepository; // Repository for data access
import com.example.projecttrackerappforadmin.sync.CloudSyncService; // Service for cloud operations
import com.google.android.material.button.MaterialButton; // Styled button
import com.google.android.material.progressindicator.CircularProgressIndicator; // Loading spinner

public class CloudSyncFragment extends Fragment {

    // Constant keys for SharedPreferences storage
    private static final String PREFS_NAME = "cloud_sync_prefs";
    private static final String KEY_LAST_SYNC_TIME = "last_sync_time";
    private static final String KEY_LAST_SYNC_DESC = "last_sync_desc";
    // Target Firebase REST API URL
    private static final String DATABASE_URL = "https://projecttrackerapp-b098f-default-rtdb.firebaseio.com/";

    // UI component references
    private TextView tvPendingCount, tvLastSyncTime, tvConnectionStatus;
    private TextView tvHistoryTime, tvHistoryDesc, tvActionRequired;
    private CircularProgressIndicator progressConnectionStatus;
    private MaterialButton btnPush, btnPull, btnReset;
    private ProjectRepository repository; // DB access layer
    private SharedPreferences prefs; // Storage for metadata

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate layout for this fragment
        return inflater.inflate(R.layout.fragment_cloud_sync, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState); // Call super
        repository = new ProjectRepository(requireContext()); // Init repository
        prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE); // Init shared prefs
        
        // Find views by their XML IDs
        tvPendingCount = view.findViewById(R.id.tv_pending_projects_count);
        tvLastSyncTime = view.findViewById(R.id.tv_last_sync_time);
        tvConnectionStatus = view.findViewById(R.id.tv_connection_status);
        tvHistoryTime = view.findViewById(R.id.tv_history_time_1);
        tvHistoryDesc = view.findViewById(R.id.tv_history_desc_1);
        tvActionRequired = view.findViewById(R.id.tv_action_required);
        progressConnectionStatus = view.findViewById(R.id.progress_connection_status);
        
        btnPull = view.findViewById(R.id.btn_pull_data);
        btnPush = view.findViewById(R.id.btn_sync_now);
        btnReset = view.findViewById(R.id.btn_reset_database);

        // Setup click listeners for main actions
        btnPull.setOnClickListener(v -> performPull()); // Tải từ mây
        btnPush.setOnClickListener(v -> performPush()); // Đẩy lên mây
        btnReset.setOnClickListener(v -> showResetConfirmation()); // Xóa dữ liệu máy
        refreshData(); // Populate UI with initial data
    }
    
    public void refreshData() {
        if (repository == null || getContext() == null) return; // Prevent crashes on detached fragment

        // Check network state and update visual indicator
        boolean online = isNetworkAvailable();
        tvConnectionStatus.setText(online ? "CONNECTED" : "OFFLINE");
        tvConnectionStatus.setTextColor(online ? 0xFF202124 : 0xFFD32F2F);
        if (online) applyConnectedState(); else applyOfflineState();

        // Retrieve last sync metadata from preferences
        long lastSyncTime = prefs.getLong(KEY_LAST_SYNC_TIME, 0L);
        String lastSyncDesc = prefs.getString(KEY_LAST_SYNC_DESC, "No recent activities");

        // Format and display the last sync timestamp
        if (lastSyncTime <= 0) {
            tvLastSyncTime.setText("Last Synced: Never");
            tvHistoryTime.setText("--:--");
            tvHistoryDesc.setText("No recent activities");
        } else {
            String timeStr = (String) android.text.format.DateFormat.format("MMM dd, yyyy HH:mm", lastSyncTime);
            tvLastSyncTime.setText("Last Synced: " + timeStr);
            tvHistoryTime.setText((String) android.text.format.DateFormat.format("HH:mm", lastSyncTime));
            tvHistoryDesc.setText(lastSyncDesc);
        }

        // Fetch count of unsynced items from DB to show "Pending Changes"
        repository.getPendingChangesStrings(changes -> {
            if (tvPendingCount != null && isAdded()) { // Ensure fragment is still active
                getActivity().runOnUiThread(() -> {
                    if (changes.isEmpty()) {
                        tvPendingCount.setText("0 New Changes");
                        tvActionRequired.setVisibility(View.GONE); // Hide warning if clean
                    } else {
                        StringBuilder sb = new StringBuilder();
                        for (String s : changes) sb.append("• ").append(s).append("\n"); // Format as bullet points
                        tvPendingCount.setText(sb.toString().trim());
                        tvActionRequired.setVisibility(View.VISIBLE); // Show warning
                    }
                });
            }
        });
    }

    private void performPull() {
        if (!checkNetwork()) return; // Stop if no internet

        applySyncingState(); // Show loading state
        setButtonsEnabled(false); // Lock buttons to prevent multiple clicks
        
        // Execute Cloud Pull via service
        new CloudSyncService(requireContext()).pullFromCloud(DATABASE_URL, new CloudSyncService.SyncCallback() {
            @Override
            public void onSuccess(int count) {
                updateSyncHistory("Successfully pulled " + count + " items from Cloud"); // Record success
                applySuccessState(); // Update UI
                finalizeSync(); // Unlock buttons
            }

            @Override
            public void onError(String errorMessage) {
                updateSyncHistory("Pull failed: " + errorMessage); // Record failure
                applyErrorState(); // Show error color
                finalizeSync(); // Unlock buttons
            }
        });
    }

    private void performPush() {
        if (!checkNetwork()) return; // Stop if no internet

        applySyncingState(); // Show loading UI
        setButtonsEnabled(false);

        // Execute Cloud Push via service
        new CloudSyncService(requireContext()).pushToCloud(DATABASE_URL, new CloudSyncService.SyncCallback() {
            @Override
            public void onSuccess(int count) {
                updateSyncHistory("Successfully pushed " + count + " projects to Cloud");
                applySuccessState();
                finalizeSync();
            }

            @Override
            public void onError(String errorMessage) {
                updateSyncHistory("Push failed: " + errorMessage);
                applyErrorState();
                finalizeSync();
            }
        });
    }

    private boolean checkNetwork() {
        // Utility to check internet and notify user if offline
        if (!isNetworkAvailable()) {
            applyOfflineState();
            Toast.makeText(requireContext(), "No internet connection available.", Toast.LENGTH_SHORT).show();
            refreshData();
            return false;
        }
        return true;
    }

    private void updateSyncHistory(String desc) {
        if (!isAdded()) return; // Guard clause
        // Save sync result to persistent storage
        prefs.edit()
                .putLong(KEY_LAST_SYNC_TIME, System.currentTimeMillis())
                .putString(KEY_LAST_SYNC_DESC, desc)
                .apply();
    }

    private void finalizeSync() {
        if (!isAdded()) return;
        setButtonsEnabled(true); // Unlock UI
        refreshData(); // Refresh counts and history
    }

    private void setButtonsEnabled(boolean enabled) {
        // Disable actions during ongoing sync
        btnPush.setEnabled(enabled);
        btnPull.setEnabled(enabled);
        btnReset.setEnabled(enabled);
    }

    private void showResetConfirmation() {
        // Warning dialog before wiping database
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Reset All Local Data")
                .setMessage("Are you sure you want to delete everything locally? This will not affect the Cloud database.")
                .setPositiveButton("Confirm Reset", (dialog, which) -> {
                    repository.resetAllData(() -> {
                        prefs.edit().clear().apply(); // Clear sync timestamps
                        Toast.makeText(getContext(), "Local database has been cleared.", Toast.LENGTH_SHORT).show();
                        refreshData(); // Refresh UI
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // --- UI State Management Methods ---

    private void applyConnectedState() {
        if (progressConnectionStatus == null) return;
        progressConnectionStatus.setIndeterminate(false);
        progressConnectionStatus.setProgress(100);
        progressConnectionStatus.setIndicatorColor(0xFF0052CC); // Blue
    }

    private void applyOfflineState() {
        if (progressConnectionStatus == null) return;
        progressConnectionStatus.setIndeterminate(false);
        progressConnectionStatus.setProgress(20);
        progressConnectionStatus.setIndicatorColor(0xFFD32F2F); // Red
    }

    private void applySyncingState() {
        if (progressConnectionStatus == null) return;
        progressConnectionStatus.setIndeterminate(true); // Continuous spin
        progressConnectionStatus.setIndicatorColor(0xFFFFB300); // Yellow/Orange
    }

    private void applySuccessState() {
        if (progressConnectionStatus == null) return;
        progressConnectionStatus.setIndeterminate(false);
        progressConnectionStatus.setProgress(100);
        progressConnectionStatus.setIndicatorColor(0xFF0052CC); // Blue
    }

    private void applyErrorState() {
        if (progressConnectionStatus == null) return;
        progressConnectionStatus.setIndeterminate(false);
        progressConnectionStatus.setProgress(100);
        progressConnectionStatus.setIndicatorColor(0xFFD32F2F); // Red
    }

    private boolean isNetworkAvailable() {
        // Advanced network check for API 24+
        try {
            ConnectivityManager cm = (ConnectivityManager) requireContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            Network network = cm.getActiveNetwork();
            if (network == null) return false;
            NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
            return capabilities != null && (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
        } catch (Exception ex) { return false; }
    }
}
