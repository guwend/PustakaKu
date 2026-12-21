package com.example.finalexam2026.ui.member;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.adapter.BorrowingAdapter;
import com.example.finalexam2026.model.BorrowRecord;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.ui.common.PrivateChatActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.NavHelper;
import com.example.finalexam2026.util.UiUtils;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * The member's borrowing history, filterable by status. Pending requests can be cancelled,
 * and "Chat Admin" opens the member's private chat with the book as context.
 */
public class MyBorrowingsActivity extends BaseActivity {

    private static final String ALL = "All";
    private static final String[] FILTERS = {ALL, Constants.STATUS_PENDING, Constants.STATUS_APPROVED,
            Constants.STATUS_REJECTED, Constants.STATUS_RETURNED};

    private final List<BorrowRecord> allRecords = new ArrayList<>();
    private BorrowingAdapter adapter;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private String selectedFilter = ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_borrowings);
        setupToolbar("My Borrowings", false);
        NavHelper.setupMemberNav(this, findViewById(R.id.bottomNav), R.id.nav_borrowings);

        recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);

        adapter = new BorrowingAdapter(BorrowingAdapter.Mode.MEMBER, new BorrowingAdapter.Listener() {
            @Override public void onPrimaryAction(BorrowRecord record) { }
            @Override public void onSecondaryAction(BorrowRecord record) { confirmCancel(record); }
            @Override public void onChat(BorrowRecord record) { openChat(record); }
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        ChipGroup group = findViewById(R.id.chipGroupStatus);
        for (String f : FILTERS) {
            Chip chip = UiUtils.addFilterChip(group, f);
            if (ALL.equals(f)) chip.setChecked(true);
        }
        group.setOnCheckedStateChangeListener((g, ids) -> {
            if (ids.isEmpty()) return;
            selectedFilter = (String) ((Chip) g.findViewById(ids.get(0))).getTag();
            applyFilter();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadRecords();
    }

    private void loadRecords() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;
        UiUtils.showListState(progressBar, recyclerView, tvEmpty, true, false);
        // Simple equality query (no composite index needed); sorted on the device
        db.collection(Constants.COL_BORROWINGS)
                .whereEqualTo("userId", user.getUid())
                .get()
                .addOnSuccessListener(snapshot -> {
                    allRecords.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        BorrowRecord r = doc.toObject(BorrowRecord.class);
                        if (r != null) {
                            r.setBorrowId(doc.getId());
                            allRecords.add(r);
                        }
                    }
                    Collections.sort(allRecords, (a, b) -> safe(b.getBorrowDate()).compareTo(safe(a.getBorrowDate())));
                    applyFilter();
                })
                .addOnFailureListener(e -> {
                    tvEmpty.setText("Could not load borrowings.\n" + errorMessage(e));
                    UiUtils.showListState(progressBar, recyclerView, tvEmpty, false, true);
                });
    }

    private void applyFilter() {
        List<BorrowRecord> filtered = new ArrayList<>();
        for (BorrowRecord r : allRecords) {
            if (ALL.equals(selectedFilter) || selectedFilter.equals(r.getStatus())) filtered.add(r);
        }
        adapter.submitList(filtered);
        tvEmpty.setText(ALL.equals(selectedFilter)
                ? "You have not borrowed any books yet.\nFind one in the Catalog!"
                : "No " + selectedFilter.toLowerCase() + " borrowings");
        UiUtils.showListState(progressBar, recyclerView, tvEmpty, false, filtered.isEmpty());
    }

    /** Intent: the member's own chat room, with a "Regarding: <book>" banner. */
    private void openChat(BorrowRecord record) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;
        Intent intent = new Intent(this, PrivateChatActivity.class);
        intent.putExtra(Constants.EXTRA_MEMBER_UID, user.getUid());
        intent.putExtra(Constants.EXTRA_BOOK_TITLE, record.getBookTitle());
        startActivity(intent);
    }

    private void confirmCancel(BorrowRecord record) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cancel request?")
                .setMessage("Your request for \"" + record.getBookTitle() + "\" will be removed.")
                .setNegativeButton("Keep", null)
                .setPositiveButton("Cancel Request", (d, w) ->
                        db.collection(Constants.COL_BORROWINGS).document(record.getBorrowId()).delete()
                                .addOnSuccessListener(unused -> {
                                    toast("Request cancelled");
                                    loadRecords();
                                })
                                .addOnFailureListener(e -> toast("Failed: " + errorMessage(e))))
                .show();
    }

    private static Date safe(Date d) {
        return d == null ? new Date(0) : d;
    }
}
