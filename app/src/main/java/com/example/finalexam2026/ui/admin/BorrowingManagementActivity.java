package com.example.finalexam2026.ui.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.adapter.BorrowingAdapter;
import com.example.finalexam2026.model.BorrowRecord;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.DateUtils;
import com.example.finalexam2026.util.NavHelper;
import com.example.finalexam2026.util.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * Incoming "Pending" requests. Approve runs a Firestore transaction that
 * decreases books/{bookId}.availableStock and marks the request "Approved".
 * Both Approve and Reject save an adminNote that the member sees in My Borrowings.
 */
public class BorrowingManagementActivity extends BaseActivity implements BorrowingAdapter.Listener {

    private BorrowingAdapter adapter;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView tvEmpty, tvInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_list);
        setupToolbar("Borrowing Requests", false);
        NavHelper.setupAdminNav(this, findViewById(R.id.bottomNav), R.id.nav_requests);

        recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvInfo = findViewById(R.id.tvInfo);

        adapter = new BorrowingAdapter(BorrowingAdapter.Mode.ADMIN_REQUESTS, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadRequests();
    }

    private void loadRequests() {
        UiUtils.showListState(progressBar, recyclerView, tvEmpty, true, false);
        db.collection(Constants.COL_BORROWINGS)
                .whereEqualTo("status", Constants.STATUS_PENDING)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<BorrowRecord> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        BorrowRecord r = doc.toObject(BorrowRecord.class);
                        if (r != null) {
                            r.setBorrowId(doc.getId());
                            list.add(r);
                        }
                    }
                    // Oldest request first (first come, first served)
                    Collections.sort(list, (a, b) -> safe(a.getBorrowDate()).compareTo(safe(b.getBorrowDate())));
                    adapter.submitList(list);
                    tvInfo.setText(list.size() + " pending " + (list.size() == 1 ? "request" : "requests")
                            + "  •  Approving reduces the available stock");
                    tvEmpty.setText("No pending requests. All caught up!");
                    UiUtils.showListState(progressBar, recyclerView, tvEmpty, false, list.isEmpty());
                })
                .addOnFailureListener(e -> {
                    tvEmpty.setText("Could not load requests.\n" + errorMessage(e));
                    UiUtils.showListState(progressBar, recyclerView, tvEmpty, false, true);
                });
    }

    /** Approve button */
    @Override
    public void onPrimaryAction(BorrowRecord record) {
        showDecisionDialog(record, true);
    }

    /** Reject button */
    @Override
    public void onSecondaryAction(BorrowRecord record) {
        showDecisionDialog(record, false);
    }

    /**
     * One dialog for both decisions, with a note the member sees on their card
     * (My Borrowings). The note is optional when approving and required when rejecting.
     */
    private void showDecisionDialog(BorrowRecord record, boolean approve) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_admin_note, null);
        TextInputLayout tilNote = view.findViewById(R.id.tilNote);
        TextInputEditText etNote = view.findViewById(R.id.etNote);
        tilNote.setHint(approve
                ? "Note for member (optional, e.g. pickup desk/time)"
                : "Reason for rejection (required)");

        String book = "\"" + record.getBookTitle() + "\"";
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(approve ? "Approve Request" : "Reject Request")
                .setMessage(approve
                        ? "Approve " + book + " for " + record.getUserName()
                                + "? Available stock will be reduced by 1."
                        : "Reject " + book + " for " + record.getUserName() + "?")
                .setView(view)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(approve ? "Approve" : "Reject", null)
                .create();

        // Clear the "reason required" error as soon as the admin starts typing
        etNote.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilNote.setError(null);
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        // Override the positive button so the dialog stays open while the reason is missing
        dialog.setOnShowListener(d -> {
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setTextColor(ContextCompat.getColor(this, approve ? R.color.success : R.color.error));
            positive.setOnClickListener(v -> {
                String note = etNote.getText() == null ? "" : etNote.getText().toString().trim();
                if (!approve && note.isEmpty()) {
                    tilNote.setError("Please provide a reason for rejecting this request.");
                    return;
                }
                dialog.dismiss();
                if (approve) approve(record, note);
                else reject(record, note);
            });
        });
        dialog.show();
    }

    private void reject(BorrowRecord record, String reason) {
        progressBar.setVisibility(View.VISIBLE);
        db.collection(Constants.COL_BORROWINGS).document(record.getBorrowId())
                .update("status", Constants.STATUS_REJECTED,
                        "adminNote", reason)
                .addOnSuccessListener(unused -> {
                    toast("Request rejected");
                    loadRequests();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    toast("Failed: " + errorMessage(e));
                });
    }

    /**
     * Transaction: both documents change together or not at all, so the stock
     * can never go below zero even if two admins approve at the same time.
     */
    private void approve(BorrowRecord record, String note) {
        DocumentReference bookRef = db.collection(Constants.COL_BOOKS).document(record.getBookId());
        DocumentReference recordRef = db.collection(Constants.COL_BORROWINGS).document(record.getBorrowId());
        progressBar.setVisibility(View.VISIBLE);

        db.runTransaction(transaction -> {
            DocumentSnapshot bookSnap = transaction.get(bookRef);
            DocumentSnapshot recordSnap = transaction.get(recordRef);

            if (!Constants.STATUS_PENDING.equals(recordSnap.getString("status"))) {
                throw new FirebaseFirestoreException("This request was already processed",
                        FirebaseFirestoreException.Code.ABORTED);
            }
            Long available = bookSnap.getLong("availableStock");
            if (!bookSnap.exists() || available == null || available <= 0) {
                throw new FirebaseFirestoreException("The book is out of stock",
                        FirebaseFirestoreException.Code.ABORTED);
            }

            Date now = new Date();
            transaction.update(bookRef, "availableStock", available - 1);
            transaction.update(recordRef,
                    "status", Constants.STATUS_APPROVED,
                    "adminNote", note,
                    "borrowDate", now,
                    "expectedReturnDate", DateUtils.addDays(now, record.getDurationDays()));
            return null;
        }).addOnSuccessListener(unused -> {
            toast("Approved. Stock updated.");
            loadRequests();
        }).addOnFailureListener(e -> {
            progressBar.setVisibility(View.GONE);
            toast("Cannot approve: " + errorMessage(e));
            loadRequests();
        });
    }

    private static Date safe(Date d) {
        return d == null ? new Date(0) : d;
    }
}
