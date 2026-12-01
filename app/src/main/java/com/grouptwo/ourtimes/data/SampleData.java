package com.grouptwo.ourtimes.data;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Sample memories used to seed a fresh database (see AppDatabase.SEED_SAMPLE_DATA).
 * These are the same placeholders the gallery used before it was connected to Room.
 */
public final class SampleData {
    private static final long DAY_MS = 86_400_000L;

    private SampleData() {
    }

    public static List<MemoryEntity> memories(long now) {
        List<MemoryEntity> samples = new ArrayList<>();

        samples.add(new MemoryEntity("Parliament Hill Sunset", "Walked along the river after class.",
                5, now - (DAY_MS * 14), "Ottawa, ON"));
        samples.add(new MemoryEntity("Rideau Canal Walk", "Grabbed hot chocolate by the locks.",
                4, now - (DAY_MS * 10), "Ottawa, ON"));
        samples.add(new MemoryEntity("Rogers Centre Game", "Great seats near third base.",
                5, now - (DAY_MS * 7), "Toronto, ON"));
        samples.add(new MemoryEntity("Gatineau Park Hike", "Lookout trail before the snow.",
                5, now - (DAY_MS * 5), "Chelsea, QC"));
        samples.add(new MemoryEntity("Sprint 2 UML Session", "Finalized the ER and MVVM diagrams.",
                3, now - (DAY_MS * 2), "Algonquin College"));
        samples.add(new MemoryEntity("ByWard Market Lunch", "Tried a new spot downtown.",
                4, now - DAY_MS, "Ottawa, ON"));

        return samples;
    }
}
