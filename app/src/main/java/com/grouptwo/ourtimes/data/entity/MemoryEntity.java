package com.grouptwo.ourtimes.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "memory")
public class MemoryEntity {
    // The user won't have over 2,147,483,647 memories
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String title;
    public String description;

    public int rating;

    // Unix epoch timestamp (of the memory as it happened, not the entity creation date)
    public long timestamp;

    public String location;

    @ColumnInfo(name = "attachment_uri")
    public String attachmentUri;

    public MemoryEntity() {
    }

    /* Constructor for sample data. Room doesn't like an Entity having multiple constructors,
        so this is annotated with 'ignore' to hide it from Room
         while ensuring it can still be used within SampleData. */
    // https://stackoverflow.com/a/57113185 (relevant bit at end of answer)
    @Ignore
    public MemoryEntity(
            @NonNull String title,
            @NonNull String description,
            int rating,
            long timestamp,
            @NonNull String location
    ) {
        this.title = title;
        this.description = description;
        this.rating = rating;
        this.timestamp = timestamp;
        this.location = location;
    }

    // Constructor for updating existing memory
    @Ignore
    public MemoryEntity(
            int id,
            @NonNull String title,
            @NonNull String description,
            int rating,
            long timestamp,
            @NonNull String location,
            String attachmentUri
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.rating = rating;
        this.timestamp = timestamp;
        this.location = location;
        this.attachmentUri = attachmentUri;
    }

    // Constructor for adding new memory
    @Ignore
    public MemoryEntity(
            @NonNull String title,
            @NonNull String description,
            int rating,
            long timestamp,
            @NonNull String location,
            String attachmentUri
    ) {
        this.title = title;
        this.description = description;
        this.rating = rating;
        this.timestamp = timestamp;
        this.location = location;
        this.attachmentUri = attachmentUri;
    }
}
