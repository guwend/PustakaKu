package com.example.finalexam2026.ui.auth;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.User;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.NavHelper;
import com.example.finalexam2026.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

/**
 * Public sign-up. Everyone who registers here becomes a "member";
 * there is deliberately no role selection (admins are promoted in the Firebase console).
 */
public class RegisterActivity extends BaseActivity {

    private TextInputLayout tilName, tilEmail, tilPassword, tilConfirmPassword;
    private TextInputEditText etName, etEmail, etPassword, etConfirmPassword;
    private MaterialCheckBox cbTerms;
    private MaterialButton btnRegister;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        setupToolbar("Register", true);

        tilName = findViewById(R.id.tilName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        cbTerms = findViewById(R.id.cbTerms);
        btnRegister = findViewById(R.id.btnRegister);
        progressBar = findViewById(R.id.progressBar);

        btnRegister.setOnClickListener(v -> attemptRegister());
        findViewById(R.id.tvLogin).setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String name = text(etName);
        String email = text(etEmail);
        String password = text(etPassword);
        String confirm = text(etConfirmPassword);

        tilName.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);
        tilConfirmPassword.setError(null);

        boolean valid = true;
        if (name.length() < 3) {
            tilName.setError("Enter your full name");
            valid = false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email");
            valid = false;
        }
        if (password.length() < 6) {
            tilPassword.setError("Password must be at least 6 characters");
            valid = false;
        }
        if (!password.equals(confirm)) {
            tilConfirmPassword.setError("Passwords do not match");
            valid = false;
        }
        if (!cbTerms.isChecked()) {
            toast("Please agree to the Terms first");
            valid = false;
        }
        if (!valid) return;

        setLoading(true);
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    String uid = result.getUser().getUid();
                    // role is always "member" for public registration
                    User user = new User(uid, name, email, Constants.ROLE_MEMBER, generateMemberId(), new Date());
                    db.collection(Constants.COL_USERS).document(uid).set(user)
                            .addOnSuccessListener(unused -> {
                                new SessionManager(this).saveUser(user);
                                toast("Account created. Your Member ID is " + user.getMemberId());
                                NavHelper.goToHome(this, Constants.ROLE_MEMBER);
                            })
                            .addOnFailureListener(e -> {
                                // Undo the Auth account, otherwise the email stays "already in use"
                                // while the user has no profile. The user can simply try again.
                                result.getUser().delete().addOnCompleteListener(t -> {
                                    auth.signOut();
                                    setLoading(false);
                                    toast("Could not save profile, please try again: " + errorMessage(e));
                                });
                            });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    if (e instanceof FirebaseAuthUserCollisionException) {
                        tilEmail.setError("This email is already registered. Please login instead.");
                    } else {
                        toast("Registration failed: " + errorMessage(e));
                    }
                });
    }

    /** Creates a readable member card number, e.g. PK2026-48213. */
    public static String generateMemberId() {
        int year = Calendar.getInstance().get(Calendar.YEAR);
        int number = 10000 + new Random().nextInt(90000);
        return String.format(Locale.US, "PK%d-%05d", year, number);
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!loading);
    }

    private static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
