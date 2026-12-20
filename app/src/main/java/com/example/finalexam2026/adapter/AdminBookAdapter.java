package com.example.finalexam2026.adapter;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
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
import com.example.finalexam2026.util.ImageUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/** Inventory list for admins, with a stock indicator and Edit / Delete buttons. */
public class AdminBookAdapter extends RecyclerView.Adapter<AdminBookAdapter.ViewHolder> {

    public interface Listener {
        void onEdit(Book book);

        void onDelete(Book book);
    }

    private final List<Book> books = new ArrayList<>();
    private final Listener listener;

    public AdminBookAdapter(Listener listener) {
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
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_book, parent, false));
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Book book = books.get(position);
        h.tvTitle.setText(book.getTitle());
        h.tvAuthor.setText(book.getAuthor());
        h.tvIsbn.setText("ISBN: " + (book.getIsbn() == null || book.getIsbn().isEmpty() ? "-" : book.getIsbn()));
        h.tvStock.setText("Stock: " + book.getAvailableStock() + "/" + book.getTotalStock());

        // green = plenty, amber = last copies, red = none left
        int color;
        if (book.getAvailableStock() == 0) color = R.color.error;
        else if (book.getAvailableStock() <= Math.max(1, book.getTotalStock() / 4)) color = R.color.warning;
        else color = R.color.success;
        h.tvStock.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(h.itemView.getContext(), color)));

        ImageUtils.loadCover(h.ivCover, book.getCoverUrl());
        h.btnEdit.setOnClickListener(v -> listener.onEdit(book));
        h.btnDelete.setOnClickListener(v -> listener.onDelete(book));
        h.itemView.setOnClickListener(v -> listener.onEdit(book));
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivCover;
        final TextView tvTitle, tvAuthor, tvIsbn, tvStock;
        final MaterialButton btnEdit, btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.ivCover);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvAuthor = itemView.findViewById(R.id.tvAuthor);
            tvIsbn = itemView.findViewById(R.id.tvIsbn);
            tvStock = itemView.findViewById(R.id.tvStock);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
