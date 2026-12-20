package com.example.finalexam2026.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.finalexam2026.model.User;

/**
 * Caches the logged-in user's profile in SharedPreferences, so screens can show the
 * name / role / member ID instantly without another Firestore read.
 * Firebase Auth itself keeps the real login session.
 */
public class SessionManager {
    private static final String PREF_NAME = "pustakaku_session";
    private static final String KEY_UID = "uid";
    private static final String KEY_NAME = "name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ROLE = "role";
    private static final String KEY_MEMBER_ID = "member_id";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveUser(User user) {
        prefs.edit()
                .putString(KEY_UID, user.getUid())
                .putString(KEY_NAME, user.getName())
                .putString(KEY_EMAIL, user.getEmail())
                .putString(KEY_ROLE, user.getRole())
                .putString(KEY_MEMBER_ID, user.getMemberId())
                .apply();
    }

    public String getUid() { return prefs.getString(KEY_UID, null); }
    public String getName() { return prefs.getString(KEY_NAME, ""); }
    public String getEmail() { return prefs.getString(KEY_EMAIL, ""); }
    public String getRole() { return prefs.getString(KEY_ROLE, Constants.ROLE_MEMBER); }
    public String getMemberId() { return prefs.getString(KEY_MEMBER_ID, ""); }

    public boolean hasCachedUser() {
        return getUid() != null;
    }

    public boolean isAdmin() {
        return Constants.ROLE_ADMIN.equals(getRole());
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
