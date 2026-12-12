package com.grouptwo.ourtimes.data;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;

/**
 * Business rules a memory must satisfy before it is written to the database.
 *
 * Kept free of Android classes on purpose so it can be unit tested on the JVM
 * (see MemoryValidatorTest) and run in CI without an emulator.
 */
public final class MemoryValidator {
    public static final int MIN_RATING = 1;
    public static final int MAX_RATING = 5;
    public static final int MAX_TITLE_LENGTH = 100;
    public static final int MAX_DESCRIPTION_LENGTH = 2000;
    public static final int MAX_LOCATION_LENGTH = 200;

    private MemoryValidator() {
    }

    /**
     * @return null if the memory is valid, otherwise a message that can be shown to the user
     */
    public static String validate(MemoryEntity memory) {
        if (memory == null) {
            return "Memory is missing";
        }
        if (memory.title == null || memory.title.trim().isEmpty()) {
            return "Title is required";
        }
        if (memory.title.trim().length() > MAX_TITLE_LENGTH) {
            return "Title must be " + MAX_TITLE_LENGTH + " characters or fewer";
        }
        if (memory.rating < MIN_RATING || memory.rating > MAX_RATING) {
            return "Rating must be between " + MIN_RATING + " and " + MAX_RATING;
        }
        if (memory.timestamp <= 0) {
            return "Date is required";
        }
                // Validate optional memory description.
        if (memory.description != null &&
                memory.description.length() > MAX_DESCRIPTION_LENGTH) {
            return "Description must be " +
                    MAX_DESCRIPTION_LENGTH + " characters or fewer";
        }

        // Validate optional memory location.
        if (memory.location != null &&
                memory.location.length() > MAX_LOCATION_LENGTH) {
            return "Location must be " +
                    MAX_LOCATION_LENGTH + " characters or fewer";
        }
        return null;
    }

    public static boolean isValid(MemoryEntity memory) {
        return validate(memory) == null;
    }
}
