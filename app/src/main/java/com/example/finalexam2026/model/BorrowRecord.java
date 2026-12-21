package com.example.finalexam2026.model;

import java.util.Date;

/**
 * One borrowing request. Stored in Firestore at borrowings/{borrowId}.
 * Life cycle of status: Pending -> Approved -> Returned, or Pending -> Rejected.
 */
public class BorrowRecord {
    private String borrowId;
    private String userId;
    private String userName;
    private String memberId;
    private String bookId;
    private String bookTitle;
    private String coverUrl;
    private String pickupLocation;
    private String notes;
    private int durationDays;
    private Date borrowDate;
    private Date expectedReturnDate;
    private Date returnDate;
    private String status;
    /** Shared by all requests submitted together from one borrowing form. */
    private String groupId;
    /** Librarian's note when approving (e.g. pickup desk) or reason when rejecting. */
    private String adminNote = "";

    /** Empty constructor required by Firestore's toObject(). */
    public BorrowRecord() {
    }

    public String getBorrowId() { return borrowId; }
    public void setBorrowId(String borrowId) { this.borrowId = borrowId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public String getBookId() { return bookId; }
    public void setBookId(String bookId) { this.bookId = bookId; }

    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }

    public String getPickupLocation() { return pickupLocation; }
    public void setPickupLocation(String pickupLocation) { this.pickupLocation = pickupLocation; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public int getDurationDays() { return durationDays; }
    public void setDurationDays(int durationDays) { this.durationDays = durationDays; }

    public Date getBorrowDate() { return borrowDate; }
    public void setBorrowDate(Date borrowDate) { this.borrowDate = borrowDate; }

    public Date getExpectedReturnDate() { return expectedReturnDate; }
    public void setExpectedReturnDate(Date expectedReturnDate) { this.expectedReturnDate = expectedReturnDate; }

    public Date getReturnDate() { return returnDate; }
    public void setReturnDate(Date returnDate) { this.returnDate = returnDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }

    public String getAdminNote() { return adminNote; }
    public void setAdminNote(String adminNote) { this.adminNote = adminNote; }
}
