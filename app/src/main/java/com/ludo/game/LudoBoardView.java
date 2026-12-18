package com.ludo.game;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LudoBoardView extends View {

    public interface OnTokenClickListener {
        void onTokenClicked(int tokenIndex);
    }

    private LudoEngine engine;
    private OnTokenClickListener listener;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final int[] playerColors = {
            Color.parseColor("#E53935"), // Red
            Color.parseColor("#43A047"), // Green
            Color.parseColor("#FBC02D"), // Yellow
            Color.parseColor("#1E88E5")  // Blue
    };

    private float cellSize;
    private boolean pulseGrow = true;
    private float pulsePhase = 0f;

    public LudoBoardView(Context context) {
        super(context);
        init();
    }

    public LudoBoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.parseColor("#334155"));
        strokePaint.setStrokeWidth(2f);

        textPaint.setColor(Color.parseColor("#64748B"));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void setEngine(LudoEngine engine, OnTokenClickListener listener) {
        this.engine = engine;
        this.listener = listener;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getSize(heightMeasureSpec);
        int size = Math.min(w, h == 0 ? w : h);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float size = getWidth();
        cellSize = size / 15f;

        // Board background
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        canvas.drawRect(0, 0, size, size, paint);

        // Draw 4 Yards
        drawYard(canvas, 0, 9, playerColors[0]); // Red Bottom-Left
        drawYard(canvas, 0, 0, playerColors[1]); // Green Top-Left
        drawYard(canvas, 9, 0, playerColors[2]); // Yellow Top-Right
        drawYard(canvas, 9, 9, playerColors[3]); // Blue Bottom-Right

        // Draw Track Cells
        for (int i = 0; i < LudoEngine.MAIN_TRACK.length; i++) {
            int r = LudoEngine.MAIN_TRACK[i][0];
            int c = LudoEngine.MAIN_TRACK[i][1];
            int bg = Color.WHITE;
            if (i == 0) bg = playerColors[0];
            else if (i == 13) bg = playerColors[1];
            else if (i == 26) bg = playerColors[2];
            else if (i == 39) bg = playerColors[3];

            drawCell(canvas, r, c, bg);
            if (LudoEngine.SAFE_CELLS.contains(i)) {
                textPaint.setTextSize(cellSize * 0.65f);
                textPaint.setColor(bg == Color.WHITE ? Color.parseColor("#94A3B8") : Color.WHITE);
                canvas.drawText("★", (c + 0.5f) * cellSize, (r + 0.74f) * cellSize, textPaint);
            }
        }

        // Draw Home Stretches
        for (int p = 0; p < 4; p++) {
            for (int h = 0; h < 5; h++) {
                int r = LudoEngine.HOME_STRETCH[p][h][0];
                int c = LudoEngine.HOME_STRETCH[p][h][1];
                drawCell(canvas, r, c, playerColors[p]);
            }
        }

        // Draw Center Home Triangles
        drawCenterHome(canvas);

        // Draw Outer Border
        strokePaint.setStrokeWidth(5f);
        strokePaint.setColor(Color.parseColor("#0F172A"));
        canvas.drawRect(0, 0, size, size, strokePaint);
        strokePaint.setStrokeWidth(2f);
        strokePaint.setColor(Color.parseColor("#334155"));

        // Draw Tokens
        if (engine != null) {
            drawTokens(canvas);
            if (engine.awaitingMove && !engine.cpuPlayers[engine.currentPlayer]) {
                pulsePhase += pulseGrow ? 0.08f : -0.08f;
                if (pulsePhase >= 1f) pulseGrow = false;
                if (pulsePhase <= 0f) pulseGrow = true;
                postInvalidateDelayed(45);
            }
        }
    }

    private void drawYard(Canvas canvas, int startCol, int startRow, int color) {
        float left = startCol * cellSize;
        float top = startRow * cellSize;
        float right = left + 6 * cellSize;
        float bottom = top + 6 * cellSize;

        paint.setColor(color);
        canvas.drawRect(left, top, right, bottom, paint);
        canvas.drawRect(left, top, right, bottom, strokePaint);

        // Inner white box
        float pad = cellSize * 0.85f;
        paint.setColor(Color.WHITE);
        canvas.drawRect(left + pad, top + pad, right - pad, bottom - pad, paint);
        canvas.drawRect(left + pad, top + pad, right - pad, bottom - pad, strokePaint);

        // 4 Circles
        float[] offs = {1.5f, 3.5f};
        for (float rOff : offs) {
            for (float cOff : offs) {
                float cx = (startCol + cOff) * cellSize;
                float cy = (startRow + rOff) * cellSize;
                paint.setColor(color);
                paint.setAlpha(45);
                canvas.drawCircle(cx, cy, cellSize * 0.45f, paint);
                paint.setAlpha(255);
                strokePaint.setColor(color);
                canvas.drawCircle(cx, cy, cellSize * 0.45f, strokePaint);
                strokePaint.setColor(Color.parseColor("#334155"));
            }
        }
    }

    private void drawCell(Canvas canvas, int r, int c, int bg) {
        float left = c * cellSize;
        float top = r * cellSize;
        paint.setColor(bg);
        canvas.drawRect(left, top, left + cellSize, top + cellSize, paint);
        canvas.drawRect(left, top, left + cellSize, top + cellSize, strokePaint);
    }

    private void drawCenterHome(Canvas canvas) {
        float left = 6 * cellSize;
        float top = 6 * cellSize;
        float right = 9 * cellSize;
        float bottom = 9 * cellSize;
        float cx = 7.5f * cellSize;
        float cy = 7.5f * cellSize;

        drawTriangle(canvas, left, bottom, right, bottom, cx, cy, playerColors[0]); // Red
        drawTriangle(canvas, left, top, left, bottom, cx, cy, playerColors[1]);     // Green
        drawTriangle(canvas, left, top, right, top, cx, cy, playerColors[2]);       // Yellow
        drawTriangle(canvas, right, top, right, bottom, cx, cy, playerColors[3]);   // Blue
    }

    private void drawTriangle(Canvas canvas, float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.close();
        paint.setColor(color);
        canvas.drawPath(path, paint);
        canvas.drawPath(path, strokePaint);
    }

    private void drawTokens(Canvas canvas) {
        List<Integer> movable = (engine.awaitingMove && !engine.cpuPlayers[engine.currentPlayer])
                ? engine.getMovableTokens(engine.currentPlayer, engine.diceValue)
                : null;

        // Group overlapping tokens
        Map<String, Integer> cellCounts = new HashMap<>();
        Map<String, Integer> cellDrawn = new HashMap<>();
        for (int p = 0; p < 4; p++) {
            if (!engine.activePlayers[p]) continue;
            for (int t = 0; t < 4; t++) {
                float[] rc = engine.getTokenGridCoords(p, t);
                String key = Math.round(rc[0] * 10) + "_" + Math.round(rc[1] * 10);
                cellCounts.put(key, cellCounts.getOrDefault(key, 0) + 1);
            }
        }

        for (int p = 0; p < 4; p++) {
            if (!engine.activePlayers[p]) continue;
            for (int t = 0; t < 4; t++) {
                float[] rc = engine.getTokenGridCoords(p, t);
                String key = Math.round(rc[0] * 10) + "_" + Math.round(rc[1] * 10);
                int count = cellCounts.getOrDefault(key, 1);
                int index = cellDrawn.getOrDefault(key, 0);
                cellDrawn.put(key, index + 1);

                float cx = rc[1] * cellSize;
                float cy = rc[0] * cellSize;
                float radius = cellSize * 0.36f;

                if (count > 1) {
                    radius = cellSize * 0.27f;
                    float angle = (float) (2 * Math.PI * index / count);
                    cx += (float) Math.cos(angle) * (cellSize * 0.18f);
                    cy += (float) Math.sin(angle) * (cellSize * 0.18f);
                }

                boolean isMovable = (p == engine.currentPlayer && movable != null && movable.contains(t));
                if (isMovable) {
                    paint.setColor(Color.parseColor("#0F172A"));
                    paint.setAlpha(140);
                    canvas.drawCircle(cx, cy, radius + (cellSize * 0.12f * (0.5f + pulsePhase)), paint);
                    paint.setAlpha(255);
                }

                // Token outer white ring
                paint.setColor(Color.WHITE);
                canvas.drawCircle(cx, cy, radius, paint);

                // Token inner color
                paint.setColor(playerColors[p]);
                canvas.drawCircle(cx, cy, radius * 0.78f, paint);

                // Border
                strokePaint.setColor(Color.parseColor("#0F172A"));
                strokePaint.setStrokeWidth(2.5f);
                canvas.drawCircle(cx, cy, radius, strokePaint);
                strokePaint.setStrokeWidth(2f);
                strokePaint.setColor(Color.parseColor("#334155"));
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_DOWN || engine == null || listener == null) {
            return super.onTouchEvent(event);
        }
        if (!engine.awaitingMove || engine.cpuPlayers[engine.currentPlayer]) {
            return true;
        }

        float tx = event.getX();
        float ty = event.getY();
        List<Integer> movable = engine.getMovableTokens(engine.currentPlayer, engine.diceValue);
        int closestToken = -1;
        float minDist = cellSize * 1.15f;

        for (int t : movable) {
            float[] rc = engine.getTokenGridCoords(engine.currentPlayer, t);
            float cx = rc[1] * cellSize;
            float cy = rc[0] * cellSize;
            float dist = (float) Math.hypot(tx - cx, ty - cy);
            if (dist < minDist) {
                minDist = dist;
                closestToken = t;
            }
        }

        if (closestToken != -1) {
            listener.onTokenClicked(closestToken);
        }
        return true;
    }
}
