package com.minotongs.minotongs;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {MatchSession.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {
    private static AppDatabase instance;

    public abstract MatchDao matchDao();

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "mino_tongs_db")
                    .fallbackToDestructiveMigration()
                    .allowMainThreadQueries() // Using main thread for simplicity in this case
                    .build();
        }
        return instance;
    }
}