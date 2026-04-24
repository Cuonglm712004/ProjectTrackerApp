package com.example.projecttrackerappforadmin.adapters;

import android.view.LayoutInflater; // For view inflation
import android.view.View; // Base view class
import android.view.ViewGroup; // Parent container
import android.widget.TextView; // Text display

import androidx.annotation.NonNull; // Constraint check
import androidx.recyclerview.widget.RecyclerView; // List framework

import com.example.projecttrackerappforadmin.R; // Resource IDs
import com.example.projecttrackerappforadmin.models.Expense; // Data model

import java.text.NumberFormat; // For currency formatting
import java.text.SimpleDateFormat; // For date formatting
import java.util.Date; // Date object
import java.util.List; // List interface
import java.util.Locale; // Localization

/**
 * Adapter that binds a list of Expenses to a RecyclerView.
 */
public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder> {

    private final List<Expense> expenseList; // Data source
    private final SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US); // Date tool
    private final OnExpenseClickListener listener;

    public interface OnExpenseClickListener {
        void onExpenseClick(Expense expense);
    }

    public ExpenseAdapter(List<Expense> expenseList, OnExpenseClickListener listener) {
        this.expenseList = expenseList; // Set data
        this.listener = listener;
    }

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate individual row layout (item_expense.xml)
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view); // Create holder
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = expenseList.get(position); // Get model at position

        // Set primary description (Title)
        holder.tvType.setText(expense.getDescription());
        
        // Set subtitle: Category + Formatted Date
        String subtitle = expense.getCategory() + " • " + sdf.format(new Date(expense.getDate()));
        holder.tvSubtitle.setText(subtitle);
        
        // Format amount as USD currency ($)
        NumberFormat fmt = NumberFormat.getCurrencyInstance(Locale.US);
        holder.tvAmount.setText(fmt.format(expense.getAmount()));
        
        // Set sync/payment status badge text
        holder.tvStatus.setText(expense.getPaymentStatus().toUpperCase());
        
        // Color coding for payment status badge text
        if ("Paid".equalsIgnoreCase(expense.getPaymentStatus())) {
            holder.tvStatus.setTextColor(0xFF00695C); // Teal Green
        } else {
            holder.tvStatus.setTextColor(0xFFD32F2F); // Material Red
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onExpenseClick(expense);
        });
    }

    @Override
    public int getItemCount() {
        return expenseList.size(); // Total items count
    }

    // ViewHolder pattern to link XML views (item_expense.xml) to Java variables
    public static class ExpenseViewHolder extends RecyclerView.ViewHolder {
        TextView tvType, tvAmount, tvSubtitle, tvStatus;

        public ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            // Map variables to matching XML IDs from item_expense.xml
            tvType = itemView.findViewById(R.id.tv_expense_type);
            tvSubtitle = itemView.findViewById(R.id.tv_expense_subtitle);
            tvAmount = itemView.findViewById(R.id.tv_expense_amount);
            tvStatus = itemView.findViewById(R.id.tv_sync_status_text);
        }
    }
}
