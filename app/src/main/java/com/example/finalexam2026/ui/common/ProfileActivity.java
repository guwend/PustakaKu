package com.example.finalexam2026.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.User;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.ui.admin.AdminChatListActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.DateUtils;
import com.example.finalexam2026.util.NavHelper;
import com.example.finalexam2026.util.SessionManager;
import com.example.finalexam2026.util.UiUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseUser;

/**
 * Profile for both roles: account info, private chat, change password and logout.
 * Members get "Chat with Librarian" (their own chat room, with an unread count);
 * admins get "Member Messages" (the chat inbox).
 */
public class ProfileActivity extends BaseActivity {

    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        session = new SessionManager(this);

        // The bottom navigation matches the role of the logged-in user
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        if (session.isAdmin()) NavHelper.setupAdminNav(this, nav, R.id.nav_profile);
        else NavHelper.setupMemberNav(this, nav, R.id.nav_profile);

        bindProfile(session.getName(), session.getEmail(), session.getRole(), session.getMemberId(), null);
        loadProfile();

        MaterialButton btnChat = findViewById(R.id.btnChat);
        if (session.isAdmin()) {
            btnChat.setText("Member Messages");
            btnChat.setOnClickListener(v -> startActivity(new Intent(this, AdminChatListActivity.class)));
        } else {
            btnChat.setOnClickListener(v -> startActivity(new Intent(this, PrivateChatActivity.class)));
        }
        findViewById(R.id.btnChangePassword).setOnClickListener(v -> showChangePasswordDialog());
        findViewById(R.id.btnLogout).setOnClickListener(v -> confirmLogout());
    }

    /** Member: show how many librarian replies are unread (live; removed in onStop). */
    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || session.isAdmin()) return;
        MaterialButton btnChat = findViewById(R.id.btnChat);
        db.collection(Constants.COL_CHATS).document(user.getUid())
                .addSnapshotListener(this, (doc, e) -> {
                    Long unread = doc == null || e != null ? null : doc.getLong("unreadByMember");
                    btnChat.setText(unread != null && unread > 0
                            ? "Chat with Librarian (" + unread + " new)"
                            : "Chat with Librarian");
                });
    }

    private void loadProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;
        db.collection(Constants.COL_USERS).document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    User u = doc.toObject(User.class);
                    if (u == null) return;
                    session.saveUser(u);
                    bindProfile(u.getName(), u.getEmail(), u.getRole(), u.getMemberId(),
                            DateUtils.format(u.getCreatedAt()));
                });
    }

    private void bindProfile(String name, String email, String role, String memberId, String joined) {
        String safeName = name == null || name.isEmpty() ? "User" : name;
        ((TextView) findViewById(R.id.tvAvatar)).setText(safeName.substring(0, 1).toUpperCase());
        ((TextView) findViewById(R.id.tvName)).setText(safeName);
        ((TextView) findViewById(R.id.tvEmail)).setText(email);
        String roleLabel = Constants.ROLE_ADMIN.equals(role) ? "Administrator" : "Member";
        ((TextView) findViewById(R.id.tvRoleBadge)).setText(roleLabel.toUpperCase());

        UiUtils.setInfoRow(findViewById(R.id.rowName), "Name", safeName);
        UiUtils.setInfoRow(findViewById(R.id.rowEmail), "Email", email);
        UiUtils.setInfoRow(findViewById(R.id.rowRole), "Role", roleLabel);
        UiUtils.setInfoRow(findViewById(R.id.rowMemberId), "Member ID", memberId);
        UiUtils.setInfoRow(findViewById(R.id.rowJoined), "Joined", joined);
    }

    private void showChangePasswordDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_change_password, null);
        TextInputLayout tilCurrent = view.findViewById(R.id.tilCurrent);
        TextInputLayout tilNew = view.findViewById(R.id.tilNew);
        TextInputLayout tilConfirm = view.findViewById(R.id.tilConfirm);
        TextInputEditText etCurrent = view.findViewById(R.id.etCurrent);
        TextInputEditText etNew = view.findViewById(R.id.etNew);
        TextInputEditText etConfirm = view.findViewById(R.id.etConfirm);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Change Password")
                .setView(view)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Update", null)
                .create();

        // Override the positive button so the dialog stays open while validating
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String current = text(etCurrent), newPass = text(etNew), confirm = text(etConfirm);
            tilCurrent.setError(null);
            tilNew.setError(null);
            tilConfirm.setError(null);
            if (current.isEmpty()) { tilCurrent.setError("Required"); return; }
            if (newPass.length() < 6) { tilNew.setError("At least 6 characters"); return; }
            if (!newPass.equals(confirm)) { tilConfirm.setError("Passwords do not match"); return; }

            FirebaseUser user = auth.getCurrentUser();
            if (user == null || user.getEmail() == null) return;
            v.setEnabled(false);
            user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), current))
                    .addOnSuccessListener(a -> user.updatePassword(newPass)
                            .addOnSuccessListener(b -> {
                                toast("Password updated");
                                dialog.dismiss();
                            })
                            .addOnFailureListener(e -> {
                                v.setEnabled(true);
                                toast("Failed: " + errorMessage(e));
                            }))
                    .addOnFailureListener(e -> {
                        v.setEnabled(true);
                        tilCurrent.setError("Current password is wrong");
                    });
        }));
        dialog.show();
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to log out of PustakaKu?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Logout", (d, w) -> {
                    auth.signOut();
                    session.clear();
                    NavHelper.goToLogin(this);
                })
                .show();
    }

    private static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
