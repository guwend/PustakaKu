package com.example.finalexam2026.util;

import android.text.TextUtils;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.example.finalexam2026.R;

/** Loads book covers with Glide, showing a placeholder when there is no cover. */
public final class ImageUtils {
    private ImageUtils() {
    }

    public static void loadCover(ImageView target, String url) {
        if (TextUtils.isEmpty(url)) {
            Glide.with(target).clear(target);
            target.setImageResource(R.drawable.bg_cover_placeholder);
            return;
        }
        Glide.with(target)
                .load(url)
                .placeholder(R.drawable.bg_cover_placeholder)
                .error(R.drawable.bg_cover_placeholder)
                .centerCrop()
                .into(target);
    }
}
