package com.example.finalexam2026.adapter;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.util.BorrowCartManager;
import com.example.finalexam2026.util.ImageUtils;
import com.example.finalexam2026.util.StatusUtils;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows books as cover cards. Used by the catalog (2-column grid) and the home
 * screen (horizontal row, where each card gets a fixed width).
 *
 * When a {@link OnSelectToggleListener} is set (catalog only), each card also shows a
 * "+" toggle in its top-left corner and reacts to long-press, so several books can be
 * picked for one borrowing form. Selected cards get a navy border and a check badge.
 */
public class BookAdapter extends RecyclerView.Adapter<BookAdapter.ViewHolder> {

    public interface OnBookClickListener {
        void onBookClick(Book book);
    }

    /** Called when the "+" toggle is tapped or the card is long-pressed. */
    public interface OnSelectToggleListener {
        void onSelectToggle(Book book);
    }

    private final List<Book> books = new ArrayList<>();
    private final boolean horizontal;
    private final OnBookClickListener listener;
    private OnSelectToggleListener selectListener;

    public BookAdapter(boolean horizontal, OnBookClickListener listener) {
        this.horizontal = horizontal;
        this.listener = listener;
    }

    /** Turns on multi-select (the "+" toggle and long-press) for this list. */
    public void setOnSelectToggleListener(OnSelectToggleListener selectListener) {
        this.selectListener = selectListener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submitList(List<Book> newBooks) {
        books.clear();
        books.addAll(newBooks);
        notifyDataSetChanged();
    }

    /** Redraws all cards, e.g. after the selection was cleared. */
    @SuppressLint("NotifyDataSetChanged")
    public void refreshSelection() {
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_book, parent, false);
        if (horizontal) {
            ViewGroup.LayoutParams lp = view.getLayoutParams();
            lp.width = (int) (150 * parent.getResources().getDisplayMetrics().density);
            view.setLayoutParams(lp);
        }
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Book book = books.get(position);
        holder.tvTitle.setText(book.getTitle());
        holder.tvAuthor.setText(book.getAuthor());
        holder.tvCategory.setText(book.getCategory());
        StatusUtils.applyStockBadge(holder.tvStockBadge, book.getAvailableStock());
        ImageUtils.loadCover(holder.ivCover, book.getCoverUrl());
        holder.itemView.setOnClickListener(v -> listener.onBookClick(book));
        bindSelection(holder, book);
    }

    private void bindSelection(ViewHolder holder, Book book) {
        MaterialCardView card = (MaterialCardView) holder.itemView;
        if (selectListener == null) {
            holder.ivSelect.setVisibility(View.GONE);
            card.setStrokeWidth(0);
            card.setOnLongClickListener(null);
            card.setLongClickable(false);
            return;
        }

        boolean selected = BorrowCartManager.getInstance().contains(book.getBookId());
        float density = card.getResources().getDisplayMetrics().density;
        card.setStrokeColor(ContextCompat.getColor(card.getContext(), R.color.navy_primary));
        card.setStrokeWidth(selected ? Math.round(2 * density) : 0);

        holder.ivSelect.setVisibility(View.VISIBLE);
        holder.ivSelect.setBackgroundResource(selected ? R.drawable.bg_select_on : R.drawable.bg_select_off);
        holder.ivSelect.setImageResource(selected ? R.drawable.ic_check : R.drawable.ic_add);
        holder.ivSelect.setImageTintList(ContextCompat.getColorStateList(card.getContext(),
                selected ? R.color.white : R.color.navy_primary));
        holder.ivSelect.setContentDescription(selected ? "Remove from borrow list" : "Add to borrow list");
        // Out-of-stock books cannot be selected: dim the toggle (the tap explains why)
        holder.ivSelect.setAlpha(book.isAvailable() || selected ? 1f : 0.4f);

        View.OnClickListener toggle = v -> {
            selectListener.onSelectToggle(book);
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) notifyItemChanged(pos);
        };
        holder.ivSelect.setOnClickListener(toggle);
        card.setOnLongClickListener(v -> {
            toggle.onClick(v);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivCover, ivSelect;
        final TextView tvTitle, tvAuthor, tvCategory, tvStockBadge;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.ivCover);
            ivSelect = itemView.findViewById(R.id.ivSelect);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvAuthor = itemView.findViewById(R.id.tvAuthor);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvStockBadge = itemView.findViewById(R.id.tvStockBadge);
        }
    }
}
