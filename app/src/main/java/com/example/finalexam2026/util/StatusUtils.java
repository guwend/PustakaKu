package com.example.finalexam2026.util;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.finalexam2026.R;

/** Gives every borrowing status / stock state its own semantic badge color. */
public final class StatusUtils {
    private StatusUtils() {
    }

    public static int colorForStatus(String status) {
        if (Constants.STATUS_PENDING.equals(status)) return R.color.warning;
        if (Constants.STATUS_APPROVED.equals(status)) return R.color.success;
        if (Constants.STATUS_REJECTED.equals(status)) return R.color.error;
        return R.color.status_returned;
    }

    public static void applyStatusBadge(TextView badge, String status) {
        badge.setText(status);
        tint(badge, colorForStatus(status));
    }

    public static void applyStockBadge(TextView badge, int availableStock) {
        if (availableStock > 0) {
            badge.setText("Available");
            tint(badge, R.color.success);
        } else {
            badge.setText("Out of Stock");
            tint(badge, R.color.error);
        }
    }

    private static void tint(TextView badge, int colorRes) {
        badge.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(badge.getContext(), colorRes)));
    }
}
