package com.example.finalexam2026.ui.common;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.adapter.ChatMessageAdapter;
import com.example.finalexam2026.model.ChatMessage;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Private 1-on-1 chat between ONE member and the librarians, used by both roles.
 *
 * Every member has exactly one isolated room: chats/{memberUid}. A member always opens
 * their own room (the uid comes from Firebase Auth, never from the Intent); an admin
 * opens the room of the member picked in AdminChatListActivity.
 *
 * Messages are shown in real time with addSnapshotListener (ordered by server timestamp).
 * Sending writes the message and updates the room summary (last message, unread counter
 * of the other side) in one WriteBatch. Opening the chat resets the viewer's own counter.
 */
public class PrivateChatActivity extends BaseActivity {

    private String myRole;
    private boolean isMember;
    private String memberUid, memberName, memberId;
    /** Book the member is asking about; sent with each message while the banner is shown. */
    private String bookRefTitle;

    private DocumentReference roomRef;
    private ChatMessageAdapter adapter;
    private RecyclerView rvMessages;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private EditText etMessage;
    private ImageButton btnSend;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_private_chat);

        FirebaseUser user = auth.getCurrentUser();
        SessionManager session = new SessionManager(this);
        if (user == null) {
            toast("Please log in again");
            finish();
            return;
        }

        isMember = !session.isAdmin();
        myRole = isMember ? Constants.ROLE_MEMBER : Constants.ROLE_ADMIN;
        if (isMember) {
            // A member can only ever open their own room
            memberUid = user.getUid();
            memberName = session.getName();
            memberId = session.getMemberId();
        } else {
            memberUid = getIntent().getStringExtra(Constants.EXTRA_MEMBER_UID);
            memberName = getIntent().getStringExtra(Constants.EXTRA_MEMBER_NAME);
            memberId = getIntent().getStringExtra(Constants.EXTRA_MEMBER_ID);
        }
        if (TextUtils.isEmpty(memberUid)) {
            toast("Chat not found");
            finish();
            return;
        }
        roomRef = db.collection(Constants.COL_CHATS).document(memberUid);

        MaterialToolbar toolbar = setupToolbar(isMember ? "Librarian (Admin)"
                : (TextUtils.isEmpty(memberName) ? "Member" : memberName), true);
        toolbar.setSubtitle(isMember ? "PustakaKu Library" : memberId);

        rvMessages = findViewById(R.id.rvMessages);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);

        adapter = new ChatMessageAdapter(myRole);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true); // newest messages at the bottom, like every chat app
        rvMessages.setLayoutManager(lm);
        rvMessages.setAdapter(adapter);
        // Keep the newest message visible when the keyboard opens
        rvMessages.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b < ob && adapter.getItemCount() > 0) {
                rvMessages.post(() -> rvMessages.scrollToPosition(adapter.getItemCount() - 1));
            }
        });

        setupContextBanner(getIntent().getStringExtra(Constants.EXTRA_BOOK_TITLE));

        etMessage.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnSend.setEnabled(s.toString().trim().length() > 0);
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        btnSend.setOnClickListener(v -> send());
        btnSend.setEnabled(false); // grey until there is text to send
    }

    /**
     * Listeners are registered with the Activity, so Firestore removes them in onStop.
     * That's why they are added in onStart (again after returning to the screen).
     */
    @Override
    protected void onStart() {
        super.onStart();
        listenForMessages();
        listenForUnreadReset();
    }

    private void setupContextBanner(String bookTitle) {
        View banner = findViewById(R.id.layoutContext);
        if (TextUtils.isEmpty(bookTitle)) {
            banner.setVisibility(View.GONE);
            return;
        }
        bookRefTitle = bookTitle;
        ((TextView) findViewById(R.id.tvContext)).setText("Regarding: " + bookTitle);
        banner.setVisibility(View.VISIBLE);
        findViewById(R.id.btnCloseContext).setOnClickListener(v -> {
            bookRefTitle = null;
            banner.setVisibility(View.GONE);
        });
    }

    // ---------------------------------------------------------------- real-time reading

    private void listenForMessages() {
        roomRef.collection(Constants.SUB_MESSAGES)
                .orderBy("timestamp", Query.Direction.ASCENDING)
                // INCLUDE: also notified when a sent message reaches the server ("Sending…" -> time)
                .addSnapshotListener(this, MetadataChanges.INCLUDE, (snapshot, e) -> {
                    progressBar.setVisibility(View.GONE);
                    if (e != null || snapshot == null) {
                        tvEmpty.setText("Could not load the chat.\n" + errorMessage(e));
                        tvEmpty.setVisibility(View.VISIBLE);
                        return;
                    }
                    List<ChatMessage> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        // ESTIMATE: a just-sent message shows the local time until the server sets it
                        ChatMessage m = doc.toObject(ChatMessage.class,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
                        if (m == null) continue;
                        m.setMessageId(doc.getId());
                        m.setPending(doc.getMetadata().hasPendingWrites());
                        list.add(m);
                    }
                    adapter.submitList(list);
                    tvEmpty.setText(isMember
                            ? "Start a conversation with the librarian regarding your borrowing request."
                            : "No messages yet. Say hello to " + (TextUtils.isEmpty(memberName) ? "this member" : memberName) + "!");
                    tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                    if (!list.isEmpty()) rvMessages.scrollToPosition(list.size() - 1);
                });
    }

    /** While the chat is open, keep my own unread counter at 0. */
    private void listenForUnreadReset() {
        String myUnreadField = isMember ? "unreadByMember" : "unreadByAdmin";
        roomRef.addSnapshotListener(this, (doc, e) -> {
            if (e != null || doc == null || !doc.exists()) return;
            Long unread = doc.getLong(myUnreadField);
            if (unread != null && unread > 0) roomRef.update(myUnreadField, 0);
        });
    }

    // ---------------------------------------------------------------- sending

    private void send() {
        String text = etMessage.getText().toString().trim();
        FirebaseUser user = auth.getCurrentUser();
        if (text.isEmpty() || user == null) return;

        DocumentReference msgRef = roomRef.collection(Constants.SUB_MESSAGES).document();
        ChatMessage message = new ChatMessage();
        message.setMessageId(msgRef.getId());
        message.setSenderUid(user.getUid());
        message.setSenderRole(myRole);
        message.setText(text);
        message.setBookRefTitle(bookRefTitle);
        // timestamp stays null: @ServerTimestamp lets the Firestore server fill it in

        // Room summary for the admin inbox; created on the member's first message
        Map<String, Object> room = new HashMap<>();
        room.put("memberUid", memberUid);
        if (isMember) {
            room.put("memberName", memberName);
            room.put("memberId", memberId);
        }
        room.put("lastMessage", text);
        room.put("lastSenderRole", myRole);
        room.put("lastTimestamp", FieldValue.serverTimestamp());
        room.put(isMember ? "unreadByAdmin" : "unreadByMember", FieldValue.increment(1));

        WriteBatch batch = db.batch();
        batch.set(msgRef, message);
        batch.set(roomRef, room, SetOptions.merge());

        etMessage.setText(""); // the message appears right away from the local cache
        batch.commit().addOnFailureListener(e -> {
            toast("Message not sent: " + errorMessage(e));
            if (etMessage.getText().length() == 0) etMessage.setText(text);
        });
    }
}
