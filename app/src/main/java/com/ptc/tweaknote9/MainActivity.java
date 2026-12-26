package com.ptc.tweaknote9;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import rikka.shizuku.Shizuku;

/**
 * PTCtweaknote9 v2.0.0 — Cosmic AMOLED edition for Galaxy Note9 (SM-N960N / crownlte, Exynos 9810),
 * DuhanROM V5.3 (One UI 8.0 / Android 16), DS-ACK 4.9.337 (schedutil, 8GB zRAM, TCP westwood),
 * dual Root (KernelSU Next) + Shizuku backend.
 */
public class MainActivity extends Activity {

    private static final int SHIZUKU_REQ_CODE = 2001;

    private BackupManager backup;
    private Handler ui;
    private int currentTab = 0;

    private FrameLayout rootHost;
    private FrameLayout contentHost;
    private LinearLayout navBar;
    private TextView authBadge;
    private TextView langBtn;
    private Runnable ticker;
    private boolean promptedAuth = false;

    private final Shizuku.OnBinderReceivedListener binderListener = () -> {
        ShellBridge.setShizukuBinderAlive(true);
        ui.post(this::updateAuthBadge);
    };

    private final Shizuku.OnBinderDeadListener deadListener = () -> {
        ShellBridge.setShizukuBinderAlive(false);
        ui.post(this::updateAuthBadge);
    };

    private final Shizuku.OnRequestPermissionResultListener permListener = (requestCode, grantResult) -> {
        if (requestCode == SHIZUKU_REQ_CODE) {
            boolean ok = (grantResult == PackageManager.PERMISSION_GRANTED);
            ui.post(() -> {
                updateAuthBadge();
                toast(ok
                        ? Lang.t("🔗 Đã kết nối Shizuku thành công!", "🔗 Shizuku connected!")
                        : Lang.t("Bạn đã từ chối quyền Shizuku.", "Shizuku permission denied."));
                if (ok) new Thread(() -> {
                    KernelProbe.probe(true);
                    ui.post(this::refreshCurrentTab);
                }).start();
            });
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        backup = new BackupManager(this);
        Lang.set(backup.getLanguage());
        ui = new Handler(Looper.getMainLooper());

        try {
            Shizuku.addBinderReceivedListenerSticky(binderListener);
            Shizuku.addBinderDeadListener(deadListener);
            Shizuku.addRequestPermissionResultListener(permListener);
        } catch (Throwable ignored) {}

        buildUi();
        switchTab(0);

        // Smooth animated intro splash overlay
        SplashView splash = new SplashView(this, () -> {
            if (rootHost.getChildCount() > 1) {
                rootHost.removeViewAt(rootHost.getChildCount() - 1);
            }
            checkAuthAsync(true);
        });
        rootHost.addView(splash, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    @Override
    protected void onDestroy() {
        stopTicker();
        try {
            Shizuku.removeBinderReceivedListener(binderListener);
            Shizuku.removeBinderDeadListener(deadListener);
            Shizuku.removeRequestPermissionResultListener(permListener);
        } catch (Throwable ignored) {}
        super.onDestroy();
    }

    private void buildUi() {
        rootHost = new FrameLayout(this);
        rootHost.setBackgroundColor(UiHelper.BG);

        LinearLayout mainCol = new LinearLayout(this);
        mainCol.setOrientation(LinearLayout.VERTICAL);
        mainCol.setBackgroundColor(UiHelper.BG);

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
        appTitle.setText("⚡ PTCtweaknote9");
        appTitle.setTextSize(21f);
        appTitle.setTypeface(Typeface.DEFAULT_BOLD);
        appTitle.setTextColor(UiHelper.TEXT_MAIN);
        titleCol.addView(appTitle);

        TextView sub = new TextView(this);
        sub.setText("Exynos 9810 • One UI 8.0 • v2.0");
        sub.setTextSize(11.5f);
        sub.setTextColor(UiHelper.CYAN);
        titleCol.addView(sub);
        header.addView(titleCol);

        langBtn = UiHelper.makeBadge(this, Lang.isEn() ? "EN" : "VI", UiHelper.VIOLET);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = UiHelper.dp(this, 8);
        langBtn.setLayoutParams(lp);
        langBtn.setOnClickListener(v -> {
            String next = Lang.isEn() ? "vi" : "en";
            backup.setLanguage(next);
            Lang.set(next);
            langBtn.setText(Lang.isEn() ? "EN" : "VI");
            rebuildNav();
            refreshCurrentTab();
        });
        header.addView(langBtn);

        authBadge = UiHelper.makeBadge(this, "⏳ ...", UiHelper.AMBER);
        authBadge.setOnClickListener(v -> showPermissionDialog());
        header.addView(authBadge);

        mainCol.addView(header);

        contentHost = new FrameLayout(this);
        contentHost.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        mainCol.addView(contentHost);

        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setBackgroundColor(UiHelper.NAV_BG);
        navBar.setPadding(UiHelper.dp(this, 8), UiHelper.dp(this, 8),
                UiHelper.dp(this, 8), UiHelper.dp(this, 10));
        mainCol.addView(navBar);

        rootHost.addView(mainCol, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        rebuildNav();
        setContentView(rootHost);
    }

    private void rebuildNav() {
        navBar.removeAllViews();
        String[] labels = new String[]{
                Lang.t("🏠 Tổng quan", "🏠 Home"),
                Lang.t("⚡ Tối ưu", "⚡ Tweaks"),
                Lang.t("🧹 Dọn & App", "🧹 Clean"),
                Lang.t("⚙️ Hệ thống", "⚙️ System")
        };
        int[] colors = new int[]{UiHelper.CYAN, UiHelper.VIOLET, UiHelper.EMERALD, UiHelper.AMBER};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView tab = new TextView(this);
            tab.setText(labels[i]);
            tab.setTextSize(12f);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(0, UiHelper.dp(this, 10), 0, UiHelper.dp(this, 10));
            boolean active = (i == currentTab);
            tab.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tab.setTextColor(active ? colors[i] : UiHelper.TEXT_MUTED);
            if (active) {
                tab.setBackground(UiHelper.roundRect(
                        Color.argb(36, Color.red(colors[i]), Color.green(colors[i]), Color.blue(colors[i])),
                        Color.argb(90, Color.red(colors[i]), Color.green(colors[i]), Color.blue(colors[i])),
                        UiHelper.dp(this, 1), UiHelper.dp(this, 13)));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = UiHelper.dp(this, 3);
            lp.rightMargin = UiHelper.dp(this, 3);
            tab.setLayoutParams(lp);
            UiHelper.attachBounce(tab);
            tab.setOnClickListener(v -> switchTab(idx));
            navBar.addView(tab);
        }
    }

    private void switchTab(int idx) {
        currentTab = idx;
        stopTicker();
        rebuildNav();
        refreshCurrentTab();
    }

    private void refreshCurrentTab() {
        contentHost.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 4),
                UiHelper.dp(this, 16), UiHelper.dp(this, 26));
        sv.addView(body);

        if (currentTab == 0) buildHomeTab(body);
        else if (currentTab == 1) buildTweaksTab(body);
        else if (currentTab == 2) buildCleanTab(body);
        else buildSystemTab(body);

        contentHost.addView(sv);
        UiHelper.animateIn(sv, 0);
    }

    private void checkAuthAsync(boolean promptIfMissing) {
        new Thread(() -> {
            boolean hasRoot = ShellBridge.checkRoot(true);
            if (hasRoot || ShellBridge.isShizukuGranted()) {
                KernelProbe.probe(true);
            }
            ui.post(() -> {
                updateAuthBadge();
                if (promptIfMissing && !promptedAuth && !ShellBridge.isAnyAvailable()) {
                    promptedAuth = true;
                    showPermissionDialog();
                }
                if (currentTab == 3) refreshCurrentTab();
            });
        }).start();
    }

    private void updateAuthBadge() {
        int m = ShellBridge.getActiveMode();
        int col = (m == ShellBridge.MODE_ROOT) ? UiHelper.EMERALD
                : (m == ShellBridge.MODE_SHIZUKU) ? UiHelper.CYAN : UiHelper.ROSE;
        authBadge.setText(ShellBridge.getBackendLabel());
        authBadge.setTextColor(col);
        authBadge.setBackground(UiHelper.roundRect(
                Color.argb(44, Color.red(col), Color.green(col), Color.blue(col)),
                Color.argb(110, Color.red(col), Color.green(col), Color.blue(col)),
                UiHelper.dp(this, 1), UiHelper.dp(this, 99)));
    }

    private void showPermissionDialog() {
        if (isFinishing()) return;
        new AlertDialog.Builder(this)
                .setTitle(Lang.t("🔐 Cần quyền Root hoặc Shizuku", "🔐 Root or Shizuku Required"))
                .setMessage(Lang.t(
                        "App chưa phát hiện quyền Root (KernelSU Next) hoặc Shizuku (ADB).\n\n" +
                                "• Dùng Root: mở KernelSU Next và cấp quyền cho PTCtweaknote9 để chỉnh sâu kernel.\n" +
                                "• Dùng Shizuku: bấm nút bên dưới để cấp quyền ADB không cần Root.",
                        "No Root (KernelSU Next) or Shizuku (ADB) permission detected.\n\n" +
                                "• Root: grant PTCtweaknote9 in KernelSU Next for full kernel tweaks.\n" +
                                "• Shizuku: tap below to authorize ADB mode."))
                .setPositiveButton(Lang.t("🔗 Bật Shizuku", "🔗 Enable Shizuku"), (d, w) -> requestShizukuFlow())
                .setNeutralButton(Lang.t("👑 Thử lại Root", "👑 Retry Root"), (d, w) -> checkAuthAsync(false))
                .setNegativeButton(Lang.t("Để sau", "Later"), null)
                .show();
    }

    private void requestShizukuFlow() {
        try {
            if (ShellBridge.isShizukuBinderAlive()) {
                if (ShellBridge.isShizukuGranted()) {
                    toast(Lang.t("Shizuku đã sẵn sàng!", "Shizuku already granted!"));
                } else {
                    Shizuku.requestPermission(SHIZUKU_REQ_CODE);
                }
                return;
            }
            Intent launch = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
            if (launch != null) {
                startActivity(launch);
                toast(Lang.t("Hãy bật dịch vụ trong app Shizuku rồi quay lại.", "Start Shizuku service then come back."));
            } else {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")));
            }
        } catch (Throwable t) {
            toast(Lang.t("Không mở được Shizuku.", "Could not open Shizuku."));
        }
    }

    private void stopTicker() {
        if (ticker != null) {
            ui.removeCallbacks(ticker);
            ticker = null;
        }
    }

    // ==================== TAB 0: HOME ====================
    private void buildHomeTab(LinearLayout body) {
        LinearLayout hero = UiHelper.makeHeroCard(this,
                Color.parseColor("#132044"), Color.parseColor("#1F1240"), Color.parseColor("#3B82F6"));
        TextView hTitle = UiHelper.makeTitle(this, TweakEngine.profileLabel(backup.getActiveProfile()));
        hTitle.setTextSize(17.5f);
        hero.addView(hTitle);

        TextView hSub = UiHelper.makeBody(this, Lang.t(
                "📊 " + backup.getEnabledTweakCount() + " tinh chỉnh đang bật • 💾 " + backup.getBackupCount()
                        + " sao lưu gốc\n🔁 Tự áp khi khởi động: " + (backup.isApplyOnBoot() ? "BẬT" : "TẮT")
                        + " • Backend: " + ShellBridge.getBackendLabel(),
                "📊 " + backup.getEnabledTweakCount() + " active tweaks • 💾 " + backup.getBackupCount()
                        + " backups\n🔁 Apply on boot: " + (backup.isApplyOnBoot() ? "ON" : "OFF")
                        + " • Backend: " + ShellBridge.getBackendLabel()));
        hSub.setPadding(0, UiHelper.dp(this, 6), 0, UiHelper.dp(this, 12));
        hero.addView(hSub);

        LinearLayout heroBtns = new LinearLayout(this);
        heroBtns.setOrientation(LinearLayout.HORIZONTAL);
        TextView quickEco = UiHelper.makeGradButton(this,
                Lang.t("⚡ Cân bằng & Pin", "⚡ Balanced Eco"),
                UiHelper.BLUE, UiHelper.VIOLET);
        quickEco.setOnClickListener(v -> runBgToast(
                () -> TweakEngine.applyProfile(this, backup, TweakEngine.PROFILE_BALANCED),
                Lang.t("⚖️ Đã áp dụng Cân bằng & Pin!", "⚖️ Applied Balanced & Eco!")));

        TextView rev = UiHelper.makeOutlineButton(this, Lang.t("↩️ Hoàn tác", "↩️ Revert"), UiHelper.ROSE);
        rev.setOnClickListener(v -> confirmRevertAll());

        heroBtns.addView(quickEco, weightedLP(0, 5));
        heroBtns.addView(rev, weightedLP(5, 0));
        hero.addView(heroBtns);
        body.addView(hero);

        // Live Telemetry 2x2 Grid
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("📡 Thông số Note9 trực tiếp", "📡 Live Note9 Telemetry"), UiHelper.CYAN));
        LinearLayout grid = UiHelper.makeCard(this);
        LinearLayout r1 = new LinearLayout(this);
        LinearLayout r2 = new LinearLayout(this);
        r2.setPadding(0, UiHelper.dp(this, 8), 0, 0);

        LinearLayout cpuTile = UiHelper.makeStatTile(this, Lang.t("🌡️ Nhiệt CPU", "🌡️ CPU Temp"), "--°C", UiHelper.AMBER);
        LinearLayout batTile = UiHelper.makeStatTile(this, Lang.t("🔋 Pin & Nhiệt", "🔋 Battery"), "--%", UiHelper.EMERALD);
        LinearLayout ramTile = UiHelper.makeStatTile(this, "🧠 RAM (6GB)", "--", UiHelper.CYAN);
        LinearLayout hzTile = UiHelper.makeStatTile(this, "⚡ A55 / M3 MHz", "--", UiHelper.VIOLET);

        r1.addView(cpuTile, weightedLP(0, 4));
        r1.addView(batTile, weightedLP(4, 0));
        r2.addView(ramTile, weightedLP(0, 4));
        r2.addView(hzTile, weightedLP(4, 0));
        grid.addView(r1);
        grid.addView(r2);
        body.addView(grid);

        ticker = new Runnable() {
            @Override
            public void run() {
                if (currentTab != 0 || isFinishing()) return;
                new Thread(() -> {
                    SystemMonitor.Snapshot s = SystemMonitor.collect(MainActivity.this);
                    ui.post(() -> {
                        if (currentTab != 0 || isFinishing()) return;
                        ((TextView) cpuTile.getChildAt(0)).setText(
                                s.cpuTempC > 0 ? String.format(Locale.US, "%.1f°C", s.cpuTempC) : "--°C");
                        ((TextView) batTile.getChildAt(0)).setText(
                                s.batteryPct + "% • " + String.format(Locale.US, "%.1f°C", s.batteryTempC));
                        ((TextView) ramTile.getChildAt(0)).setText(
                                String.format(Locale.US, "%.1f / %.1fG", s.ramUsedMb / 1024f, s.ramTotalMb / 1024f));
                        ((TextView) hzTile.getChildAt(0)).setText(s.littleFreqMhz + " / " + s.bigFreqMhz);
                    });
                }).start();
                ui.postDelayed(this, 3000L);
            }
        };
        ui.post(ticker);

        // Quick Tools
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("🚀 Thao tác nhanh", "🚀 Quick Actions"), UiHelper.EMERALD));
        LinearLayout qCard = UiHelper.makeCard(this);
        LinearLayout qRow = new LinearLayout(this);
        TextView ramBtn = UiHelper.makeOutlineButton(this, Lang.t("🧹 Dọn RAM sâu", "🧹 Deep RAM"), UiHelper.CYAN);
        ramBtn.setOnClickListener(v -> runBgMsg(CleanerEngine::cleanRamDeep));
        TextView junkBtn = UiHelper.makeOutlineButton(this, Lang.t("🗑️ Dọn rác", "🗑️ Junk"), UiHelper.EMERALD);
        junkBtn.setOnClickListener(v -> runBgMsg(CleanerEngine::cleanSystemJunk));
        qRow.addView(ramBtn, weightedLP(0, 5));
        qRow.addView(junkBtn, weightedLP(5, 0));
        qCard.addView(qRow);
        body.addView(qCard);
    }

    // ==================== TAB 1: TWEAKS ====================
    private void buildTweaksTab(LinearLayout body) {
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("🎭 Profile tối ưu Exynos 9810", "🎭 Exynos 9810 Profiles"), UiHelper.VIOLET));
        LinearLayout pCard = UiHelper.makeCard(this);
        String active = backup.getActiveProfile();
        addProfileBtn(pCard, TweakEngine.PROFILE_BALANCED,
                Lang.t("⚖️ Cân bằng & Pin (Khuyên dùng)", "⚖️ Balanced & Eco (Recommended)"),
                Lang.t("AZenith schedutil + KTweak zRAM 8GB + tắt rung thừa + chặn tự hạ sáng.",
                        "AZenith schedutil + KTweak 8GB zRAM + smart haptics + anti-auto-dim."),
                UiHelper.EMERALD, active);
        addProfileBtn(pCard, TweakEngine.PROFILE_MAX_ECO,
                Lang.t("🍃 Siêu tiết kiệm pin", "🍃 Max Eco Battery"),
                Lang.t("Kiềm sâu M3 (~60%), GPU idle sâu, Deep Doze tối đa cả ngày.",
                        "Stronger M3 cap (~60%), deep GPU idle & max standby savings."),
                UiHelper.CYAN, active);
        addProfileBtn(pCard, TweakEngine.PROFILE_GAME,
                Lang.t("🔥 Encore Gaming (Mượt ổn định)", "🔥 Encore Gaming (Smooth)"),
                Lang.t("Mở khóa M3 & Mali-G72, tắt GOS, schedutil phản hồi nhanh.",
                        "Unlocks M3 & Mali-G72, disables GOS, fast schedutil ramp."),
                UiHelper.ROSE, active);
        body.addView(pCard);

        // Deep SDHMS thermal limit button
        TextView sdhmsBtn = UiHelper.makeOutlineButton(this,
                Lang.t("🌡️ Mở menu ẩn Samsung SDHMS (Brightness Limit)", "🌡️ Open Samsung SDHMS Thermal Limit"),
                UiHelper.AMBER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = UiHelper.dp(this, 12);
        sdhmsBtn.setLayoutParams(slp);
        sdhmsBtn.setOnClickListener(v -> new Thread(() -> {
            boolean ok = TweakEngine.openSdhmsThermalMenu();
            ui.post(() -> toast(ok
                    ? Lang.t("Đã mở SDHMS — tắt Brightness Limit nhé!", "Opened SDHMS — turn off Brightness Limit!")
                    : Lang.t("ROM đã ẩn activity này — bạn có thể dùng nút 'Vô hiệu hóa SDHMS' bên dưới.",
                            "Activity hidden on this ROM — use 'Disable SDHMS' toggle below.")));
        }).start());
        body.addView(sdhmsBtn);

        // Individual tweak list
        body.addView(UiHelper.makeSectionTitle(this,
                Lang.t("🛠️ Tinh chỉnh chi tiết (có sao lưu gốc)", "🛠️ Detailed Tweaks (Backed up)"), UiHelper.CYAN));
        LinearLayout listCard = UiHelper.makeCard(this);
        List<TweakEngine.TweakItem> list = TweakEngine.getAllTweaks();
        for (int i = 0; i < list.size(); i++) {
            final TweakEngine.TweakItem t = list.get(i);
            String title = t.emoji + " " + Lang.t(t.titleVi, t.titleEn) + (t.rootOnly ? "  [Root]" : "");
            listCard.addView(makeSwitchRow(title, Lang.t(t.descVi, t.descEn),
                    backup.isTweakEnabled(t.id),
                    checked -> new Thread(() -> {
                        boolean ok = TweakEngine.applySingle(backup, t.id, checked);
                        ui.post(() -> toast(ok
                                ? Lang.t("✅ Đã cập nhật: ", "✅ Updated: ") + Lang.t(t.titleVi, t.titleEn)
                                : Lang.t("Cần quyền Root / Shizuku!", "Root / Shizuku required!")));
                    }).start()));
            if (i < list.size() - 1) listCard.addView(makeDivider());
        }
        body.addView(listCard);
    }

    // ==================== TAB 2: CLEAN & APPS ====================
    private void buildCleanTab(LinearLayout body) {
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("🧹 Dọn RAM sâu & Dọn rác hệ thống", "🧹 Deep RAM & System Junk"), UiHelper.EMERALD));
        LinearLayout cCard = UiHelper.makeCard(this);
        LinearLayout r1 = new LinearLayout(this);
        TextView ramBtn = UiHelper.makeGradButton(this, Lang.t("🧹 Dọn RAM sâu", "🧹 Deep RAM"), UiHelper.BLUE, UiHelper.CYAN);
        ramBtn.setOnClickListener(v -> runBgMsg(CleanerEngine::cleanRamDeep));
        TextView junkBtn = UiHelper.makeGradButton(this, Lang.t("🗑️ Dọn rác HT", "🗑️ System Junk"), UiHelper.EMERALD, Color.parseColor("#0D9488"));
        junkBtn.setOnClickListener(v -> runBgMsg(CleanerEngine::cleanSystemJunk));
        r1.addView(ramBtn, weightedLP(0, 5));
        r1.addView(junkBtn, weightedLP(5, 0));
        cCard.addView(r1);

        LinearLayout r2 = new LinearLayout(this);
        r2.setPadding(0, UiHelper.dp(this, 8), 0, 0);
        TextView artBtn = UiHelper.makeOutlineButton(this, Lang.t("⚡ Tối ưu ART", "⚡ ART Dexopt"), UiHelper.VIOLET);
        artBtn.setOnClickListener(v -> {
            toast(Lang.t("Đang biên dịch ART (~30-60s)...", "Running bg-dexopt-job (~30-60s)..."));
            runBgMsg(CleanerEngine::runArtOptimize);
        });
        TextView trimBtn = UiHelper.makeOutlineButton(this, Lang.t("💾 TRIM UFS", "💾 UFS TRIM"), UiHelper.AMBER);
        trimBtn.setOnClickListener(v -> runBgMsg(CleanerEngine::runFstrim));
        r2.addView(artBtn, weightedLP(0, 5));
        r2.addView(trimBtn, weightedLP(5, 0));
        cCard.addView(r2);
        body.addView(cCard);

        // Background Freeze
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("🧊 Đóng băng app chạy ngầm", "🧊 Freeze Background Apps"), UiHelper.CYAN));
        LinearLayout fCard = UiHelper.makeCard(this);
        Set<String> frozen = backup.getFrozenPackages();
        for (int i = 0; i < AppManager.BG_DRAINERS.size(); i++) {
            final AppManager.AppEntry e = AppManager.BG_DRAINERS.get(i);
            fCard.addView(makeSwitchRow("🧊 " + e.label, Lang.t(e.noteVi, e.noteEn) + " • " + e.pkg,
                    frozen.contains(e.pkg),
                    checked -> new Thread(() -> {
                        boolean ok = AppManager.setFrozen(backup, e.pkg, checked);
                        ui.post(() -> toast(ok
                                ? (checked ? Lang.t("🧊 Đã đóng băng ", "🧊 Frozen ") : Lang.t("☀️ Đã mở lại ", "☀️ Unfrozen ")) + e.label
                                : Lang.t("Cần quyền Root / Shizuku!", "Root / Shizuku required!")));
                    }).start()));
            if (i < AppManager.BG_DRAINERS.size() - 1) fCard.addView(makeDivider());
        }
        body.addView(fCard);

        // Bloatware
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("🧼 Tắt / Xóa Bloatware Samsung", "🧼 Disable / Remove Bloatware"), UiHelper.ROSE));
        LinearLayout bCard = UiHelper.makeCard(this);
        Set<String> disabled = backup.getDisabledPackages();
        for (int i = 0; i < AppManager.BLOAT_LIST.size(); i++) {
            final AppManager.AppEntry e = AppManager.BLOAT_LIST.get(i);
            bCard.addView(makeSwitchRow("📦 " + e.label, Lang.t(e.noteVi, e.noteEn) + " • " + e.pkg,
                    disabled.contains(e.pkg),
                    checked -> new Thread(() -> {
                        boolean ok = AppManager.setDisabled(backup, e.pkg, checked);
                        ui.post(() -> toast(ok
                                ? (checked ? Lang.t("Đã tắt ", "Disabled ") : Lang.t("Đã bật ", "Enabled ")) + e.label
                                : Lang.t("Không có app hoặc thiếu quyền.", "App not found or permission missing.")));
                    }).start()));
            if (i < AppManager.BLOAT_LIST.size() - 1) bCard.addView(makeDivider());
        }
        body.addView(bCard);
    }

    // ==================== TAB 3: SYSTEM ====================
    private void buildSystemTab(LinearLayout body) {
        body.addView(UiHelper.makeSectionTitle(this, Lang.t("🔬 Kernel DS-ACK 4.9.337 (Tự dò)", "🔬 DS-ACK 4.9.337 Kernel Probe"), UiHelper.AMBER));
        LinearLayout pCard = UiHelper.makeCard(this);
        KernelProbe.ProbeInfo info = KernelProbe.getCached();
        String txt = "Kernel: " + (info.kernelVersion.isEmpty() ? "(bấm Quét lại / tap Probe)" : info.kernelVersion) + "\n"
                + "Model: " + info.model + " (" + info.device + ") • Android " + info.androidVersion + "\n"
                + "CPU A55: " + info.littlePolicy + " [" + info.littleGovs + "]\n"
                + "CPU M3: " + info.bigPolicy + " [" + info.bigGovs + "]\n"
                + "schedutil rate_limit: " + (info.hasSchedutilRate ? "✅ OK" : "—") + "\n"
                + "GPU Mali: " + info.gpuNode + (info.gpuPowerPolicy.isEmpty() ? "" : " (power_policy ✅)") + "\n"
                + "zRAM: " + info.zramSizeMb + " • TCP: " + info.tcpCurrent + " [" + info.tcpAvailable + "]\n"
                + "SDHMS: " + (info.hasSdhms ? "✅ Detected" : "Missing");
        TextView tv = UiHelper.makeBody(this, txt);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(11f);
        pCard.addView(tv);

        TextView reBtn = UiHelper.makeOutlineButton(this, Lang.t("🔄 Quét lại Kernel", "🔄 Re-probe Kernel"), UiHelper.CYAN);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = UiHelper.dp(this, 10);
        reBtn.setLayoutParams(rlp);
        reBtn.setOnClickListener(v -> runBgToast(() -> {
            ShellBridge.checkRoot(true);
            KernelProbe.probe(true);
        }, Lang.t("✅ Đã quét lại kernel!", "✅ Kernel re-probed!")));
        pCard.addView(reBtn);
        body.addView(pCard);

        body.addView(UiHelper.makeSectionTitle(this, Lang.t("⚙️ Thiết lập & Hoàn tác an toàn", "⚙️ Settings & Safe Revert"), UiHelper.VIOLET));
        LinearLayout sCard = UiHelper.makeCard(this);
        sCard.addView(makeSwitchRow(
                Lang.t("🔁 Tự áp cấu hình khi khởi động", "🔁 Apply profile on boot"),
                Lang.t("Tự bật lại profile & tinh chỉnh mỗi khi khởi động lại máy.",
                        "Automatically re-applies active profile after reboot."),
                backup.isApplyOnBoot(),
                checked -> backup.setApplyOnBoot(checked)));

        TextView revAll = UiHelper.makeGradButton(this,
                Lang.t("↩️ Hoàn tác mặc định (" + backup.getBackupCount() + " sao lưu)",
                        "↩️ Revert All (" + backup.getBackupCount() + " backups)"),
                Color.parseColor("#E11D48"), Color.parseColor("#9F1239"));
        LinearLayout.LayoutParams rvlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rvlp.topMargin = UiHelper.dp(this, 12);
        revAll.setLayoutParams(rvlp);
        revAll.setOnClickListener(v -> confirmRevertAll());
        sCard.addView(revAll);

        TextView logBtn = UiHelper.makeOutlineButton(this, Lang.t("📜 Xem nhật ký lệnh Root/Shizuku", "📜 View Command Log"), UiHelper.TEXT_SUB);
        LinearLayout.LayoutParams lglp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lglp.topMargin = UiHelper.dp(this, 8);
        logBtn.setLayoutParams(lglp);
        logBtn.setOnClickListener(v -> showLogsDialog());
        sCard.addView(logBtn);
        body.addView(sCard);
    }

    // ==================== HELPERS ====================
    private void addProfileBtn(LinearLayout parent, String id, String title, String desc, int color, String active) {
        boolean isOn = id.equals(active);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(UiHelper.dp(this, 14), UiHelper.dp(this, 12), UiHelper.dp(this, 14), UiHelper.dp(this, 12));
        int bg = isOn ? Color.argb(46, Color.red(color), Color.green(color), Color.blue(color)) : UiHelper.CARD_ALT;
        box.setBackground(UiHelper.roundRect(bg, isOn ? color : UiHelper.BORDER, UiHelper.dp(this, isOn ? 2 : 1), UiHelper.dp(this, 15)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = UiHelper.dp(this, 8);
        box.setLayoutParams(lp);
        TextView t = UiHelper.makeTitle(this, title + (isOn ? "  ✓" : ""));
        t.setTextColor(isOn ? color : UiHelper.TEXT_MAIN);
        box.addView(t);
        box.addView(UiHelper.makeBody(this, desc));
        UiHelper.attachBounce(box);
        box.setOnClickListener(v -> runBgToast(
                () -> TweakEngine.applyProfile(this, backup, id),
                Lang.t("✅ Đã áp dụng: ", "✅ Applied: ") + title));
        parent.addView(box);
    }

    private LinearLayout makeSwitchRow(String title, String sub, boolean checked, OnToggle cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiHelper.dp(this, 6), 0, UiHelper.dp(this, 6));

        LinearLayout tc = new LinearLayout(this);
        tc.setOrientation(LinearLayout.VERTICAL);
        tc.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tc.setPadding(0, 0, UiHelper.dp(this, 10), 0);

        TextView tv = UiHelper.makeTitle(this, title);
        tv.setTextSize(14f);
        tc.addView(tv);
        tc.addView(UiHelper.makeBody(this, sub));

        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((b, c) -> cb.onToggle(c));
        row.addView(tc);
        row.addView(sw);
        return row;
    }

    private View makeDivider() {
        View v = new View(this);
        v.setBackgroundColor(UiHelper.BORDER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 1));
        lp.topMargin = UiHelper.dp(this, 6);
        lp.bottomMargin = UiHelper.dp(this, 6);
        v.setLayoutParams(lp);
        return v;
    }

    private LinearLayout.LayoutParams weightedLP(int l, int r) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = UiHelper.dp(this, l);
        lp.rightMargin = UiHelper.dp(this, r);
        return lp;
    }

    private void confirmRevertAll() {
        new AlertDialog.Builder(this)
                .setTitle(Lang.t("↩️ Hoàn tác toàn bộ về mặc định?", "↩️ Revert everything to default?"))
                .setMessage(Lang.t(
                        "Khôi phục mọi thông số gốc đã sao lưu, bật lại SDHMS/GOS, mở đóng băng và bật lại bloatware đã tắt.",
                        "Restores all backed-up values, re-enables SDHMS/GOS, unfreezes apps, and restores disabled bloatware."))
                .setPositiveButton(Lang.t("Hoàn tác ngay", "Revert Now"), (d, w) -> runBgToast(
                        () -> TweakEngine.revertAll(backup),
                        Lang.t("✅ Đã hoàn tác toàn bộ!", "✅ Everything reverted!")))
                .setNegativeButton(Lang.t("Hủy", "Cancel"), null)
                .show();
    }

    private void showLogsDialog() {
        List<String> logs = ShellBridge.getLogs();
        StringBuilder sb = new StringBuilder();
        for (int i = Math.max(0, logs.size() - 60); i < logs.size(); i++) sb.append(logs.get(i)).append('\n');
        if (sb.length() == 0) sb.append(Lang.t("(Chưa có log lệnh nào)", "(No logs yet)"));
        new AlertDialog.Builder(this)
                .setTitle(Lang.t("📜 Nhật ký lệnh", "📜 Command Log"))
                .setMessage(sb.toString())
                .setPositiveButton(Lang.t("Đóng", "Close"), null)
                .setNeutralButton(Lang.t("Xóa log", "Clear"), (d, w) -> ShellBridge.clearLogs())
                .show();
    }

    private void runBgToast(Runnable work, String msg) {
        new Thread(() -> {
            work.run();
            ui.post(() -> {
                toast(msg);
                refreshCurrentTab();
            });
        }).start();
    }

    private interface MsgWork { String run(); }

    private void runBgMsg(MsgWork work) {
        new Thread(() -> {
            String msg = work.run();
            ui.post(() -> toast(msg));
        }).start();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private interface OnToggle { void onToggle(boolean checked); }
}
