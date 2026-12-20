package com.example.finalexam2026.ui.auth;

import android.content.Intent;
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
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;

import java.util.Date;

/**
 * One login form for both admins and members.
 * After Firebase Auth succeeds, the role in users/{uid} decides which hub opens.
 */
public class LoginActivity extends BaseActivity {

    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);

        btnLogin.setOnClickListener(v -> attemptLogin());
        findViewById(R.id.tvRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        findViewById(R.id.tvForgotPassword).setOnClickListener(v -> sendResetEmail());
    }

    private void attemptLogin() {
        String email = text(etEmail);
        String password = text(etPassword);
        tilEmail.setError(null);
        tilPassword.setError(null);

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            tilPassword.setError("Enter your password");
            return;
        }

        setLoading(true);
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> loadProfile(result.getUser()))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast("Login failed: " + errorMessage(e));
                });
    }

    /** Reads users/{uid} to know the role, then opens the matching hub. */
    private void loadProfile(FirebaseUser firebaseUser) {
        db.collection(Constants.COL_USERS).document(firebaseUser.getUid()).get()
                .addOnSuccessListener(doc -> {
                    User user = doc.toObject(User.class);
                    if (user == null) {
                        createMissingProfile(firebaseUser);
                        return;
                    }
                    openHome(user);
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast("Could not load profile: " + errorMessage(e));
                });
    }

    /** Safety net: an Auth account without a Firestore profile becomes a member. */
    private void createMissingProfile(FirebaseUser firebaseUser) {
        String email = firebaseUser.getEmail();
        String name = email != null && email.contains("@") ? email.substring(0, email.indexOf('@')) : "Member";
        User user = new User(firebaseUser.getUid(), name, email, Constants.ROLE_MEMBER,
                RegisterActivity.generateMemberId(), new Date());
        db.collection(Constants.COL_USERS).document(user.getUid()).set(user)
                .addOnSuccessListener(unused -> openHome(user))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast("Could not create profile: " + errorMessage(e));
                });
    }

    private void openHome(User user) {
        new SessionManager(this).saveUser(user);
        toast("Welcome, " + user.getName());
        NavHelper.goToHome(this, user.getRole());
    }

    private void sendResetEmail() {
        String email = text(etEmail);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Type your email first, then tap Forgot password");
            return;
        }
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> toast("Password reset link sent to " + email))
                .addOnFailureListener(e -> toast("Failed: " + errorMessage(e)));
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
    }

    private static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
