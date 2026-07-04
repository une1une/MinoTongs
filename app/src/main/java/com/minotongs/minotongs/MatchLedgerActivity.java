package com.minotongs.minotongs;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Stack;

import androidx.appcompat.widget.PopupMenu;

public class MatchLedgerActivity extends AppCompatActivity {

    private EditText etBetAmount;
    private EditText etTableFee;
    private Spinner spinnerWinner;
    private TableLayout ledgerTable;
    private EditText etNewPlayerName;
    private LinearLayout layoutRoundPlayers;
    private MaterialButton btnAddPlayer;
    private MaterialButton btnWin;
    private ImageButton btnUndo;
    private ImageButton btnRedo;

    private final List<String> allPlayers = new ArrayList<>();
    private final List<List<Integer>> history = new ArrayList<>();
    private int[] playerCumulativeScores;

    // Undo/Redo Stacks
    private final Stack<RoundState> undoStack = new Stack<>();
    private final Stack<RoundState> redoStack = new Stack<>();

    // Data model for round state
    private static class RoundState {
        String winnerName;
        int betAmount;
        List<String> activePlayersInRound;

        RoundState(String winnerName, int betAmount, List<String> activePlayersInRound) {
            this.winnerName = winnerName;
            this.betAmount = betAmount;
            this.activePlayersInRound = new ArrayList<>(activePlayersInRound);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_match_ledger);

        // Extract Intent Data
        int initialBet = getIntent().getIntExtra("betAmount", 20);
        int initialFee = getIntent().getIntExtra("tongsFee", 10);
        List<String> names = getIntent().getStringArrayListExtra("playerNames");
        if (names != null) {
            allPlayers.addAll(names);
        }
        playerCumulativeScores = new int[allPlayers.size()];

        // Initialize Views
        Toolbar toolbar = findViewById(R.id.toolbar);
        etBetAmount = findViewById(R.id.et_bet_amount);
        etTableFee = findViewById(R.id.et_table_fee);
        spinnerWinner = findViewById(R.id.spinner_winner);
        ledgerTable = findViewById(R.id.ledgerTable);
        etNewPlayerName = findViewById(R.id.et_new_player_name);
        layoutRoundPlayers = findViewById(R.id.layout_round_players);
        btnAddPlayer = findViewById(R.id.btn_add_player);
        btnWin = findViewById(R.id.btn_win);
        ImageButton btnSettings = findViewById(R.id.btn_settings);
        btnUndo = findViewById(R.id.btn_undo);
        btnRedo = findViewById(R.id.btn_redo);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayShowTitleEnabled(false);

        etTableFee.setText(String.valueOf(initialFee));
        etBetAmount.setText(String.valueOf(initialBet));
        updateRoundCheckboxes();
        
        btnAddPlayer.setOnClickListener(v -> addNewPlayer());
        btnWin.setOnClickListener(v -> handleWin(null));
        // Settings Click
        btnSettings.setOnClickListener(this::showSettingsMenu);

        btnUndo.setOnClickListener(v -> performUndo());
        btnRedo.setOnClickListener(v -> performRedo());

        initializeTable();

        // Handle Read-Only mode
        if (getIntent().getBooleanExtra("READ_ONLY", false)) {
            btnAddPlayer.setVisibility(View.GONE);
            btnWin.setVisibility(View.GONE);
            btnUndo.setVisibility(View.GONE);
            btnRedo.setVisibility(View.GONE);
            etNewPlayerName.setVisibility(View.GONE);
            findViewById(R.id.section_round_players).setVisibility(View.GONE);
            String date = getIntent().getStringExtra("date");
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Match - " + date);
                getSupportActionBar().setDisplayShowTitleEnabled(true);
            }
        }
    }

    private void showSettingsMenu(View view) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenu().add("Save Match Session");
        popup.setOnMenuItemClickListener(item -> {
            if (item.getTitle() != null && item.getTitle().toString().equals("Save Match Session")) {
                saveMatchSession();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void saveMatchSession() {
        String currentDate = new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).format(Calendar.getInstance().getTime());
        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < allPlayers.size(); i++) {
            summary.append(allPlayers.get(i)).append(": ").append(playerCumulativeScores[i]);
            if (i < allPlayers.size() - 1) summary.append(", ");
        }

        MatchSession session = new MatchSession(currentDate, summary.toString());
        AppDatabase.getInstance(this).matchDao().insert(session);

        Toast.makeText(this, "Match saved successfully under today's date!", Toast.LENGTH_SHORT).show();

        // Redirect to MainActivity showing Logs tab
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("SHOW_LOGS", true);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void updateRoundCheckboxes() {
        layoutRoundPlayers.removeAllViews();
        for (String name : allPlayers) {
            CheckBox cb = new CheckBox(this);
            cb.setText(name);
            cb.setTextColor(Color.WHITE);
            cb.setChecked(true);
            cb.setOnCheckedChangeListener((buttonView, isChecked) -> setupWinnerSpinner());
            layoutRoundPlayers.addView(cb);
        }
        setupWinnerSpinner();
    }

    private void setupWinnerSpinner() {
        List<String> activeInRound = new ArrayList<>();
        for (int i = 0; i < layoutRoundPlayers.getChildCount(); i++) {
            CheckBox cb = (CheckBox) layoutRoundPlayers.getChildAt(i);
            if (cb.isChecked()) {
                activeInRound.add(cb.getText().toString());
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, activeInRound);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerWinner.setAdapter(adapter);
    }

    private void initializeTable() {
        ledgerTable.removeAllViews();
        
        // Header Row
        TableRow headerRow = new TableRow(this);
        headerRow.setBackgroundColor(ContextCompat.getColor(this, R.color.ledger_header));
        headerRow.addView(createCell("#", true, false));
        
        for (String name : allPlayers) {
            headerRow.addView(createCell(name, true, false));
        }
        ledgerTable.addView(headerRow);

        // Re-render History Rows as Cumulative Balances
        int[] runningTotal = new int[allPlayers.size()];
        for (int r = 0; r < history.size(); r++) {
            TableRow row = new TableRow(this);
            row.setBackgroundColor(Color.WHITE);
            row.addView(createCell(String.valueOf(r + 1), false, false));
            List<Integer> roundDeltas = history.get(r);
            for (int i = 0; i < allPlayers.size(); i++) {
                int delta = (i < roundDeltas.size()) ? roundDeltas.get(i) : 0;
                runningTotal[i] += delta;
                row.addView(createCell(String.valueOf(runningTotal[i]), false, true));
            }
            ledgerTable.addView(row);
        }

        updateSigmaRow();
    }

    private void addNewPlayer() {
        String name = etNewPlayerName.getText().toString().trim();
        if (name.isEmpty()) return;
        if (allPlayers.contains(name)) {
            Toast.makeText(this, "Player already exists", Toast.LENGTH_SHORT).show();
            return;
        }

        allPlayers.add(name);
        int[] newCumulativeScores = new int[allPlayers.size()];
        System.arraycopy(playerCumulativeScores, 0, newCumulativeScores, 0, playerCumulativeScores.length);
        playerCumulativeScores = newCumulativeScores;

        etNewPlayerName.setText("");
        updateRoundCheckboxes();
        initializeTable();
    }

    private void handleWin(RoundState redoState) {
        int bet;
        String winnerName;
        List<String> activeInRound = new ArrayList<>();

        if (redoState != null) {
            // This is a REDO operation
            bet = redoState.betAmount;
            winnerName = redoState.winnerName;
            activeInRound = redoState.activePlayersInRound;
            undoStack.push(redoState);
        } else {
            // Normal WIN click
            try {
                String betText = etBetAmount.getText().toString();
                bet = betText.isEmpty() ? 20 : Integer.parseInt(betText);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid Bet", Toast.LENGTH_SHORT).show();
                return;
            }

            Object selectedWinner = spinnerWinner.getSelectedItem();
            if (selectedWinner == null) {
                Toast.makeText(this, "Select a winner", Toast.LENGTH_SHORT).show();
                return;
            }
            winnerName = selectedWinner.toString();

            for (int i = 0; i < layoutRoundPlayers.getChildCount(); i++) {
                CheckBox cb = (CheckBox) layoutRoundPlayers.getChildAt(i);
                if (cb.isChecked()) {
                    activeInRound.add(cb.getText().toString());
                }
            }

            if (activeInRound.size() < 2) {
                Toast.makeText(this, "At least 2 players required for a round", Toast.LENGTH_SHORT).show();
                return;
            }

            // Save state for undo
            RoundState currentState = new RoundState(winnerName, bet, activeInRound);
            undoStack.push(currentState);
            redoStack.clear();
        }
        
        int roundPlayerCount = activeInRound.size();
        // Formula: ((Active Players - 1) * Bet) - 10
        int winnerGain = (roundPlayerCount - 1) * bet - 10;
        List<Integer> roundDeltas = new ArrayList<>();

        for (int i = 0; i < allPlayers.size(); i++) {
            String player = allPlayers.get(i);
            int delta = 0;
            if (activeInRound.contains(player)) {
                if (player.equals(winnerName)) {
                    delta = winnerGain;
                } else {
                    delta = -bet;
                }
            }
            playerCumulativeScores[i] += delta;
            roundDeltas.add(delta);
        }

        history.add(roundDeltas);
        
        // Append row using current cumulative scores
        addRoundRowToTable(history.size(), playerCumulativeScores);
        updateSigmaRow();
    }

    private void addRoundRowToTable(int roundNum, int[] cumulativeScores) {
        TableRow row = new TableRow(this);
        row.setBackgroundColor(Color.WHITE);
        row.addView(createCell(String.valueOf(roundNum), false, false));
        for (int score : cumulativeScores) {
            row.addView(createCell(String.valueOf(score), false, true));
        }
        // Insert before the Sigma row
        int sigmaIndex = ledgerTable.getChildCount() - 1;
        if (sigmaIndex < 0) sigmaIndex = 0;
        ledgerTable.addView(row, sigmaIndex);
    }

    private void performUndo() {
        if (undoStack.isEmpty()) {
            Toast.makeText(this, "Nothing to undo", Toast.LENGTH_SHORT).show();
            return;
        }

        RoundState lastState = undoStack.pop();
        redoStack.push(lastState);

        if (!history.isEmpty()) {
            List<Integer> lastDeltas = history.remove(history.size() - 1);
            // Subtract deltas to revert cumulative score
            for (int i = 0; i < playerCumulativeScores.length; i++) {
                if (i < lastDeltas.size()) {
                    playerCumulativeScores[i] -= lastDeltas.get(i);
                }
            }
            initializeTable();
        }
    }

    private void performRedo() {
        if (redoStack.isEmpty()) {
            Toast.makeText(this, "Nothing to redo", Toast.LENGTH_SHORT).show();
            return;
        }

        RoundState stateToRedo = redoStack.pop();
        handleWin(stateToRedo);
    }

    private void updateSigmaRow() {
        // Remove the existing Total row if it exists (it should be at the bottom)
        int lastIndex = ledgerTable.getChildCount() - 1;
        if (lastIndex >= 0) {
            View lastView = ledgerTable.getChildAt(lastIndex);
            if (lastView instanceof TableRow) {
                TableRow lastRow = (TableRow) lastView;
                if (lastRow.getChildCount() > 0 && lastRow.getChildAt(0) instanceof TextView) {
                    TextView firstCell = (TextView) lastRow.getChildAt(0);
                    if ("Total".equals(firstCell.getText().toString())) {
                        ledgerTable.removeViewAt(lastIndex);
                    }
                }
            }
        }

        // Create and add the single updated Total row at the absolute bottom
        TableRow sigmaRow = new TableRow(this);
        sigmaRow.setBackgroundColor(ContextCompat.getColor(this, R.color.ledger_sigma));
        sigmaRow.addView(createCell("Total", true, false));

        for (int i = 0; i < allPlayers.size(); i++) {
            int total = playerCumulativeScores[i];
            TextView cell = createCell(String.valueOf(total), true, false);
            cell.setTextColor(Color.BLACK);
            sigmaRow.addView(cell);
        }
        ledgerTable.addView(sigmaRow);
    }

    private TextView createCell(String text, boolean isHeader, boolean isScore) {
        TextView tv = new TextView(this);
        tv.setPadding(32, 16, 32, 16);
        tv.setGravity(Gravity.CENTER);
        tv.setBackgroundResource(R.drawable.bg_ledger_cell);
        tv.setMinWidth(120);

        if (isHeader) {
            tv.setText(text);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setTextColor(Color.DKGRAY);
        } else if (isScore) {
            int value = Integer.parseInt(text);
            tv.setTypeface(null, Typeface.BOLD);
            if (value >= 0) {
                tv.setTextColor(ContextCompat.getColor(this, R.color.score_positive));
                tv.setText(text); // Clean number without plus sign
            } else {
                tv.setTextColor(ContextCompat.getColor(this, R.color.score_negative));
                tv.setText(text); // Explicit minus sign
            }
        } else {
            tv.setText(text);
            tv.setTextColor(Color.GRAY);
        }
        return tv;
    }
}