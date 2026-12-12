package com.grouptwo.ourtimes.ui.gallery;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;

import java.util.ArrayList;
import java.util.List;

public class MemoryGalleryItem {
    public final MemoryEntity memory;

    public MemoryGalleryItem(MemoryEntity memory) {
        this.memory = memory;
    }

    /** Wraps a memory loaded from Room for display in the gallery grid. */
    public static MemoryGalleryItem fromEntity(MemoryEntity memory) {
        return new MemoryGalleryItem(memory);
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
