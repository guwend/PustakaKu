package com.example.finalexam2026.ui.admin;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.finalexam2026.R;
import com.example.finalexam2026.api.ApiClient;
import com.example.finalexam2026.api.GoogleBooksResponse;
import com.example.finalexam2026.api.OpenLibraryResponse;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.BookDataUtils;
import com.example.finalexam2026.util.Constants;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Adds many books at once: the admin pastes a list of ISBNs, the app looks each one up
 * on Open Library (title, author, publisher, year, cover, synopsis, category) and saves it
 * to Firestore with the chosen number of copies. ISBNs already in the catalog are skipped.
 * Books are processed one after another so the progress bar and log stay readable.
 */
public class BulkImportActivity extends BaseActivity {

    /** Well-known books with complete Open Library data, across several categories. */
    private static final String[] SAMPLE_ISBNS = {
            "9781612680194", // Rich Dad Poor Dad
            "9780062315007", // The Alchemist
            "9780451524935", // 1984
            "9780061120084", // To Kill a Mockingbird
            "9780374533557", // Thinking, Fast and Slow
            "9780201633610", // Design Patterns
            "9780262033848", // Introduction to Algorithms
            "9780307887894", // The Lean Startup
            "9780553296983", // Anne Frank: The Diary of a Young Girl
            "9789799731234", // Bumi Manusia
            "9780132350884"  // Clean Code (usually already in the catalog: shows "skipped")
    };
    private static final int MAX_PER_IMPORT = 30;
    private static final int MIN_COPIES = 1;
    private static final int MAX_COPIES = 20;
    private static final int DEFAULT_COPIES = 3;

    private TextInputLayout tilIsbns;
    private TextInputEditText etIsbns;
    private TextView tvIsbnCount, tvCopies, tvResultTitle, tvProgress, tvLog;
    private SeekBar seekBarCopies;
    private MaterialButton btnSample, btnImport, btnDone;
    private View cardResult;
    private LinearProgressIndicator progressIndicator;
    private ScrollView scrollView;

    private final List<String> queue = new ArrayList<>();
    private final Set<String> catalogIsbn13 = new HashSet<>();
    private final SpannableStringBuilder log = new SpannableStringBuilder();
    private int index, added, skipped, failed, copies = DEFAULT_COPIES;
    private boolean running = false;
    private OnBackPressedCallback stopOnBack;

    private enum LineType { ADDED, SKIPPED, FAILED }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bulk_import);
        setupToolbar("Bulk Import", true);

        tilIsbns = findViewById(R.id.tilIsbns);
        etIsbns = findViewById(R.id.etIsbns);
        tvIsbnCount = findViewById(R.id.tvIsbnCount);
        tvCopies = findViewById(R.id.tvCopies);
        seekBarCopies = findViewById(R.id.seekBarCopies);
        btnSample = findViewById(R.id.btnSample);
        btnImport = findViewById(R.id.btnImport);
        btnDone = findViewById(R.id.btnDone);
        cardResult = findViewById(R.id.cardResult);
        tvResultTitle = findViewById(R.id.tvResultTitle);
        progressIndicator = findViewById(R.id.progressIndicator);
        tvProgress = findViewById(R.id.tvProgress);
        tvLog = findViewById(R.id.tvLog);
        scrollView = findViewById(R.id.scrollView);

        // SeekBar for copies per book (1-20). minSdk 24 has no setMin(), so progress 0 = 1 copy.
        seekBarCopies.setMax(MAX_COPIES - MIN_COPIES);
        seekBarCopies.setProgress(DEFAULT_COPIES - MIN_COPIES);
        showCopies();
        seekBarCopies.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                copies = progress + MIN_COPIES;
                showCopies();
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });

        etIsbns.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                tilIsbns.setError(null);
                showIsbnCount();
            }
        });
        showIsbnCount();

        btnSample.setOnClickListener(v -> etIsbns.setText(TextUtils.join("\n", SAMPLE_ISBNS)));
        btnImport.setOnClickListener(v -> startImport());
        btnDone.setOnClickListener(v -> finish());

        // While importing, Back asks before stopping (books already saved stay in the catalog)
        stopOnBack = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                new MaterialAlertDialogBuilder(BulkImportActivity.this)
                        .setTitle("Stop the import?")
                        .setMessage("Books that were already imported stay in the catalog.")
                        .setNegativeButton("Continue", null)
                        .setPositiveButton("Stop", (d, w) -> {
                            setRunning(false);
                            finish();
                        })
                        .show();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, stopOnBack);
    }

    @Override
    protected void onDestroy() {
        running = false; // stops the chain of callbacks
        super.onDestroy();
    }

    private void showCopies() {
        tvCopies.setText(copies + (copies == 1 ? " copy" : " copies"));
    }

    // ---------------------------------------------------------------- reading the list

    /** Valid ISBNs in input order without duplicates (key: ISBN-13), plus the invalid lines. */
    private Map<String, String> parseIsbns(List<String> invalidOut) {
        Map<String, String> valid = new LinkedHashMap<>(); // ISBN-13 -> ISBN as typed (cleaned)
        String raw = etIsbns.getText() == null ? "" : etIsbns.getText().toString();
        for (String token : raw.split("[\\n,;]+")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;
            String isbn = BookDataUtils.normalizeIsbn(trimmed);
            if (isbn == null || !BookDataUtils.hasValidCheckDigit(isbn)) {
                if (invalidOut != null) invalidOut.add(trimmed);
            } else {
                String key = BookDataUtils.toIsbn13(isbn);
                if (!valid.containsKey(key)) valid.put(key, isbn);
            }
        }
        return valid;
    }

    private void showIsbnCount() {
        List<String> invalid = new ArrayList<>();
        int count = parseIsbns(invalid).size();
        String text = count + (count == 1 ? " valid ISBN" : " valid ISBNs");
        if (!invalid.isEmpty()) text += " · " + invalid.size() + " invalid";
        tvIsbnCount.setText(text);
        tvIsbnCount.setTextColor(ContextCompat.getColor(this,
                invalid.isEmpty() ? R.color.text_secondary : R.color.error));
    }

    // ---------------------------------------------------------------- import flow

    private void startImport() {
        List<String> invalid = new ArrayList<>();
        Map<String, String> valid = parseIsbns(invalid);
        if (valid.isEmpty()) {
            tilIsbns.setError(invalid.isEmpty() ? "Enter at least one ISBN" : "No valid ISBN found");
            return;
        }
        if (valid.size() > MAX_PER_IMPORT) {
            tilIsbns.setError("At most " + MAX_PER_IMPORT + " ISBNs per import");
            return;
        }
        hideKeyboard();

        queue.clear();
        queue.addAll(valid.values());
        index = added = skipped = 0;
        failed = invalid.size();
        log.clear();
        for (String bad : invalid) {
            addLine(LineType.FAILED, bad, BookDataUtils.normalizeIsbn(bad) == null
                    ? "not an ISBN" : "wrong check digit (typo?)");
        }

        cardResult.setVisibility(View.VISIBLE);
        btnDone.setVisibility(View.GONE);
        tvResultTitle.setText("Importing…");
        progressIndicator.setMax(queue.size());
        progressIndicator.setProgressCompat(0, false);
        tvProgress.setText("Checking the catalog…");
        setRunning(true);
        scrollView.post(() -> scrollView.smoothScrollTo(0, cardResult.getTop()));

        // Load the ISBNs that are already in the catalog, so they are skipped
        db.collection(Constants.COL_BOOKS).get()
                .addOnSuccessListener(snapshot -> {
                    if (!running) return;
                    catalogIsbn13.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String isbn = BookDataUtils.normalizeIsbn(doc.getString("isbn"));
                        if (isbn != null) catalogIsbn13.add(BookDataUtils.toIsbn13(isbn));
                    }
                    processNext();
                })
                .addOnFailureListener(e -> {
                    setRunning(false);
                    tvResultTitle.setText("Import failed");
                    tvProgress.setText("Could not read the catalog: " + errorMessage(e));
                });
    }

    private void processNext() {
        if (!running) return;
        if (index >= queue.size()) {
            finishImport();
            return;
        }
        String isbn = queue.get(index);
        tvProgress.setText("Book " + (index + 1) + " of " + queue.size() + " · ISBN " + isbn);

        if (catalogIsbn13.contains(BookDataUtils.toIsbn13(isbn))) {
            skipped++;
            addLine(LineType.SKIPPED, isbn, "already in the catalog");
            advance();
            return;
        }

        ApiClient.getOpenLibraryApi().search(null, isbn, 5).enqueue(new Callback<OpenLibraryResponse>() {
            @Override
            public void onResponse(@NonNull Call<OpenLibraryResponse> call,
                                   @NonNull Response<OpenLibraryResponse> response) {
                if (!running) return;
                OpenLibraryResponse body = response.body();
                if (!response.isSuccessful() || body == null) {
                    fail(isbn, "search error (HTTP " + response.code() + ")");
                    return;
                }
                // Only accept a result that really lists this ISBN (no fuzzy matches)
                OpenLibraryResponse.Doc match = null;
                if (body.docs != null) {
                    for (OpenLibraryResponse.Doc d : body.docs) {
                        if (d != null && d.title != null && d.containsIsbn(isbn)) {
                            match = d;
                            break;
                        }
                    }
                }
                if (match == null) {
                    fail(isbn, "not found on Open Library");
                    return;
                }
                GoogleBooksResponse.Item item = match.toGoogleItem(isbn);
                Book book = buildBook(item.volumeInfo, isbn);
                String workKey = item.id != null && item.id.startsWith("/") ? item.id.substring(1) : null;
                // Edition (exact title, publisher, cover) -> synopsis -> save
                loadEdition(book, isbn, () -> loadDescription(book, workKey, () -> save(book, isbn)));
            }

            @Override
            public void onFailure(@NonNull Call<OpenLibraryResponse> call, @NonNull Throwable t) {
                if (running) fail(isbn, "network error");
            }
        });
    }

    private Book buildBook(GoogleBooksResponse.VolumeInfo v, String isbn) {
        Book book = new Book();
        String title = v.title == null ? "" : v.title;
        if (v.subtitle != null && !v.subtitle.isEmpty()) title += ": " + v.subtitle;
        book.setTitle(title);
        book.setAuthor(v.getAuthorsText());
        book.setPublisher(v.publisher == null ? "" : v.publisher);
        book.setPublishedDate(v.getYear());
        book.setIsbn(BookDataUtils.toIsbn13(isbn));
        book.setCoverUrl(v.getCoverUrl());
        book.setDescription("");
        book.setCategory(BookDataUtils.mapCategory(
                v.categories == null || v.categories.isEmpty() ? "" : v.categories.get(0)));
        book.setTotalStock(copies);
        book.setAvailableStock(copies);
        return book;
    }

    /** The edition of this exact ISBN has its own title, publisher, year and cover. */
    private void loadEdition(Book book, String isbn, Runnable next) {
        ApiClient.getOpenLibraryApi().getEdition(isbn).enqueue(new Callback<OpenLibraryResponse.Edition>() {
            @Override
            public void onResponse(@NonNull Call<OpenLibraryResponse.Edition> call,
                                   @NonNull Response<OpenLibraryResponse.Edition> response) {
                OpenLibraryResponse.Edition e = response.body();
                if (e != null) {
                    if (!e.getFullTitle().isEmpty()) book.setTitle(e.getFullTitle());
                    if (!e.getPublisher().isEmpty()) book.setPublisher(e.getPublisher());
                    if (!e.getYear().isEmpty()) book.setPublishedDate(e.getYear());
                    if (!e.getCoverUrl().isEmpty()) book.setCoverUrl(e.getCoverUrl());
                }
                if (running) next.run();
            }

            @Override
            public void onFailure(@NonNull Call<OpenLibraryResponse.Edition> call, @NonNull Throwable t) {
                if (running) next.run(); // keep the data from the search result
            }
        });
    }

    private void loadDescription(Book book, String workKey, Runnable next) {
        if (workKey == null) {
            next.run();
            return;
        }
        ApiClient.getOpenLibraryApi().getWork(workKey).enqueue(new Callback<OpenLibraryResponse.Work>() {
            @Override
            public void onResponse(@NonNull Call<OpenLibraryResponse.Work> call,
                                   @NonNull Response<OpenLibraryResponse.Work> response) {
                OpenLibraryResponse.Work work = response.body();
                if (work != null) book.setDescription(work.getDescription().trim());
                if (running) next.run();
            }

            @Override
            public void onFailure(@NonNull Call<OpenLibraryResponse.Work> call, @NonNull Throwable t) {
                if (running) next.run(); // the synopsis is optional
            }
        });
    }

    private void save(Book book, String isbn) {
        if (book.getTitle() == null || book.getTitle().trim().isEmpty()) {
            fail(isbn, "Open Library has no title for it");
            return;
        }
        if (book.getAuthor() == null || book.getAuthor().trim().isEmpty()) book.setAuthor("Unknown author");

        DocumentReference ref = db.collection(Constants.COL_BOOKS).document();
        book.setBookId(ref.getId());
        book.setCreatedAt(new Date());
        ref.set(book)
                .addOnSuccessListener(unused -> {
                    added++;
                    catalogIsbn13.add(book.getIsbn());
                    addLine(LineType.ADDED, book.getTitle(), book.getCategory());
                    advance();
                })
                .addOnFailureListener(e -> {
                    if (running) fail(isbn, "could not save: " + errorMessage(e));
                });
    }

    private void fail(String isbn, String reason) {
        failed++;
        addLine(LineType.FAILED, isbn, reason);
        advance();
    }

    private void advance() {
        index++;
        progressIndicator.setProgressCompat(index, true);
        processNext();
    }

    private void finishImport() {
        setRunning(false);
        tvResultTitle.setText("Import finished");
        tvProgress.setText(added + " added · " + skipped + " skipped · " + failed + " failed");
        btnDone.setVisibility(View.VISIBLE);
        scrollView.post(() -> scrollView.smoothScrollTo(0, btnDone.getBottom()));
        toast(added + (added == 1 ? " book" : " books") + " added to the catalog");
    }

    private void setRunning(boolean value) {
        running = value;
        btnImport.setEnabled(!value);
        btnSample.setEnabled(!value);
        etIsbns.setEnabled(!value);
        seekBarCopies.setEnabled(!value);
        btnImport.setText(value ? "Importing…" : "Import all");
        stopOnBack.setEnabled(value);
    }

    // ---------------------------------------------------------------- result log

    /** Adds a colored line: "✓ Title — Category", "• ISBN — reason", "✗ ISBN — reason". */
    private void addLine(LineType type, String main, String detail) {
        String symbol;
        int color;
        switch (type) {
            case ADDED:
                symbol = "✓  ";
                color = R.color.success;
                break;
            case SKIPPED:
                symbol = "•  ";
                color = R.color.status_returned;
                break;
            default:
                symbol = "✗  ";
                color = R.color.error;
        }
        if (log.length() > 0) log.append("\n");
        int start = log.length();
        log.append(symbol);
        log.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, color)),
                start, log.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int mainStart = log.length();
        log.append(main);
        log.setSpan(new StyleSpan(android.graphics.Typeface.BOLD),
                mainStart, log.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int detailStart = log.length();
        log.append(" — ").append(detail);
        log.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.text_secondary)),
                detailStart, log.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvLog.setText(log);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
    }
}
