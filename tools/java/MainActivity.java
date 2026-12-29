package com.demo.zoomwin;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private SharedPreferences sp;
    private LinearLayout root;
    private TextView statusText;
    private TextView openBtn;
    private TextView panelBtn;
    private final TextView[] zoomChips = new TextView[5];
    private final TextView[] modeChips = new TextView[2];
    private final long[] zooms = {15, 20, 30, 40, 60};

    private int dp(int v) {
        return Ui.dp(this, v);
    }

    private LinearLayout.LayoutParams lay(int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(MATCH, WRAP);
        p.setMargins(0, dp(top), 0, dp(bottom));
        return p;
    }

    private LinearLayout card(String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Ui.box(this, Ui.CARD, 18, Ui.LINE));
        c.setPadding(dp(16), dp(14), dp(16), dp(16));
        TextView t = Ui.text(this, title, 11, Ui.MU, true);
        c.addView(t, lay(0, 8));
        root.addView(c, lay(0, 12));
        return c;
    }

    private TextView bigButton() {
        TextView t = Ui.text(this, "", 15, Ui.DARK, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(15), dp(8), dp(15));
        return t;
    }

    private TextView chip(LinearLayout row, String s) {
        TextView t = Ui.text(this, s, 13, Ui.TX, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(4), dp(11), dp(4), dp(11));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, WRAP, 1f);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        row.addView(t, p);
        return t;
    }

    private void changed() {
        if (MagService.instance != null) {
            MagService.instance.refresh();
        }
        refresh();
    }

    @Override
    protected void onCreate(Bundle state) {
        setTheme(android.R.style.Theme_DeviceDefault_NoActionBar);
        super.onCreate(state);
        sp = getSharedPreferences("zw", MODE_PRIVATE);
        getWindow().setBackgroundDrawable(new ColorDrawable(Ui.BG));
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        sv.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(24), dp(18), dp(28));
        sv.addView(root, new ViewGroup.LayoutParams(MATCH, WRAP));

        root.addView(Ui.text(this, "Zoom Window", 24, Ui.TX, true), lay(0, 2));
        root.addView(Ui.text(this, "Jendela pembesar asli Android", 13, Ui.MU, false), lay(0, 16));

        LinearLayout c0 = card("STATUS");
        statusText = Ui.text(this, "", 15, Ui.TX, true);
        c0.addView(statusText, lay(0, 10));
        openBtn = bigButton();
        openBtn.setText("Buka pengaturan aksesibilitas");
        openBtn.setBackground(Ui.grad(this, 14));
        openBtn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        c0.addView(openBtn, lay(0, 0));
        panelBtn = bigButton();
        panelBtn.setOnClickListener(v -> {
            MagService s = MagService.instance;
            if (s == null) {
                return;
            }
            if (s.isShown()) {
                s.hidePanel();
            } else {
                s.showPanel();
            }
            refresh();
        });
        c0.addView(panelBtn, lay(0, 0));
        c0.addView(Ui.text(this, "Aktifkan Zoom Window di Aksesibilitas. Kalau abu-abu: Info aplikasi, titik tiga, "
                + "lalu Izinkan pengaturan dibatasi.", 11, Ui.MU, false), lay(10, 0));

        LinearLayout c1 = card("TINGKAT ZOOM");
        LinearLayout zr = new LinearLayout(this);
        String[] zn = {"1.5x", "2x", "3x", "4x", "6x"};
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            zoomChips[i] = chip(zr, zn[i]);
            zoomChips[i].setOnClickListener(v -> {
                sp.edit().putLong("z10", zooms[idx]).apply();
                changed();
            });
        }
        c1.addView(zr);

        LinearLayout c2 = card("JENIS PEMBESARAN");
        LinearLayout mr = new LinearLayout(this);
        String[] mn = {"Jendela", "Layar penuh"};
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            modeChips[i] = chip(mr, mn[i]);
            modeChips[i].setOnClickListener(v -> {
                sp.edit().putBoolean("win", idx == 0).apply();
                changed();
            });
        }
        c2.addView(mr);
        if (Build.VERSION.SDK_INT < 33) {
            c2.addView(Ui.text(this, "Ponsel ini di bawah Android 13, jadi hanya layar penuh yang tersedia.",
                    11, Ui.BAD, false), lay(8, 0));
        }

        LinearLayout c3 = card("CARA PAKAI");
        c3.addView(Ui.text(this, "Di panel melayang: ON/OFF menyalakan pembesar, tombol plus dan minus mengatur "
                + "zoom, tombol Jendela/Penuh mengganti jenis, dan tahan Geser lalu seret untuk memindahkan area "
                + "yang dibesarkan. Garis tiga untuk memindah atau menciutkan panel.", 12, Ui.MU, false));

        setContentView(sv);
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void styleChip(TextView t, boolean sel) {
        t.setBackground(Ui.box(this, sel ? 0x22FFB020 : 0x0DFFFFFF, 12, sel ? Ui.A1 : Ui.LINE));
        t.setTextColor(sel ? Ui.A1 : Ui.TX);
    }

    private void refresh() {
        MagService s = MagService.instance;
        boolean on = s != null;
        statusText.setText(on ? "Layanan aktif" : "Layanan belum aktif");
        statusText.setTextColor(on ? Ui.OK : Ui.BAD);
        openBtn.setVisibility(on ? View.GONE : View.VISIBLE);
        panelBtn.setVisibility(on ? View.VISIBLE : View.GONE);
        boolean shown = on && s.isShown();
        panelBtn.setText(shown ? "Sembunyikan panel" : "Tampilkan panel");
        panelBtn.setTextColor(shown ? Ui.TX : Ui.DARK);
        panelBtn.setBackground(shown ? Ui.box(this, 0x1AFFFFFF, 14, Ui.LINE) : Ui.grad(this, 14));
        long z = sp.getLong("z10", 20);
        for (int i = 0; i < 5; i++) {
            styleChip(zoomChips[i], zooms[i] == z);
        }
        boolean win = Build.VERSION.SDK_INT >= 33 && sp.getBoolean("win", true);
        styleChip(modeChips[0], win);
        styleChip(modeChips[1], !win);
    }
}
