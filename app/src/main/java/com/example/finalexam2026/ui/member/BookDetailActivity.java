package com.example.finalexam2026.ui.member;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.ImageUtils;
import com.example.finalexam2026.util.StatusUtils;
import com.example.finalexam2026.util.UiUtils;
import com.google.android.material.button.MaterialButton;

/**
 * Shows everything about one book. Receives the Book via Intent for an instant first
 * render, then re-reads books/{bookId} so the stock number is always fresh.
 */
public class BookDetailActivity extends BaseActivity {

    private Book book;
    private String bookId;
    private ImageView ivCover;
    private TextView tvTitle, tvAuthor, tvCategoryBadge, tvStockBadge, tvDescription, tvStockSummary;
    private MaterialButton btnBorrow;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_detail);
        setupToolbar("Book Detail", true);

        ivCover = findViewById(R.id.ivCover);
        tvTitle = findViewById(R.id.tvTitle);
        tvAuthor = findViewById(R.id.tvAuthor);
        tvCategoryBadge = findViewById(R.id.tvCategoryBadge);
        tvStockBadge = findViewById(R.id.tvStockBadge);
        tvDescription = findViewById(R.id.tvDescription);
        tvStockSummary = findViewById(R.id.tvStockSummary);
        btnBorrow = findViewById(R.id.btnBorrow);
        progressBar = findViewById(R.id.progressBar);

        // Read data passed with the Intent
        book = (Book) getIntent().getSerializableExtra(Constants.EXTRA_BOOK);
        bookId = getIntent().getStringExtra(Constants.EXTRA_BOOK_ID);
        if (bookId == null && book != null) bookId = book.getBookId();
        if (book != null) bind();

        btnBorrow.setOnClickListener(v -> {
            // Intent: pass the Book on to the borrowing form
            Intent intent = new Intent(this, BorrowRequestActivity.class);
            intent.putExtra(Constants.EXTRA_BOOK, book);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshFromFirestore();
    }

    private void refreshFromFirestore() {
        if (bookId == null) {
            toast("Book not found");
            finish();
            return;
        }
        if (book == null) progressBar.setVisibility(View.VISIBLE);
        db.collection(Constants.COL_BOOKS).document(bookId).get()
                .addOnSuccessListener(doc -> {
                    progressBar.setVisibility(View.GONE);
                    Book fresh = doc.toObject(Book.class);
                    if (fresh == null) {
                        toast("This book is no longer in the catalog");
                        finish();
                        return;
                    }
                    fresh.setBookId(doc.getId());
                    book = fresh;
                    bind();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    toast("Could not refresh: " + errorMessage(e));
                });
    }

    private void bind() {
        ImageUtils.loadCover(ivCover, book.getCoverUrl());
        tvTitle.setText(book.getTitle());
        tvAuthor.setText("by " + book.getAuthor());
        tvCategoryBadge.setText(book.getCategory());
        StatusUtils.applyStockBadge(tvStockBadge, book.getAvailableStock());

        UiUtils.setInfoRow(findViewById(R.id.rowPublisher), "Publisher", book.getPublisher());
        UiUtils.setInfoRow(findViewById(R.id.rowYear), "Published", book.getPublishedDate());
        UiUtils.setInfoRow(findViewById(R.id.rowIsbn), "ISBN", book.getIsbn());
        UiUtils.setInfoRow(findViewById(R.id.rowCategory), "Category", book.getCategory());
        UiUtils.setInfoRow(findViewById(R.id.rowStock), "Physical stock",
                book.getAvailableStock() + " of " + book.getTotalStock() + " available");

        String description = book.getDescription();
        tvDescription.setText(description == null || description.trim().isEmpty()
                ? "No synopsis available for this book." : description);

        // Borrow button is disabled when no copies are left
        boolean available = book.getAvailableStock() > 0;
        btnBorrow.setEnabled(available);
        btnBorrow.setText(available ? "Borrow Book" : "Out of Stock");
        tvStockSummary.setText(available
                ? book.getAvailableStock() + " copies ready to borrow"
                : "All copies are currently borrowed");
    }
}
