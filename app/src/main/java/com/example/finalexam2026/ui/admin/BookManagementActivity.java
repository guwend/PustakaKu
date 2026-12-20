package com.example.finalexam2026.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.adapter.AdminBookAdapter;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.NavHelper;
import com.example.finalexam2026.util.UiUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Inventory screen: search, stock indicator, edit / delete, FAB to add a book, toolbar action for bulk import. */
public class BookManagementActivity extends BaseActivity implements AdminBookAdapter.Listener {

    private final List<Book> allBooks = new ArrayList<>();
    private AdminBookAdapter adapter;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private TextInputEditText etSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_management);
        MaterialToolbar toolbar = setupToolbar("Book Management", false);
        // Toolbar action: add many books at once from a list of ISBNs
        toolbar.inflateMenu(R.menu.menu_book_management);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_bulk_import) {
                startActivity(new Intent(this, BulkImportActivity.class));
                return true;
            }
            return false;
        });
        NavHelper.setupAdminNav(this, findViewById(R.id.bottomNav), R.id.nav_books);

        recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        etSearch = findViewById(R.id.etSearch);

        adapter = new AdminBookAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { applyFilter(); }
            @Override public void afterTextChanged(Editable s) { }
        });

        findViewById(R.id.fabAdd).setOnClickListener(v ->
                startActivity(new Intent(this, AddEditBookActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBooks();
    }

    private void loadBooks() {
        UiUtils.showListState(progressBar, recyclerView, tvEmpty, allBooks.isEmpty(), false);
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
                    tvEmpty.setText("Could not load books.\n" + errorMessage(e));
                    UiUtils.showListState(progressBar, recyclerView, tvEmpty, false, true);
                });
    }

    private void applyFilter() {
        String q = etSearch.getText() == null ? "" : etSearch.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Book> result = new ArrayList<>();
        for (Book b : allBooks) {
            if (q.isEmpty() || has(b.getTitle(), q) || has(b.getAuthor(), q) || has(b.getIsbn(), q)) result.add(b);
        }
        adapter.submitList(result);
        tvEmpty.setText(allBooks.isEmpty() ? "No books yet.\nTap \"Add Book\", or the bulk import icon at the top to import a list." : "No books match your search");
        UiUtils.showListState(progressBar, recyclerView, tvEmpty, false, result.isEmpty());
    }

    private static boolean has(String field, String q) {
        return field != null && field.toLowerCase(Locale.ROOT).contains(q);
    }

    @Override
    public void onEdit(Book book) {
        // Intent: pass the selected Book to the edit form
        Intent intent = new Intent(this, AddEditBookActivity.class);
        intent.putExtra(Constants.EXTRA_BOOK, book);
        startActivity(intent);
    }

    @Override
    public void onDelete(Book book) {
        int borrowed = book.getTotalStock() - book.getAvailableStock();
        if (borrowed > 0) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Cannot delete")
                    .setMessage(borrowed + " copies of \"" + book.getTitle()
                            + "\" are still borrowed. Process their returns first.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete book?")
                .setMessage("\"" + book.getTitle() + "\" will be removed from the catalog. This cannot be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) ->
                        db.collection(Constants.COL_BOOKS).document(book.getBookId()).delete()
                                .addOnSuccessListener(unused -> {
                                    toast("Book deleted");
                                    loadBooks();
                                })
                                .addOnFailureListener(e -> toast("Failed: " + errorMessage(e))))
                .show();
    }
}
