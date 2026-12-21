package com.example.finalexam2026.model;

import java.util.Date;

/**
 * A private chat room between one member and the librarians. Stored at chats/{memberUid}:
 * the member's Firebase Auth uid is the document ID, so every member has exactly one
 * isolated room. The messages are in the sub-collection chats/{memberUid}/messages.
 */
public class ChatRoom {
    private String memberUid;
    private String memberName;
    private String memberId;
    private String lastMessage;
    /** "member" or "admin": who sent the last message (for the "You: " preview prefix). */
    private String lastSenderRole;
    private Date lastTimestamp;
    private int unreadByAdmin;
    private int unreadByMember;

    /** Empty constructor required by Firestore's toObject(). */
    public ChatRoom() {
    }

    public String getMemberUid() { return memberUid; }
    public void setMemberUid(String memberUid) { this.memberUid = memberUid; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }

    public String getLastSenderRole() { return lastSenderRole; }
    public void setLastSenderRole(String lastSenderRole) { this.lastSenderRole = lastSenderRole; }

    public Date getLastTimestamp() { return lastTimestamp; }
    public void setLastTimestamp(Date lastTimestamp) { this.lastTimestamp = lastTimestamp; }

    public int getUnreadByAdmin() { return unreadByAdmin; }
    public void setUnreadByAdmin(int unreadByAdmin) { this.unreadByAdmin = unreadByAdmin; }

    public int getUnreadByMember() { return unreadByMember; }
    public void setUnreadByMember(int unreadByMember) { this.unreadByMember = unreadByMember; }
}
