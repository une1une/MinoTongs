package com.minotongs.minotongs;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "match_history")
public class MatchSession {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String date;
    public String playersSummary; // Combined list of "Name: Balance"
    public String rawData; // JSON or serialized data for reconstruction if needed

    public MatchSession(String date, String playersSummary) {
        this.date = date;
        this.playersSummary = playersSummary;
    }
}