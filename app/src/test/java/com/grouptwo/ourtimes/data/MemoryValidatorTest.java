package com.grouptwo.ourtimes.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;

import org.junit.Test;

/**
 * JVM unit tests for the memory business rules (run in CI on every push / pull request).
 */
public class MemoryValidatorTest {

    private static MemoryEntity validMemory() {
        MemoryEntity memory = new MemoryEntity();
        memory.title = "Rideau Canal Walk";
        memory.description = "Hot chocolate by the locks";
        memory.rating = 4;
        memory.timestamp = 1_795_000_000_000L;
        memory.location = "Ottawa, ON";
        return memory;
    }

    @Test
    public void validMemory_passes() {
        assertNull(MemoryValidator.validate(validMemory()));
        assertTrue(MemoryValidator.isValid(validMemory()));
    }

    @Test
    public void nullMemory_fails() {
        assertNotNull(MemoryValidator.validate(null));
    }

    @Test
    public void missingTitle_fails() {
        MemoryEntity memory = validMemory();
        memory.title = null;
        assertEquals("Title is required", MemoryValidator.validate(memory));
    }

    @Test
    public void blankTitle_fails() {
        MemoryEntity memory = validMemory();
        memory.title = "   ";
        assertEquals("Title is required", MemoryValidator.validate(memory));
    }

    @Test
    public void tooLongTitle_fails() {
        MemoryEntity memory = validMemory();
        memory.title = new String(new char[MemoryValidator.MAX_TITLE_LENGTH + 1]).replace('\0', 'a');
        assertFalse(MemoryValidator.isValid(memory));
    }

    @Test
    public void ratingBoundaries() {
        MemoryEntity memory = validMemory();

        memory.rating = MemoryValidator.MIN_RATING;
        assertTrue(MemoryValidator.isValid(memory));
        memory.rating = MemoryValidator.MAX_RATING;
        assertTrue(MemoryValidator.isValid(memory));

        memory.rating = MemoryValidator.MIN_RATING - 1;
        assertFalse(MemoryValidator.isValid(memory));
        memory.rating = MemoryValidator.MAX_RATING + 1;
        assertFalse(MemoryValidator.isValid(memory));
    }

    @Test
    public void missingDate_fails() {
        MemoryEntity memory = validMemory();
        memory.timestamp = 0;
        assertEquals("Date is required", MemoryValidator.validate(memory));
    }

    @Test
    public void optionalFieldsMayBeEmpty() {
        MemoryEntity memory = validMemory();
        memory.description = null;
        memory.location = null;
        assertTrue(MemoryValidator.isValid(memory));
    }

    @Test
    public void sampleDataIsValid() {
        // The seed data must satisfy the same rules as user input
        for (MemoryEntity memory : SampleData.memories(System.currentTimeMillis())) {
            assertNull(memory.title, MemoryValidator.validate(memory));
        }
    }
}
