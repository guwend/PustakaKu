package com.example.finalexam2026.api;

import android.text.TextUtils;

import com.example.finalexam2026.util.BookDataUtils;
import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Only the parts of the Open Library search JSON that PustakaKu uses.
 * Each result is converted to a Google Books VolumeInfo, so the Add Book form
 * fills itself the same way whichever API answered.
 */
public class OpenLibraryResponse {
    public int numFound;
    public List<Doc> docs;

    public static class Doc {
        public String key;                 // e.g. "/works/OL17930368W"
        public String title;
        public String subtitle;
        @SerializedName("author_name")
        public List<String> authorName;
        public List<String> publisher;
        @SerializedName("first_publish_year")
        public Integer firstPublishYear;
        public List<String> isbn;
        @SerializedName("cover_i")
        public Long coverId;
        public List<String> subject;

        /**
         * Converts this result into the Google Books format used by the form.
         * @param preferredIsbn the ISBN the admin searched for (or null), used when this book has it
         */
        public GoogleBooksResponse.Item toGoogleItem(String preferredIsbn) {
            GoogleBooksResponse.VolumeInfo v = new GoogleBooksResponse.VolumeInfo();
            v.title = title;
            v.subtitle = subtitle;
            v.authors = authorName;
            v.publisher = (publisher == null || publisher.isEmpty()) ? null : publisher.get(0);
            v.publishedDate = firstPublishYear == null ? null : String.valueOf(firstPublishYear);

            String chosenIsbn = pickIsbn(preferredIsbn);
            if (!chosenIsbn.isEmpty()) {
                GoogleBooksResponse.IndustryIdentifier id = new GoogleBooksResponse.IndustryIdentifier();
                id.type = chosenIsbn.length() == 13 ? "ISBN_13" : "ISBN_10";
                id.identifier = chosenIsbn;
                v.industryIdentifiers = Collections.singletonList(id);
            }

            // Large cover by cover id, or by ISBN when the search result has no cover id
            String coverUrl = null;
            if (coverId != null && coverId > 0) {
                coverUrl = "https://covers.openlibrary.org/b/id/" + coverId + "-L.jpg";
            } else if (!chosenIsbn.isEmpty()) {
                coverUrl = "https://covers.openlibrary.org/b/isbn/" + chosenIsbn + "-L.jpg";
            }
            if (coverUrl != null) {
                v.imageLinks = new GoogleBooksResponse.ImageLinks();
                v.imageLinks.thumbnail = coverUrl;
            }

            // All subjects together give the category guess more to work with
            if (subject != null && !subject.isEmpty()) {
                List<String> subjects = subject.subList(0, Math.min(40, subject.size()));
                v.categories = Collections.singletonList(TextUtils.join(", ", subjects));
            }

            GoogleBooksResponse.Item item = new GoogleBooksResponse.Item();
            item.id = key; // "/works/..." marks an Open Library result (synopsis loaded separately)
            item.volumeInfo = v;
            return item;
        }

        /** True when this result really lists the ISBN (ISBN-10 and ISBN-13 forms count as the same). */
        public boolean containsIsbn(String wanted) {
            if (isbn == null || wanted == null) return false;
            String wanted13 = BookDataUtils.toIsbn13(wanted);
            for (String i : isbn) {
                String clean = BookDataUtils.normalizeIsbn(i);
                if (clean != null && BookDataUtils.toIsbn13(clean).equals(wanted13)) return true;
            }
            return false;
        }

        /** The searched ISBN if this book has it, otherwise its first ISBN-13, otherwise any ISBN. */
        private String pickIsbn(String preferredIsbn) {
            if (isbn == null || isbn.isEmpty()) return preferredIsbn == null ? "" : preferredIsbn;
            if (preferredIsbn != null && isbn.contains(preferredIsbn)) return preferredIsbn;
            for (String i : isbn) {
                if (i != null && i.length() == 13) return i;
            }
            return isbn.get(0);
        }
    }

    /** Converts all results, keeping the API's order (best match first). */
    public List<GoogleBooksResponse.Item> toGoogleItems(String preferredIsbn) {
        List<GoogleBooksResponse.Item> items = new ArrayList<>();
        if (docs == null) return items;
        for (Doc d : docs) {
            if (d != null && d.title != null) items.add(d.toGoogleItem(preferredIsbn));
        }
        return items;
    }

    /**
     * One printed edition, found by ISBN. Its title, publisher and cover match the ISBN exactly,
     * while search results show the work's original title (e.g. "O Alquimista").
     */
    public static class Edition {
        public String title;
        public String subtitle;
        public List<String> publishers;
        @SerializedName("publish_date")
        public String publishDate; // e.g. "2017" or "March 2017"
        public List<Long> covers;

        /** "Title: Subtitle", or "" when the edition has no title. */
        public String getFullTitle() {
            if (title == null || title.trim().isEmpty()) return "";
            return (subtitle == null || subtitle.trim().isEmpty()) ? title.trim() : title.trim() + ": " + subtitle.trim();
        }

        /** Large cover of this edition, or "" when it has none. */
        public String getCoverUrl() {
            if (covers == null) return "";
            for (Long id : covers) {
                if (id != null && id > 0) return "https://covers.openlibrary.org/b/id/" + id + "-L.jpg";
            }
            return "";
        }

        public String getPublisher() {
            return (publishers == null || publishers.isEmpty()) ? "" : publishers.get(0);
        }

        /** The 4-digit year inside publish_date, or "" if there is none. */
        public String getYear() {
            if (publishDate == null) return "";
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b(1[5-9]|20)\\d{2}\\b").matcher(publishDate);
            return m.find() ? m.group() : "";
        }
    }

    /** A work page; "description" is either a plain string or {"type": ..., "value": "..."}. */
    public static class Work {
        public JsonElement description;

        public String getDescription() {
            if (description == null || description.isJsonNull()) return "";
            if (description.isJsonPrimitive()) return description.getAsString();
            if (description.isJsonObject() && description.getAsJsonObject().has("value")) {
                return description.getAsJsonObject().get("value").getAsString();
            }
            return "";
        }
    }
}
