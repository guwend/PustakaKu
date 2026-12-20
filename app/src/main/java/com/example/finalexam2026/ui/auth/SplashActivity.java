package com.example.finalexam2026.ui.auth;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.User;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.NavHelper;
import com.example.finalexam2026.util.SessionManager;
import com.google.firebase.auth.FirebaseUser;

/**
 * First screen. Shows the logo, then:
 *  - no Firebase session      -> LoginActivity
 *  - logged in                -> reads users/{uid}.role and opens the Admin or Member hub.
 */
public class SplashActivity extends BaseActivity {

    private static final long SPLASH_DELAY_MS = 1200;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        new Handler(Looper.getMainLooper()).postDelayed(this::checkSession, SPLASH_DELAY_MS);
    }

    private void checkSession() {
        FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser == null) {
            NavHelper.goToLogin(this);
            return;
        }
        SessionManager session = new SessionManager(this);
        db.collection(Constants.COL_USERS).document(firebaseUser.getUid()).get()
                .addOnSuccessListener(doc -> {
                    User user = doc.toObject(User.class);
                    if (user == null) {
                        // Auth account without a profile: sign out and log in again
                        auth.signOut();
                        session.clear();
                        NavHelper.goToLogin(this);
                        return;
                    }
                    session.saveUser(user);
                    NavHelper.goToHome(this, user.getRole());
                })
                .addOnFailureListener(e -> {
                    // Offline: fall back to the role cached in SharedPreferences
                    if (session.hasCachedUser()) {
                        NavHelper.goToHome(this, session.getRole());
                    } else {
                        toast("Cannot reach server: " + errorMessage(e));
                        NavHelper.goToLogin(this);
                    }
                });
    }
}
