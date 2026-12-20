package com.example.finalexam2026.ui;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.finalexam2026.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Parent of every screen. It:
 *  - enables edge-to-edge and pads the layout so nothing hides under the system bars
 *    (the navy app bar, id "appBar", is extended under the status bar),
 *  - gives quick access to FirebaseAuth / Firestore,
 *  - offers small helpers (toolbar with back arrow, toast).
 */
public abstract class BaseActivity extends AppCompatActivity {

    protected FirebaseAuth auth;
    protected FirebaseFirestore db;

    @Override
    public void setContentView(int layoutResID) {
        EdgeToEdge.enable(this);
        super.setContentView(layoutResID);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        applyInsets();
    }

    private void applyInsets() {
        View root = ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        View appBar = findViewById(R.id.appBar);
        // White status bar icons on top of the navy app bar
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(appBar == null);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottom = Math.max(bars.bottom, ime.bottom);
            if (appBar != null) {
                appBar.setPadding(0, bars.top, 0, 0);
                v.setPadding(bars.left, 0, bars.right, bottom);
            } else {
                v.setPadding(bars.left, bars.top, bars.right, bottom);
            }
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** Sets the toolbar title and, if requested, a back arrow that closes the screen. */
    protected MaterialToolbar setupToolbar(String title, boolean showBack) {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(title);
        if (showBack) {
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
            toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        }
        return toolbar;
    }

    protected void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    protected static String errorMessage(Exception e) {
        return e != null && e.getMessage() != null ? e.getMessage() : "Something went wrong";
    }
}
