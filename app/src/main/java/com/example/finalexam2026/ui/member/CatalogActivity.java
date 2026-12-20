package com.example.finalexam2026.ui.member;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.adapter.BookAdapter;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.NavHelper;
import com.example.finalexam2026.util.UiUtils;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Full catalog as a 2-column grid. Books are loaded once from Firestore,
 * then searched (title / author / ISBN) and filtered by category on the device.
 */
public class CatalogActivity extends BaseActivity {

    private static final String ALL = "All";

    private final List<Book> allBooks = new ArrayList<>();
    private BookAdapter adapter;
    private RecyclerView rvBooks;
    private ProgressBar progressBar;
    private TextView tvEmpty, tvResultCount;
    private TextInputEditText etSearch;
    private String selectedCategory = ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catalog);
        setupToolbar("Catalog", false);
        NavHelper.setupMemberNav(this, findViewById(R.id.bottomNav), R.id.nav_catalog);

        rvBooks = findViewById(R.id.rvBooks);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvResultCount = findViewById(R.id.tvResultCount);
        etSearch = findViewById(R.id.etSearch);

        adapter = new BookAdapter(false, book -> {
            // Intent: pass the Book object and its ID to the detail screen
            Intent intent = new Intent(this, BookDetailActivity.class);
            intent.putExtra(Constants.EXTRA_BOOK, book);
            intent.putExtra(Constants.EXTRA_BOOK_ID, book.getBookId());
            startActivity(intent);
        });
        rvBooks.setLayoutManager(new GridLayoutManager(this, 2));
        rvBooks.setAdapter(adapter);

        // Values passed from MemberHomeActivity (search text or category chip)
        String initialQuery = getIntent().getStringExtra(Constants.EXTRA_QUERY);
        String initialCategory = getIntent().getStringExtra(Constants.EXTRA_CATEGORY);
        if (initialQuery != null) etSearch.setText(initialQuery);
        if (initialCategory != null) selectedCategory = initialCategory;

        setupCategoryChips();
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilter(); }
            @Override public void afterTextChanged(Editable s) { }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBooks(); // refresh so stock numbers stay current
    }

    private void setupCategoryChips() {
        ChipGroup group = findViewById(R.id.chipGroupCategories);
        List<String> categories = new ArrayList<>();
        categories.add(ALL);
        for (String c : getResources().getStringArray(R.array.book_categories)) categories.add(c);
        for (String c : categories) {
            Chip chip = UiUtils.addFilterChip(group, c);
            if (c.equals(selectedCategory)) chip.setChecked(true);
        }
        group.setOnCheckedStateChangeListener((g, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            Chip chip = g.findViewById(checkedIds.get(0));
            selectedCategory = (String) chip.getTag();
            applyFilter();
        });
    }

    private void loadBooks() {
        UiUtils.showListState(progressBar, rvBooks, tvEmpty, allBooks.isEmpty(), false);
        db.collection(Constants.COL_BOOKS)
                .orderBy("title", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snapshot -> {
                    allBooks.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Book book = doc.toObject(Book.class);
                        if (book != null) {
                            book.setBookId(doc.getId());
                            allBooks.add(book);
                        }
                    }
                    applyFilter();
                })
                .addOnFailureListener(e -> {
                    tvEmpty.setText("Could not load the catalog.\n" + errorMessage(e));
                    UiUtils.showListState(progressBar, rvBooks, tvEmpty, false, true);
                });
    }

    private void applyFilter() {
        String q = etSearch.getText() == null ? "" : etSearch.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Book> result = new ArrayList<>();
        for (Book b : allBooks) {
            boolean categoryOk = ALL.equals(selectedCategory) || selectedCategory.equals(b.getCategory());
            boolean queryOk = q.isEmpty()
                    || contains(b.getTitle(), q)
                    || contains(b.getAuthor(), q)
                    || contains(b.getIsbn(), q);
            if (categoryOk && queryOk) result.add(b);
        }
        adapter.submitList(result);
        tvResultCount.setText(result.size() + (result.size() == 1 ? " book" : " books"));
        tvEmpty.setText(allBooks.isEmpty() ? "The library has no books yet" : "No books match your search");
        UiUtils.showListState(progressBar, rvBooks, tvEmpty, false, result.isEmpty());
    }

    private static boolean contains(String field, String q) {
        return field != null && field.toLowerCase(Locale.ROOT).contains(q);
    }
}
