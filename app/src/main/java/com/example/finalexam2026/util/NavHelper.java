package com.example.finalexam2026.util;

import android.app.Activity;
import android.content.Intent;

import com.example.finalexam2026.R;
import com.example.finalexam2026.ui.admin.AdminDashboardActivity;
import com.example.finalexam2026.ui.admin.BookManagementActivity;
import com.example.finalexam2026.ui.admin.BorrowingManagementActivity;
import com.example.finalexam2026.ui.admin.ReturnManagementActivity;
import com.example.finalexam2026.ui.auth.LoginActivity;
import com.example.finalexam2026.ui.common.ProfileActivity;
import com.example.finalexam2026.ui.member.CatalogActivity;
import com.example.finalexam2026.ui.member.MemberHomeActivity;
import com.example.finalexam2026.ui.member.MyBorrowingsActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Wires the BottomNavigationView of the Member and Admin hubs.
 * Every tab is its own Activity, opened with an explicit Intent.
 * The "home" tab (MemberHome / AdminDashboard) stays at the bottom of the back stack,
 * other tabs replace each other, so pressing Back on any tab returns home.
 */
public final class NavHelper {
    private NavHelper() {
    }

    public static void setupMemberNav(Activity activity, BottomNavigationView nav, int selectedId) {
        nav.inflateMenu(R.menu.menu_member_nav);
        nav.setSelectedItemId(selectedId);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == selectedId) return true;
            Class<?> target;
            if (id == R.id.nav_home) target = MemberHomeActivity.class;
            else if (id == R.id.nav_catalog) target = CatalogActivity.class;
            else if (id == R.id.nav_borrowings) target = MyBorrowingsActivity.class;
            else target = ProfileActivity.class;
            open(activity, target, MemberHomeActivity.class);
            return false; // keep this screen's own tab highlighted
        });
    }

    public static void setupAdminNav(Activity activity, BottomNavigationView nav, int selectedId) {
        nav.inflateMenu(R.menu.menu_admin_nav);
        nav.setSelectedItemId(selectedId);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == selectedId) return true;
            Class<?> target;
            if (id == R.id.nav_dashboard) target = AdminDashboardActivity.class;
            else if (id == R.id.nav_books) target = BookManagementActivity.class;
            else if (id == R.id.nav_requests) target = BorrowingManagementActivity.class;
            else if (id == R.id.nav_returns) target = ReturnManagementActivity.class;
            else target = ProfileActivity.class;
            open(activity, target, AdminDashboardActivity.class);
            return false;
        });
    }

    private static void open(Activity from, Class<?> target, Class<?> homeClass) {
        Intent intent = new Intent(from, target);
        if (target == homeClass) {
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        from.startActivity(intent);
        if (from.getClass() != homeClass) {
            from.finish();
        }
        from.overridePendingTransition(0, 0);
    }

    /** Opens the right hub for a role and clears the back stack (used after login). */
    public static void goToHome(Activity from, String role) {
        Class<?> target = Constants.ROLE_ADMIN.equals(role)
                ? AdminDashboardActivity.class : MemberHomeActivity.class;
        Intent intent = new Intent(from, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }

    /** Opens LoginActivity and clears the back stack (used after logout). */
    public static void goToLogin(Activity from) {
        Intent intent = new Intent(from, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }
}
