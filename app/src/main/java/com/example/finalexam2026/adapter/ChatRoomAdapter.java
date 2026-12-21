package com.example.finalexam2026.adapter;

import android.annotation.SuppressLint;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.ChatRoom;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

/** Admin inbox: one row per member with the last message, its time and an unread badge. */
public class ChatRoomAdapter extends RecyclerView.Adapter<ChatRoomAdapter.ViewHolder> {

    public interface OnRoomClickListener {
        void onRoomClick(ChatRoom room);
    }

    private final List<ChatRoom> rooms = new ArrayList<>();
    private final OnRoomClickListener listener;

    public ChatRoomAdapter(OnRoomClickListener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submitList(List<ChatRoom> newRooms) {
        rooms.clear();
        rooms.addAll(newRooms);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_room, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ChatRoom room = rooms.get(position);
        String name = TextUtils.isEmpty(room.getMemberName()) ? "Member" : room.getMemberName();
        h.tvAvatar.setText(name.substring(0, 1).toUpperCase());
        h.tvName.setText(name);
        h.tvMemberId.setText(room.getMemberId());
        h.tvTime.setText(room.getLastTimestamp() == null ? "" : DateUtils.formatChatTime(room.getLastTimestamp()));

        String preview = room.getLastMessage() == null ? "" : room.getLastMessage();
        if (Constants.ROLE_ADMIN.equals(room.getLastSenderRole())) preview = "You: " + preview;
        h.tvLastMessage.setText(preview);

        int unread = room.getUnreadByAdmin();
        boolean hasUnread = unread > 0;
        h.tvUnread.setVisibility(hasUnread ? View.VISIBLE : View.GONE);
        h.tvUnread.setText(unread > 99 ? "99+" : String.valueOf(unread));
        // Unread rooms stand out: bold, dark preview text
        h.tvLastMessage.setTypeface(null, hasUnread ? Typeface.BOLD : Typeface.NORMAL);
        h.tvLastMessage.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                hasUnread ? R.color.text_primary : R.color.text_secondary));

        h.itemView.setOnClickListener(v -> listener.onRoomClick(room));
    }

    @Override
    public int getItemCount() {
        return rooms.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvAvatar, tvName, tvMemberId, tvTime, tvLastMessage, tvUnread;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatar = itemView.findViewById(R.id.tvAvatar);
            tvName = itemView.findViewById(R.id.tvName);
            tvMemberId = itemView.findViewById(R.id.tvMemberId);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvLastMessage = itemView.findViewById(R.id.tvLastMessage);
            tvUnread = itemView.findViewById(R.id.tvUnread);
        }
    }
}
