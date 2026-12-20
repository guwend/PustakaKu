package com.example.finalexam2026.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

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
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * Books that are currently borrowed ("Approved"). Process Return runs a transaction that
 * marks the record "Returned" and puts the copy back into availableStock.
 */
public class ReturnManagementActivity extends BaseActivity implements BorrowingAdapter.Listener {

    private static final int LATE_FEE_PER_DAY = 1000; // Rp, matches the rules text

    private BorrowingAdapter adapter;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView tvEmpty, tvInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_list);
        setupToolbar("Return Management", false);
        NavHelper.setupAdminNav(this, findViewById(R.id.bottomNav), R.id.nav_returns);

        recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvInfo = findViewById(R.id.tvInfo);

        adapter = new BorrowingAdapter(BorrowingAdapter.Mode.ADMIN_RETURNS, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadLoans();
    }

    private void loadLoans() {
        UiUtils.showListState(progressBar, recyclerView, tvEmpty, true, false);
        db.collection(Constants.COL_BORROWINGS)
                .whereEqualTo("status", Constants.STATUS_APPROVED)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<BorrowRecord> list = new ArrayList<>();
                    int overdue = 0;
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        BorrowRecord r = doc.toObject(BorrowRecord.class);
                        if (r != null) {
                            r.setBorrowId(doc.getId());
                            list.add(r);
                            if (DateUtils.daysOverdue(r.getExpectedReturnDate()) > 0) overdue++;
                        }
                    }
                    // Earliest due date first, so overdue books are on top
                    Collections.sort(list, (a, b) ->
                            safe(a.getExpectedReturnDate()).compareTo(safe(b.getExpectedReturnDate())));
                    adapter.submitList(list);
                    tvInfo.setText(list.size() + " books on loan  •  " + overdue + " overdue");
                    tvEmpty.setText("No books are currently borrowed");
                    UiUtils.showListState(progressBar, recyclerView, tvEmpty, false, list.isEmpty());
                })
                .addOnFailureListener(e -> {
                    tvEmpty.setText("Could not load loans.\n" + errorMessage(e));
                    UiUtils.showListState(progressBar, recyclerView, tvEmpty, false, true);
                });
    }

    /** Process Return button */
    @Override
    public void onPrimaryAction(BorrowRecord record) {
        long overdue = DateUtils.daysOverdue(record.getExpectedReturnDate());
        String message = "Mark \"" + record.getBookTitle() + "\" borrowed by "
                + record.getUserName() + " as returned?";
        if (overdue > 0) {
            message += "\n\nThis book is " + overdue + " day(s) late. Late fee: Rp "
                    + (overdue * LATE_FEE_PER_DAY) + ".";
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Process return")
                .setMessage(message)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm Return", (d, w) -> processReturn(record))
                .show();
    }

    @Override
    public void onSecondaryAction(BorrowRecord record) {
        // not used in this mode
    }

    private void processReturn(BorrowRecord record) {
        DocumentReference bookRef = db.collection(Constants.COL_BOOKS).document(record.getBookId());
        DocumentReference recordRef = db.collection(Constants.COL_BORROWINGS).document(record.getBorrowId());
        progressBar.setVisibility(View.VISIBLE);

        db.runTransaction(transaction -> {
            DocumentSnapshot bookSnap = transaction.get(bookRef);
            DocumentSnapshot recordSnap = transaction.get(recordRef);
            if (!Constants.STATUS_APPROVED.equals(recordSnap.getString("status"))) {
                throw new FirebaseFirestoreException("This loan was already returned",
                        FirebaseFirestoreException.Code.ABORTED);
            }
            if (bookSnap.exists()) {
                long available = valueOrZero(bookSnap.getLong("availableStock"));
                long total = valueOrZero(bookSnap.getLong("totalStock"));
                transaction.update(bookRef, "availableStock", Math.min(total, available + 1));
            }
            transaction.update(recordRef,
                    "status", Constants.STATUS_RETURNED,
                    "returnDate", new Date());
            return null;
        }).addOnSuccessListener(unused -> {
            toast("Return processed. Stock updated.");
            loadLoans();
        }).addOnFailureListener(e -> {
            progressBar.setVisibility(View.GONE);
            toast("Failed: " + errorMessage(e));
            loadLoans();
        });
    }

    private static long valueOrZero(Long value) {
        return value == null ? 0 : value;
    }

    private static Date safe(Date d) {
        return d == null ? new Date(0) : d;
    }
}
