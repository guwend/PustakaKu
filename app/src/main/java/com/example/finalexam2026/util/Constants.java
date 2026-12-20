package com.example.finalexam2026.util;

/** Collection names, field values and Intent extra keys shared across the app. */
public final class Constants {
    private Constants() {
    }

    // Firestore collections
    public static final String COL_USERS = "users";
    public static final String COL_BOOKS = "books";
    public static final String COL_BORROWINGS = "borrowings";

    // User roles
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_MEMBER = "member";

    // Borrowing status values
    public static final String STATUS_PENDING = "Pending";
    public static final String STATUS_APPROVED = "Approved";
    public static final String STATUS_REJECTED = "Rejected";
    public static final String STATUS_RETURNED = "Returned";

    // Intent extras
    public static final String EXTRA_BOOK = "extra_book";
    public static final String EXTRA_BOOK_ID = "extra_book_id";
    public static final String EXTRA_QUERY = "extra_query";
    public static final String EXTRA_CATEGORY = "extra_category";

    // Borrowing rules
    public static final int MIN_BORROW_DAYS = 1;
    public static final int MAX_BORROW_DAYS = 14;
    public static final int DEFAULT_BORROW_DAYS = 7;
    public static final int MAX_STOCK = 50;
}
