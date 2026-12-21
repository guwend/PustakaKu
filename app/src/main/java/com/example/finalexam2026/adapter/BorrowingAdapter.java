package com.example.finalexam2026.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.BorrowRecord;
import com.example.finalexam2026.util.Constants;
import com.example.finalexam2026.util.DateUtils;
import com.example.finalexam2026.util.ImageUtils;
import com.example.finalexam2026.util.StatusUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Borrowing records list. One adapter, three modes:
 *  MEMBER          - member's own history, "Cancel" button on Pending requests and
 *                    "Chat Admin" on Pending / Approved / Rejected records
 *  ADMIN_REQUESTS  - pending requests with Approve / Reject
 *  ADMIN_RETURNS   - borrowed books with Process Return and an overdue warning
 */
public class BorrowingAdapter extends RecyclerView.Adapter<BorrowingAdapter.ViewHolder> {

    public enum Mode { MEMBER, ADMIN_REQUESTS, ADMIN_RETURNS }

    public interface Listener {
        /** Approve / Process Return / (member) nothing. */
        void onPrimaryAction(BorrowRecord record);

        /** Reject / Cancel request. */
        void onSecondaryAction(BorrowRecord record);

        /** Member only: chat with the librarian about this record. */
        default void onChat(BorrowRecord record) { }
    }

    private final List<BorrowRecord> records = new ArrayList<>();
    private final Mode mode;
    private final Listener listener;

    public BorrowingAdapter(Mode mode, Listener listener) {
        this.mode = mode;
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submitList(List<BorrowRecord> newRecords) {
        records.clear();
        records.addAll(newRecords);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_borrowing, parent, false));
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        BorrowRecord r = records.get(position);
        h.tvTitle.setText(r.getBookTitle());
        StatusUtils.applyStatusBadge(h.tvStatus, r.getStatus());
        ImageUtils.loadCover(h.ivCover, r.getCoverUrl());
        h.tvPickup.setText("Pickup: " + r.getPickupLocation() + "  •  " + r.getDurationDays() + " days");

        String dates;
        if (Constants.STATUS_RETURNED.equals(r.getStatus())) {
            dates = "Borrowed " + DateUtils.format(r.getBorrowDate()) + "  →  Returned " + DateUtils.format(r.getReturnDate());
        } else {
            dates = "Borrow " + DateUtils.format(r.getBorrowDate()) + "  →  Due " + DateUtils.format(r.getExpectedReturnDate());
        }
        h.tvDates.setText(dates);

        // Member name is only interesting for admins
        if (mode == Mode.MEMBER) {
            h.tvMember.setVisibility(View.GONE);
        } else {
            h.tvMember.setVisibility(View.VISIBLE);
            h.tvMember.setText(r.getUserName() + " (" + r.getMemberId() + ")");
        }

        // Extra line: notes for requests, overdue warning for active loans
        h.tvExtra.setVisibility(View.GONE);
        long overdue = DateUtils.daysOverdue(r.getExpectedReturnDate());
        if (Constants.STATUS_APPROVED.equals(r.getStatus()) && overdue > 0) {
            h.tvExtra.setVisibility(View.VISIBLE);
            h.tvExtra.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.error));
            h.tvExtra.setText("Overdue by " + overdue + (overdue == 1 ? " day" : " days"));
        } else if (mode == Mode.ADMIN_REQUESTS && r.getNotes() != null && !r.getNotes().isEmpty()) {
            h.tvExtra.setVisibility(View.VISIBLE);
            h.tvExtra.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.text_primary));
            h.tvExtra.setText("Note: " + r.getNotes());
        }

        bindAdminNote(h, r);

        // Action buttons depend on mode and status
        h.layoutActions.setVisibility(View.GONE);
        h.btnPrimary.setVisibility(View.VISIBLE);
        h.btnSecondary.setVisibility(View.VISIBLE);
        h.btnChat.setVisibility(View.GONE);
        if (mode == Mode.ADMIN_REQUESTS) {
            h.layoutActions.setVisibility(View.VISIBLE);
            h.btnPrimary.setText("Approve");
            h.btnSecondary.setText("Reject");
        } else if (mode == Mode.ADMIN_RETURNS) {
            h.layoutActions.setVisibility(View.VISIBLE);
            h.btnPrimary.setText("Process Return");
            h.btnSecondary.setVisibility(View.GONE);
        } else {
            // MEMBER: chat about any request that is still open or was just decided
            boolean pending = Constants.STATUS_PENDING.equals(r.getStatus());
            boolean canChat = pending || Constants.STATUS_APPROVED.equals(r.getStatus())
                    || Constants.STATUS_REJECTED.equals(r.getStatus());
            h.layoutActions.setVisibility(canChat ? View.VISIBLE : View.GONE);
            h.btnChat.setVisibility(canChat ? View.VISIBLE : View.GONE);
            h.btnPrimary.setVisibility(View.GONE);
            h.btnSecondary.setVisibility(pending ? View.VISIBLE : View.GONE);
            h.btnSecondary.setText("Cancel Request");
        }
        h.btnChat.setOnClickListener(v -> listener.onChat(r));
        h.btnPrimary.setOnClickListener(v -> listener.onPrimaryAction(r));
        h.btnSecondary.setOnClickListener(v -> listener.onSecondaryAction(r));
    }

    /**
     * Note box written by the admin when approving or rejecting. Colour follows the
     * status: light blue (Approved), light red (Rejected), light gray (Returned).
     */
    private static void bindAdminNote(ViewHolder h, BorrowRecord r) {
        String note = r.getAdminNote() == null ? "" : r.getAdminNote().trim();
        if (note.isEmpty()) {
            h.tvAdminNote.setVisibility(View.GONE);
            return;
        }
        Context c = h.itemView.getContext();
        boolean rejected = Constants.STATUS_REJECTED.equals(r.getStatus());
        int background;
        if (rejected) {
            background = R.color.note_rejected_bg;
        } else if (Constants.STATUS_RETURNED.equals(r.getStatus())) {
            background = R.color.note_returned_bg;
        } else {
            background = R.color.blue_light;
        }

        String label = rejected ? "Rejection reason: " : "Admin note: ";
        SpannableStringBuilder text = new SpannableStringBuilder(label + note);
        text.setSpan(new StyleSpan(Typeface.BOLD), 0, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        h.tvAdminNote.setText(text);
        h.tvAdminNote.setTextColor(ContextCompat.getColor(c, rejected ? R.color.error : R.color.note_text));
        ViewCompat.setBackgroundTintList(h.tvAdminNote,
                ColorStateList.valueOf(ContextCompat.getColor(c, background)));
        h.tvAdminNote.setVisibility(View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivCover;
        final TextView tvTitle, tvStatus, tvMember, tvPickup, tvDates, tvExtra, tvAdminNote;
        final LinearLayout layoutActions;
        final MaterialButton btnPrimary, btnSecondary, btnChat;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.ivCover);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvMember = itemView.findViewById(R.id.tvMember);
            tvPickup = itemView.findViewById(R.id.tvPickup);
            tvDates = itemView.findViewById(R.id.tvDates);
            tvExtra = itemView.findViewById(R.id.tvExtra);
            tvAdminNote = itemView.findViewById(R.id.tvAdminNote);
            layoutActions = itemView.findViewById(R.id.layoutActions);
            btnPrimary = itemView.findViewById(R.id.btnPrimary);
            btnSecondary = itemView.findViewById(R.id.btnSecondary);
            btnChat = itemView.findViewById(R.id.btnChat);
        }
    }
}
