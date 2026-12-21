package com.example.finalexam2026.util;

/** Collection names, field values and Intent extra keys shared across the app. */
public final class Constants {
    private Constants() {
    }

    // Firestore collections
    public static final String COL_USERS = "users";
    public static final String COL_BOOKS = "books";
    public static final String COL_BORROWINGS = "borrowings";
    /** chats/{memberUid}: one private room per member; messages live in a sub-collection. */
    public static final String COL_CHATS = "chats";
    public static final String SUB_MESSAGES = "messages";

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
    public static final String EXTRA_BOOKS = "extra_books";
    public static final String EXTRA_FROM_CART = "extra_from_cart";
    public static final String EXTRA_QUERY = "extra_query";
    public static final String EXTRA_CATEGORY = "extra_category";
    public static final String EXTRA_MEMBER_UID = "extra_member_uid";
    public static final String EXTRA_MEMBER_NAME = "extra_member_name";
    public static final String EXTRA_MEMBER_ID = "extra_member_id";
    public static final String EXTRA_BOOK_TITLE = "extra_book_title";

    // Borrowing rules
    public static final int MIN_BORROW_DAYS = 1;
    public static final int MAX_BORROW_DAYS = 14;
    public static final int DEFAULT_BORROW_DAYS = 7;
    /** Pending + approved borrowings a member may have at the same time. */
    public static final int MAX_ACTIVE_BORROWINGS = 3;
    public static final int MAX_STOCK = 50;
}
