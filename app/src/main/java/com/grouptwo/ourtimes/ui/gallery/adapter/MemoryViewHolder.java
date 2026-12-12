package com.grouptwo.ourtimes.ui.gallery.adapter;

import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.recyclerview.widget.RecyclerView;

import com.grouptwo.ourtimes.R;
import com.grouptwo.ourtimes.databinding.ItemMemoryGridBinding;
import com.grouptwo.ourtimes.ui.gallery.MemoryGalleryItem;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MemoryViewHolder extends RecyclerView.ViewHolder {
    private String TAG = "MemoryViewHolder";
    private final ItemMemoryGridBinding binding;

    public MemoryViewHolder(@NonNull ItemMemoryGridBinding binding) {
        super(binding.getRoot());

        this.binding = binding;
    }

    public void bind(final MemoryGalleryItem item, final OnMemoryClickListener listener, SimpleDateFormat dateFormat) {
        if (item.memory.attachmentUri != null) {
            try {
                binding.ivMemoryThumbnail.setImageURI(Uri.parse(item.memory.attachmentUri));
            } catch (Exception e) {
                Log.w(TAG, "bind: Unknown exception when parsing image URI");
                setThumbnailToPlaceholder();
            }
        } else {
            setThumbnailToPlaceholder();
        }

        binding.tvMemoryTitle.setText(item.memory.title);

        String formattedDate = dateFormat.format(new Date(item.memory.timestamp));

        if (item.memory.location != null && !item.memory.location.isEmpty()) {
            binding.tvMemoryMeta.setText(String.format(Locale.getDefault(), "%s - %s", formattedDate, item.memory.location));
        } else {
            binding.tvMemoryMeta.setText(formattedDate);
        }

        binding.memoryRating.setRating(item.memory.rating);

        binding.getRoot().setOnClickListener(v -> {
            if (listener != null) {
                listener.onMemoryClick(item);
            }
        });
    }

    private void setThumbnailToPlaceholder() {
        Drawable d = AppCompatResources.getDrawable(itemView.getContext(), R.drawable.placeholder);
        if (d != null) {
            binding.ivMemoryThumbnail.setImageDrawable(d);
        } else {
            Log.w(TAG, "setThumbnailToPlaceholder: getDrawable returned null!");
        }
    }
}
