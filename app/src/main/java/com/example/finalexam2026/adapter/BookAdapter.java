package com.example.finalexam2026.adapter;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.util.ImageUtils;
import com.example.finalexam2026.util.StatusUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows books as cover cards. Used by the catalog (2-column grid) and the home
 * screen (horizontal row, where each card gets a fixed width).
 */
public class BookAdapter extends RecyclerView.Adapter<BookAdapter.ViewHolder> {

    public interface OnBookClickListener {
        void onBookClick(Book book);
    }

    private final List<Book> books = new ArrayList<>();
    private final boolean horizontal;
    private final OnBookClickListener listener;

    public BookAdapter(boolean horizontal, OnBookClickListener listener) {
        this.horizontal = horizontal;
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submitList(List<Book> newBooks) {
        books.clear();
        books.addAll(newBooks);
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
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivCover;
        final TextView tvTitle, tvAuthor, tvCategory, tvStockBadge;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.ivCover);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvAuthor = itemView.findViewById(R.id.tvAuthor);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvStockBadge = itemView.findViewById(R.id.tvStockBadge);
        }
    }
}
