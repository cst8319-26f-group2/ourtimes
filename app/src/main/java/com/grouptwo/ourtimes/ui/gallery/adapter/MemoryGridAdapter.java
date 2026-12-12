package com.grouptwo.ourtimes.ui.gallery.adapter;

import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.grouptwo.ourtimes.Constants;
import com.grouptwo.ourtimes.databinding.ItemMemoryGridBinding;
import com.grouptwo.ourtimes.ui.gallery.MemoryGalleryItem;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MemoryGridAdapter extends RecyclerView.Adapter<MemoryViewHolder> {
    private final List<MemoryGalleryItem> items;
    private final OnMemoryClickListener listener;
    private final SimpleDateFormat dateFormat;

    public MemoryGridAdapter(OnMemoryClickListener listener) {
        this.listener = listener;

        items = new ArrayList<>();
        dateFormat = new SimpleDateFormat(Constants.DATE_FMT, Locale.getDefault());
    }

    // TODO: If we have time consider optimizing (allow for partial updates rather than solely full clears/recreations)
    public void setItems(List<MemoryGalleryItem> newItems) {
        items.clear();

        if (newItems != null) {
            items.addAll(newItems);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MemoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMemoryGridBinding binding = ItemMemoryGridBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MemoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull MemoryViewHolder holder, int position) {
        holder.bind(items.get(position), listener, dateFormat);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}
