package com.grouptwo.ourtimes.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.grouptwo.ourtimes.data.dao.MemoryDao;
import com.grouptwo.ourtimes.data.entity.MemoryEntity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single Room database for the app, stored on-device as an SQLite file ("ourtimes.db").
 *
 * Kept as a singleton because opening a Room database is expensive and every
 * repository should share the same connection.
 * https://developer.android.com/training/data-storage/room
 */
@Database(
        entities = MemoryEntity.class,
        version = 2
)
public abstract class AppDatabase extends RoomDatabase {

    public static final Migration MIGRATION_1_2 = new Migration(1,2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("DROP TABLE IF EXISTS memory_attachments");
            db.execSQL("DROP TABLE IF EXISTS attachment");

            db.execSQL("ALTER TABLE memory ADD COLUMN attachment_uri TEXT");
        }
    };

    private static final String DATABASE_NAME = "ourtimes.db";

    // Fills an empty database with the gallery's sample memories so the app isn't blank
    // before the Edit screen (Task 2) exists. Set to false for the Assignment 4 release.
    private static final boolean SEED_SAMPLE_DATA = true;

    /**
     * Room refuses to run blocking queries on the main thread (it would freeze the UI),
     * so all writes go through this small background pool.
     */
    public static final ExecutorService databaseExecutor = Executors.newFixedThreadPool(4);

    private static volatile AppDatabase instance;

    public abstract MemoryDao memoryDao();

    public static AppDatabase getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, DATABASE_NAME)
                            .addMigrations(MIGRATION_1_2)
                            .addCallback(seedCallback)
                            .build();
                }
            }
        }
        return instance;
    }

    // Runs once, the first time the database file is created on the device
    private static final RoomDatabase.Callback seedCallback = new RoomDatabase.Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);

            if (!SEED_SAMPLE_DATA) {
                return;
            }

            databaseExecutor.execute(() -> {
                MemoryDao dao = instance.memoryDao();
                if (dao.count() == 0) {
                    for (MemoryEntity memory : SampleData.memories(System.currentTimeMillis())) {
                        dao.insert(memory);
                    }
                }
            });
        }
    };
}
