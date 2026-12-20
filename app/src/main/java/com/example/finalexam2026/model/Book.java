package com.example.finalexam2026.model;

import com.google.firebase.firestore.Exclude;

import java.io.Serializable;
import java.util.Date;

/**
 * A book in the library inventory. Stored in Firestore at books/{bookId}.
 * Implements Serializable so it can be passed between Activities with Intent.putExtra().
 */
public class Book implements Serializable {
    private String bookId;
    private String isbn;
    private String title;
    private String author;
    private String publisher;
    private String publishedDate;
    private String category;
    private String description;
    private String coverUrl;
    private int totalStock;
    private int availableStock;
    private Date createdAt;

    /** Empty constructor required by Firestore's toObject(). */
    public Book() {
    }

    /** True when at least one physical copy can be borrowed. Not stored in Firestore. */
    @Exclude
    public boolean isAvailable() {
        return availableStock > 0;
    }

    public String getBookId() { return bookId; }
    public void setBookId(String bookId) { this.bookId = bookId; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }

    public String getPublishedDate() { return publishedDate; }
    public void setPublishedDate(String publishedDate) { this.publishedDate = publishedDate; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }

    public int getTotalStock() { return totalStock; }
    public void setTotalStock(int totalStock) { this.totalStock = totalStock; }

    public int getAvailableStock() { return availableStock; }
    public void setAvailableStock(int availableStock) { this.availableStock = availableStock; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}
