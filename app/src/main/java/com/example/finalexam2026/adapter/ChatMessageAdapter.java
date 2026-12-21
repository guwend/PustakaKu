package com.example.finalexam2026.adapter;

import android.annotation.SuppressLint;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.ChatMessage;
import com.example.finalexam2026.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Chat messages with two view types:
 *  OUTGOING - my own messages: right side, navy bubble, white text
 *  INCOMING - the other person's messages: left side, light-blue bubble
 * "Mine" is decided by role, so a member sees member messages on the right and an
 * admin sees every librarian reply on the right.
 */
public class ChatMessageAdapter extends RecyclerView.Adapter<ChatMessageAdapter.ViewHolder> {

    private static final int TYPE_OUTGOING = 1;
    private static final int TYPE_INCOMING = 2;

    private final List<ChatMessage> messages = new ArrayList<>();
    private final String myRole;

    public ChatMessageAdapter(String myRole) {
        this.myRole = myRole;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submitList(List<ChatMessage> newMessages) {
        messages.clear();
        messages.addAll(newMessages);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return myRole.equals(messages.get(position).getSenderRole()) ? TYPE_OUTGOING : TYPE_INCOMING;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == TYPE_OUTGOING ? R.layout.item_chat_outgoing : R.layout.item_chat_incoming;
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChatMessage m = messages.get(position);
        holder.tvText.setText(m.getText());
        // Still on its way to the server: the timestamp is not known yet
        holder.tvTime.setText(m.isPending() ? "Sending…" : DateUtils.formatChatTime(m.getTimestamp()));
        if (TextUtils.isEmpty(m.getBookRefTitle())) {
            holder.tvBookRef.setVisibility(View.GONE);
        } else {
            holder.tvBookRef.setVisibility(View.VISIBLE);
            holder.tvBookRef.setText("Re: " + m.getBookRefTitle());
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvText, tvTime, tvBookRef;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvText = itemView.findViewById(R.id.tvText);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvBookRef = itemView.findViewById(R.id.tvBookRef);
        }
    }
}
