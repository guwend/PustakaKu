package com.example.finalexam2026.util;

import java.util.Locale;

/** Helpers for book data coming from the Google Books / Open Library APIs. */
public final class BookDataUtils {
    private BookDataUtils() {
    }

    /** Our categories (same order as R.array.book_categories) and the keywords that point to each. */
    private static final String[] CATEGORIES = {
            "Fiction", "Technology", "Self-Development", "Science", "Business", "History", "Education"
    };
    private static final String[][] KEYWORDS = {
            {"fiction", "novel", "poetry", "roman", "stories", "fantasy", "dystopia"},
            {"computer", "software", "programming", "technology", "engineering", "algorithm"},
            {"self-help", "self-realization", "self-actualization", "psychology", "habit",
                    "personal growth", "success", "decision making", "thinking", "motivation"},
            {"science", "physics", "cosmology", "mathematic", "biology", "medical", "astronomy"},
            {"business", "economic", "finance", "management", "entrepreneur", "investment", "marketing"},
            {"history", "historical", "biograph", "civilization"},
            {"education", "textbook", "study and teaching", "school"}
    };

    /**
     * Guesses one of our categories from an API category ("Computers") or a list of
     * subjects ("Fiction, Dystopias, ..."). The category with the most keyword hits wins;
     * on a tie the earlier category in the list wins. No hit at all gives "Other".
     */
    public static String mapCategory(String apiText) {
        if (apiText == null || apiText.trim().isEmpty()) return "Other";
        // "Nonfiction" must not count as "fiction"
        String text = apiText.toLowerCase(Locale.ROOT)
                .replace("non-fiction", "").replace("nonfiction", "");
        String best = "Other";
        int bestScore = 0;
        for (int i = 0; i < CATEGORIES.length; i++) {
            int score = 0;
            for (String keyword : KEYWORDS[i]) score += countOccurrences(text, keyword);
            if (score > bestScore) {
                bestScore = score;
                best = CATEGORIES[i];
            }
        }
        return best;
    }

    private static int countOccurrences(String text, String keyword) {
        int count = 0;
        int from = text.indexOf(keyword);
        while (from >= 0) {
            count++;
            from = text.indexOf(keyword, from + keyword.length());
        }
        return count;
    }

    /**
     * Cleans an ISBN typed by a person ("978-0-13-235088-4", "0 13 235088 2").
     * @return the 10 or 13 characters, or null when it is not an ISBN
     */
    public static String normalizeIsbn(String raw) {
        if (raw == null) return null;
        String s = raw.replace("-", "").replace(" ", "").trim().toUpperCase(Locale.ROOT);
        return s.matches("\\d{9}[\\dX]|\\d{13}") ? s : null;
    }

    /**
     * Checks the ISBN check digit, which catches typos and made-up numbers (e.g. 9780000000000).
     * @param isbn a value from normalizeIsbn()
     */
    public static boolean hasValidCheckDigit(String isbn) {
        if (isbn == null) return false;
        if (isbn.length() == 10) {
            int sum = 0;
            for (int i = 0; i < 10; i++) {
                char c = isbn.charAt(i);
                int value = (c == 'X' && i == 9) ? 10 : c - '0';
                if (value < 0 || value > 10) return false;
                sum += (10 - i) * value;
            }
            return sum % 11 == 0;
        }
        if (isbn.length() == 13) {
            int sum = 0;
            for (int i = 0; i < 13; i++) {
                int digit = isbn.charAt(i) - '0';
                sum += (i % 2 == 0) ? digit : digit * 3;
            }
            return sum % 10 == 0;
        }
        return false;
    }

    /**
     * Converts an ISBN-10 to ISBN-13 so both forms of the same book can be compared
     * (e.g. 0132350882 and 9780132350884). ISBN-13 values are returned unchanged.
     */
    public static String toIsbn13(String isbn) {
        if (isbn == null) return null;
        if (isbn.length() != 10) return isbn;
        String core = "978" + isbn.substring(0, 9);
        int sum = 0;
        for (int i = 0; i < core.length(); i++) {
            int digit = core.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        int check = (10 - (sum % 10)) % 10;
        return core + check;
    }
}
