package com.example.finalexam2026.model;

import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * One message in a private chat. Stored at chats/{memberUid}/messages/{messageId}.
 * The timestamp is filled in by the Firestore server, so the order is correct even
 * when the phones' clocks differ.
 */
public class ChatMessage {
    private String messageId;
    private String senderUid;
    /** "member" or "admin". */
    private String senderRole;
    private String text;
    @ServerTimestamp
    private Date timestamp;
    /** Optional: the book the member asked about (chat opened from a borrowing request). */
    private String bookRefTitle;
    /** Only on the device: true while the message has not reached the server yet. */
    @Exclude
    private boolean pending;

    /** Empty constructor required by Firestore's toObject(). */
    public ChatMessage() {
    }

    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }

    public String getSenderUid() { return senderUid; }
    public void setSenderUid(String senderUid) { this.senderUid = senderUid; }

    public String getSenderRole() { return senderRole; }
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }

    public String getBookRefTitle() { return bookRefTitle; }
    public void setBookRefTitle(String bookRefTitle) { this.bookRefTitle = bookRefTitle; }

    @Exclude
    public boolean isPending() { return pending; }
    @Exclude
    public void setPending(boolean pending) { this.pending = pending; }
}
