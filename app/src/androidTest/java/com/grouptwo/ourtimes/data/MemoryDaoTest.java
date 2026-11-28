package com.grouptwo.ourtimes.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.grouptwo.ourtimes.data.dao.MemoryDao;
import com.grouptwo.ourtimes.data.entity.MemoryEntity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/**
 * Instrumented tests for the Room DAO, using an in-memory database that is thrown away after each test.
 * Run on an emulator/device: ./gradlew connectedDebugAndroidTest
 * https://developer.android.com/training/data-storage/room/testing-db
 */
@RunWith(AndroidJUnit4.class)
public class MemoryDaoTest {
    private AppDatabase db;
    private MemoryDao dao;

    @Before
    public void createDb() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries() // acceptable in tests only
                .build();
        dao = db.memoryDao();
    }

    @After
    public void closeDb() {
        db.close();
    }

    private static MemoryEntity memory(String title, long timestamp) {
        MemoryEntity memory = new MemoryEntity();
        memory.title = title;
        memory.rating = 4;
        memory.timestamp = timestamp;
        memory.location = "Ottawa, ON";
        return memory;
    }

    @Test
    public void insert_assignsIdAndPersists() {
        long id = dao.insert(memory("Canal Walk", 1000L));

        assertTrue(id > 0);
        assertEquals(1, dao.count());
        assertEquals("Canal Walk", dao.getAllMemoriesSync().get(0).title);
    }

    @Test
    public void getAll_isSortedNewestFirst() {
        dao.insert(memory("Old", 1000L));
        dao.insert(memory("New", 3000L));
        dao.insert(memory("Middle", 2000L));

        List<MemoryEntity> all = dao.getAllMemoriesSync();

        assertEquals("New", all.get(0).title);
        assertEquals("Middle", all.get(1).title);
        assertEquals("Old", all.get(2).title);
    }

    @Test
    public void update_changesStoredRow() {
        long id = dao.insert(memory("Typo", 1000L));
        MemoryEntity stored = dao.getAllMemoriesSync().get(0);
        stored.title = "Fixed";
        stored.rating = 5;

        assertEquals(1, dao.update(stored));

        MemoryEntity reloaded = dao.getAllMemoriesSync().get(0);
        assertEquals(id, reloaded.id);
        assertEquals("Fixed", reloaded.title);
        assertEquals(5, reloaded.rating);
    }

    @Test
    public void delete_removesRow() {
        dao.insert(memory("Keep", 1000L));
        dao.insert(memory("Remove", 2000L));
        MemoryEntity toRemove = dao.getAllMemoriesSync().get(0);

        assertEquals(1, dao.delete(toRemove));
        assertEquals(1, dao.count());
        assertEquals("Keep", dao.getAllMemoriesSync().get(0).title);
    }
}
