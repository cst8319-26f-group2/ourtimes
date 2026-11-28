package com.grouptwo.ourtimes.ui.gallery;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/**
 * Checks the mapping from database rows (MemoryEntity) to gallery grid items.
 */
public class MemoryGalleryItemTest {

    private static MemoryEntity memory(int id, String title) {
        MemoryEntity memory = new MemoryEntity();
        memory.id = id;
        memory.title = title;
        memory.rating = 3;
        memory.timestamp = 1_795_000_000_000L;
        return memory;
    }

    @Test
    public void fromEntities_null_returnsEmptyList() {
        assertTrue(MemoryGalleryItem.fromEntities(null).isEmpty());
    }

    @Test
    public void fromEntities_keepsOrderAndSize() {
        // The DAO already sorts newest first, so the mapping must not reorder
        List<MemoryEntity> memories = Arrays.asList(memory(3, "C"), memory(1, "A"), memory(2, "B"));

        List<MemoryGalleryItem> items = MemoryGalleryItem.fromEntities(memories);

        assertEquals(3, items.size());
        assertSame(memories.get(0), items.get(0).memory);
        assertSame(memories.get(1), items.get(1).memory);
        assertSame(memories.get(2), items.get(2).memory);
    }

    @Test
    public void fromEntity_usesPlaceholderUntilAttachmentsExist() {
        MemoryGalleryItem item = MemoryGalleryItem.fromEntity(memory(7, "Hike"));

        assertNull(item.attachmentUrl);
        assertTrue(item.placeholderResId != 0);
    }
}
