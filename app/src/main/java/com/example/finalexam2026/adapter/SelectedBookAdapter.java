package com.example.finalexam2026.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam2026.R;
import com.example.finalexam2026.model.Book;
import com.example.finalexam2026.util.ImageUtils;

import java.util.List;

/**
 * The compact list of books at the top of the borrowing form.
 * Each row has an "X" so a book can be dropped right before submitting.
 */
public class SelectedBookAdapter extends RecyclerView.Adapter<SelectedBookAdapter.ViewHolder> {

    public interface OnRemoveListener {
        void onRemove(Book book);
    }

    private final List<Book> books;
    private final OnRemoveListener removeListener;

    /** The adapter shows the given list directly; call notify* after changing it. */
    public SelectedBookAdapter(List<Book> books, OnRemoveListener removeListener) {
        this.books = books;
        this.removeListener = removeListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_selected_book, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Book book = books.get(position);
        holder.tvTitle.setText(book.getTitle());
        holder.tvAuthor.setText(book.getAuthor());
        int stock = book.getAvailableStock();
        holder.tvStock.setText(stock > 0 ? stock + " copies available" : "Out of stock");
        holder.tvStock.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
                stock > 0 ? R.color.success : R.color.error));
        ImageUtils.loadCover(holder.ivCover, book.getCoverUrl());
        holder.btnRemove.setOnClickListener(v -> removeListener.onRemove(book));
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivCover;
        final TextView tvTitle, tvAuthor, tvStock;
        final ImageButton btnRemove;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.ivCover);
            tvTitle = itemView.findViewById(R.id.tvBookTitle);
            tvAuthor = itemView.findViewById(R.id.tvBookAuthor);
            tvStock = itemView.findViewById(R.id.tvBookStock);
            btnRemove = itemView.findViewById(R.id.btnRemove);
        }
    }
}
