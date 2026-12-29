package com.demo.zoomwin;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.MagnificationConfig;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

public class MagService extends AccessibilityService {
    public static MagService instance;

    private WindowManager wm;
    private SharedPreferences sp;
    private LinearLayout bar;
    private LinearLayout body;
    private WindowManager.LayoutParams lp;
    private TextView power;
    private TextView label;
    private TextView modeBtn;
    private boolean on = false;
    private float cx, cy;
    private int sw, sh;

    private int dp(int v) {
        return Ui.dp(this, v);
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        sp = getSharedPreferences("zw", MODE_PRIVATE);
        DisplayMetrics dm = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        sw = dm.widthPixels;
        sh = dm.heightPixels;
        cx = sw / 2f;
        cy = sh * 0.4f;
        showPanel();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        hidePanel();
        instance = null;
        super.onDestroy();
    }

    private float scale() {
        return Math.max(1f, Math.min(8f, sp.getLong("z10", 20) / 10f));
    }

    private boolean windowMode() {
        return Build.VERSION.SDK_INT >= 33 && sp.getBoolean("win", true);
    }

    private void applyMag() {
        boolean ok = true;
        if (Build.VERSION.SDK_INT >= 33) {
            MagnificationConfig cfg = new MagnificationConfig.Builder()
                    .setMode(windowMode() ? MagnificationConfig.MAGNIFICATION_MODE_WINDOW
                            : MagnificationConfig.MAGNIFICATION_MODE_FULLSCREEN)
                    .setScale(scale())
                    .setCenterX(cx)
                    .setCenterY(cy)
                    .build();
            ok = getMagnificationController().setMagnificationConfig(cfg, false);
        } else if (Build.VERSION.SDK_INT >= 24) {
            ok = getMagnificationController().setScale(scale(), false);
            getMagnificationController().setCenter(cx, cy, false);
        }
        if (!ok) {
            Toast.makeText(this, "Pembesaran ditolak perangkat. Coba mode lain.", Toast.LENGTH_SHORT).show();
        }
    }

    private void turnOff() {
        if (Build.VERSION.SDK_INT >= 33) {
            getMagnificationController().setMagnificationConfig(new MagnificationConfig.Builder()
                    .setMode(MagnificationConfig.MAGNIFICATION_MODE_FULLSCREEN)
                    .setScale(1f)
                    .build(), false);
        }
        if (Build.VERSION.SDK_INT >= 24) {
            getMagnificationController().reset(false);
        }
    }

    private void setOn(boolean value) {
        on = value;
        if (on) {
            applyMag();
        } else {
            turnOff();
        }
        refreshLabels();
    }

    public void refresh() {
        if (on) {
            turnOff();
            applyMag();
        }
        refreshLabels();
    }

    private void refreshLabels() {
        if (bar == null) {
            return;
        }
        power.setText(on ? "ON" : "OFF");
        power.setTextColor(on ? Ui.DARK : Ui.TX);
        power.setBackground(on ? Ui.grad(this, 14) : Ui.box(this, 0x14FFFFFF, 14, Ui.LINE));
        label.setText(String.format(Locale.US, "%.1fx", scale()));
        modeBtn.setText(windowMode() ? "Jendela" : "Penuh");
    }

    private void changeZoom(float step) {
        float z = Math.max(1.5f, Math.min(8f, scale() + step));
        sp.edit().putLong("z10", Math.round(z * 10)).apply();
        if (on) {
            applyMag();
        }
        refreshLabels();
    }

    private TextView pill(String s) {
        TextView t = Ui.text(this, s, 12, Ui.TX, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.box(this, 0x14FFFFFF, 14, Ui.LINE));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(58), dp(38));
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        t.setLayoutParams(p);
        return t;
    }

    public boolean isShown() {
        return bar != null;
    }

    public void hidePanel() {
        if (on) {
            on = false;
            turnOff();
        }
        if (bar != null) {
            try {
                wm.removeView(bar);
            } catch (Exception ignored) {
            }
            bar = null;
        }
    }

    public void showPanel() {
        if (bar != null || wm == null) {
            return;
        }
        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setGravity(Gravity.CENTER_HORIZONTAL);
        bar.setBackground(Ui.box(this, 0xF0141821, 22, Ui.LINE));
        bar.setPadding(dp(4), dp(4), dp(4), dp(4));

        TextView grip = pill("\u2630");
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        power = pill("OFF");
        TextView plus = pill("+");
        label = pill("2.0x");
        TextView minus = pill("\u2212");
        modeBtn = pill("Jendela");
        TextView move = pill("Geser");
        TextView close = pill("\u2715");
        body.addView(power);
        body.addView(plus);
        body.addView(label);
        body.addView(minus);
        body.addView(modeBtn);
        body.addView(move);
        body.addView(close);
        bar.addView(grip);
        bar.addView(body);

        lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = sp.getInt("px", 0);
        lp.y = sp.getInt("py", dp(140));

        grip.setOnTouchListener(new View.OnTouchListener() {
            float tx, ty;
            int sx, sy;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = lp.x;
                        sy = lp.y;
                        tx = e.getRawX();
                        ty = e.getRawY();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - tx;
                        float dy = e.getRawY() - ty;
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) {
                            moved = true;
                        }
                        if (moved) {
                            lp.x = sx + (int) dx;
                            lp.y = sy + (int) dy;
                            wm.updateViewLayout(bar, lp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (moved) {
                            sp.edit().putInt("px", lp.x).putInt("py", lp.y).apply();
                        } else {
                            body.setVisibility(body.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                            wm.updateViewLayout(bar, lp);
                        }
                        return true;
                }
                return false;
            }
        });
        move.setOnTouchListener(new View.OnTouchListener() {
            float lx, ly;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        lx = e.getRawX();
                        ly = e.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        cx = Math.max(0, Math.min(sw, cx + (e.getRawX() - lx) * 2));
                        cy = Math.max(0, Math.min(sh, cy + (e.getRawY() - ly) * 2));
                        lx = e.getRawX();
                        ly = e.getRawY();
                        if (on) {
                            applyMag();
                        }
                        return true;
                }
                return true;
            }
        });
        power.setOnClickListener(v -> setOn(!on));
        plus.setOnClickListener(v -> changeZoom(0.5f));
        minus.setOnClickListener(v -> changeZoom(-0.5f));
        modeBtn.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT < 33) {
                Toast.makeText(this, "Mode jendela butuh Android 13 ke atas", Toast.LENGTH_SHORT).show();
                return;
            }
            sp.edit().putBoolean("win", !sp.getBoolean("win", true)).apply();
            refresh();
        });
        close.setOnClickListener(v -> hidePanel());

        wm.addView(bar, lp);
        refreshLabels();
    }
}
