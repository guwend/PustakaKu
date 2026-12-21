package com.example.finalexam2026.ui.member;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.adapter.SelectedBookAdapter;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.model.BorrowRecord;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.BorrowCartManager;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.DateUtils;
import com.example.finalexam2026.util.SessionManager;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The borrowing form (university requirement). Components:
 *  TextInputEditText (Member ID, Notes), password TextInputEditText with toggle,
 *  Spinner (pickup location), SeekBar (1-14 days), CheckBox (rules), MaterialButton (submit).
 *
 * One form can request several books at once: the catalog passes the selected books
 * (EXTRA_BOOKS), BookDetailActivity passes a single book (EXTRA_BOOK).
 * On submit: validate -> re-check password with Firebase Auth -> check duplicates,
 * the active-loan limit and stock -> save one borrowings/{borrowId} per book with
 * status "Pending" in a single WriteBatch (all requests are saved, or none).
 */
public class BorrowRequestActivity extends BaseActivity {

    private final List<Book> books = new ArrayList<>();
    private boolean fromCart;
    private SessionManager session;
    private SelectedBookAdapter selectedAdapter;

    private TextInputLayout tilMemberId, tilPassword;
    private TextInputEditText etMemberId, etNotes, etPassword;
    private Spinner spinnerPickup;
    private SeekBar seekBarDuration;
    private TextView tvDuration, tvReturnDate, tvSelectedHeader;
    private MaterialCheckBox cbAgree;
    private MaterialButton btnSubmit;
    private ProgressBar progressBar;

    private int durationDays = Constants.DEFAULT_BORROW_DAYS;

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_borrow_request);
        setupToolbar("Borrow Request", true);
        session = new SessionManager(this);

        // Books passed with the Intent: a list from the catalog, or one book from BookDetailActivity
        ArrayList<Book> passed = (ArrayList<Book>) getIntent().getSerializableExtra(Constants.EXTRA_BOOKS);
        if (passed != null) {
            books.addAll(passed);
        } else {
            Book single = (Book) getIntent().getSerializableExtra(Constants.EXTRA_BOOK);
            if (single != null) books.add(single);
        }
        fromCart = getIntent().getBooleanExtra(Constants.EXTRA_FROM_CART, false);
        if (books.isEmpty()) {
            toast("No book selected");
            finish();
            return;
        }

        bindViews();
        setupSelectedBooks();
        setupSpinner();
        setupSeekBar();

        etMemberId.setText(session.getMemberId());
        btnSubmit.setOnClickListener(v -> submit());
    }

    private void bindViews() {
        tilMemberId = findViewById(R.id.tilMemberId);
        tilPassword = findViewById(R.id.tilPassword);
        etMemberId = findViewById(R.id.etMemberId);
        etNotes = findViewById(R.id.etNotes);
        etPassword = findViewById(R.id.etPassword);
        spinnerPickup = findViewById(R.id.spinnerPickup);
        seekBarDuration = findViewById(R.id.seekBarDuration);
        tvDuration = findViewById(R.id.tvDuration);
        tvReturnDate = findViewById(R.id.tvReturnDate);
        tvSelectedHeader = findViewById(R.id.tvSelectedHeader);
        cbAgree = findViewById(R.id.cbAgree);
        btnSubmit = findViewById(R.id.btnSubmit);
        progressBar = findViewById(R.id.progressBar);
    }

    // ---------------------------------------------------------------- selected books

    private void setupSelectedBooks() {
        RecyclerView rv = findViewById(R.id.rvSelectedBooks);
        rv.setLayoutManager(new LinearLayoutManager(this));
        selectedAdapter = new SelectedBookAdapter(books, this::removeBook);
        rv.setAdapter(selectedAdapter);
        updateSelectedHeader();
    }

    /** "X" on a row: drop the book (also from the catalog selection). No books left -> close. */
    private void removeBook(Book book) {
        int index = books.indexOf(book);
        if (index < 0) return;
        books.remove(index);
        selectedAdapter.notifyItemRemoved(index);
        if (fromCart) BorrowCartManager.getInstance().remove(book.getBookId());
        updateSelectedHeader();
        if (books.isEmpty()) {
            toast("No books left in this request");
            finish();
        }
    }

    private void updateSelectedHeader() {
        int n = books.size();
        tvSelectedHeader.setText("Selected Books (" + n + ")");
        btnSubmit.setText(n > 1 ? "Submit Request (" + n + " books)" : "Submit Request");
    }

    /** Spinner filled from the string-array "pickup_locations". */
    private void setupSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.pickup_locations, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPickup.setAdapter(adapter);
    }

    /**
     * SeekBar progress 0..13 is mapped to 1..14 days
     * (SeekBar.setMin needs API 26, our minSdk is 24).
     */
    private void setupSeekBar() {
        seekBarDuration.setMax(Constants.MAX_BORROW_DAYS - Constants.MIN_BORROW_DAYS);
        seekBarDuration.setProgress(Constants.DEFAULT_BORROW_DAYS - Constants.MIN_BORROW_DAYS);
        updateDurationLabels();
        seekBarDuration.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                durationDays = progress + Constants.MIN_BORROW_DAYS;
                updateDurationLabels();
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
    }

    private void updateDurationLabels() {
        tvDuration.setText(durationDays + (durationDays == 1 ? " day" : " days"));
        Date returnDate = DateUtils.addDays(new Date(), durationDays);
        tvReturnDate.setText("Expected return date: " + DateUtils.format(returnDate));
    }

    // ---------------------------------------------------------------- submit flow

    private void submit() {
        tilMemberId.setError(null);
        tilPassword.setError(null);

        String memberId = text(etMemberId).toUpperCase();
        String password = text(etPassword);

        if (TextUtils.isEmpty(memberId)) {
            tilMemberId.setError("Member ID is required");
            return;
        }
        if (!memberId.equalsIgnoreCase(session.getMemberId())) {
            tilMemberId.setError("This is not your Member ID (" + session.getMemberId() + ")");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            tilPassword.setError("Enter your password to confirm");
            return;
        }
        if (!cbAgree.isChecked()) {
            toast("Please agree to the borrowing rules");
            return;
        }

        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            toast("Session expired, please log in again");
            return;
        }

        setLoading(true);
        // Step 1: confirm the password with Firebase Authentication
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), password);
        user.reauthenticate(credential)
                .addOnSuccessListener(unused -> checkActiveBorrowings(user.getUid()))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    tilPassword.setError("Wrong password");
                });
    }

    /**
     * Step 2: none of the books may already be requested or on loan, and the active
     * loans plus this request must stay within MAX_ACTIVE_BORROWINGS.
     */
    private void checkActiveBorrowings(String uid) {
        db.collection(Constants.COL_BORROWINGS)
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    int active = 0;
                    Set<String> activeBookIds = new HashSet<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String status = doc.getString("status");
                        if (Constants.STATUS_PENDING.equals(status) || Constants.STATUS_APPROVED.equals(status)) {
                            active++;
                            activeBookIds.add(doc.getString("bookId"));
                        }
                    }

                    List<Book> duplicates = new ArrayList<>();
                    for (Book b : books) if (activeBookIds.contains(b.getBookId())) duplicates.add(b);
                    if (!duplicates.isEmpty()) {
                        setLoading(false);
                        showRemoveDialog("Already requested",
                                "You already have an active request or loan for:", duplicates);
                        return;
                    }

                    int max = Constants.MAX_ACTIVE_BORROWINGS;
                    if (active + books.size() > max) {
                        setLoading(false);
                        int left = Math.max(0, max - active);
                        showInfoDialog("Borrowing limit reached",
                                "You can have at most " + max + " active borrowings and you already have "
                                        + active + ".\n\n" + (left == 0
                                        ? "Return a book first."
                                        : "Remove books from the list so at most " + left
                                        + (left == 1 ? " book remains." : " books remain.")));
                        return;
                    }
                    checkStockAndSave(uid);
                })
                .addOnFailureListener(this::onError);
    }

    /** Step 3: read every selected book again and make sure a copy is still available. */
    private void checkStockAndSave(String uid) {
        List<Task<DocumentSnapshot>> reads = new ArrayList<>();
        for (Book b : books) reads.add(db.collection(Constants.COL_BOOKS).document(b.getBookId()).get());

        Tasks.whenAllSuccess(reads)
                .addOnSuccessListener(results -> {
                    List<Book> unavailable = new ArrayList<>();
                    for (int i = 0; i < books.size(); i++) {
                        DocumentSnapshot doc = (DocumentSnapshot) results.get(i);
                        Long available = doc.getLong("availableStock");
                        Book b = books.get(i);
                        if (available != null) b.setAvailableStock(available.intValue());
                        if (!doc.exists() || available == null || available <= 0) unavailable.add(b);
                    }
                    selectedAdapter.notifyItemRangeChanged(0, books.size()); // show fresh stock
                    if (!unavailable.isEmpty()) {
                        setLoading(false);
                        showRemoveDialog("Out of stock",
                                "Sorry, all copies of these books were just borrowed:", unavailable);
                        return;
                    }
                    saveRequests(uid);
                })
                .addOnFailureListener(this::onError);
    }

    /**
     * Step 4: one borrowings document per book, all with the same form data and groupId.
     * A WriteBatch commits them atomically: either every request is saved or none is.
     */
    private void saveRequests(String uid) {
        CollectionReference borrowings = db.collection(Constants.COL_BORROWINGS);
        String groupId = borrowings.document().getId();
        String pickup = spinnerPickup.getSelectedItem().toString();
        String notes = text(etNotes);
        Date now = new Date();
        Date expectedReturn = DateUtils.addDays(now, durationDays);

        WriteBatch batch = db.batch();
        List<String> bookIds = new ArrayList<>();
        for (Book b : books) {
            DocumentReference ref = borrowings.document();
            BorrowRecord record = new BorrowRecord();
            record.setBorrowId(ref.getId());
            record.setGroupId(groupId);
            record.setUserId(uid);
            record.setUserName(session.getName());
            record.setMemberId(session.getMemberId());
            record.setBookId(b.getBookId());
            record.setBookTitle(b.getTitle());
            record.setCoverUrl(b.getCoverUrl());
            record.setPickupLocation(pickup);
            record.setNotes(notes);
            record.setDurationDays(durationDays);
            record.setBorrowDate(now);
            record.setExpectedReturnDate(expectedReturn);
            record.setReturnDate(null);
            record.setStatus(Constants.STATUS_PENDING);
            batch.set(ref, record);
            bookIds.add(b.getBookId());
        }

        int count = bookIds.size();
        batch.commit()
                .addOnSuccessListener(unused -> {
                    setLoading(false);
                    BorrowCartManager.getInstance().removeAll(bookIds);
                    toast(count == 1 ? "Borrowing request submitted!"
                            : count + " borrowing requests submitted!");
                    openMyBorrowings();
                })
                .addOnFailureListener(this::onError);
    }

    private void openMyBorrowings() {
        Intent home = new Intent(this, MemberHomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        Intent list = new Intent(this, MyBorrowingsActivity.class);
        startActivities(new Intent[]{home, list});
        finish();
    }

    private void onError(Exception e) {
        setLoading(false);
        toast("Failed: " + errorMessage(e));
    }

    /** Lists the problem books and offers to drop them, so the rest can be submitted. */
    private void showRemoveDialog(String title, String intro, List<Book> problemBooks) {
        StringBuilder msg = new StringBuilder(intro).append("\n");
        for (Book b : problemBooks) msg.append("\n\u2022 ").append(b.getTitle());
        boolean all = problemBooks.size() == books.size();
        msg.append("\n\n").append(all
                ? "Remove them to go back to the catalog."
                : "Remove them from this request, then submit again.");
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(msg.toString())
                .setNegativeButton("Cancel", null)
                .setPositiveButton(problemBooks.size() == 1 ? "Remove book" : "Remove books", (d, w) -> {
                    for (Book b : new ArrayList<>(problemBooks)) removeBook(b);
                })
                .show();
    }

    private void showInfoDialog(String title, String message) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!loading);
    }

    private static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
