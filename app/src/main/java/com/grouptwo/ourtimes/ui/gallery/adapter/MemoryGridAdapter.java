package com.grouptwo.ourtimes.ui.gallery.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.grouptwo.ourtimes.Constants;
import com.grouptwo.ourtimes.databinding.ItemMemoryGridBinding;
import com.grouptwo.ourtimes.ui.gallery.MemoryGalleryItem;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MemoryGridAdapter extends RecyclerView.Adapter<MemoryViewHolder> {
    private static final String PAYLOAD = "permission";
    private boolean permissionGranted = false;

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

    /** Currently expects only 'permission' payload but without a verification (for speed),
     *   so if another payload is implemented this needs to be updated. */
    @Override
    public void onBindViewHolder(@NonNull MemoryViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.isEmpty()) {
            holder.bind(items.get(position), listener, permissionGranted, dateFormat);
        } else {
            // Permissions changed, re-bind just the thumbnails
            holder.bindThumbnail(items.get(position), permissionGranted);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull MemoryViewHolder holder, int position) {
        holder.bind(items.get(position), listener, permissionGranted, dateFormat);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    // TODO: What if this is called before binding is complete? Is that possible?
    //  Also check safety of notifyItemRangeChanged (what if the range is not what's expected?)
    public void setPermissionGranted(boolean granted) {
        if (permissionGranted == granted) {
            return;
        }
        permissionGranted = granted;
        notifyItemRangeChanged(0, getItemCount(), PAYLOAD);
    }
}
