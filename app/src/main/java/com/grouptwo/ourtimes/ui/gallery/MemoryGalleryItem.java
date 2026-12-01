package com.grouptwo.ourtimes.ui.gallery;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;

import java.util.ArrayList;
import java.util.List;

public class MemoryGalleryItem {
    public final MemoryEntity memory;

    @DrawableRes
    public final int placeholderResId;

    @Nullable
    public final String attachmentUrl;

    public MemoryGalleryItem(MemoryEntity memory, @DrawableRes int placeholderResId, @Nullable String attachmentUrl) {
        this.memory = memory;
        this.placeholderResId = placeholderResId;
        this.attachmentUrl = attachmentUrl;
    }

    // Placeholder icons cycled by id until real photo attachments are loaded (keeps the grid varied)
    // TODO: Update once adding/updated is verified working
    private static final int[] PLACEHOLDER_ICONS = {
            android.R.drawable.ic_menu_camera,
            android.R.drawable.ic_menu_gallery,
            android.R.drawable.ic_menu_compass,
            android.R.drawable.ic_menu_mapmode,
            android.R.drawable.ic_menu_edit,
            android.R.drawable.ic_menu_myplaces
    };

    /** Wraps a memory loaded from Room for display in the gallery grid. */
    public static MemoryGalleryItem fromEntity(MemoryEntity memory) {
        int icon = PLACEHOLDER_ICONS[Math.abs(memory.id) % PLACEHOLDER_ICONS.length];
        // TODO: pass the first attachment's URI once attachments are stored
        return new MemoryGalleryItem(memory, icon, null);
    }

    public static List<MemoryGalleryItem> fromEntities(@Nullable List<MemoryEntity> memories) {
        List<MemoryGalleryItem> items = new ArrayList<>();
        if (memories == null) {
            return items;
        }
        for (MemoryEntity memory : memories) {
            items.add(fromEntity(memory));
        }
        return items;
    }
}
