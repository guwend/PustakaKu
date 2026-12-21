package com.example.finalexam2026.util;

import com.example.finalexam2026.model.Book;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * In-memory "borrow cart": the books a member has selected in the catalog.
 * A singleton, so the selection survives searching, switching category chips
 * and opening other screens. Insertion order is kept, so the borrowing form
 * lists the books in the order they were picked.
 */
public final class BorrowCartManager {

    private static BorrowCartManager instance;

    private final Map<String, Book> books = new LinkedHashMap<>();

    private BorrowCartManager() {
    }

    public static synchronized BorrowCartManager getInstance() {
        if (instance == null) instance = new BorrowCartManager();
        return instance;
    }

    public boolean contains(String bookId) {
        return bookId != null && books.containsKey(bookId);
    }

    public void add(Book book) {
        if (book != null && book.getBookId() != null) books.put(book.getBookId(), book);
    }

    public void remove(String bookId) {
        books.remove(bookId);
    }

    public void removeAll(Collection<String> bookIds) {
        for (String id : bookIds) books.remove(id);
    }

    /** Keeps the stored copies in step with fresh catalog data (stock numbers). */
    public void refresh(Book fresh) {
        if (fresh != null && books.containsKey(fresh.getBookId())) books.put(fresh.getBookId(), fresh);
    }

    public int size() {
        return books.size();
    }

    public boolean isFull() {
        return books.size() >= Constants.MAX_ACTIVE_BORROWINGS;
    }

    public ArrayList<Book> getBooks() {
        return new ArrayList<>(books.values());
    }

    public void clear() {
        books.clear();
    }
}
