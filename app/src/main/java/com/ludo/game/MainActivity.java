package com.ludo.game;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "LudoGamePrefs";
    public static final String KEY_SAVED_STATE = "saved_game_json";

    private Button btnResume;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnResume = findViewById(R.id.btnResume);
        Button btnVsCpu = findViewById(R.id.btnVsCpu);
        Button btn2Players = findViewById(R.id.btn2Players);
        Button btn4Players = findViewById(R.id.btn4Players);

        btnResume.setOnClickListener(v -> startGame("RESUME"));
        btnVsCpu.setOnClickListener(v -> startGame("CPU"));
        btn2Players.setOnClickListener(v -> startGame("2P"));
        btn4Players.setOnClickListener(v -> startGame("4P"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String saved = prefs.getString(KEY_SAVED_STATE, "");
        btnResume.setVisibility(saved.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void startGame(String mode) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra("MODE", mode);
        startActivity(intent);
    }
}
