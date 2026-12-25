package com.ptc.tweaknote9;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * PTCtweaknote9 — Tailored optimizer for Samsung Galaxy Note9 (SM-N960N / crownlte, Exynos 9810),
 * DuhanROM V5.3 (One UI 8.0 / Android 16), DS-ACK 4.9.337 kernel + KernelSU Next 3.4.2.
 */
public class MainActivity extends Activity {

    private BackupManager backup;
    private Handler uiHandler;
    private int currentTab = 0;

    private FrameLayout contentHost;
    private LinearLayout navBar;
    private TextView rootBadge;
    private TextView langBtn;

    private Runnable statsTicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        backup = new BackupManager(this);
        Lang.set(backup.getLanguage());
        uiHandler = new Handler(Looper.getMainLooper());

        requestNotifPermissionIfNeeded();
        buildRootUi();
        checkRootAsync();
        switchTab(0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshCurrentTab();
    }

    @Override
    protected void onDestroy() {
        stopTicker();
        super.onDestroy();
    }

    private void requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    private void buildRootUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(UiHelper.BG_BLACK);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(UiHelper.dp(this, 18), UiHelper.dp(this, 16),
                UiHelper.dp(this, 18), UiHelper.dp(this, 10));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView appTitle = new TextView(this);
        appTitle.setText("PTCtweaknote9");
        appTitle.setTextSize(22f);
        appTitle.setTypeface(Typeface.DEFAULT_BOLD);
        appTitle.setTextColor(UiHelper.TEXT_PRIMARY);
        titleCol.addView(appTitle);

        TextView subtitle = new TextView(this);
        subtitle.setText("Note9 Exynos 9810 • One UI 8.0 • KSU");
        subtitle.setTextSize(12f);
        subtitle.setTextColor(UiHelper.TEXT_SECONDARY);
        titleCol.addView(subtitle);

        header.addView(titleCol);

        // Language chip
        langBtn = UiHelper.makeBadge(this, Lang.isEn() ? "EN" : "VI", UiHelper.ACCENT_BLUE);
        LinearLayout.LayoutParams langLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        langLp.rightMargin = UiHelper.dp(this, 8);
        langBtn.setLayoutParams(langLp);
        langBtn.setOnClickListener(v -> {
            String next = Lang.isEn() ? "vi" : "en";
            backup.setLanguage(next);
            Lang.set(next);
            langBtn.setText(Lang.isEn() ? "EN" : "VI");
            rebuildNavBar();
            refreshCurrentTab();
        });
        header.addView(langBtn);

        // Root status chip
        rootBadge = UiHelper.makeBadge(this, "...", UiHelper.ACCENT_AMBER);
        rootBadge.setOnClickListener(v -> checkRootAsync());
        header.addView(rootBadge);

        root.addView(header);

        // Content container
        contentHost = new FrameLayout(this);
        contentHost.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(contentHost);

        // Bottom Navigation
        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setBackgroundColor(UiHelper.NAV_BG);
        navBar.setPadding(UiHelper.dp(this, 8), UiHelper.dp(this, 8),
                UiHelper.dp(this, 8), UiHelper.dp(this, 10));
        root.addView(navBar);

        rebuildNavBar();
        setContentView(root);
    }

    private void rebuildNavBar() {
        navBar.removeAllViews();
        String[] labels = new String[]{
                Lang.t("Tổng quan", "Home"),
                Lang.t("Màn hình", "Screen"),
                Lang.t("Tối ưu", "Tweaks"),
                Lang.t("Hệ thống", "System")
        };
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView tab = new TextView(this);
            tab.setText(labels[i]);
            tab.setTextSize(13f);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(0, UiHelper.dp(this, 10), 0, UiHelper.dp(this, 10));
            boolean active = (i == currentTab);
            tab.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tab.setTextColor(active ? UiHelper.ACCENT_BLUE : UiHelper.TEXT_MUTED);
            if (active) {
                tab.setBackground(UiHelper.roundRect(
                        Color.argb(32, 59, 130, 246), 0, 0, UiHelper.dp(this, 12)));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = UiHelper.dp(this, 3);
            lp.rightMargin = UiHelper.dp(this, 3);
            tab.setLayoutParams(lp);
            tab.setOnClickListener(v -> switchTab(idx));
            navBar.addView(tab);
        }
    }

    private void switchTab(int index) {
        currentTab = index;
        stopTicker();
        rebuildNavBar();
        refreshCurrentTab();
    }

    private void refreshCurrentTab() {
        contentHost.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 4),
                UiHelper.dp(this, 16), UiHelper.dp(this, 24));
        scroll.addView(body);

        if (currentTab == 0) buildDashboardTab(body);
        else if (currentTab == 1) buildScreenTab(body);
        else if (currentTab == 2) buildTweaksTab(body);
        else buildSystemTab(body);

        contentHost.addView(scroll);
    }

    private void checkRootAsync() {
        new Thread(() -> {
            boolean ok = RootShell.checkRoot(true);
            if (ok) KernelProbe.probe(true);
            uiHandler.post(() -> {
                if (ok) {
                    rootBadge.setText("ROOT");
                    rootBadge.setTextColor(UiHelper.ACCENT_GREEN);
                    rootBadge.setBackground(UiHelper.roundRect(
                            Color.argb(38, 16, 185, 129),
                            Color.argb(80, 16, 185, 129),
                            UiHelper.dp(this, 1), UiHelper.dp(this, 99)));
                } else {
                    rootBadge.setText("NO ROOT");
                    rootBadge.setTextColor(UiHelper.ACCENT_RED);
                    rootBadge.setBackground(UiHelper.roundRect(
                            Color.argb(38, 239, 68, 68),
                            Color.argb(80, 239, 68, 68),
                            UiHelper.dp(this, 1), UiHelper.dp(this, 99)));
                }
                if (currentTab == 3) refreshCurrentTab();
            });
        }).start();
    }

    private void stopTicker() {
        if (statsTicker != null) {
            uiHandler.removeCallbacks(statsTicker);
            statsTicker = null;
        }
    }

    // ==================== TAB 0: DASHBOARD ====================
    private void buildDashboardTab(LinearLayout body) {
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Trạng thái trực tiếp", "Live Telemetry")));

        LinearLayout gridCard = UiHelper.makeCard(this);
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        r2lp.topMargin = UiHelper.dp(this, 8);
        row2.setLayoutParams(r2lp);

        LinearLayout cpuTile = UiHelper.makeStatTile(this, Lang.t("Nhiệt CPU", "CPU Temp"), "--°C", UiHelper.ACCENT_AMBER);
        LinearLayout batTile = UiHelper.makeStatTile(this, Lang.t("Pin & Nhiệt", "Battery"), "--%", UiHelper.ACCENT_GREEN);
        LinearLayout ramTile = UiHelper.makeStatTile(this, "RAM (6GB)", "--", UiHelper.ACCENT_BLUE);
        LinearLayout freqTile = UiHelper.makeStatTile(this, "A55 / M3 MHz", "--", UiHelper.ACCENT_PURPLE);

        row1.addView(cpuTile, weightedLP(0, 4));
        row1.addView(batTile, weightedLP(4, 0));
        row2.addView(ramTile, weightedLP(0, 4));
        row2.addView(freqTile, weightedLP(4, 0));

        gridCard.addView(row1);
        gridCard.addView(row2);
        body.addView(gridCard);

        // Live updater
        statsTicker = new Runnable() {
            @Override
            public void run() {
                if (currentTab != 0 || isFinishing()) return;
                new Thread(() -> {
                    SystemMonitor.Snapshot s = SystemMonitor.collect(MainActivity.this);
                    uiHandler.post(() -> {
                        if (currentTab != 0 || isFinishing()) return;
                        ((TextView) cpuTile.getChildAt(0)).setText(
                                s.cpuTempC > 0 ? String.format(Locale.US, "%.1f°C", s.cpuTempC) : "--°C");
                        ((TextView) batTile.getChildAt(0)).setText(
                                s.batteryPct + "% • " + String.format(Locale.US, "%.1f°C", s.batteryTempC));
                        ((TextView) ramTile.getChildAt(0)).setText(
                                String.format(Locale.US, "%.1f / %.1fG", s.ramUsedMb / 1024f, s.ramTotalMb / 1024f));
                        ((TextView) freqTile.getChildAt(0)).setText(
                                s.littleFreqMhz + " / " + s.bigFreqMhz);
                    });
                }).start();
                uiHandler.postDelayed(this, 3000L);
            }
        };
        uiHandler.post(statsTicker);

        // Quick Controls (Green-tint focus!)
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Chống xanh màn & Tụt sáng nhiệt", "Green-Tint & Dimming Guard")));
        LinearLayout quickCard = UiHelper.makeCard(this);

        quickCard.addView(makeSwitchRow(
                Lang.t("Khóa sáng chống hạ nhiệt", "Anti-Thermal Brightness Guard"),
                BrightnessGuardService.isPausedLowBattery()
                        ? Lang.t("Đang tạm dừng (Pin ≤ 5%)", "Paused (Battery ≤ 5%)")
                        : Lang.t("Tự nhả khóa khi pin ≤ 5%", "Auto-releases when battery ≤ 5%"),
                BrightnessGuardService.isRunning(),
                checked -> {
                    if (checked) {
                        ensureWriteSettingsThenStartGuard();
                    } else {
                        BrightnessGuardService.stop(this);
                    }
                    uiHandler.postDelayed(this::refreshCurrentTab, 250);
                }));

        quickCard.addView(makeDivider());

        quickCard.addView(makeSwitchRow(
                Lang.t("Lớp phủ đen (Dimmer)", "Black Dimmer Overlay"),
                Lang.t("Độ phủ hiện tại: " + backup.getDimmerAlphaPct() + "% (tối đa 85%)",
                        "Current opacity: " + backup.getDimmerAlphaPct() + "% (max 85%)"),
                DimmerOverlayService.isRunning(),
                checked -> {
                    if (checked) {
                        ensureOverlayThenStartDimmer();
                    } else {
                        DimmerOverlayService.stop(this);
                    }
                    uiHandler.postDelayed(this::refreshCurrentTab, 250);
                }));

        body.addView(quickCard);

        // Active Profile Card
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Cấu hình hiện tại", "Active Profile")));
        LinearLayout profCard = UiHelper.makeCard(this);
        profCard.addView(UiHelper.makeTitle(this, TweakEngine.profileLabel(backup.getActiveProfile())));
        TextView pSub = UiHelper.makeBody(this, Lang.t(
                "Đã bật " + backup.getEnabledTweakCount() + " tinh chỉnh • Sao lưu gốc: " + backup.getBackupCount()
                        + " mục • Tự áp khi khởi động: " + (backup.isApplyOnBoot() ? "Bật" : "Tắt"),
                backup.getEnabledTweakCount() + " tweaks active • " + backup.getBackupCount()
                        + " backups • Apply on boot: " + (backup.isApplyOnBoot() ? "ON" : "OFF")));
        pSub.setPadding(0, UiHelper.dp(this, 4), 0, UiHelper.dp(this, 12));
        profCard.addView(pSub);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView applyBal = UiHelper.makeButton(this,
                Lang.t("Áp dụng Cân bằng & Pin", "Apply Balanced Eco"),
                UiHelper.ACCENT_BLUE, Color.WHITE);
        applyBal.setOnClickListener(v -> runBgToast(
                () -> TweakEngine.applyProfile(this, backup, TweakEngine.PROFILE_BALANCED),
                Lang.t("Đã áp dụng Cân bằng & Pin!", "Applied Balanced & Battery!")));

        TextView revertBtn = UiHelper.makeOutlineButton(this,
                Lang.t("Hoàn tác mặc định", "Revert All"),
                UiHelper.ACCENT_RED, UiHelper.ACCENT_RED);
        revertBtn.setOnClickListener(v -> confirmRevertAll());

        btnRow.addView(applyBal, weightedLP(0, 5));
        btnRow.addView(revertBtn, weightedLP(5, 0));
        profCard.addView(btnRow);
        body.addView(profCard);
    }

    // ==================== TAB 1: SCREEN (GREEN-TINT & ANTI-DIMMING) ====================
    private void buildScreenTab(LinearLayout body) {
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Khóa sáng thủ công (Chống hạ nhiệt)", "Manual Brightness Lock")));
        LinearLayout guardCard = UiHelper.makeCard(this);

        guardCard.addView(makeSwitchRow(
                Lang.t("Bật Khóa sáng Note9", "Enable Brightness Guard"),
                Lang.t("Giữ nguyên độ sáng đã chọn dù máy nóng.",
                        "Locks manual hardware brightness regardless of heat."),
                BrightnessGuardService.isRunning(),
                checked -> {
                    if (checked) ensureWriteSettingsThenStartGuard();
                    else BrightnessGuardService.stop(this);
                    uiHandler.postDelayed(this::refreshCurrentTab, 250);
                }));

        guardCard.addView(makeDivider());

        guardCard.addView(makeSwitchRow(
                Lang.t("Tự nhả khóa khi pin ≤ 5%", "Auto-release at battery ≤ 5%"),
                Lang.t("Khuyên bật để tránh sập nguồn khi pin yếu.",
                        "Recommended to save battery when critically low."),
                backup.isAutoReleaseAt5Pct(),
                checked -> {
                    backup.setAutoReleaseAt5Pct(checked);
                    BrightnessGuardService.refresh(this);
                }));

        // Brightness target slider
        int curTarget = backup.getGuardBrightness();
        TextView bLabel = UiHelper.makeBody(this, Lang.t(
                "Mức sáng phần cứng cố định: " + Math.round((curTarget / 255f) * 100f) + "% (" + curTarget + "/255)",
                "Target hardware brightness: " + Math.round((curTarget / 255f) * 100f) + "% (" + curTarget + "/255)"));
        bLabel.setPadding(0, UiHelper.dp(this, 10), 0, UiHelper.dp(this, 4));
        guardCard.addView(bLabel);

        SeekBar bSeek = new SeekBar(this);
        bSeek.setMax(245); // 10..255
        bSeek.setProgress(Math.max(0, curTarget - 10));
        bSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = progress + 10;
                bLabel.setText(Lang.t(
                        "Mức sáng phần cứng cố định: " + Math.round((val / 255f) * 100f) + "% (" + val + "/255)",
                        "Target hardware brightness: " + Math.round((val / 255f) * 100f) + "% (" + val + "/255)"));
                if (fromUser) {
                    backup.setGuardBrightness(val);
                    BrightnessGuardService.refresh(MainActivity.this);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        guardCard.addView(bSeek);

        TextView sdhmsBtn = UiHelper.makeOutlineButton(this,
                Lang.t("Mở trang Samsung SDHMS (Tắt Brightness Limit)", "Open Samsung SDHMS Thermal Limit"),
                UiHelper.ACCENT_AMBER, UiHelper.ACCENT_AMBER);
        LinearLayout.LayoutParams sdhmsLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sdhmsLp.topMargin = UiHelper.dp(this, 12);
        sdhmsBtn.setLayoutParams(sdhmsLp);
        sdhmsBtn.setOnClickListener(v -> new Thread(() -> {
            boolean ok = TweakEngine.openSdhmsThermalActivity();
            uiHandler.post(() -> toast(ok
                    ? Lang.t("Đã mở Thermal Limit — tắt mục Brightness Limit nhé.", "Opened Thermal Limit — toggle Brightness Limit off.")
                    : Lang.t("Không mở được (cần Root hoặc ROM đã ẩn activity).", "Could not open (Root needed or activity hidden).")));
        }).start());
        guardCard.addView(sdhmsBtn);
        body.addView(guardCard);

        // Dimmer Overlay Card
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Lớp phủ đen chống xanh màn", "Black Dimmer Overlay")));
        LinearLayout dimCard = UiHelper.makeCard(this);

        dimCard.addView(makeSwitchRow(
                Lang.t("Bật lớp phủ đen", "Enable Black Dimmer"),
                Lang.t("Giữ sáng phần cứng cao + phủ đen dịu mắt ban đêm.",
                        "Keep hardware brightness high + dim comfortably at night."),
                DimmerOverlayService.isRunning(),
                checked -> {
                    if (checked) ensureOverlayThenStartDimmer();
                    else DimmerOverlayService.stop(this);
                    uiHandler.postDelayed(this::refreshCurrentTab, 250);
                }));

        int alphaPct = backup.getDimmerAlphaPct();
        TextView dLabel = UiHelper.makeBody(this, Lang.t(
                "Độ đậm lớp phủ đen: " + alphaPct + "% (giới hạn an toàn 85%)",
                "Black overlay opacity: " + alphaPct + "% (safe cap 85%)"));
        dLabel.setPadding(0, UiHelper.dp(this, 10), 0, UiHelper.dp(this, 4));
        dimCard.addView(dLabel);

        SeekBar dSeek = new SeekBar(this);
        dSeek.setMax(85);
        dSeek.setProgress(alphaPct);
        dSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                dLabel.setText(Lang.t(
                        "Độ đậm lớp phủ đen: " + progress + "% (giới hạn an toàn 85%)",
                        "Black overlay opacity: " + progress + "% (safe cap 85%)"));
                if (fromUser) {
                    backup.setDimmerAlphaPct(progress);
                    DimmerOverlayService.updateAlpha(MainActivity.this);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        dimCard.addView(dSeek);

        TextView qsHint = UiHelper.makeBody(this, Lang.t(
                "Mẹo: Kéo thanh thông báo → Sửa nút để thêm 2 nút nhanh \"Lớp phủ đen\" và \"Khóa sáng Note9\".",
                "Tip: Pull down Quick Settings → Edit to add \"Black Dimmer\" & \"Brightness Guard\" tiles."));
        qsHint.setTextColor(UiHelper.TEXT_MUTED);
        qsHint.setPadding(0, UiHelper.dp(this, 10), 0, 0);
        dimCard.addView(qsHint);
        body.addView(dimCard);
    }

    // ==================== TAB 2: TWEAKS ====================
    private void buildTweaksTab(LinearLayout body) {
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Chọn nhanh cấu hình Note9", "Quick Profiles")));
        LinearLayout profCard = UiHelper.makeCard(this);
        String active = backup.getActiveProfile();

        addProfileButton(profCard, TweakEngine.PROFILE_BALANCED,
                Lang.t("Cân bằng & Pin (Khuyên dùng)", "Balanced & Battery (Recommended)"),
                Lang.t("Mát máy, pin trâu, lướt mạng xã hội mượt trên One UI 8.0.",
                        "Cool, great standby, smooth social media on One UI 8.0."),
                UiHelper.ACCENT_GREEN, active);
        addProfileButton(profCard, TweakEngine.PROFILE_MAX_ECO,
                Lang.t("Siêu tiết kiệm pin", "Max Eco Battery"),
                Lang.t("Kiềm sâu nhân M3 (~62%), tối đa thời lượng pin cả ngày.",
                        "Stronger M3 cap (~62%) for maximum all-day battery life."),
                UiHelper.ACCENT_BLUE, active);
        addProfileButton(profCard, TweakEngine.PROFILE_LIGHT_GAME,
                Lang.t("Chơi game nhẹ (Cân bằng)", "Light Gaming (Balanced)"),
                Lang.t("Mở khóa xung M3 & GPU Mali, vẫn giữ tối ưu RAM 6GB & mạng.",
                        "Releases M3 & Mali GPU, keeps 6GB RAM & TCP tuning active."),
                UiHelper.ACCENT_PURPLE, active);
        body.addView(profCard);

        // Maintenance
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Bảo trì nhanh (1 chạm)", "Quick Maintenance")));
        LinearLayout maintCard = UiHelper.makeCard(this);
        LinearLayout mRow = new LinearLayout(this);
        mRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView ramBtn = UiHelper.makeOutlineButton(this, Lang.t("Dọn RAM", "Trim RAM"), UiHelper.ACCENT_BLUE, UiHelper.ACCENT_BLUE);
        ramBtn.setOnClickListener(v -> runBgMsg(TweakEngine::runRamClean));
        TextView artBtn = UiHelper.makeOutlineButton(this, Lang.t("Tối ưu ART", "ART Opt"), UiHelper.ACCENT_GREEN, UiHelper.ACCENT_GREEN);
        artBtn.setOnClickListener(v -> {
            toast(Lang.t("Đang chạy bg-dexopt-job (chờ ~30-60s)...", "Running bg-dexopt-job (~30-60s)..."));
            runBgMsg(TweakEngine::runArtSpeedProfile);
        });
        TextView trimBtn = UiHelper.makeOutlineButton(this, "TRIM", UiHelper.ACCENT_AMBER, UiHelper.ACCENT_AMBER);
        trimBtn.setOnClickListener(v -> runBgMsg(TweakEngine::runFstrim));
        mRow.addView(ramBtn, weightedLP(0, 4));
        mRow.addView(artBtn, weightedLP(4, 4));
        mRow.addView(trimBtn, weightedLP(4, 0));
        maintCard.addView(mRow);
        body.addView(maintCard);

        // Individual tweaks
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Tinh chỉnh chi tiết (có sao lưu gốc)", "Individual Tweaks (Backed up)")));
        LinearLayout listCard = UiHelper.makeCard(this);
        List<TweakEngine.TweakItem> tweaks = TweakEngine.getAllTweaks();
        for (int i = 0; i < tweaks.size(); i++) {
            final TweakEngine.TweakItem t = tweaks.get(i);
            listCard.addView(makeSwitchRow(
                    Lang.t(t.titleVi, t.titleEn),
                    Lang.t(t.descVi, t.descEn),
                    backup.isTweakEnabled(t.id),
                    checked -> new Thread(() -> {
                        boolean ok = TweakEngine.applySingle(this, backup, t.id, checked);
                        uiHandler.post(() -> toast(ok
                                ? Lang.t("Đã cập nhật: " + t.titleVi, "Updated: " + t.titleEn)
                                : Lang.t("Cần quyền Root để chỉnh mục này.", "Root required for this tweak.")));
                    }).start()));
            if (i < tweaks.size() - 1) listCard.addView(makeDivider());
        }
        body.addView(listCard);
    }

    // ==================== TAB 3: SYSTEM ====================
    private void buildSystemTab(LinearLayout body) {
        // Kernel Self-Probe
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Tự dò Kernel Exynos 9810", "Exynos 9810 Kernel Probe")));
        LinearLayout probeCard = UiHelper.makeCard(this);
        KernelProbe.ProbeInfo info = KernelProbe.probe(false);
        String probeText =
                "Kernel: " + (info.kernelVersion.isEmpty() ? "(chưa dò / run probe)" : info.kernelVersion) + "\n" +
                        "Model: " + info.model + " (" + info.device + ") • Android " + info.androidVersion + "\n" +
                        "CPU Little: " + info.littlePolicy + " [" + info.littleGovs + "]\n" +
                        "CPU Big M3: " + info.bigPolicy + " [" + info.bigGovs + "]\n" +
                        "GPU Mali: " + info.gpuNode + (info.gpuPowerPolicy.isEmpty() ? "" : " (power_policy OK)") + "\n" +
                        "Backlight: " + (info.backlightPath.isEmpty() ? "N/A" : info.backlightPath + " (max " + info.backlightMax + ")") + "\n" +
                        "zRAM: " + info.zramSizeMb + " • TCP: " + info.tcpCurrent + " [" + info.tcpAvailable + "]\n" +
                        "SDHMS: " + (info.hasSdhms ? "Detected" : "Missing") +
                        (info.hasSdhmsActivity ? " (ThermalLimit OK)" : "");
        TextView pView = UiHelper.makeBody(this, probeText);
        pView.setTypeface(Typeface.MONOSPACE);
        pView.setTextSize(11.5f);
        probeCard.addView(pView);

        TextView reProbeBtn = UiHelper.makeOutlineButton(this, Lang.t("Quét lại Kernel", "Re-probe Kernel"),
                UiHelper.ACCENT_BLUE, UiHelper.ACCENT_BLUE);
        LinearLayout.LayoutParams rpLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rpLp.topMargin = UiHelper.dp(this, 10);
        reProbeBtn.setLayoutParams(rpLp);
        reProbeBtn.setOnClickListener(v -> runBgToast(() -> {
            RootShell.checkRoot(true);
            KernelProbe.probe(true);
        }, Lang.t("Đã quét lại thông số kernel!", "Kernel re-probed!")));
        probeCard.addView(reProbeBtn);
        body.addView(probeCard);

        // Safe Debloat
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Tắt app nền an toàn (có hoàn tác)", "Safe Debloat (Reversible)")));
        LinearLayout debCard = UiHelper.makeCard(this);
        Set<String> disabled = backup.getDisabledPackages();
        for (int i = 0; i < TweakEngine.SAFE_DEBLOAT_LIST.length; i++) {
            final String pkg = TweakEngine.SAFE_DEBLOAT_LIST[i][0];
            final String label = TweakEngine.SAFE_DEBLOAT_LIST[i][1];
            debCard.addView(makeSwitchRow(
                    label,
                    pkg,
                    disabled.contains(pkg),
                    checked -> new Thread(() -> {
                        boolean ok = TweakEngine.togglePackageDisabled(backup, pkg, checked);
                        uiHandler.post(() -> toast(ok
                                ? (checked ? Lang.t("Đã tắt ", "Disabled ") : Lang.t("Đã bật lại ", "Enabled ")) + label
                                : Lang.t("Không thực hiện được (cần Root hoặc app không có).", "Failed (Root needed or package missing).")));
                    }).start()));
            if (i < TweakEngine.SAFE_DEBLOAT_LIST.length - 1) debCard.addView(makeDivider());
        }
        body.addView(debCard);

        // Boot & Backup & Revert
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("Khởi động & Hoàn tác mặc định", "Boot & Restore Defaults")));
        LinearLayout setCard = UiHelper.makeCard(this);
        setCard.addView(makeSwitchRow(
                Lang.t("Tự áp lại cấu hình khi khởi động", "Apply profile on boot"),
                Lang.t("Tự bật lại profile & Khóa sáng/Lớp phủ sau khi reboot.",
                        "Auto-restores profile & guards after reboot."),
                backup.isApplyOnBoot(),
                checked -> backup.setApplyOnBoot(checked)));

        TextView revertAll = UiHelper.makeButton(this,
                Lang.t("Hoàn tác về mặc định (" + backup.getBackupCount() + " mục sao lưu)",
                        "Revert All to Default (" + backup.getBackupCount() + " backups)"),
                UiHelper.ACCENT_RED, Color.WHITE);
        LinearLayout.LayoutParams rvLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rvLp.topMargin = UiHelper.dp(this, 12);
        revertAll.setLayoutParams(rvLp);
        revertAll.setOnClickListener(v -> confirmRevertAll());
        setCard.addView(revertAll);

        TextView logBtn = UiHelper.makeOutlineButton(this,
                Lang.t("Xem nhật ký lệnh Root", "View Root Log"),
                UiHelper.TEXT_SECONDARY, UiHelper.TEXT_PRIMARY);
        LinearLayout.LayoutParams lgLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lgLp.topMargin = UiHelper.dp(this, 8);
        logBtn.setLayoutParams(lgLp);
        logBtn.setOnClickListener(v -> showLogsDialog());
        setCard.addView(logBtn);
        body.addView(setCard);
    }

    // ==================== HELPERS ====================
    private void addProfileButton(LinearLayout parent, String id, String title, String desc, int color, String active) {
        boolean isActive = id.equals(active);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(UiHelper.dp(this, 14), UiHelper.dp(this, 12), UiHelper.dp(this, 14), UiHelper.dp(this, 12));
        box.setBackground(UiHelper.roundRect(
                isActive ? Color.argb(40, Color.red(color), Color.green(color), Color.blue(color)) : Color.parseColor("#181C26"),
                isActive ? color : UiHelper.CARD_BORDER,
                UiHelper.dp(this, isActive ? 2 : 1),
                UiHelper.dp(this, 14)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = UiHelper.dp(this, 8);
        box.setLayoutParams(lp);

        TextView t = UiHelper.makeTitle(this, title + (isActive ? "  ✓" : ""));
        t.setTextColor(isActive ? color : UiHelper.TEXT_PRIMARY);
        box.addView(t);
        box.addView(UiHelper.makeBody(this, desc));
        UiHelper.attachPressFeedback(box);
        box.setOnClickListener(v -> runBgToast(
                () -> TweakEngine.applyProfile(this, backup, id),
                Lang.t("Đã áp dụng: " + title, "Applied: " + title)));
        parent.addView(box);
    }

    private LinearLayout makeSwitchRow(String title, String subtitle, boolean checked, OnToggle listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiHelper.dp(this, 6), 0, UiHelper.dp(this, 6));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        textCol.setPadding(0, 0, UiHelper.dp(this, 10), 0);

        TextView tv = UiHelper.makeTitle(this, title);
        tv.setTextSize(14.5f);
        textCol.addView(tv);
        textCol.addView(UiHelper.makeBody(this, subtitle));

        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((btn, isChecked) -> listener.onToggle(isChecked));

        row.addView(textCol);
        row.addView(sw);
        return row;
    }

    private View makeDivider() {
        View v = new View(this);
        v.setBackgroundColor(UiHelper.CARD_BORDER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 1));
        lp.topMargin = UiHelper.dp(this, 6);
        lp.bottomMargin = UiHelper.dp(this, 6);
        v.setLayoutParams(lp);
        return v;
    }

    private LinearLayout.LayoutParams weightedLP(int leftDp, int rightDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = UiHelper.dp(this, leftDp);
        lp.rightMargin = UiHelper.dp(this, rightDp);
        return lp;
    }

    private void ensureWriteSettingsThenStartGuard() {
        if (!Settings.System.canWrite(this) && !RootShell.isRootAvailable()) {
            toast(Lang.t("Hãy cấp quyền sửa cài đặt hệ thống cho app.", "Grant Modify System Settings permission."));
            Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
            return;
        }
        BrightnessGuardService.start(this);
    }

    private void ensureOverlayThenStartDimmer() {
        if (!Settings.canDrawOverlays(this)) {
            toast(Lang.t("Hãy cấp quyền hiển thị trên ứng dụng khác.", "Grant Display over other apps permission."));
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
            return;
        }
        DimmerOverlayService.start(this);
    }

    private void confirmRevertAll() {
        new AlertDialog.Builder(this)
                .setTitle(Lang.t("Hoàn tác về mặc định?", "Revert everything to default?"))
                .setMessage(Lang.t(
                        "App sẽ khôi phục toàn bộ thông số đã sao lưu, bật lại các app nền đã tắt, dừng Khóa sáng & Lớp phủ đen.",
                        "This restores all backed-up values, re-enables disabled apps, and stops Brightness Guard & Black Dimmer."))
                .setPositiveButton(Lang.t("Hoàn tác ngay", "Revert Now"), (d, w) -> runBgToast(
                        () -> TweakEngine.revertAll(this, backup),
                        Lang.t("Đã hoàn tác toàn bộ về mặc định!", "Reverted all settings to default!")))
                .setNegativeButton(Lang.t("Hủy", "Cancel"), null)
                .show();
    }

    private void showLogsDialog() {
        List<String> logs = RootShell.getLogs();
        StringBuilder sb = new StringBuilder();
        for (int i = Math.max(0, logs.size() - 60); i < logs.size(); i++) {
            sb.append(logs.get(i)).append("\n");
        }
        if (sb.length() == 0) sb.append(Lang.t("(Chưa có log lệnh nào)", "(No command logs yet)"));
        new AlertDialog.Builder(this)
                .setTitle(Lang.t("Nhật ký Root", "Root Command Log"))
                .setMessage(sb.toString())
                .setPositiveButton(Lang.t("Đóng", "Close"), null)
                .setNeutralButton(Lang.t("Xóa log", "Clear"), (d, w) -> RootShell.clearLogs())
                .show();
    }

    private void runBgToast(Runnable work, String doneMsg) {
        new Thread(() -> {
            work.run();
            uiHandler.post(() -> {
                toast(doneMsg);
                refreshCurrentTab();
            });
        }).start();
    }

    private interface MsgSupplier { String get(); }

    private void runBgMsg(MsgSupplier work) {
        new Thread(() -> {
            String msg = work.get();
            uiHandler.post(() -> toast(msg));
        }).start();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private interface OnToggle {
        void onToggle(boolean checked);
    }
}
