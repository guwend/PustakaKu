package com.example.finalexam2026.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.adapter.ChatRoomAdapter;
import com.example.finalexam2026.model.ChatRoom;
import com.example.finalexam2026.ui.BaseActivity;
import com.example.finalexam2026.ui.common.PrivateChatActivity;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.UiUtils;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin inbox: every member's private chat room, newest conversation first, updated in
 * real time. Tapping a row opens PrivateChatActivity for exactly that member's room.
 */
public class AdminChatListActivity extends BaseActivity {

    private ChatRoomAdapter adapter;
    private RecyclerView rvRooms;
    private ProgressBar progressBar;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_chat_list);
        setupToolbar("Member Messages", true);

        rvRooms = findViewById(R.id.rvRooms);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);

        adapter = new ChatRoomAdapter(this::openRoom);
        rvRooms.setLayoutManager(new LinearLayoutManager(this));
        rvRooms.setAdapter(adapter);
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Activity-scoped listener: removed automatically in onStop
        db.collection(Constants.COL_CHATS)
                .orderBy("lastTimestamp", Query.Direction.DESCENDING)
                .addSnapshotListener(this, (snapshot, e) -> {
                    if (e != null || snapshot == null) {
                        tvEmpty.setText("Could not load messages.\n" + errorMessage(e));
                        UiUtils.showListState(progressBar, rvRooms, tvEmpty, false, true);
                        return;
                    }
                    List<ChatRoom> rooms = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        ChatRoom room = doc.toObject(ChatRoom.class,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
                        if (room == null) continue;
                        room.setMemberUid(doc.getId()); // the document ID is the member's uid
                        rooms.add(room);
                    }
                    adapter.submitList(rooms);
                    tvEmpty.setText("No messages from members yet");
                    UiUtils.showListState(progressBar, rvRooms, tvEmpty, false, rooms.isEmpty());
                });
    }

    /** Intent: open this member's private room. */
    private void openRoom(ChatRoom room) {
        Intent intent = new Intent(this, PrivateChatActivity.class);
        intent.putExtra(Constants.EXTRA_MEMBER_UID, room.getMemberUid());
        intent.putExtra(Constants.EXTRA_MEMBER_NAME, room.getMemberName());
        intent.putExtra(Constants.EXTRA_MEMBER_ID, room.getMemberId());
        startActivity(intent);
    }
}
