package com.example.expensetracker;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView tvBalance, tvIncome, tvExpense, tvEmpty;

    private LinearLayout transactionContainer;

    private Button btnAddTransaction;

    private final ArrayList<Transaction> transactions =
            new ArrayList<>();

    private final DecimalFormat moneyFormat =
            new DecimalFormat("#,##,##0.00");

    private static final String PREFS_NAME = "expense_tracker_data";
    private static final String TRANSACTION_KEY = "transactions";

    private final String[] categories = {
            "Food",
            "Shopping",
            "Transport",
            "Bills",
            "Entertainment",
            "Health",
            "Education",
            "Salary",
            "Freelance",
            "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        loadTransactions();
        updateDashboard();

        btnAddTransaction.setOnClickListener(v ->
                showAddTransactionDialog()
        );
    }

    private void initializeViews() {

        tvBalance = findViewById(R.id.tvBalance);
        tvIncome = findViewById(R.id.tvIncome);
        tvExpense = findViewById(R.id.tvExpense);
        tvEmpty = findViewById(R.id.tvEmpty);

        transactionContainer =
                findViewById(R.id.transactionContainer);

        btnAddTransaction =
                findViewById(R.id.btnAddTransaction);
    }

    // Transaction data model

    private static class Transaction {

        String title;
        String category;
        String type;
        double amount;
        long timestamp;

        Transaction(
                String title,
                String category,
                String type,
                double amount,
                long timestamp) {

            this.title = title;
            this.category = category;
            this.type = type;
            this.amount = amount;
            this.timestamp = timestamp;
        }
    }

    // Add transaction dialog

    private void showAddTransactionDialog() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);

        int padding = dp(20);
        layout.setPadding(padding, dp(8), padding, 0);

        EditText etTitle = new EditText(this);
        etTitle.setHint("Transaction title");
        etTitle.setSingleLine(true);
        etTitle.setTextSize(15);
        layout.addView(etTitle);

        EditText etAmount = new EditText(this);
        etAmount.setHint("Amount (₹)");
        etAmount.setInputType(
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );
        etAmount.setSingleLine(true);
        etAmount.setTextSize(15);

        layout.addView(etAmount);

        TextView categoryLabel = new TextView(this);
        categoryLabel.setText("Category");
        categoryLabel.setTextSize(14);
        categoryLabel.setTextColor(0xFF25234D);
        categoryLabel.setPadding(0, dp(12), 0, dp(4));

        layout.addView(categoryLabel);

        Spinner categorySpinner = new Spinner(this);

        ArrayAdapter<String> categoryAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        categories
                );

        categoryAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        categorySpinner.setAdapter(categoryAdapter);

        layout.addView(categorySpinner);

        TextView typeLabel = new TextView(this);
        typeLabel.setText("Transaction Type");
        typeLabel.setTextSize(14);
        typeLabel.setTextColor(0xFF25234D);
        typeLabel.setPadding(0, dp(12), 0, dp(4));

        layout.addView(typeLabel);

        RadioGroup typeGroup = new RadioGroup(this);
        typeGroup.setOrientation(RadioGroup.HORIZONTAL);

        RadioButton incomeRadio = new RadioButton(this);
        incomeRadio.setText("Income");
        incomeRadio.setTextColor(0xFF168653);
        incomeRadio.setId(View.generateViewId());

        RadioButton expenseRadio = new RadioButton(this);
        expenseRadio.setText("Expense");
        expenseRadio.setTextColor(0xFFD65A5A);
        expenseRadio.setId(View.generateViewId());

        typeGroup.addView(incomeRadio);
        typeGroup.addView(expenseRadio);

        expenseRadio.setChecked(true);

        layout.addView(typeGroup);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Add Transaction")
                .setView(layout)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String title = etTitle.getText()
                                .toString().trim();

                        String amountText = etAmount.getText()
                                .toString().trim();

                        if (title.isEmpty()) {
                            etTitle.setError(
                                    "Enter transaction title"
                            );
                            return;
                        }

                        if (amountText.isEmpty()) {
                            etAmount.setError(
                                    "Enter transaction amount"
                            );
                            return;
                        }

                        double amount;

                        try {
                            amount = Double.parseDouble(amountText);
                        } catch (NumberFormatException e) {
                            etAmount.setError(
                                    "Enter a valid amount"
                            );
                            return;
                        }

                        if (!Double.isFinite(amount)
                                || amount <= 0) {

                            etAmount.setError(
                                    "Amount must be greater than zero"
                            );
                            return;
                        }

                        if (typeGroup.getCheckedRadioButtonId()
                                == -1) {

                            Toast.makeText(
                                    this,
                                    "Select transaction type",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        String type = incomeRadio.isChecked()
                                ? "Income" : "Expense";

                        String category =
                                categorySpinner.getSelectedItem()
                                        .toString();

                        transactions.add(new Transaction(
                                title,
                                category,
                                type,
                                amount,
                                System.currentTimeMillis()
                        ));

                        saveTransactions();
                        updateDashboard();

                        dialog.dismiss();

                        Toast.makeText(
                                this,
                                "Transaction added successfully",
                                Toast.LENGTH_SHORT
                        ).show();
                    });
        });

        dialog.show();
    }

    // Update balance and summary cards

    private void updateDashboard() {

        double totalIncome = 0;
        double totalExpense = 0;

        for (Transaction transaction : transactions) {

            if (transaction.type.equals("Income")) {
                totalIncome += transaction.amount;
            } else {
                totalExpense += transaction.amount;
            }
        }

        double balance = totalIncome - totalExpense;

        tvBalance.setText(
                "₹ " + moneyFormat.format(balance)
        );

        tvIncome.setText(
                "₹ " + moneyFormat.format(totalIncome)
        );

        tvExpense.setText(
                "₹ " + moneyFormat.format(totalExpense)
        );

        displayTransactions();
    }

    // Display transaction list

    private void displayTransactions() {

        transactionContainer.removeAllViews();

        if (transactions.isEmpty()) {

            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }

        tvEmpty.setVisibility(View.GONE);

        ArrayList<Transaction> sortedTransactions =
                new ArrayList<>(transactions);

        Collections.sort(
                sortedTransactions,
                (a, b) -> Long.compare(
                        b.timestamp,
                        a.timestamp
                )
        );

        for (Transaction transaction : sortedTransactions) {

            View item = createTransactionView(transaction);

            transactionContainer.addView(item);

            LinearLayout.LayoutParams params =
                    (LinearLayout.LayoutParams)
                            item.getLayoutParams();

            params.bottomMargin = dp(10);
            item.setLayoutParams(params);

            item.setOnLongClickListener(v -> {

                showDeleteDialog(transaction);
                return true;
            });
        }
    }

    // Create individual transaction row

    private View createTransactionView(
            Transaction transaction) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));

        card.setBackgroundResource(R.drawable.bg_transaction);
        card.setElevation(dp(1));

        TextView icon = new TextView(this);

        icon.setTextSize(21);
        icon.setGravity(Gravity.CENTER);
        icon.setTextColor(0xFF6258D9);
        icon.setBackgroundColor(0xFFF0EFFF);

        icon.setText(getCategoryIcon(transaction.category));

        LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(dp(46), dp(46));

        iconParams.setMarginEnd(dp(12));

        card.addView(icon, iconParams);

        LinearLayout details = new LinearLayout(this);

        details.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        TextView title = new TextView(this);

        title.setText(transaction.title);
        title.setTextColor(0xFF25234D);
        title.setTextSize(14);
        title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setTypeface(null, android.graphics.Typeface.BOLD);

        details.addView(title);

        TextView subtitle = new TextView(this);

        String date = new SimpleDateFormat(
                "dd MMM yyyy",
                Locale.getDefault()
        ).format(new Date(transaction.timestamp));

        subtitle.setText(
                transaction.category + " • " + date
        );

        subtitle.setTextColor(0xFF8989A4);
        subtitle.setTextSize(11);

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        subtitleParams.topMargin = dp(5);

        details.addView(subtitle, subtitleParams);

        card.addView(details, detailsParams);

        TextView amount = new TextView(this);

        String prefix = transaction.type.equals("Income")
                ? "+ ₹ " : "- ₹ ";

        amount.setText(
                prefix + moneyFormat.format(transaction.amount)
        );

        amount.setTextSize(13);
        amount.setTypeface(null, android.graphics.Typeface.BOLD);

        amount.setTextColor(
                transaction.type.equals("Income")
                        ? 0xFF168653
                        : 0xFFD65A5A
        );

        card.addView(amount);

        return card;
    }

    private String getCategoryIcon(String category) {

        switch (category) {

            case "Food":
                return "🍔";

            case "Shopping":
                return "🛍";

            case "Transport":
                return "🚗";

            case "Bills":
                return "🧾";

            case "Entertainment":
                return "🎬";

            case "Health":
                return "💊";

            case "Education":
                return "📚";

            case "Salary":
                return "💰";

            case "Freelance":
                return "💻";

            default:
                return "📌";
        }
    }

    // Delete transaction

    private void showDeleteDialog(Transaction transaction) {

        new AlertDialog.Builder(this)
                .setTitle("Delete Transaction")
                .setMessage(
                        "Do you want to delete \""
                                + transaction.title + "\"?"
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    transactions.remove(transaction);

                    saveTransactions();
                    updateDashboard();

                    Toast.makeText(
                            this,
                            "Transaction deleted",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .show();
    }

    // Save transactions locally

    private void saveTransactions() {

        JSONArray array = new JSONArray();

        try {

            for (Transaction transaction : transactions) {

                JSONObject object = new JSONObject();

                object.put("title", transaction.title);
                object.put("category", transaction.category);
                object.put("type", transaction.type);
                object.put("amount", transaction.amount);
                object.put("timestamp", transaction.timestamp);

                array.put(object);
            }

            getSharedPreferences(
                    PREFS_NAME,
                    MODE_PRIVATE
            ).edit()
                    .putString(
                            TRANSACTION_KEY,
                            array.toString()
                    )
                    .apply();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to save transactions",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Load saved transactions

    private void loadTransactions() {

        String savedData = getSharedPreferences(
                PREFS_NAME,
                MODE_PRIVATE
        ).getString(TRANSACTION_KEY, "[]");

        try {

            JSONArray array = new JSONArray(savedData);

            transactions.clear();

            for (int i = 0; i < array.length(); i++) {

                JSONObject object = array.getJSONObject(i);

                transactions.add(new Transaction(
                        object.getString("title"),
                        object.getString("category"),
                        object.getString("type"),
                        object.getDouble("amount"),
                        object.getLong("timestamp")
                ));
            }

        } catch (Exception e) {

            transactions.clear();
        }
    }

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }
}
