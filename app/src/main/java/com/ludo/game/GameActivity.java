package com.ludo.game;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class GameActivity extends AppCompatActivity {

    private LudoEngine engine;
    private LudoBoardView boardView;
    private TextView tvTurnInfo, tvStatus, tvSubStatus;
    private Button btnRollDice, btnSound;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean soundEnabled = true;
    private ToneGenerator toneGenerator;

    private final int[] bannerColors = {
            Color.parseColor("#E53935"),
            Color.parseColor("#43A047"),
            Color.parseColor("#FBC02D"),
            Color.parseColor("#1E88E5")
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
        } catch (Exception ignored) {}

        boardView = findViewById(R.id.ludoBoardView);
        tvTurnInfo = findViewById(R.id.tvTurnInfo);
        tvStatus = findViewById(R.id.tvStatus);
        tvSubStatus = findViewById(R.id.tvSubStatus);
        btnRollDice = findViewById(R.id.btnRollDice);
        btnSound = findViewById(R.id.btnSound);
        Button btnBack = findViewById(R.id.btnBack);

        engine = new LudoEngine();
        String mode = getIntent().getStringExtra("MODE");
        if ("RESUME".equals(mode)) {
            SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
            String saved = prefs.getString(MainActivity.KEY_SAVED_STATE, "");
            if (!engine.fromJson(saved)) {
                engine.setupMode("CPU");
            }
        } else {
            engine.setupMode(mode == null ? "CPU" : mode);
            saveState();
        }

        boardView.setEngine(engine, tokenIndex -> {
            playBeep(ToneGenerator.TONE_PROP_BEEP);
            if (engine.moveToken(tokenIndex)) {
                saveState();
                updateUI();
                checkWinOrCpu();
            }
        });

        btnRollDice.setOnClickListener(v -> {
            if (engine.winner != -1 || engine.awaitingMove || engine.cpuPlayers[engine.currentPlayer]) return;
            performDiceRoll();
        });

        btnSound.setOnClickListener(v -> {
            soundEnabled = !soundEnabled;
            btnSound.setText(soundEnabled ? "SFX: ON" : "SFX: OFF");
        });

        btnBack.setOnClickListener(v -> {
            saveState();
            finish();
        });

        updateUI();
        checkWinOrCpu();
    }

    private void performDiceRoll() {
        btnRollDice.setEnabled(false);
        btnRollDice.setText("ROLLING...");
        playBeep(ToneGenerator.TONE_PROP_ACK);

        handler.postDelayed(() -> {
            engine.rollDice();
            saveState();
            updateUI();
            checkWinOrCpu();
        }, 380);
    }

    private void checkWinOrCpu() {
        if (engine.winner != -1) {
            clearSavedState();
            playBeep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD);
            new AlertDialog.Builder(this)
                    .setTitle("GAME OVER!")
                    .setMessage(LudoEngine.PLAYER_NAMES[engine.winner] + " WINS THE MATCH!")
                    .setCancelable(false)
                    .setPositiveButton("PLAY AGAIN", (d, w) -> {
                        engine.setupMode("CPU");
                        saveState();
                        updateUI();
                    })
                    .setNegativeButton("HOME", (d, w) -> finish())
                    .show();
            return;
        }

        if (engine.cpuPlayers[engine.currentPlayer]) {
            if (!engine.awaitingMove) {
                handler.postDelayed(this::performDiceRoll, 650);
            } else {
                handler.postDelayed(() -> {
                    int best = engine.chooseBestCpuToken();
                    if (best != -1) {
                        playBeep(ToneGenerator.TONE_PROP_BEEP);
                        engine.moveToken(best);
                        saveState();
                        updateUI();
                        checkWinOrCpu();
                    }
                }, 650);
            }
        }
    }

    private void updateUI() {
        int p = engine.currentPlayer;
        tvTurnInfo.setText(LudoEngine.PLAYER_NAMES[p] + (engine.cpuPlayers[p] ? " (CPU)" : "") + " TURN");
        tvTurnInfo.setTextColor(bannerColors[p]);
        tvStatus.setText(engine.lastMessage);

        if (engine.diceValue > 0) {
            btnRollDice.setText("DICE: " + engine.diceValue);
        } else {
            btnRollDice.setText("ROLL DICE");
        }

        boolean canClickRoll = (engine.winner == -1 && !engine.awaitingMove && !engine.cpuPlayers[p]);
        btnRollDice.setEnabled(canClickRoll);
        tvSubStatus.setText(engine.awaitingMove ? "Tap a highlighted token on board" : "Ready to roll");
        boardView.invalidate();
    }

    private void playBeep(int tone) {
        if (soundEnabled && toneGenerator != null) {
            try {
                toneGenerator.startTone(tone, 100);
            } catch (Exception ignored) {}
        }
    }

    private void saveState() {
        if (engine.winner != -1) return;
        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(MainActivity.KEY_SAVED_STATE, engine.toJson()).apply();
    }

    private void clearSavedState() {
        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
        prefs.edit().remove(MainActivity.KEY_SAVED_STATE).apply();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (toneGenerator != null) {
            toneGenerator.release();
        }
    }
}
