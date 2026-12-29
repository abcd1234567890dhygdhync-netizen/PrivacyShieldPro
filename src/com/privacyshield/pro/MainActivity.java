package com.privacyshield.pro;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQ_NOTIF = 3001;

    private TextView tvStatusBadge;
    private LinearLayout cardPermission, cardPreview;
    private ProPreviewView previewView;
    private TextView btnAngleFront, btnAngleSide;

    private LinearLayout tabHome, tabTune, tabTools;
    private ImageView navHomeIcon, navTuneIcon, navToolsIcon;
    private TextView navHomeTxt, navTuneTxt, navToolsTxt;

    private LinearLayout btnPower, rowQuickPause;
    private TextView tvPowerTitle, tvPowerHint, tvQuickPause;

    private TextView[] profileChips, modeChips, patChips, colChips;

    private SeekBar sbOpacity, sbWidth, sbSoftness, sbDim, sbPatStr, sbPos;
    private TextView tvOpacity, tvWidth, tvSoftness, tvDim, tvPatStr, tvPos, tvWidthLabel;
    private LinearLayout groupPos;

    private EditText etVault;
    private Switch swBubble, swHandle, swSafe, swSecure, swBoot;

    private boolean updatingUI = false;
    private int currentTab = 0;

    private final BroadcastReceiver stateRx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int pos = Prefs.getWindowPos(MainActivity.this);
            updatingUI = true;
            sbPos.setProgress(pos - 10);
            tvPos.setText(pos + "%");
            updatingUI = false;
            refreshPowerUI();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applySecureFlag();
        setContentView(R.layout.activity_main);

        applyInsets();
        bindViews();
        wireEvents();
        loadPrefs();
        selectTab(0);
        refreshAllUI();
    }

    private void applySecureFlag() {
        if (Prefs.isFlagSecure(this)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    private void applyInsets() {
        final View root = findViewById(R.id.content_inner);
        final View nav = findViewById(R.id.bottom_nav);
        final int rT = root.getPaddingTop();
        final int rS = root.getPaddingStart();
        final int rE = root.getPaddingEnd();
        final int nB = nav.getPaddingBottom();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            findViewById(R.id.root_layout).setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                root.setPadding(rS + bars.left, rT + bars.top, rE + bars.right, root.getPaddingBottom());
                nav.setPadding(0, 0, 0, nB + bars.bottom);
                return insets;
            });
        }
    }

    private void bindViews() {
        tvStatusBadge = findViewById(R.id.tv_status_badge);
        cardPermission = findViewById(R.id.card_permission);
        cardPreview = findViewById(R.id.card_preview);
        previewView = findViewById(R.id.preview_view);
        btnAngleFront = findViewById(R.id.btn_angle_front);
        btnAngleSide = findViewById(R.id.btn_angle_side);

        tabHome = findViewById(R.id.tab_home);
        tabTune = findViewById(R.id.tab_tune);
        tabTools = findViewById(R.id.tab_tools);

        navHomeIcon = findViewById(R.id.nav_home_icon);
        navTuneIcon = findViewById(R.id.nav_tune_icon);
        navToolsIcon = findViewById(R.id.nav_tools_icon);
        navHomeTxt = findViewById(R.id.nav_home_txt);
        navTuneTxt = findViewById(R.id.nav_tune_txt);
        navToolsTxt = findViewById(R.id.nav_tools_txt);

        btnPower = findViewById(R.id.btn_power);
        tvPowerTitle = findViewById(R.id.tv_power_title);
        tvPowerHint = findViewById(R.id.tv_power_hint);
        rowQuickPause = findViewById(R.id.row_quick_pause);
        tvQuickPause = findViewById(R.id.tv_quick_pause);

        profileChips = new TextView[]{
                findViewById(R.id.prof_0), findViewById(R.id.prof_1), findViewById(R.id.prof_2),
                findViewById(R.id.prof_3), findViewById(R.id.prof_4), findViewById(R.id.prof_5)
        };
        modeChips = new TextView[]{
                findViewById(R.id.mode_0), findViewById(R.id.mode_1), findViewById(R.id.mode_2),
                findViewById(R.id.mode_3), findViewById(R.id.mode_4), findViewById(R.id.mode_5)
        };
        patChips = new TextView[]{
                findViewById(R.id.pat_0), findViewById(R.id.pat_1), findViewById(R.id.pat_2),
                findViewById(R.id.pat_3), findViewById(R.id.pat_4)
        };
        colChips = new TextView[]{
                findViewById(R.id.col_0), findViewById(R.id.col_1), findViewById(R.id.col_2),
                findViewById(R.id.col_3), findViewById(R.id.col_4)
        };

        sbOpacity = findViewById(R.id.sb_opacity);
        sbWidth = findViewById(R.id.sb_width);
        sbSoftness = findViewById(R.id.sb_softness);
        sbDim = findViewById(R.id.sb_dim);
        sbPatStr = findViewById(R.id.sb_pat_strength);
        sbPos = findViewById(R.id.sb_pos);

        tvOpacity = findViewById(R.id.tv_opacity);
        tvWidth = findViewById(R.id.tv_width);
        tvSoftness = findViewById(R.id.tv_softness);
        tvDim = findViewById(R.id.tv_dim);
        tvPatStr = findViewById(R.id.tv_pat_strength);
        tvPos = findViewById(R.id.tv_pos);
        tvWidthLabel = findViewById(R.id.tv_width_label);
        groupPos = findViewById(R.id.group_pos);

        etVault = findViewById(R.id.et_vault);
        swBubble = findViewById(R.id.sw_bubble);
        swHandle = findViewById(R.id.sw_handle);
        swSafe = findViewById(R.id.sw_safe);
        swSecure = findViewById(R.id.sw_secure);
        swBoot = findViewById(R.id.sw_boot);
    }

    private void wireEvents() {
        findViewById(R.id.btn_grant_perm).setOnClickListener(v -> openOverlaySettings());

        findViewById(R.id.nav_home).setOnClickListener(v -> selectTab(0));
        findViewById(R.id.nav_tune).setOnClickListener(v -> selectTab(1));
        findViewById(R.id.nav_tools).setOnClickListener(v -> selectTab(2));

        btnAngleFront.setOnClickListener(v -> setAngleSim(false));
        btnAngleSide.setOnClickListener(v -> setAngleSim(true));

        btnPower.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                openOverlaySettings();
                return;
            }
            if (Prefs.isActive(this)) {
                ShieldService.send(this, ShieldService.CMD_STOP);
            } else {
                requestNotifPermIfNeeded();
                ShieldService.send(this, ShieldService.CMD_START);
            }
            v.postDelayed(this::refreshPowerUI, 90);
        });

        findViewById(R.id.btn_panic).setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                openOverlaySettings();
                return;
            }
            requestNotifPermIfNeeded();
            ShieldService.send(this, ShieldService.CMD_TOGGLE_PANIC);
        });

        rowQuickPause.setOnClickListener(v -> {
            if (Prefs.isActive(this)) {
                ShieldService.send(this, ShieldService.CMD_TOGGLE_PAUSE);
                v.postDelayed(this::refreshPowerUI, 90);
            }
        });

        for (int i = 0; i < profileChips.length; i++) {
            final int idx = i;
            profileChips[i].setOnClickListener(v -> {
                Prefs.applyProfile(this, idx);
                loadPrefs();
                highlightChips(profileChips, idx);
                pushUpdate();
            });
        }

        for (int i = 0; i < modeChips.length; i++) {
            final int m = i;
            modeChips[i].setOnClickListener(v -> {
                Prefs.setMode(this, m);
                highlightChips(profileChips, -1);
                updateModeDependentUI(m);
                previewView.updateFromPrefs(this);
                pushUpdate();
            });
        }

        for (int i = 0; i < patChips.length; i++) {
            final int p = i;
            patChips[i].setOnClickListener(v -> {
                Prefs.setPattern(this, p);
                highlightChips(profileChips, -1);
                highlightChips(patChips, p);
                previewView.updateFromPrefs(this);
                pushUpdate();
            });
        }

        for (int i = 0; i < colChips.length; i++) {
            final int c = i;
            colChips[i].setOnClickListener(v -> {
                Prefs.setColorId(this, c);
                highlightChips(profileChips, -1);
                highlightChips(colChips, c);
                previewView.updateFromPrefs(this);
                pushUpdate();
            });
        }

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (!fromUser || updatingUI) return;
                highlightChips(profileChips, -1);
                int id = sb.getId();
                if (id == R.id.sb_opacity) {
                    int v = progress + 10;
                    Prefs.setOpacity(MainActivity.this, v);
                    tvOpacity.setText(v + "%");
                } else if (id == R.id.sb_width) {
                    int v = progress + 8;
                    Prefs.setWidth(MainActivity.this, v);
                    tvWidth.setText(v + "%");
                } else if (id == R.id.sb_softness) {
                    Prefs.setSoftness(MainActivity.this, progress);
                    tvSoftness.setText(progress + "%");
                } else if (id == R.id.sb_dim) {
                    Prefs.setExtraDim(MainActivity.this, progress);
                    tvDim.setText(progress + "%");
                } else if (id == R.id.sb_pat_strength) {
                    int v = progress + 15;
                    Prefs.setPatternStrength(MainActivity.this, v);
                    tvPatStr.setText(v + "%");
                } else if (id == R.id.sb_pos) {
                    int v = progress + 10;
                    Prefs.setWindowPos(MainActivity.this, v);
                    tvPos.setText(v + "%");
                }
                previewView.updateFromPrefs(MainActivity.this);
                pushUpdate();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        };

        sbOpacity.setOnSeekBarChangeListener(listener);
        sbWidth.setOnSeekBarChangeListener(listener);
        sbSoftness.setOnSeekBarChangeListener(listener);
        sbDim.setOnSeekBarChangeListener(listener);
        sbPatStr.setOnSeekBarChangeListener(listener);
        sbPos.setOnSeekBarChangeListener(listener);

        findViewById(R.id.btn_vault_save).setOnClickListener(v -> {
            Prefs.setVaultNote(this, etVault.getText().toString());
            Toast.makeText(this, R.string.toast_vault_saved, Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btn_vault_clear).setOnClickListener(v -> {
            etVault.setText("");
            Prefs.setVaultNote(this, "");
            Toast.makeText(this, R.string.toast_vault_cleared, Toast.LENGTH_SHORT).show();
        });

        swBubble.setOnCheckedChangeListener((b, ch) -> { if (!updatingUI) { Prefs.setBubbleEnabled(this, ch); pushUpdate(); } });
        findViewById(R.id.row_bubble).setOnClickListener(v -> swBubble.toggle());

        swHandle.setOnCheckedChangeListener((b, ch) -> { if (!updatingUI) { Prefs.setHandleEnabled(this, ch); pushUpdate(); } });
        findViewById(R.id.row_handle).setOnClickListener(v -> swHandle.toggle());

        swSafe.setOnCheckedChangeListener((b, ch) -> { if (!updatingUI) { Prefs.setSafeTouch(this, ch); pushUpdate(); } });
        findViewById(R.id.row_safe).setOnClickListener(v -> swSafe.toggle());

        swSecure.setOnCheckedChangeListener((b, ch) -> {
            if (updatingUI) return;
            Prefs.setFlagSecure(this, ch);
            applySecureFlag();
        });
        findViewById(R.id.row_secure).setOnClickListener(v -> swSecure.toggle());

        swBoot.setOnCheckedChangeListener((b, ch) -> { if (!updatingUI) Prefs.setAutoBoot(this, ch); });
        findViewById(R.id.row_boot).setOnClickListener(v -> swBoot.toggle());
    }

    private void selectTab(int tab) {
        currentTab = tab;
        tabHome.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        tabTune.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        tabTools.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
        cardPreview.setVisibility(tab == 2 ? View.GONE : View.VISIBLE);

        int activeCol = Color.parseColor("#FF22D3EE");
        int mutedCol = Color.parseColor("#FF64748B");

        navHomeIcon.setAlpha(tab == 0 ? 1.0f : 0.45f);
        navTuneIcon.setAlpha(tab == 1 ? 1.0f : 0.45f);
        navToolsIcon.setAlpha(tab == 2 ? 1.0f : 0.45f);

        navHomeTxt.setTextColor(tab == 0 ? activeCol : mutedCol);
        navTuneTxt.setTextColor(tab == 1 ? activeCol : mutedCol);
        navToolsTxt.setTextColor(tab == 2 ? activeCol : mutedCol);
    }

    private void setAngleSim(boolean side) {
        previewView.setSideAngleSimulation(side);
        int active = Color.parseColor("#FF22D3EE");
        int muted = Color.parseColor("#FF94A3B8");
        btnAngleFront.setBackgroundResource(side ? R.drawable.bg_chip : R.drawable.bg_chip_selected);
        btnAngleFront.setTextColor(side ? muted : active);
        btnAngleSide.setBackgroundResource(side ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        btnAngleSide.setTextColor(side ? active : muted);
    }

    private void loadPrefs() {
        updatingUI = true;
        int m = Prefs.getMode(this);
        int p = Prefs.getPattern(this);
        int ps = Prefs.getPatternStrength(this);
        int op = Prefs.getOpacity(this);
        int w = Prefs.getWidth(this);
        int sf = Prefs.getSoftness(this);
        int dm = Prefs.getExtraDim(this);
        int pos = Prefs.getWindowPos(this);
        int col = Prefs.getColorId(this);

        sbOpacity.setProgress(op - 10); tvOpacity.setText(op + "%");
        sbWidth.setProgress(w - 8); tvWidth.setText(w + "%");
        sbSoftness.setProgress(sf); tvSoftness.setText(sf + "%");
        sbDim.setProgress(dm); tvDim.setText(dm + "%");
        sbPatStr.setProgress(ps - 15); tvPatStr.setText(ps + "%");
        sbPos.setProgress(pos - 10); tvPos.setText(pos + "%");

        swBubble.setChecked(Prefs.isBubbleEnabled(this));
        swHandle.setChecked(Prefs.isHandleEnabled(this));
        swSafe.setChecked(Prefs.isSafeTouch(this));
        swSecure.setChecked(Prefs.isFlagSecure(this));
        swBoot.setChecked(Prefs.isAutoBoot(this));

        if (etVault.getText().length() == 0) {
            etVault.setText(Prefs.getVaultNote(this));
        }

        updateModeDependentUI(m);
        highlightChips(patChips, p);
        highlightChips(colChips, col);
        previewView.updateFromPrefs(this);
        updatingUI = false;
    }

    private void updateModeDependentUI(int mode) {
        highlightChips(modeChips, mode);
        boolean movable = (mode == Prefs.MODE_BAND || mode == Prefs.MODE_SPOTLIGHT);
        groupPos.setVisibility(movable ? View.VISIBLE : View.GONE);
        if (mode == Prefs.MODE_BAND) {
            tvWidthLabel.setText("سمك التعتيم فوق وتحت الشريط");
        } else if (mode == Prefs.MODE_SPOTLIGHT) {
            tvWidthLabel.setText("تضييق دائرة التركيز");
        } else if (mode == Prefs.MODE_KEYBOARD) {
            tvWidthLabel.setText("ارتفاع ستار الكيبورد");
        } else {
            tvWidthLabel.setText("عرض التعتيم من كل جنب");
        }
    }

    private void highlightChips(TextView[] chips, int selected) {
        int activeCol = Color.parseColor("#FF22D3EE");
        int mutedCol = Color.parseColor("#FF94A3B8");
        for (int i = 0; i < chips.length; i++) {
            boolean on = (i == selected);
            chips[i].setBackgroundResource(on ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
            chips[i].setTextColor(on ? activeCol : mutedCol);
        }
    }

    private void pushUpdate() {
        if (Prefs.isActive(this)) {
            ShieldService.send(this, ShieldService.CMD_UPDATE);
        }
    }

    private void refreshAllUI() {
        boolean hasPerm = Settings.canDrawOverlays(this);
        cardPermission.setVisibility(hasPerm ? View.GONE : View.VISIBLE);
        refreshPowerUI();
    }

    private void refreshPowerUI() {
        boolean hasPerm = Settings.canDrawOverlays(this);
        boolean active = hasPerm && Prefs.isActive(this);
        boolean paused = active && Prefs.isPaused(this);

        if (!active) {
            tvStatusBadge.setText("متوقف");
            tvStatusBadge.setTextColor(Color.parseColor("#FF94A3B8"));
            btnPower.setBackgroundResource(R.drawable.bg_power_on);
            tvPowerTitle.setText("تشغيل الدرع المزدوج");
            tvPowerHint.setText("حماية فوق كل التطبيقات بضغطة واحدة");
            rowQuickPause.setVisibility(View.GONE);
        } else if (paused) {
            tvStatusBadge.setText("إخفاء مؤقت");
            tvStatusBadge.setTextColor(Color.parseColor("#FFF59E0B"));
            btnPower.setBackgroundResource(R.drawable.bg_power_off);
            tvPowerTitle.setText("إيقاف الدرع نهائيًا");
            tvPowerHint.setText("اضغط بالأسفل لاستعادة الدرع فورًا");
            rowQuickPause.setVisibility(View.VISIBLE);
            tvQuickPause.setText("إظهار الدرع واستعادة الحماية الآن");
        } else {
            tvStatusBadge.setText("محمي الآن");
            tvStatusBadge.setTextColor(Color.parseColor("#FF10B981"));
            btnPower.setBackgroundResource(R.drawable.bg_power_off);
            tvPowerTitle.setText("إيقاف الدرع المزدوج");
            tvPowerHint.setText("الدرع يعمل الآن فوق جميع التطبيقات");
            rowQuickPause.setVisibility(View.VISIBLE);
            tvQuickPause.setText("إخفاء مؤقت بدون إيقاف الخدمة");
        }
        previewView.updateFromPrefs(this);
    }

    private void openOverlaySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        } catch (Throwable t) {
            try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)); }
            catch (Throwable ignored) {
                Toast.makeText(this, "اسمح بالظهور فوق التطبيقات من الإعدادات", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void requestNotifPermIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter f = new IntentFilter(ShieldService.ACTION_STATE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateRx, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(stateRx, f);
        }
        refreshAllUI();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try { unregisterReceiver(stateRx); } catch (Throwable ignored) {}
    }
}
