package com.ludo.game;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class LudoEngine {
    public static final int PLAYER_RED = 0;
    public static final int PLAYER_GREEN = 1;
    public static final int PLAYER_YELLOW = 2;
    public static final int PLAYER_BLUE = 3;

    public static final int MAX_STEPS = 56; // -1 = base, 0..50 = track, 51..55 = home col, 56 = finished
    public static final int[] START_OFFSETS = {0, 13, 26, 39};
    public static final Set<Integer> SAFE_CELLS = new HashSet<>(
            Arrays.asList(0, 8, 13, 21, 26, 34, 39, 47)
    );

    public static final String[] PLAYER_NAMES = {"RED", "GREEN", "YELLOW", "BLUE"};

    // 52 main track coordinates [row, col] in 15x15 grid
    public static final int[][] MAIN_TRACK = {
            {13,6},{12,6},{11,6},{10,6},{9,6},
            {8,5},{8,4},{8,3},{8,2},{8,1},{8,0},
            {7,0},{6,0},
            {6,1},{6,2},{6,3},{6,4},{6,5},
            {5,6},{4,6},{3,6},{2,6},{1,6},{0,6},
            {0,7},{0,8},
            {1,8},{2,8},{3,8},{4,8},{5,8},
            {6,9},{6,10},{6,11},{6,12},{6,13},{6,14},
            {7,14},{8,14},
            {8,13},{8,12},{8,11},{8,10},{8,9},
            {9,8},{10,8},{11,8},{12,8},{13,8},{14,8},
            {14,7},{14,6}
    };

    // Home stretch coordinates for each player (steps 51..55)
    public static final int[][][] HOME_STRETCH = {
            {{13,7},{12,7},{11,7},{10,7},{9,7}}, // Red
            {{7,1},{7,2},{7,3},{7,4},{7,5}},     // Green
            {{1,7},{2,7},{3,7},{4,7},{5,7}},     // Yellow
            {{7,13},{7,12},{7,11},{7,10},{7,9}}  // Blue
    };

    // Final home center coords (step 56)
    public static final int[][] HOME_FINISH = {
            {8,7}, {7,6}, {6,7}, {7,8}
    };

    // Base yard coordinates for each player's 4 tokens
    public static final float[][][] BASE_COORDS = {
            {{10.5f, 1.5f}, {10.5f, 3.5f}, {12.5f, 1.5f}, {12.5f, 3.5f}},     // Red
            {{1.5f, 1.5f},  {1.5f, 3.5f},  {3.5f, 1.5f},  {3.5f, 3.5f}},      // Green
            {{1.5f, 10.5f}, {1.5f, 12.5f}, {3.5f, 10.5f}, {3.5f, 12.5f}},     // Yellow
            {{10.5f, 10.5f},{10.5f, 12.5f},{12.5f, 10.5f},{12.5f, 12.5f}}     // Blue
    };

    public int[][] tokens = new int[4][4];
    public boolean[] activePlayers = new boolean[4];
    public boolean[] cpuPlayers = new boolean[4];
    public int currentPlayer = PLAYER_RED;
    public int diceValue = 0;
    public boolean awaitingMove = false;
    public int winner = -1;
    public String lastMessage = "Tap Roll Dice to start";

    private final Random random = new Random();

    public LudoEngine() {
        setupMode("CPU");
    }

    public void setupMode(String mode) {
        for (int p = 0; p < 4; p++) {
            Arrays.fill(tokens[p], -1);
            activePlayers[p] = false;
            cpuPlayers[p] = false;
        }
        if ("2P".equals(mode)) {
            activePlayers[PLAYER_RED] = true;
            activePlayers[PLAYER_YELLOW] = true;
        } else if ("4P".equals(mode)) {
            for (int p = 0; p < 4; p++) activePlayers[p] = true;
        } else {
            // VS CPU: Red (Human) vs Yellow (CPU)
            activePlayers[PLAYER_RED] = true;
            activePlayers[PLAYER_YELLOW] = true;
            cpuPlayers[PLAYER_YELLOW] = true;
        }
        currentPlayer = PLAYER_RED;
        diceValue = 0;
        awaitingMove = false;
        winner = -1;
        lastMessage = PLAYER_NAMES[currentPlayer] + " turn! Roll the dice.";
    }

    public int rollDice() {
        if (winner != -1 || awaitingMove) return diceValue;
        diceValue = random.nextInt(6) + 1;
        List<Integer> movable = getMovableTokens(currentPlayer, diceValue);
        if (movable.isEmpty()) {
            lastMessage = PLAYER_NAMES[currentPlayer] + " rolled " + diceValue + " (No move)";
            awaitingMove = false;
            nextTurn();
        } else {
            awaitingMove = true;
            lastMessage = PLAYER_NAMES[currentPlayer] + " rolled " + diceValue + ". Select a token!";
        }
        return diceValue;
    }

    public List<Integer> getMovableTokens(int player, int dice) {
        List<Integer> list = new ArrayList<>();
        if (dice <= 0) return list;
        for (int i = 0; i < 4; i++) {
            int pos = tokens[player][i];
            if (pos == -1 && dice == 6) {
                list.add(i);
            } else if (pos >= 0 && pos + dice <= MAX_STEPS) {
                list.add(i);
            }
        }
        return list;
    }

    public boolean moveToken(int tokenIndex) {
        if (!awaitingMove || winner != -1) return false;
        List<Integer> movable = getMovableTokens(currentPlayer, diceValue);
        if (!movable.contains(tokenIndex)) return false;

        int oldPos = tokens[currentPlayer][tokenIndex];
        boolean bonusTurn = (diceValue == 6);
        boolean captured = false;

        if (oldPos == -1) {
            tokens[currentPlayer][tokenIndex] = 0;
            lastMessage = PLAYER_NAMES[currentPlayer] + " unlocked a token!";
        } else {
            int newPos = oldPos + diceValue;
            tokens[currentPlayer][tokenIndex] = newPos;

            if (newPos == MAX_STEPS) {
                bonusTurn = true;
                lastMessage = PLAYER_NAMES[currentPlayer] + " reached HOME! Bonus turn!";
                if (hasPlayerWon(currentPlayer)) {
                    winner = currentPlayer;
                    awaitingMove = false;
                    lastMessage = PLAYER_NAMES[currentPlayer] + " WINS THE GAME!";
                    return true;
                }
            } else if (newPos <= 50) {
                int globalIdx = getGlobalTrackIndex(currentPlayer, newPos);
                if (!SAFE_CELLS.contains(globalIdx)) {
                    for (int op = 0; op < 4; op++) {
                        if (op == currentPlayer || !activePlayers[op]) continue;
                        for (int t = 0; t < 4; t++) {
                            int opPos = tokens[op][t];
                            if (opPos >= 0 && opPos <= 50) {
                                if (getGlobalTrackIndex(op, opPos) == globalIdx) {
                                    tokens[op][t] = -1; // Send back to yard
                                    captured = true;
                                    bonusTurn = true;
                                }
                            }
                        }
                    }
                }
                if (captured) {
                    lastMessage = PLAYER_NAMES[currentPlayer] + " captured an opponent! Bonus turn!";
                } else {
                    lastMessage = PLAYER_NAMES[currentPlayer] + " moved " + diceValue + " steps.";
                }
            } else {
                lastMessage = PLAYER_NAMES[currentPlayer] + " moved into Home Stretch.";
            }
        }

        awaitingMove = false;
        diceValue = 0;
        if (!bonusTurn) {
            nextTurn();
        } else {
            lastMessage += " Roll again!";
        }
        return true;
    }

    public int chooseBestCpuToken() {
        List<Integer> movable = getMovableTokens(currentPlayer, diceValue);
        if (movable.isEmpty()) return -1;
        int bestToken = movable.get(0);
        int bestScore = -1000;

        for (int idx : movable) {
            int pos = tokens[currentPlayer][idx];
            int score = 0;
            if (pos == -1 && diceValue == 6) {
                score = 80; // Unlock token
            } else {
                int newPos = pos + diceValue;
                if (newPos == MAX_STEPS) score = 150;
                else if (newPos > 50) score = 90 + newPos;
                else {
                    int gIdx = getGlobalTrackIndex(currentPlayer, newPos);
                    if (SAFE_CELLS.contains(gIdx)) score += 40;
                    // Check capture
                    if (!SAFE_CELLS.contains(gIdx)) {
                        for (int op = 0; op < 4; op++) {
                            if (op == currentPlayer || !activePlayers[op]) continue;
                            for (int t = 0; t < 4; t++) {
                                if (tokens[op][t] >= 0 && tokens[op][t] <= 50 &&
                                        getGlobalTrackIndex(op, tokens[op][t]) == gIdx) {
                                    score += 120;
                                }
                            }
                        }
                    }
                    score += newPos;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                bestToken = idx;
            }
        }
        return bestToken;
    }

    public int getGlobalTrackIndex(int player, int step) {
        return (START_OFFSETS[player] + step) % 52;
    }

    public float[] getTokenGridCoords(int player, int tokenIndex) {
        int step = tokens[player][tokenIndex];
        if (step == -1) {
            return new float[]{BASE_COORDS[player][tokenIndex][0], BASE_COORDS[player][tokenIndex][1]};
        } else if (step <= 50) {
            int g = getGlobalTrackIndex(player, step);
            return new float[]{MAIN_TRACK[g][0] + 0.5f, MAIN_TRACK[g][1] + 0.5f};
        } else if (step < MAX_STEPS) {
            int h = step - 51;
            return new float[]{HOME_STRETCH[player][h][0] + 0.5f, HOME_STRETCH[player][h][1] + 0.5f};
        } else {
            return new float[]{HOME_FINISH[player][0] + 0.5f, HOME_FINISH[player][1] + 0.5f};
        }
    }

    private boolean hasPlayerWon(int player) {
        for (int i = 0; i < 4; i++) {
            if (tokens[player][i] != MAX_STEPS) return false;
        }
        return true;
    }

    private void nextTurn() {
        for (int i = 1; i <= 4; i++) {
            int next = (currentPlayer + i) % 4;
            if (activePlayers[next]) {
                currentPlayer = next;
                break;
            }
        }
    }

    public String toJson() {
        try {
            JSONObject obj = new JSONObject();
            JSONArray tokArr = new JSONArray();
            JSONArray actArr = new JSONArray();
            JSONArray cpuArr = new JSONArray();
            for (int p = 0; p < 4; p++) {
                JSONArray pTok = new JSONArray();
                for (int t = 0; t < 4; t++) pTok.put(tokens[p][t]);
                tokArr.put(pTok);
                actArr.put(activePlayers[p]);
                cpuArr.put(cpuPlayers[p]);
            }
            obj.put("tokens", tokArr);
            obj.put("active", actArr);
            obj.put("cpu", cpuArr);
            obj.put("currentPlayer", currentPlayer);
            obj.put("diceValue", diceValue);
            obj.put("awaitingMove", awaitingMove);
            obj.put("winner", winner);
            obj.put("lastMessage", lastMessage);
            return obj.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public boolean fromJson(String json) {
        try {
            JSONObject obj = new JSONObject(json);
            JSONArray tokArr = obj.getJSONArray("tokens");
            JSONArray actArr = obj.getJSONArray("active");
            JSONArray cpuArr = obj.getJSONArray("cpu");
            for (int p = 0; p < 4; p++) {
                JSONArray pTok = tokArr.getJSONArray(p);
                for (int t = 0; t < 4; t++) tokens[p][t] = pTok.getInt(t);
                activePlayers[p] = actArr.getBoolean(p);
                cpuPlayers[p] = cpuArr.getBoolean(p);
            }
            currentPlayer = obj.getInt("currentPlayer");
            diceValue = obj.getInt("diceValue");
            awaitingMove = obj.getBoolean("awaitingMove");
            winner = obj.getInt("winner");
            lastMessage = obj.optString("lastMessage", "Game Resumed");
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
