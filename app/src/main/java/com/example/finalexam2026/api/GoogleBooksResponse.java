package com.example.finalexam2026.api;

import android.text.TextUtils;

import java.util.List;

/**
 * Only the parts of the Google Books JSON response that PustakaKu uses.
 * Gson fills these fields by matching the JSON key names.
 */
public class GoogleBooksResponse {
    public int totalItems;
    public List<Item> items;

    public static class Item {
        public String id;
        public VolumeInfo volumeInfo;
    }

    public static class VolumeInfo {
        public String title;
        public String subtitle;
        public List<String> authors;
        public String publisher;
        public String publishedDate;
        public String description;
        public List<String> categories;
        public List<IndustryIdentifier> industryIdentifiers;
        public ImageLinks imageLinks;

        public String getAuthorsText() {
            return authors == null ? "" : TextUtils.join(", ", authors);
        }

        /** Prefers ISBN-13, falls back to ISBN-10. */
        public String getIsbn() {
            if (industryIdentifiers == null) return "";
            String isbn10 = "";
            for (IndustryIdentifier id : industryIdentifiers) {
                if ("ISBN_13".equals(id.type)) return id.identifier;
                if ("ISBN_10".equals(id.type)) isbn10 = id.identifier;
            }
            return isbn10;
        }

        /** Year only, e.g. "2008-08-01" -> "2008". */
        public String getYear() {
            if (publishedDate == null) return "";
            return publishedDate.length() >= 4 ? publishedDate.substring(0, 4) : publishedDate;
        }

        /** Cover URL forced to https (Android blocks plain http by default). */
        public String getCoverUrl() {
            if (imageLinks == null) return "";
            String url = imageLinks.thumbnail != null ? imageLinks.thumbnail : imageLinks.smallThumbnail;
            if (url == null) return "";
            return url.replace("http://", "https://").replace("&edge=curl", "");
        }
    }

    public static class IndustryIdentifier {
        public String type;
        public String identifier;
    }

    public static class ImageLinks {
        public String smallThumbnail;
        public String thumbnail;
    }
}
