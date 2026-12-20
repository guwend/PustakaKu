package com.example.finalexam2026.ui.member;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.model.BorrowRecord;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.DateUtils;
import com.example.finalexam2026.util.ImageUtils;
import com.example.finalexam2026.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Date;

/**
 * The borrowing form (university requirement). Components:
 *  TextInputEditText (Member ID, Notes), password TextInputEditText with toggle,
 *  Spinner (pickup location), SeekBar (1-14 days), CheckBox (rules), MaterialButton (submit).
 * On submit: validate -> re-check password with Firebase Auth -> check stock and duplicates
 * -> save borrowings/{borrowId} with status "Pending".
 */
public class BorrowRequestActivity extends BaseActivity {

    private static final int MAX_ACTIVE_BORROWINGS = 3;

    private Book book;
    private SessionManager session;

    private TextInputLayout tilMemberId, tilPassword;
    private TextInputEditText etMemberId, etNotes, etPassword;
    private Spinner spinnerPickup;
    private SeekBar seekBarDuration;
    private TextView tvDuration, tvReturnDate;
    private MaterialCheckBox cbAgree;
    private MaterialButton btnSubmit;
    private ProgressBar progressBar;

    private int durationDays = Constants.DEFAULT_BORROW_DAYS;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_borrow_request);
        setupToolbar("Borrow Request", true);
        session = new SessionManager(this);

        // Book passed with the Intent from BookDetailActivity
        book = (Book) getIntent().getSerializableExtra(Constants.EXTRA_BOOK);
        if (book == null) {
            toast("No book selected");
            finish();
            return;
        }

        bindViews();
        showBookSummary();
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
        cbAgree = findViewById(R.id.cbAgree);
        btnSubmit = findViewById(R.id.btnSubmit);
        progressBar = findViewById(R.id.progressBar);
    }

    private void showBookSummary() {
        ImageView ivCover = findViewById(R.id.ivCover);
        ImageUtils.loadCover(ivCover, book.getCoverUrl());
        ((TextView) findViewById(R.id.tvBookTitle)).setText(book.getTitle());
        ((TextView) findViewById(R.id.tvBookAuthor)).setText(book.getAuthor());
        ((TextView) findViewById(R.id.tvBookStock)).setText(book.getAvailableStock() + " copies available");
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

    /** Step 2: no duplicate request for the same book, and max 3 active loans. */
    private void checkActiveBorrowings(String uid) {
        db.collection(Constants.COL_BORROWINGS)
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    int active = 0;
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String status = doc.getString("status");
                        boolean isActive = Constants.STATUS_PENDING.equals(status)
                                || Constants.STATUS_APPROVED.equals(status);
                        if (!isActive) continue;
                        active++;
                        if (book.getBookId().equals(doc.getString("bookId"))) {
                            setLoading(false);
                            showInfoDialog("Already requested",
                                    "You already have an active request or loan for this book.");
                            return;
                        }
                    }
                    if (active >= MAX_ACTIVE_BORROWINGS) {
                        setLoading(false);
                        showInfoDialog("Borrowing limit reached",
                                "You can have at most " + MAX_ACTIVE_BORROWINGS
                                        + " active borrowings. Return a book first.");
                        return;
                    }
                    checkStockAndSave(uid);
                })
                .addOnFailureListener(this::onError);
    }

    /** Step 3: make sure a copy is still available, then save the request. */
    private void checkStockAndSave(String uid) {
        db.collection(Constants.COL_BOOKS).document(book.getBookId()).get()
                .addOnSuccessListener(doc -> {
                    Long available = doc.getLong("availableStock");
                    if (available == null || available <= 0) {
                        setLoading(false);
                        showInfoDialog("Out of stock", "Sorry, all copies of this book were just borrowed.");
                        return;
                    }
                    saveRequest(uid);
                })
                .addOnFailureListener(this::onError);
    }

    private void saveRequest(String uid) {
        DocumentReference ref = db.collection(Constants.COL_BORROWINGS).document();
        Date now = new Date();

        BorrowRecord record = new BorrowRecord();
        record.setBorrowId(ref.getId());
        record.setUserId(uid);
        record.setUserName(session.getName());
        record.setMemberId(session.getMemberId());
        record.setBookId(book.getBookId());
        record.setBookTitle(book.getTitle());
        record.setCoverUrl(book.getCoverUrl());
        record.setPickupLocation(spinnerPickup.getSelectedItem().toString());
        record.setNotes(text(etNotes));
        record.setDurationDays(durationDays);
        record.setBorrowDate(now);
        record.setExpectedReturnDate(DateUtils.addDays(now, durationDays));
        record.setReturnDate(null);
        record.setStatus(Constants.STATUS_PENDING);

        ref.set(record)
                .addOnSuccessListener(unused -> {
                    setLoading(false);
                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Request submitted")
                            .setMessage("Your request for \"" + book.getTitle() + "\" is waiting for librarian approval.\n\n"
                                    + "Pickup: " + record.getPickupLocation() + "\n"
                                    + "Duration: " + durationDays + " days")
                            .setCancelable(false)
                            .setPositiveButton("View My Borrowings", (d, w) -> openMyBorrowings())
                            .show();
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
