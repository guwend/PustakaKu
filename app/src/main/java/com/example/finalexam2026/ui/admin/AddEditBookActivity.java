package com.example.finalexam2026.ui.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.finalexam2026.BuildConfig;
import com.example.finalexam2026.R;
import com.example.finalexam2026.api.ApiClient;
import com.example.finalexam2026.api.GoogleBooksResponse;
import com.example.finalexam2026.api.OpenLibraryApi;
import com.example.finalexam2026.api.OpenLibraryResponse;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.BookDataUtils;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.ImageUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentReference;

import java.util.Date;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Add a new book or edit an existing one (when a Book is passed with the Intent).
 * Admins can search Google Books (or Open Library as a fallback) by ISBN or title to auto-fill the form,
 * pick a category with a Spinner, and set the stock with a SeekBar (1-50).
 */
public class AddEditBookActivity extends BaseActivity {

    private Book editingBook; // null = add mode

    private TextInputEditText etApiSearch, etTitle, etAuthor, etPublisher, etYear, etIsbn,
            etCoverUrl, etDescription, etStock;
    private TextInputLayout tilTitle, tilAuthor, tilIsbn, tilStock;
    private ImageView ivCoverPreview;
    private Spinner spinnerCategory;
    private SeekBar seekBarStock;
    private TextView tvStockHint;
    private MaterialButton btnSave, btnApiSearch;
    private ProgressBar progressBar, progressApi;

    private String[] categories;
    private boolean syncingStock = false; // prevents SeekBar <-> EditText update loops

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_book);

        editingBook = (Book) getIntent().getSerializableExtra(Constants.EXTRA_BOOK);
        setupToolbar(editingBook == null ? "Add Book" : "Edit Book", true);

        bindViews();
        setupCategorySpinner();
        setupStockInput();

        btnApiSearch.setOnClickListener(v -> searchGoogleBooks());
        etApiSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchGoogleBooks();
                return true;
            }
            return false;
        });
        // Live cover preview while typing / pasting a URL
        etCoverUrl.addTextChangedListener(new SimpleWatcher(() ->
                ImageUtils.loadCover(ivCoverPreview, text(etCoverUrl))));
        btnSave.setOnClickListener(v -> save());

        if (editingBook != null) fillForm(editingBook);
        else setStock(1);
    }

    private void bindViews() {
        etApiSearch = findViewById(R.id.etApiSearch);
        etTitle = findViewById(R.id.etTitle);
        etAuthor = findViewById(R.id.etAuthor);
        etPublisher = findViewById(R.id.etPublisher);
        etYear = findViewById(R.id.etYear);
        etIsbn = findViewById(R.id.etIsbn);
        etCoverUrl = findViewById(R.id.etCoverUrl);
        etDescription = findViewById(R.id.etDescription);
        etStock = findViewById(R.id.etStock);
        tilTitle = findViewById(R.id.tilTitle);
        tilAuthor = findViewById(R.id.tilAuthor);
        tilIsbn = findViewById(R.id.tilIsbn);
        tilStock = findViewById(R.id.tilStock);
        ivCoverPreview = findViewById(R.id.ivCoverPreview);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        seekBarStock = findViewById(R.id.seekBarStock);
        tvStockHint = findViewById(R.id.tvStockHint);
        btnSave = findViewById(R.id.btnSave);
        btnApiSearch = findViewById(R.id.btnApiSearch);
        progressBar = findViewById(R.id.progressBar);
        progressApi = findViewById(R.id.progressApi);
    }

    private void setupCategorySpinner() {
        categories = getResources().getStringArray(R.array.book_categories);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    /** SeekBar progress 0..49 = stock 1..50, kept in sync with the number field. */
    private void setupStockInput() {
        seekBarStock.setMax(Constants.MAX_STOCK - 1);
        seekBarStock.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (syncingStock) return;
                syncingStock = true;
                etStock.setText(String.valueOf(progress + 1));
                syncingStock = false;
                updateStockHint(progress + 1);
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        etStock.addTextChangedListener(new SimpleWatcher(() -> {
            if (syncingStock) return;
            int value = parseInt(text(etStock));
            if (value >= 1 && value <= Constants.MAX_STOCK) {
                syncingStock = true;
                seekBarStock.setProgress(value - 1);
                syncingStock = false;
                tilStock.setError(null);
                updateStockHint(value);
            }
        }));
    }

    private void setStock(int value) {
        syncingStock = true;
        seekBarStock.setProgress(value - 1);
        etStock.setText(String.valueOf(value));
        syncingStock = false;
        updateStockHint(value);
    }

    private void updateStockHint(int total) {
        if (editingBook == null) {
            tvStockHint.setText(total + (total == 1 ? " copy" : " copies") + " will be available to borrow");
        } else {
            int borrowed = editingBook.getTotalStock() - editingBook.getAvailableStock();
            tvStockHint.setText(borrowed + " currently borrowed  •  "
                    + Math.max(0, total - borrowed) + " will be available");
        }
    }

    private void fillForm(Book b) {
        etTitle.setText(b.getTitle());
        etAuthor.setText(b.getAuthor());
        etPublisher.setText(b.getPublisher());
        etYear.setText(b.getPublishedDate());
        etIsbn.setText(b.getIsbn());
        etCoverUrl.setText(b.getCoverUrl());
        etDescription.setText(b.getDescription());
        selectCategory(b.getCategory());
        setStock(Math.max(1, Math.min(Constants.MAX_STOCK, b.getTotalStock())));
        ImageUtils.loadCover(ivCoverPreview, b.getCoverUrl());
    }

    // ---------------------------------------------------------------- book data APIs
    // 1) Google Books (needs GOOGLE_BOOKS_API_KEY in local.properties)
    // 2) Open Library (free, no key): used automatically when there is no key,
    //    or when Google Books fails or finds nothing.

    private void searchGoogleBooks() {
        String input = text(etApiSearch);
        if (input.isEmpty()) {
            toast("Type an ISBN or a title first");
            return;
        }
        // 10 or 13 digits = ISBN search, otherwise a general keyword search
        String isbn = BookDataUtils.normalizeIsbn(input);
        if (isbn != null && !BookDataUtils.hasValidCheckDigit(isbn)) {
            toast("This ISBN's check digit is wrong. Please check for a typo.");
            return;
        }

        setApiLoading(true);
        String apiKey = BuildConfig.GOOGLE_BOOKS_API_KEY.trim();
        if (apiKey.isEmpty()) {
            // Without a key Google Books always answers HTTP 429, so go straight to Open Library
            searchOpenLibrary(input, isbn);
            return;
        }

        String query = isbn != null ? "isbn:" + isbn : input;
        ApiClient.getGoogleBooksApi().searchVolumes(query, 10, apiKey).enqueue(new Callback<GoogleBooksResponse>() {
            @Override
            public void onResponse(@NonNull Call<GoogleBooksResponse> call,
                                   @NonNull Response<GoogleBooksResponse> response) {
                if (isFinishing()) return;
                GoogleBooksResponse body = response.body();
                if (response.isSuccessful() && body != null && body.items != null && !body.items.isEmpty()) {
                    setApiLoading(false);
                    showResults(body.items, "Google Books", isbn != null);
                } else {
                    // Error (quota, bad key) or no results: try Open Library instead
                    searchOpenLibrary(input, isbn);
                }
            }

            @Override
            public void onFailure(@NonNull Call<GoogleBooksResponse> call, @NonNull Throwable t) {
                if (!isFinishing()) searchOpenLibrary(input, isbn);
            }
        });
    }

    private void searchOpenLibrary(String input, String isbn) {
        OpenLibraryApi api = ApiClient.getOpenLibraryApi();
        Call<OpenLibraryResponse> call = isbn != null
                ? api.search(null, isbn, 10)
                : api.search(input, null, 10);
        call.enqueue(new Callback<OpenLibraryResponse>() {
            @Override
            public void onResponse(@NonNull Call<OpenLibraryResponse> call,
                                   @NonNull Response<OpenLibraryResponse> response) {
                if (isFinishing()) return;
                setApiLoading(false);
                OpenLibraryResponse body = response.body();
                if (!response.isSuccessful() || body == null) {
                    showApiError("The book search service returned an error (HTTP " + response.code() + ").");
                    return;
                }
                List<GoogleBooksResponse.Item> items = body.toGoogleItems(isbn);
                if (items.isEmpty()) {
                    toast("No books found for \"" + input + "\"");
                    return;
                }
                // An ISBN names one book: use the best match instead of listing translations
                if (isbn != null) applyItem(items.get(0), "Open Library", true);
                else showResults(items, "Open Library", false);
            }

            @Override
            public void onFailure(@NonNull Call<OpenLibraryResponse> call, @NonNull Throwable t) {
                if (isFinishing()) return;
                setApiLoading(false);
                showApiError("No internet connection, or the book search service is unreachable.\n\n"
                        + "Check the connection and try again.");
            }
        });
    }

    private void setApiLoading(boolean loading) {
        progressApi.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnApiSearch.setEnabled(!loading);
    }

    /** Explains a search error; the admin can still fill the form by hand. */
    private void showApiError(String message) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Book search unavailable")
                .setMessage(message + "\n\nYou can still type the book details manually.")
                .setPositiveButton("OK", null)
                .show();
    }

    /** One result fills the form directly; several open a picker. */
    private void showResults(List<GoogleBooksResponse.Item> items, String source, boolean byIsbn) {
        if (items.size() == 1) {
            applyItem(items.get(0), source, byIsbn);
            return;
        }
        String[] labels = new String[items.size()];
        for (int i = 0; i < items.size(); i++) {
            GoogleBooksResponse.VolumeInfo v = items.get(i).volumeInfo;
            if (v == null) {
                labels[i] = "(no data)";
                continue;
            }
            String author = v.getAuthorsText();
            labels[i] = v.title + (author.isEmpty() ? "" : " — " + author)
                    + (v.getYear().isEmpty() ? "" : " (" + v.getYear() + ")");
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Select a book (" + source + ")")
                .setItems(labels, (d, which) -> applyItem(items.get(which), source, byIsbn))
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Auto-fills the form from one search result.
     * @param byIsbn true when the admin searched an ISBN, so that edition's own title may replace the work title
     */
    private void applyItem(GoogleBooksResponse.Item item, String source, boolean byIsbn) {
        GoogleBooksResponse.VolumeInfo v = item.volumeInfo;
        if (v == null) return;
        String title = v.title == null ? "" : v.title;
        if (v.subtitle != null && !v.subtitle.isEmpty()) title += ": " + v.subtitle;
        etTitle.setText(title);
        etAuthor.setText(v.getAuthorsText());
        etPublisher.setText(v.publisher);
        etYear.setText(v.getYear());
        etIsbn.setText(v.getIsbn());
        etDescription.setText(v.description);
        etCoverUrl.setText(v.getCoverUrl()); // the TextWatcher loads the cover preview
        if (v.categories != null && !v.categories.isEmpty()) {
            selectCategory(BookDataUtils.mapCategory(v.categories.get(0)));
        }
        // Open Library search results have no synopsis and mix publishers of all editions:
        // load the synopsis from the work page and the publisher from this ISBN's edition
        if (item.id != null && item.id.startsWith("/works/")) {
            loadOpenLibraryDescription(item.id.substring(1));
            if (!v.getIsbn().isEmpty()) loadOpenLibraryEdition(v.getIsbn(), byIsbn);
        }
        toast("Form filled from " + source + ". Check it, then save.");
    }

    /**
     * Search results mix the publishers of all editions and show the work's original title.
     * The edition of this ISBN has the right publisher, year, cover and (for ISBN searches) title.
     */
    private void loadOpenLibraryEdition(String isbn, boolean useEditionTitle) {
        ApiClient.getOpenLibraryApi().getEdition(isbn).enqueue(new Callback<OpenLibraryResponse.Edition>() {
            @Override
            public void onResponse(@NonNull Call<OpenLibraryResponse.Edition> call,
                                   @NonNull Response<OpenLibraryResponse.Edition> response) {
                OpenLibraryResponse.Edition edition = response.body();
                if (isFinishing() || edition == null) return;
                if (!edition.getPublisher().isEmpty()) etPublisher.setText(edition.getPublisher());
                if (!edition.getYear().isEmpty()) etYear.setText(edition.getYear());
                if (useEditionTitle) {
                    if (!edition.getFullTitle().isEmpty()) etTitle.setText(edition.getFullTitle());
                    if (!edition.getCoverUrl().isEmpty()) etCoverUrl.setText(edition.getCoverUrl());
                }
            }

            @Override
            public void onFailure(@NonNull Call<OpenLibraryResponse.Edition> call, @NonNull Throwable t) {
                // Keep the publisher from the search result
            }
        });
    }

    private void loadOpenLibraryDescription(String workKey) {
        ApiClient.getOpenLibraryApi().getWork(workKey).enqueue(new Callback<OpenLibraryResponse.Work>() {
            @Override
            public void onResponse(@NonNull Call<OpenLibraryResponse.Work> call,
                                   @NonNull Response<OpenLibraryResponse.Work> response) {
                OpenLibraryResponse.Work work = response.body();
                if (isFinishing() || work == null) return;
                String description = work.getDescription().trim();
                if (!description.isEmpty() && text(etDescription).isEmpty()) {
                    etDescription.setText(description);
                }
            }

            @Override
            public void onFailure(@NonNull Call<OpenLibraryResponse.Work> call, @NonNull Throwable t) {
                // The synopsis is optional; the admin can type one
            }
        });
    }

    private void selectCategory(String category) {
        for (int i = 0; i < categories.length; i++) {
            if (categories[i].equals(category)) {
                spinnerCategory.setSelection(i);
                return;
            }
        }
    }

    // ---------------------------------------------------------------- save

    private void save() {
        tilTitle.setError(null);
        tilAuthor.setError(null);
        tilIsbn.setError(null);
        tilStock.setError(null);

        String title = text(etTitle);
        String author = text(etAuthor);
        String isbn = text(etIsbn);
        int total = parseInt(text(etStock));

        boolean valid = true;
        if (title.isEmpty()) { tilTitle.setError("Title is required"); valid = false; }
        if (author.isEmpty()) { tilAuthor.setError("Author is required"); valid = false; }
        if (!isbn.isEmpty() && isbn.length() != 10 && isbn.length() != 13) {
            tilIsbn.setError("ISBN must be 10 or 13 digits");
            valid = false;
        }
        if (total < 1 || total > Constants.MAX_STOCK) {
            tilStock.setError("1-" + Constants.MAX_STOCK);
            valid = false;
        }

        // When editing, keep the number of borrowed copies consistent
        int available = total;
        if (editingBook != null && valid) {
            int borrowed = editingBook.getTotalStock() - editingBook.getAvailableStock();
            available = total - borrowed;
            if (available < 0) {
                tilStock.setError("Min " + borrowed);
                toast(borrowed + " copies are borrowed, total stock cannot be lower");
                valid = false;
            }
        }
        if (!valid) return;

        Book book = editingBook != null ? editingBook : new Book();
        book.setTitle(title);
        book.setAuthor(author);
        book.setPublisher(text(etPublisher));
        book.setPublishedDate(text(etYear));
        book.setIsbn(isbn);
        book.setCoverUrl(text(etCoverUrl));
        book.setDescription(text(etDescription));
        book.setCategory(spinnerCategory.getSelectedItem().toString());
        book.setTotalStock(total);
        book.setAvailableStock(available);

        setLoading(true);
        if (editingBook == null && !isbn.isEmpty()) {
            // Avoid adding the same ISBN twice
            db.collection(Constants.COL_BOOKS).whereEqualTo("isbn", isbn).limit(1).get()
                    .addOnSuccessListener(snapshot -> {
                        if (!snapshot.isEmpty()) {
                            setLoading(false);
                            tilIsbn.setError("A book with this ISBN already exists");
                            return;
                        }
                        writeBook(book);
                    })
                    .addOnFailureListener(e -> {
                        setLoading(false);
                        toast("Failed: " + errorMessage(e));
                    });
        } else {
            writeBook(book);
        }
    }

    private void writeBook(Book book) {
        DocumentReference ref;
        if (editingBook == null) {
            ref = db.collection(Constants.COL_BOOKS).document();
            book.setBookId(ref.getId());
            book.setCreatedAt(new Date());
        } else {
            ref = db.collection(Constants.COL_BOOKS).document(book.getBookId());
            if (book.getCreatedAt() == null) book.setCreatedAt(new Date());
        }
        ref.set(book)
                .addOnSuccessListener(unused -> {
                    toast(editingBook == null ? "Book added to the catalog" : "Book updated");
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast("Failed: " + errorMessage(e));
                });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!loading);
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    /** TextWatcher that only cares about "text changed". */
    private static class SimpleWatcher implements TextWatcher {
        private final Runnable onChange;

        SimpleWatcher(Runnable onChange) {
            this.onChange = onChange;
        }

        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
        @Override public void afterTextChanged(Editable s) { onChange.run(); }
    }
}
