package com.example.finalexam2026.util;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.example.finalexam2026.R;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

/** Small view helpers shared by several screens. */
public final class UiUtils {
    private UiUtils() {
    }

    /** Inflates a Material filter chip, adds it to the group and returns it. */
    public static Chip addFilterChip(ChipGroup group, String text) {
        Chip chip = (Chip) LayoutInflater.from(group.getContext())
                .inflate(R.layout.chip_filter, group, false);
        chip.setText(text);
        chip.setTag(text);
        chip.setId(View.generateViewId());
        group.addView(chip);
        return chip;
    }

    /** Fills a row_info include with a label and value. */
    public static void setInfoRow(View row, String label, String value) {
        ((TextView) row.findViewById(R.id.tvLabel)).setText(label);
        ((TextView) row.findViewById(R.id.tvValue)).setText(
                value == null || value.trim().isEmpty() ? "-" : value);
    }

    /** Toggles loading spinner / list / empty message of view_list_state. */
    public static void showListState(View progress, View list, View empty, boolean loading, boolean isEmpty) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        list.setVisibility(!loading && !isEmpty ? View.VISIBLE : View.GONE);
        empty.setVisibility(!loading && isEmpty ? View.VISIBLE : View.GONE);
    }
}
