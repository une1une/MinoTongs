package com.minotongs.minotongs;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface MatchDao {
    @Insert
    void insert(MatchSession session);

    @Query("SELECT * FROM match_history ORDER BY id DESC")
    List<MatchSession> getAllSessions();
}