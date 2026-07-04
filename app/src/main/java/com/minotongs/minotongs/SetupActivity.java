package com.minotongs.minotongs;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class SetupActivity extends AppCompatActivity {

    private TextInputEditText etDate;
    private AutoCompleteTextView spinnerPlayers;
    private TextInputEditText etBetAmount;
    private TextInputEditText etTongsFee;
    private LinearLayout playerListContainer;

    private final Calendar calendar = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        // Initialize Views
        Toolbar toolbar = findViewById(R.id.toolbar);
        etDate = findViewById(R.id.et_date);
        spinnerPlayers = findViewById(R.id.spinner_players);
        etBetAmount = findViewById(R.id.et_bet_amount);
        etTongsFee = findViewById(R.id.et_tongs_fee);
        playerListContainer = findViewById(R.id.playerListContainer);
        MaterialButton btnStartMatch = findViewById(R.id.btn_start_match);

        // Setup Toolbar
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        // Setup Date Picker
        etDate.setOnClickListener(v -> showDatePicker());

        // Setup Player Spinner
        String[] counts = {"2 Players", "3 Players", "4 Players", "5 Players", "6 Players", "7 Players"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, counts);
        spinnerPlayers.setAdapter(adapter);
        spinnerPlayers.setOnItemClickListener((parent, view, position, id) -> {
            int count = position + 2;
            updatePlayerList(count);
        });

        // Default: 6 Players
        updatePlayerList(6);

        // Start Match Button
        btnStartMatch.setOnClickListener(v -> startMatch());
    }

    private void showDatePicker() {
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            String date = String.format(Locale.getDefault(), "%02d/%02d/%d", month + 1, dayOfMonth, year);
            etDate.setText(date);
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updatePlayerList(int count) {
        playerListContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 1; i <= count; i++) {
            View itemView = inflater.inflate(R.layout.item_player_setup, playerListContainer, false);
            TextView tvIndex = itemView.findViewById(R.id.tv_player_index);
            EditText etName = itemView.findViewById(R.id.et_player_name);

            tvIndex.setText(String.format(Locale.getDefault(), "%02d", i));
            etName.setHint(getString(R.string.hint_player_name, i));
            playerListContainer.addView(itemView);
        }
    }

    private void startMatch() {
        if (etDate.getText() == null || etBetAmount.getText() == null || etTongsFee.getText() == null) return;

        String date = etDate.getText().toString();
        String betAmount = etBetAmount.getText().toString();
        String tongsFee = etTongsFee.getText().toString();
        ArrayList<String> playerNames = new ArrayList<>();

        for (int i = 0; i < playerListContainer.getChildCount(); i++) {
            View view = playerListContainer.getChildAt(i);
            EditText etName = view.findViewById(R.id.et_player_name);
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                name = "Player " + (i + 1);
            }
            playerNames.add(name);
        }

        if (betAmount.isEmpty() || tongsFee.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, MatchLedgerActivity.class);
        intent.putExtra("date", date);
        try {
            intent.putExtra("betAmount", Integer.parseInt(betAmount));
            intent.putExtra("tongsFee", Integer.parseInt(tongsFee));
        } catch (NumberFormatException e) {
            intent.putExtra("betAmount", 20);
            intent.putExtra("tongsFee", 10);
        }
        intent.putStringArrayListExtra("playerNames", playerNames);
        startActivity(intent);
    }
}