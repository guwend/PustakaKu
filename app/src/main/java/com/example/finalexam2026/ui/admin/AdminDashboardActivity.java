package com.example.finalexam2026.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.finalexam2026.R;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.NavHelper;
import com.example.finalexam2026.util.SessionManager;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

/**
 * Admin hub: four live counters (Firestore count() aggregation queries)
 * and shortcuts to every management screen, including the member chat inbox.
 */
public class AdminDashboardActivity extends BaseActivity {

    private SwipeRefreshLayout swipeRefresh;
    private int pendingLoads;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);
        NavHelper.setupAdminNav(this, findViewById(R.id.bottomNav), R.id.nav_dashboard);

        ((TextView) findViewById(R.id.tvWelcome)).setText(
                "Welcome back, " + new SessionManager(this).getName());

        setupStatCard(R.id.statBooks, R.drawable.ic_book, R.color.navy_primary, "Total Books", BookManagementActivity.class);
        setupStatCard(R.id.statMembers, R.drawable.ic_people, R.color.navy_secondary, "Total Members", null);
        setupStatCard(R.id.statActive, R.drawable.ic_return, R.color.success, "Active Borrowings", ReturnManagementActivity.class);
        setupStatCard(R.id.statPending, R.drawable.ic_schedule, R.color.warning, "Pending Requests", BorrowingManagementActivity.class);

        setupAction(R.id.actionBooks, R.drawable.ic_book, "Manage Books", "Edit inventory and stock", BookManagementActivity.class);
        setupAction(R.id.actionAdd, R.drawable.ic_add, "Add New Book", "Auto-fill by ISBN or title", AddEditBookActivity.class);
        setupAction(R.id.actionBulk, R.drawable.ic_library_add, "Bulk Import", "Add many books from a list of ISBNs", BulkImportActivity.class);
        setupAction(R.id.actionRequests, R.drawable.ic_inbox, "Borrowing Requests", "Approve or reject requests", BorrowingManagementActivity.class);
        setupAction(R.id.actionMessages, R.drawable.ic_chat, "Member Messages", "Reply to members' private chats", AdminChatListActivity.class);
        setupAction(R.id.actionReturns, R.drawable.ic_return, "Process Returns", "Mark borrowed books as returned", ReturnManagementActivity.class);

        swipeRefresh = findViewById(R.id.swipeRefresh);
        swipeRefresh.setColorSchemeResources(R.color.navy_primary);
        swipeRefresh.setOnRefreshListener(this::loadCounts);
    }

    /** Live unread badge on "Member Messages" (activity-scoped listener, removed in onStop). */
    @Override
    protected void onStart() {
        super.onStart();
        View row = findViewById(R.id.actionMessages);
        TextView badge = row.findViewById(R.id.tvBadge);
        TextView subtitle = row.findViewById(R.id.tvSubtitle);
        db.collection(Constants.COL_CHATS)
                .whereGreaterThan("unreadByAdmin", 0)
                .addSnapshotListener(this, (snapshot, e) -> {
                    if (e != null || snapshot == null) return; // e.g. chat rules not published yet
                    long unread = 0;
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Long n = doc.getLong("unreadByAdmin");
                        if (n != null) unread += n;
                    }
                    badge.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
                    badge.setText(unread > 99 ? "99+" : String.valueOf(unread));
                    subtitle.setText(unread > 0
                            ? unread + (unread == 1 ? " unread message" : " unread messages")
                            : "Reply to members' private chats");
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCounts();
    }

    private void loadCounts() {
        pendingLoads = 4;
        count(db.collection(Constants.COL_BOOKS), R.id.statBooks);
        count(db.collection(Constants.COL_USERS).whereEqualTo("role", Constants.ROLE_MEMBER), R.id.statMembers);
        count(db.collection(Constants.COL_BORROWINGS).whereEqualTo("status", Constants.STATUS_APPROVED), R.id.statActive);
        count(db.collection(Constants.COL_BORROWINGS).whereEqualTo("status", Constants.STATUS_PENDING), R.id.statPending);
    }

    /** Runs a server-side count so we don't download every document. */
    private void count(Query query, int cardId) {
        TextView tvValue = findViewById(cardId).findViewById(R.id.tvValue);
        query.count().get(AggregateSource.SERVER)
                .addOnSuccessListener(snapshot -> tvValue.setText(String.valueOf(snapshot.getCount())))
                .addOnFailureListener(e -> {
                    tvValue.setText("!");
                    toast("Could not load stats: " + errorMessage(e));
                })
                .addOnCompleteListener(t -> {
                    if (--pendingLoads <= 0) swipeRefresh.setRefreshing(false);
                });
    }

    private void setupStatCard(int cardId, int iconRes, int colorRes, String label, Class<?> target) {
        View card = findViewById(cardId);
        ImageView icon = card.findViewById(R.id.ivIcon);
        icon.setImageResource(iconRes);
        icon.setColorFilter(ContextCompat.getColor(this, colorRes));
        ((TextView) card.findViewById(R.id.tvLabel)).setText(label);
        if (target != null) card.setOnClickListener(v -> startActivity(new Intent(this, target)));
    }

    private void setupAction(int rowId, int iconRes, String title, String subtitle, Class<?> target) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.ivIcon)).setImageResource(iconRes);
        ((TextView) row.findViewById(R.id.tvTitle)).setText(title);
        ((TextView) row.findViewById(R.id.tvSubtitle)).setText(subtitle);
        row.setOnClickListener(v -> startActivity(new Intent(this, target)));
    }
}
