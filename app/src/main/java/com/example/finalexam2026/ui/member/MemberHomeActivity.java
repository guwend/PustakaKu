package com.example.finalexam2026.ui.member;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.adapter.BookAdapter;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.model.BorrowRecord;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.NavHelper;
import com.example.finalexam2026.util.SessionManager;
import com.example.finalexam2026.util.UiUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Member hub: greeting, search, categories, borrowing summary and recently added books. */
public class MemberHomeActivity extends BaseActivity {

    private TextView tvGreeting, tvMemberId, tvPendingCount, tvBorrowedCount, tvEmpty;
    private ProgressBar progressBar;
    private RecyclerView rvRecent;
    private BookAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_member_home);

        tvGreeting = findViewById(R.id.tvGreeting);
        tvMemberId = findViewById(R.id.tvMemberId);
        tvPendingCount = findViewById(R.id.tvPendingCount);
        tvBorrowedCount = findViewById(R.id.tvBorrowedCount);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);
        rvRecent = findViewById(R.id.rvRecent);

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        NavHelper.setupMemberNav(this, nav, R.id.nav_home);

        // Horizontal list of the newest books
        adapter = new BookAdapter(true, this::openBookDetail);
        rvRecent.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvRecent.setAdapter(adapter);

        // Search: pressing the keyboard search key opens the catalog with the query
        TextInputEditText etSearch = findViewById(R.id.etSearch);
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                Intent intent = new Intent(this, CatalogActivity.class);
                intent.putExtra(Constants.EXTRA_QUERY, v.getText().toString().trim());
                startActivity(intent);
                v.setText("");
                return true;
            }
            return false;
        });

        // Category chips open the catalog pre-filtered
        ChipGroup chipGroup = findViewById(R.id.chipGroupCategories);
        for (String category : getResources().getStringArray(R.array.book_categories)) {
            Chip chip = UiUtils.addFilterChip(chipGroup, category);
            chip.setCheckable(false);
            chip.setOnClickListener(v -> {
                Intent intent = new Intent(this, CatalogActivity.class);
                intent.putExtra(Constants.EXTRA_CATEGORY, category);
                startActivity(intent);
            });
        }

        findViewById(R.id.tvSeeAll).setOnClickListener(v ->
                startActivity(new Intent(this, CatalogActivity.class)));
        findViewById(R.id.cardPending).setOnClickListener(v ->
                startActivity(new Intent(this, MyBorrowingsActivity.class)));
        findViewById(R.id.cardBorrowed).setOnClickListener(v ->
                startActivity(new Intent(this, MyBorrowingsActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        SessionManager session = new SessionManager(this);
        String firstName = session.getName().split(" ")[0];
        tvGreeting.setText(greeting() + ", " + firstName + "!");
        tvMemberId.setText("Member ID: " + session.getMemberId());
        loadRecentBooks();
        loadMyBorrowingSummary();
    }

    private void loadRecentBooks() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection(Constants.COL_BOOKS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Book> books = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Book book = doc.toObject(Book.class);
                        if (book != null) {
                            book.setBookId(doc.getId());
                            books.add(book);
                        }
                    }
                    adapter.submitList(books);
                    progressBar.setVisibility(View.GONE);
                    tvEmpty.setVisibility(books.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                    tvEmpty.setText("Could not load books");
                    toast(errorMessage(e));
                });
    }

    /** Counts this member's Pending and Approved (currently borrowed) records. */
    private void loadMyBorrowingSummary() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;
        db.collection(Constants.COL_BORROWINGS)
                .whereEqualTo("userId", user.getUid())
                .get()
                .addOnSuccessListener(snapshot -> {
                    int pending = 0, borrowed = 0;
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        BorrowRecord r = doc.toObject(BorrowRecord.class);
                        if (r == null) continue;
                        if (Constants.STATUS_PENDING.equals(r.getStatus())) pending++;
                        else if (Constants.STATUS_APPROVED.equals(r.getStatus())) borrowed++;
                    }
                    tvPendingCount.setText(String.valueOf(pending));
                    tvBorrowedCount.setText(String.valueOf(borrowed));
                });
    }

    private void openBookDetail(Book book) {
        Intent intent = new Intent(this, BookDetailActivity.class);
        intent.putExtra(Constants.EXTRA_BOOK, book);
        intent.putExtra(Constants.EXTRA_BOOK_ID, book.getBookId());
        startActivity(intent);
    }

    private static String greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 11) return "Good morning";
        if (hour < 15) return "Good afternoon";
        if (hour < 19) return "Good evening";
        return "Good night";
    }
}
