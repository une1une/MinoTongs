package com.minotongs.minotongs;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView tvPlaceholder;
    private RecyclerView rvLogs;
    private LogsAdapter logsAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Views
        Toolbar toolbar = findViewById(R.id.toolbar);
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add);
        tvPlaceholder = findViewById(R.id.tv_placeholder);
        rvLogs = findViewById(R.id.rv_logs);
        ImageButton btnSettings = findViewById(R.id.btn_settings);

        setupRecyclerView();

        // Setup Toolbar
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(""); // We use the Toolbar's title or custom view
        }

        // Apply Window Insets for Edge-to-Edge feel
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0); // Bottom padding handled by BottomNav
            return insets;
        });

        // FAB Click Listener
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SetupActivity.class);
            startActivity(intent);
        });

        // Settings Click Listener
        btnSettings.setOnClickListener(v -> Toast.makeText(MainActivity.this, R.string.msg_settings_clicked, Toast.LENGTH_SHORT).show());

        // Bottom Navigation Listener
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_score) {
                tvPlaceholder.setVisibility(View.VISIBLE);
                rvLogs.setVisibility(View.GONE);
                tvPlaceholder.setText(R.string.title_score);
                return true;
            } else if (itemId == R.id.nav_players) {
                tvPlaceholder.setVisibility(View.VISIBLE);
                rvLogs.setVisibility(View.GONE);
                tvPlaceholder.setText(R.string.title_players);
                return true;
            } else if (itemId == R.id.nav_logs) {
                tvPlaceholder.setText(R.string.title_logs);
                showLogs();
                return true;
            }
            return false;
        });

        // Check if we should show logs immediately (after saving)
        if (getIntent().getBooleanExtra("SHOW_LOGS", false)) {
            bottomNavigationView.setSelectedItemId(R.id.nav_logs);
        }
    }

    private void setupRecyclerView() {
        logsAdapter = new LogsAdapter(session -> {
            // Re-open historical view as read-only
            Intent intent = new Intent(this, MatchLedgerActivity.class);
            intent.putExtra("READ_ONLY", true);
            intent.putExtra("date", session.date);
            startActivity(intent);
        });
        rvLogs.setLayoutManager(new LinearLayoutManager(this));
        rvLogs.setAdapter(logsAdapter);
    }

    private void showLogs() {
        tvPlaceholder.setVisibility(View.GONE);
        rvLogs.setVisibility(View.VISIBLE);
        
        List<MatchSession> sessions = AppDatabase.getInstance(this).matchDao().getAllSessions();
        logsAdapter.setLogs(sessions);
    }

    @Override
    protected void onNewIntent(@androidx.annotation.NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.getBooleanExtra("SHOW_LOGS", false)) {
            BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
            bottomNavigationView.setSelectedItemId(R.id.nav_logs);
        }
    }
}