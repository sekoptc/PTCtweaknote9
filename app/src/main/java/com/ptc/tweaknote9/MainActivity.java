package com.ptc.tweaknote9;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private static final int REQ_SHIZUKU = 9810;
    private static boolean splashShownOnce = false;

    private BackupManager backup;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService bg = Executors.newSingleThreadExecutor();

    private FrameLayout rootFrame;
    private LinearLayout mainContainer;
    private LinearLayout headerBar;
    private LinearLayout navBar;
    private ScrollView contentScroll;
    private LinearLayout contentBody;

    // Progress overlay
    private FrameLayout progressOverlay;
    private TextView progressTitle;
    private TextView progressStep;
    private TextView progressPct;
    private UiHelper.CosmicBar progressBar;

    private int activeTab = 0;
    private int insetTop = 0;
    private int insetBottom = 0;
    private boolean showAllApps = false;
    private List<AppManager.ScannedApp> scannedApps = new ArrayList<>();
    private boolean scanningApps = false;
    private boolean busy = false;
    private boolean monitorRunning = false;
    private boolean shizukuListenerAdded = false;

    // Live monitor views on Home tab
    private TextView tvCpuTemp, tvBatTemp, tvBatPct, tvPowerDraw, tvRamDetail, tvFreqs;
    private TextView tvCpuPctLbl, tvGpuPctLbl, tvRamPctLbl;
    private UiHelper.CosmicBar barCpu, barGpu, barRam;

    private final Shizuku.OnBinderReceivedListener binderRecv = () -> {
        ShellBridge.setShizukuBinderAlive(true);
        ui.post(() -> {
            if (!isFinishing()) rebuildChromeAndTab();
        });
    };
    private final Shizuku.OnBinderDeadListener binderDead = () -> {
        ShellBridge.setShizukuBinderAlive(false);
        ui.post(() -> {
            if (!isFinishing()) rebuildChromeAndTab();
        });
    };
    private final Shizuku.OnRequestPermissionResultListener permListener = (code, grant) -> {
        if (code == REQ_SHIZUKU) {
            ui.post(() -> {
                if (grant == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, Lang.t("✅ Đã cấp quyền Shizuku!", "✅ Shizuku permission granted!"), Toast.LENGTH_SHORT).show();
                }
                if (!isFinishing()) {
                    bg.execute(() -> {
                        KernelProbe.probe(true);
                        ui.post(this::rebuildChromeAndTab);
                    });
                }
            });
        }
    };

    private final Runnable monitorTick = new Runnable() {
        @Override
        public void run() {
            if (!monitorRunning || activeTab != 0 || isFinishing()) return;
            bg.execute(() -> {
                final SystemMonitor.Snapshot s = SystemMonitor.collect(getApplicationContext());
                ui.post(() -> {
                    if (!monitorRunning || activeTab != 0 || isFinishing()) return;
                    bindMonitor(s);
                });
            });
            ui.postDelayed(this, 1800L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        backup = new BackupManager(this);
        Lang.set(backup.getLanguage());
        UiHelper.applyTheme(backup.isDarkMode());

        registerShizukuListeners();

        rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(UiHelper.BG);
        setContentView(rootFrame);
        setupSystemBars();

        rootFrame.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sys = insets.getInsets(WindowInsets.Type.systemBars());
                insetTop = sys.top;
                insetBottom = sys.bottom;
            } else {
                insetTop = insets.getSystemWindowInsetTop();
                insetBottom = insets.getSystemWindowInsetBottom();
            }
            applyInsetsPadding();
            return insets;
        });

        buildSkeleton();
        rebuildChromeAndTab();

        if (!splashShownOnce) {
            splashShownOnce = true;
            final SplashView[] splashRef = new SplashView[1];
            final SplashView splash = new SplashView(this, () -> {
                if (splashRef[0] != null && splashRef[0].getParent() instanceof ViewGroup) {
                    ((ViewGroup) splashRef[0].getParent()).removeView(splashRef[0]);
                }
                if (!isFinishing()) {
                    checkAuthAndProbeOnStart();
                }
            });
            splashRef[0] = splash;
            rootFrame.addView(splash, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            checkAuthAndProbeOnStart();
        }
    }

    private void setupSystemBars() {
        try {
            Window w = getWindow();
            if (w == null) return;
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(Color.TRANSPARENT);
            if (Build.VERSION.SDK_INT >= 30) {
                w.setDecorFitsSystemWindows(false);
                WindowInsetsController ctrl = w.getInsetsController();
                if (ctrl != null) {
                    int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    ctrl.setSystemBarsAppearance(UiHelper.DARK ? 0 : mask, mask);
                }
            } else {
                int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
                if (!UiHelper.DARK) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                w.getDecorView().setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {}
    }

    private void applyInsetsPadding() {
        if (headerBar != null) {
            headerBar.setPadding(
                    UiHelper.dp(this, 14),
                    insetTop + UiHelper.dp(this, 10),
                    UiHelper.dp(this, 14),
                    UiHelper.dp(this, 10));
        }
        if (navBar != null) {
            navBar.setPadding(
                    UiHelper.dp(this, 8),
                    UiHelper.dp(this, 8),
                    UiHelper.dp(this, 8),
                    insetBottom + UiHelper.dp(this, 8));
        }
    }

    private void registerShizukuListeners() {
        if (shizukuListenerAdded) return;
        try {
            Shizuku.addBinderReceivedListenerSticky(binderRecv);
            Shizuku.addBinderDeadListener(binderDead);
            Shizuku.addRequestPermissionResultListener(permListener);
            shizukuListenerAdded = true;
        } catch (Throwable ignored) {}
    }

    private void checkAuthAndProbeOnStart() {
        bg.execute(() -> {
            ShellBridge.checkRoot(true);
            try { ShellBridge.setShizukuBinderAlive(Shizuku.pingBinder()); } catch (Throwable ignored) {}
            if (ShellBridge.isAnyAvailable()) {
                KernelProbe.probe(true);
                TweakEngine.ensureAlarmWhitelisted();
            }
            ui.post(() -> {
                if (isFinishing()) return;
                rebuildChromeAndTab();
                if (!ShellBridge.isAnyAvailable()) {
                    showAuthPromptDialog();
                }
            });
        });
    }

    private void showAuthPromptDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle(Lang.t("🔐 Cần quyền Root hoặc Shizuku", "🔐 Root or Shizuku Required"));
        b.setMessage(Lang.t(
                "PTCtweaknote9 cần quyền Root (KernelSU Next) hoặc ADB Shizuku để tối ưu hệ thống, dọn RAM sâu và khóa bảo vệ báo thức.",
                "PTCtweaknote9 needs Root (KernelSU Next) or ADB Shizuku to optimize system settings, deep clean RAM, and protect Alarm."));
        b.setPositiveButton(Lang.t("Cấp quyền Shizuku", "Grant Shizuku"), (d, w) -> requestShizuku());
        b.setNeutralButton(Lang.t("Kiểm tra lại Root", "Re-check Root"), (d, w) -> checkAuthAndProbeOnStart());
        b.setNegativeButton(Lang.t("Để sau", "Later"), null);
        b.show();
    }

    private void requestShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                Toast.makeText(this, Lang.t(
                        "Hãy mở app Shizuku và bấm Bắt đầu (Start) trước nhé!",
                        "Please open Shizuku app and Start it first!"), Toast.LENGTH_LONG).show();
                Intent launch = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
                if (launch != null) startActivity(launch);
                return;
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQ_SHIZUKU);
            } else {
                Toast.makeText(this, Lang.t("✅ Shizuku đã sẵn sàng!", "✅ Shizuku is ready!"), Toast.LENGTH_SHORT).show();
                checkAuthAndProbeOnStart();
            }
        } catch (Throwable t) {
            Toast.makeText(this, Lang.t("Chưa cài Shizuku trên máy.", "Shizuku not installed."), Toast.LENGTH_SHORT).show();
        }
    }

    private void buildSkeleton() {
        mainContainer = new LinearLayout(this);
        mainContainer.setOrientation(LinearLayout.VERTICAL);
        mainContainer.setBackgroundColor(UiHelper.BG);
        rootFrame.addView(mainContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        headerBar = new LinearLayout(this);
        headerBar.setOrientation(LinearLayout.HORIZONTAL);
        headerBar.setGravity(Gravity.CENTER_VERTICAL);
        mainContainer.addView(headerBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        contentScroll = new ScrollView(this);
        contentScroll.setVerticalScrollBarEnabled(false);
        contentBody = new LinearLayout(this);
        contentBody.setOrientation(LinearLayout.VERTICAL);
        int pad = UiHelper.dp(this, 14);
        contentBody.setPadding(pad, UiHelper.dp(this, 8), pad, UiHelper.dp(this, 22));
        contentScroll.addView(contentBody, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mainContainer.addView(contentScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setGravity(Gravity.CENTER_VERTICAL);
        mainContainer.addView(navBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        buildProgressOverlay();
        applyInsetsPadding();
    }

    private void buildProgressOverlay() {
        progressOverlay = new FrameLayout(this);
        progressOverlay.setVisibility(View.GONE);
        progressOverlay.setClickable(true);
        progressOverlay.setBackgroundColor(Color.parseColor("#B805070E"));

        LinearLayout box = UiHelper.makeCard(this);
        box.setBackground(UiHelper.gradientBg(
                UiHelper.DARK ? Color.parseColor("#111730") : Color.parseColor("#FFFFFF"),
                UiHelper.DARK ? Color.parseColor("#1D133B") : Color.parseColor("#F1F5FF"),
                UiHelper.dp(this, 22), UiHelper.LAVENDER, UiHelper.dp(this, 1.5f)));
        int p = UiHelper.dp(this, 20);
        box.setPadding(p, p, p, p);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        progressTitle = UiHelper.makeText(this, "Đang xử lý...", 15.5f, UiHelper.TEXT_PRIMARY, true);
        progressPct = UiHelper.makeText(this, "0%", 15.5f, UiHelper.CYAN, true);
        top.addView(progressTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(progressPct);
        box.addView(top);

        View sp1 = new View(this);
        box.addView(sp1, new LinearLayout.LayoutParams(1, UiHelper.dp(this, 12)));

        progressBar = new UiHelper.CosmicBar(this, 10);
        progressBar.setColors(UiHelper.CYAN, UiHelper.LAVENDER);
        box.addView(progressBar);

        View sp2 = new View(this);
        box.addView(sp2, new LinearLayout.LayoutParams(1, UiHelper.dp(this, 10)));

        progressStep = UiHelper.makeText(this, "", 12.5f, UiHelper.TEXT_MUTED, false);
        box.addView(progressStep);

        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        flp.leftMargin = UiHelper.dp(this, 22);
        flp.rightMargin = UiHelper.dp(this, 22);
        progressOverlay.addView(box, flp);
        rootFrame.addView(progressOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showProgress(String title, int pct, String step) {
        ui.post(() -> {
            busy = true;
            progressTitle.setText(title);
            progressTitle.setTextColor(UiHelper.TEXT_PRIMARY);
            progressPct.setText(pct + "%");
            progressPct.setTextColor(UiHelper.CYAN);
            progressStep.setText(step);
            progressStep.setTextColor(UiHelper.TEXT_MUTED);
            progressBar.setProgressValue(pct, false);
            progressOverlay.setVisibility(View.VISIBLE);
        });
    }

    private void updateProgress(int pct, String step) {
        ui.post(() -> {
            progressPct.setText(Math.max(0, Math.min(100, pct)) + "%");
            progressStep.setText(step);
            progressBar.setProgressValue(pct, true);
        });
    }

    private void hideProgress(String toastMsg) {
        ui.post(() -> {
            busy = false;
            progressOverlay.setVisibility(View.GONE);
            if (toastMsg != null && !toastMsg.isEmpty()) {
                Toast.makeText(this, toastMsg, Toast.LENGTH_LONG).show();
            }
            rebuildChromeAndTab();
        });
    }

    private void rebuildChromeAndTab() {
        setupSystemBars();
        rootFrame.setBackgroundColor(UiHelper.BG);
        mainContainer.setBackgroundColor(UiHelper.BG);
        rebuildHeader();
        rebuildNav();
        renderActiveTab();
    }

    private void rebuildHeader() {
        headerBar.removeAllViews();
        headerBar.setBackground(UiHelper.roundBg(
                UiHelper.NAV_BG, 0,
                UiHelper.DARK ? Color.parseColor("#182240") : Color.parseColor("#DCE4F2"),
                UiHelper.dp(this, 1)));
        applyInsetsPadding();

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView tvTitle = UiHelper.makeText(this, "💜 PTCtweaknote9", 18.5f, UiHelper.TEXT_PRIMARY, true);
        TextView tvSub = UiHelper.makeText(this, "Note9 • Exynos 9810 • v3.1.0", 11.5f, UiHelper.LAVENDER, false);
        titleCol.addView(tvTitle);
        titleCol.addView(tvSub);
        headerBar.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // Theme toggle pill
        TextView btnTheme = UiHelper.makeBadge(this,
                UiHelper.DARK ? "🌙" : "☀️",
                UiHelper.SURFACE_ALT, UiHelper.TEXT_PRIMARY, UiHelper.BORDER);
        btnTheme.setOnClickListener(v -> {
            boolean next = !backup.isDarkMode();
            backup.setDarkMode(next);
            UiHelper.applyTheme(next);
            rebuildChromeAndTab();
        });
        UiHelper.addBounce(btnTheme);
        headerBar.addView(btnTheme);

        View g1 = new View(this);
        headerBar.addView(g1, new LinearLayout.LayoutParams(UiHelper.dp(this, 6), 1));

        // Lang toggle pill
        TextView btnLang = UiHelper.makeBadge(this,
                Lang.isEn() ? "EN" : "VI",
                UiHelper.DARK ? Color.parseColor("#2E1065") : Color.parseColor("#EDE9FE"),
                UiHelper.LAVENDER, UiHelper.LAVENDER);
        btnLang.setOnClickListener(v -> {
            String next = Lang.isEn() ? "vi" : "en";
            backup.setLanguage(next);
            Lang.set(next);
            rebuildChromeAndTab();
        });
        UiHelper.addBounce(btnLang);
        headerBar.addView(btnLang);

        View g2 = new View(this);
        headerBar.addView(g2, new LinearLayout.LayoutParams(UiHelper.dp(this, 6), 1));

        // Auth badge
        int mode = ShellBridge.getActiveMode();
        String badgeText = mode == ShellBridge.MODE_ROOT ? "👑 ROOT"
                : (mode == ShellBridge.MODE_SHIZUKU ? "🔗 ADB" : "⚠️ NO");
        int bBg = mode == ShellBridge.MODE_ROOT ? (UiHelper.DARK ? Color.parseColor("#064E3B") : Color.parseColor("#D1FAE5"))
                : (mode == ShellBridge.MODE_SHIZUKU ? (UiHelper.DARK ? Color.parseColor("#164E63") : Color.parseColor("#CFFAFE"))
                : (UiHelper.DARK ? Color.parseColor("#4C0519") : Color.parseColor("#FFE4E6")));
        int bFg = mode == ShellBridge.MODE_ROOT ? UiHelper.EMERALD
                : (mode == ShellBridge.MODE_SHIZUKU ? UiHelper.CYAN : UiHelper.ROSE);
        TextView authBadge = UiHelper.makeBadge(this, badgeText, bBg, bFg, bFg);
        authBadge.setOnClickListener(v -> {
            if (ShellBridge.isAnyAvailable()) {
                Toast.makeText(this, Lang.t("Đang hoạt động: ", "Active: ") + ShellBridge.getBackendLabel(), Toast.LENGTH_SHORT).show();
            } else {
                showAuthPromptDialog();
            }
        });
        UiHelper.addBounce(authBadge);
        headerBar.addView(authBadge);
    }

    private void rebuildNav() {
        navBar.removeAllViews();
        navBar.setBackground(UiHelper.roundBg(
                UiHelper.NAV_BG, 0,
                UiHelper.DARK ? Color.parseColor("#182240") : Color.parseColor("#DCE4F2"),
                UiHelper.dp(this, 1)));
        applyInsetsPadding();

        String[] labels = {
                Lang.t("🏠 Tổng quan", "🏠 Home"),
                Lang.t("⚡ Tối ưu", "⚡ Tweaks"),
                Lang.t("🧹 Dọn & App", "🧹 Clean"),
                Lang.t("⚙️ Hệ thống", "⚙️ System")
        };
        int[] accents = {UiHelper.CYAN, UiHelper.LAVENDER, UiHelper.EMERALD, UiHelper.AMBER};

        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean sel = (i == activeTab);
            TextView tv = UiHelper.makeText(this, labels[i], 11.5f, sel ? accents[i] : UiHelper.TEXT_MUTED, sel);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(UiHelper.dp(this, 4), UiHelper.dp(this, 10), UiHelper.dp(this, 4), UiHelper.dp(this, 10));
            if (sel) {
                tv.setBackground(UiHelper.roundBg(
                        UiHelper.DARK ? Color.parseColor("#141F3D") : Color.parseColor("#EEF2FF"),
                        UiHelper.dp(this, 14), accents[i], UiHelper.dp(this, 1)));
            }
            tv.setOnClickListener(v -> {
                if (activeTab == idx) return;
                activeTab = idx;
                contentScroll.scrollTo(0, 0);
                rebuildNav();
                renderActiveTab();
            });
            UiHelper.addBounce(tv);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = UiHelper.dp(this, 3);
            lp.rightMargin = UiHelper.dp(this, 3);
            navBar.addView(tv, lp);
        }
    }

    private void renderActiveTab() {
        contentBody.removeAllViews();
        stopMonitor();
        if (activeTab == 0) {
            renderHomeTab();
            startMonitor();
        } else if (activeTab == 1) {
            renderTweaksTab();
        } else if (activeTab == 2) {
            renderCleanAndAppsTab();
        } else {
            renderSystemTab();
        }
    }

    // ==================== TAB 0: HOME & SYSTEM MONITOR ====================
    private void renderHomeTab() {
        // Hero Card
        int h1 = UiHelper.DARK ? Color.parseColor("#1E1245") : Color.parseColor("#EDE9FE");
        int h2 = UiHelper.DARK ? Color.parseColor("#0B2A4A") : Color.parseColor("#E0F2FE");
        LinearLayout hero = UiHelper.makeGradientCard(this, h1, h2, UiHelper.LAVENDER);

        String profName = TweakEngine.profileLabel(backup.getActiveProfile());
        hero.addView(UiHelper.makeText(this,
                Lang.t("🚀 Trạng thái Note9", "🚀 Note9 Status"), 12f, UiHelper.LAVENDER, true));
        hero.addView(spacer(4));
        hero.addView(UiHelper.makeText(this, profName, 20f, UiHelper.TEXT_PRIMARY, true));
        hero.addView(spacer(4));
        hero.addView(UiHelper.makeText(this,
                Lang.t("Đang bật " + backup.getEnabledTweakCount() + " công tắc • " + backup.getBackupCount() + " sao lưu gốc",
                        backup.getEnabledTweakCount() + " tweaks ON • " + backup.getBackupCount() + " backups"),
                12f, UiHelper.TEXT_MUTED, false));
        hero.addView(spacer(8));

        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.addView(UiHelper.makeBadge(this,
                Lang.t("⏰ Bảo vệ Báo thức", "⏰ Alarm Safe"),
                UiHelper.DARK ? Color.parseColor("#064E3B") : Color.parseColor("#D1FAE5"),
                UiHelper.EMERALD, UiHelper.EMERALD));
        chips.addView(hSpace(6));
        chips.addView(UiHelper.makeBadge(this,
                Lang.t("🛍️ Store & GoodLock", "🛍️ Store & GoodLock"),
                UiHelper.DARK ? Color.parseColor("#2E1065") : Color.parseColor("#F3E8FF"),
                UiHelper.LAVENDER, UiHelper.LAVENDER));
        hero.addView(chips);
        contentBody.addView(hero);
        UiHelper.animateIn(hero, 0);

        // Live System Monitor Card
        LinearLayout mon = UiHelper.makeCard(this);
        mon.addView(UiHelper.makeSectionHeader(this,
                Lang.t("📡 Giám sát hệ thống thời gian thực", "📡 Live System Monitor"), UiHelper.CYAN));

        // 2x2 metrics grid
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        tvCpuTemp = makeStatBox(row1, Lang.t("Nhiệt CPU", "CPU Temp"), "--°C", UiHelper.ROSE);
        row1.addView(hSpace(8));
        tvBatTemp = makeStatBox(row1, Lang.t("Nhiệt Pin", "Battery Temp"), "--°C", UiHelper.AMBER);
        mon.addView(row1);
        mon.addView(spacer(8));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        tvBatPct = makeStatBox(row2, Lang.t("Mức Pin", "Battery"), "--%", UiHelper.EMERALD);
        row2.addView(hSpace(8));
        tvPowerDraw = makeStatBox(row2, Lang.t("Tiêu thụ / Sạc", "Power Draw"), "-- mA", UiHelper.CYAN);
        mon.addView(row2);
        mon.addView(spacer(12));

        // CPU % Bar
        tvCpuPctLbl = UiHelper.makeText(this, "CPU Load: --%", 12f, UiHelper.TEXT_PRIMARY, true);
        mon.addView(tvCpuPctLbl);
        mon.addView(spacer(4));
        barCpu = new UiHelper.CosmicBar(this, 8);
        barCpu.setColors(UiHelper.CYAN, UiHelper.VIOLET);
        mon.addView(barCpu);
        mon.addView(spacer(10));

        // GPU % Bar
        tvGpuPctLbl = UiHelper.makeText(this, "GPU Mali-G72: --", 12f, UiHelper.TEXT_PRIMARY, true);
        mon.addView(tvGpuPctLbl);
        mon.addView(spacer(4));
        barGpu = new UiHelper.CosmicBar(this, 8);
        barGpu.setColors(UiHelper.VIOLET, UiHelper.ROSE);
        mon.addView(barGpu);
        mon.addView(spacer(10));

        // RAM % Bar
        tvRamPctLbl = UiHelper.makeText(this, "RAM: -- / -- MB", 12f, UiHelper.TEXT_PRIMARY, true);
        mon.addView(tvRamPctLbl);
        mon.addView(spacer(4));
        barRam = new UiHelper.CosmicBar(this, 8);
        barRam.setColors(UiHelper.EMERALD, UiHelper.CYAN);
        mon.addView(barRam);
        mon.addView(spacer(8));

        tvRamDetail = UiHelper.makeText(this, "", 11.5f, UiHelper.TEXT_MUTED, false);
        mon.addView(tvRamDetail);
        tvFreqs = UiHelper.makeText(this, "A55: -- MHz • M3: -- MHz", 11.5f, UiHelper.LAVENDER, true);
        mon.addView(tvFreqs);

        contentBody.addView(mon);
        UiHelper.animateIn(mon, 60);

        // Quick Actions Card
        LinearLayout qa = UiHelper.makeCard(this);
        qa.addView(UiHelper.makeSectionHeader(this,
                Lang.t("⚡ Thao tác nhanh 1 chạm", "⚡ Quick Actions"), UiHelper.LAVENDER));

        LinearLayout qr1 = new LinearLayout(this);
        qr1.setOrientation(LinearLayout.HORIZONTAL);
        TextView btnRam = UiHelper.makeButton(this, Lang.t("🧹 Dọn RAM sâu", "🧹 Deep RAM"),
                Color.parseColor("#0284C7"), Color.parseColor("#22D3EE"), Color.WHITE, 0);
        btnRam.setOnClickListener(v -> runDeepRamClean());
        TextView btnJunk = UiHelper.makeButton(this, Lang.t("🗑️ Dọn rác HT", "🗑️ Clean Junk"),
                Color.parseColor("#059669"), Color.parseColor("#34D399"), Color.WHITE, 0);
        btnJunk.setOnClickListener(v -> runCleanJunk());
        qr1.addView(btnRam, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        qr1.addView(hSpace(8));
        qr1.addView(btnJunk, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        qa.addView(qr1);
        qa.addView(spacer(8));

        LinearLayout qr2 = new LinearLayout(this);
        qr2.setOrientation(LinearLayout.HORIZONTAL);
        TextView btnBal = UiHelper.makeButton(this, Lang.t("⚖️ Cân bằng & Pin", "⚖️ Balanced"),
                Color.parseColor("#7C3AED"), Color.parseColor("#C084FC"), Color.WHITE, 0);
        btnBal.setOnClickListener(v -> runApplyProfile(TweakEngine.PROFILE_BALANCED));
        TextView btnRev = UiHelper.makeButton(this, Lang.t("↩️ Hoàn tác", "↩️ Revert All"),
                UiHelper.SURFACE_ALT, UiHelper.SURFACE_ALT, UiHelper.ROSE, UiHelper.ROSE);
        btnRev.setOnClickListener(v -> confirmRevertAll());
        qr2.addView(btnBal, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        qr2.addView(hSpace(8));
        qr2.addView(btnRev, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        qa.addView(qr2);

        contentBody.addView(qa);
        UiHelper.animateIn(qa, 120);

        // Immediate first collect
        bg.execute(() -> {
            final SystemMonitor.Snapshot s = SystemMonitor.collect(getApplicationContext());
            ui.post(() -> {
                if (activeTab == 0 && !isFinishing()) bindMonitor(s);
            });
        });
    }

    private TextView makeStatBox(LinearLayout parent, String label, String val, int accent) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = UiHelper.dp(this, 11);
        box.setPadding(p, p, p, p);
        box.setBackground(UiHelper.roundBg(UiHelper.SURFACE_ALT, UiHelper.dp(this, 14), UiHelper.BORDER, UiHelper.dp(this, 1)));
        box.addView(UiHelper.makeText(this, label, 11f, UiHelper.TEXT_MUTED, false));
        TextView tvVal = UiHelper.makeText(this, val, 17f, accent, true);
        box.addView(tvVal);
        parent.addView(box, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return tvVal;
    }

    private void bindMonitor(SystemMonitor.Snapshot s) {
        if (tvCpuTemp == null) return;
        tvCpuTemp.setText(s.cpuTempC > 0 ? String.format(Locale.US, "%.1f°C", s.cpuTempC) : "--°C");
        tvBatTemp.setText(s.batteryTempC > 0 ? String.format(Locale.US, "%.1f°C", s.batteryTempC) : "--°C");
        tvBatPct.setText(s.batteryPct + "%" + (s.charging ? " ⚡" : ""));
        String dir = s.charging ? "+" : "-";
        int absMa = Math.abs(s.currentMa);
        String pwrText = absMa > 0
                ? String.format(Locale.US, "%s%d mA (%.2fW)", dir, absMa, Math.abs(s.powerW))
                : (s.charging ? Lang.t("Đang sạc ⚡", "Charging ⚡") : Lang.t("Đang xả", "Discharging"));
        tvPowerDraw.setText(pwrText);

        tvCpuPctLbl.setText(String.format(Locale.US, "CPU Load: %d%%", s.cpuUsagePct));
        barCpu.setProgressValue(s.cpuUsagePct, true);

        if (s.gpuUsagePct >= 0) {
            tvGpuPctLbl.setText(String.format(Locale.US, "GPU Mali-G72: %d%%", s.gpuUsagePct));
            barGpu.setProgressValue(s.gpuUsagePct, true);
        } else {
            tvGpuPctLbl.setText(Lang.t("GPU Mali-G72: Đang đọc kernel...", "GPU Mali-G72: N/A"));
            barGpu.setProgressValue(0, false);
        }

        tvRamPctLbl.setText(String.format(Locale.US, "RAM: %d / %d MB (%d%%)", s.ramUsedMb, s.ramTotalMb, s.ramUsedPct));
        barRam.setProgressValue(s.ramUsedPct, true);
        tvRamDetail.setText(Lang.t("RAM khả dụng: ", "Available RAM: ") + s.ramAvailMb + " MB");
        tvFreqs.setText(String.format(Locale.US, "A55: %d MHz  •  M3: %d MHz", s.littleFreqMhz, s.bigFreqMhz));
    }

    private void startMonitor() {
        monitorRunning = true;
        ui.postDelayed(monitorTick, 1600L);
    }

    private void stopMonitor() {
        monitorRunning = false;
        ui.removeCallbacks(monitorTick);
    }

    // ==================== TAB 1: TWEAKS & PROFILES ====================
    private void renderTweaksTab() {
        contentBody.addView(UiHelper.makeSectionHeader(this,
                Lang.t("🎯 Chế độ tối ưu sẵn (Profile)", "🎯 Optimization Profiles"), UiHelper.CYAN));

        addProfileCard(TweakEngine.PROFILE_BALANCED, "⚖️ " + Lang.t("Cân bằng & Pin (Mặc định)", "Balanced & Eco (Default)"),
                Lang.t("Vừa phải, mượt giải trí & lướt MXH, tối ưu pin an toàn.", "Moderate, smooth social/media, safe battery tuning."),
                Color.parseColor("#0F2942"), Color.parseColor("#1D1B4B"), UiHelper.CYAN);
        addProfileCard(TweakEngine.PROFILE_MAX_ECO, "🔋 " + Lang.t("Siêu tiết kiệm pin", "Ultra Battery Saver"),
                Lang.t("Siết M3 vừa phải, Doze sâu, giữ nguyên độ sáng & Báo thức.", "Throttles M3, deep Doze, preserves brightness & Alarm."),
                Color.parseColor("#072C24"), Color.parseColor("#0D1E38"), UiHelper.EMERALD);
        addProfileCard(TweakEngine.PROFILE_GAME, "🎮 " + Lang.t("Encore Gaming", "Encore Gaming"),
                Lang.t("Ưu tiên xung nhịp, TCP nhanh, giảm trễ cảm ứng khi chơi game.", "Boosts clocks, fast TCP, low latency for gaming."),
                Color.parseColor("#2E1042"), Color.parseColor("#17153B"), UiHelper.ROSE);

        // Global Display Resolution Quick Switcher (Note9)
        LinearLayout resCard = UiHelper.makeCard(this);
        resCard.addView(UiHelper.makeSectionHeader(this,
                Lang.t("🖥️ Độ phân giải toàn màn hình Note9", "🖥️ Global Note9 Resolution"), UiHelper.CYAN));
        resCard.addView(UiHelper.makeText(this,
                Lang.t("Đổi trực tiếp độ phân giải màn hình + DPI (giảm tải GPU thấy rõ ngay lập tức).",
                        "Changes system wm size & DPI immediately for instant GPU relief."),
                11.5f, UiHelper.TEXT_MUTED, false));
        resCard.addView(spacer(8));
        LinearLayout rRow = new LinearLayout(this);
        rRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView bHd = UiHelper.makeButton(this, "HD+", UiHelper.SURFACE_ALT, UiHelper.SURFACE_ALT, UiHelper.EMERALD, UiHelper.EMERALD);
        bHd.setOnClickListener(v -> applyGlobalRes(720, 1480, 320, "HD+ (720×1480)"));
        TextView bFhd = UiHelper.makeButton(this, "FHD+", UiHelper.SURFACE_ALT, UiHelper.SURFACE_ALT, UiHelper.CYAN, UiHelper.CYAN);
        bFhd.setOnClickListener(v -> applyGlobalRes(1080, 2220, 420, "FHD+ (1080×2220)"));
        TextView bWqhd = UiHelper.makeButton(this, "WQHD+", UiHelper.SURFACE_ALT, UiHelper.SURFACE_ALT, UiHelper.LAVENDER, UiHelper.LAVENDER);
        bWqhd.setOnClickListener(v -> applyGlobalRes(1440, 2960, 560, "WQHD+ (1440×2960)"));
        TextView bRst = UiHelper.makeButton(this, "Reset", UiHelper.SURFACE_ALT, UiHelper.SURFACE_ALT, UiHelper.ROSE, UiHelper.ROSE);
        bRst.setOnClickListener(v -> applyGlobalRes(0, 0, 0, Lang.t("Mặc định", "Default")));
        rRow.addView(bHd, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        rRow.addView(hSpace(5));
        rRow.addView(bFhd, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        rRow.addView(hSpace(5));
        rRow.addView(bWqhd, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        rRow.addView(hSpace(5));
        rRow.addView(bRst, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        resCard.addView(rRow);
        contentBody.addView(resCard);

        // TCP Congestion Algorithm Selector (from live KernelProbe)
        KernelProbe.ProbeInfo kp = KernelProbe.getCached();
        if (kp.probed && kp.tcpAvailable != null && !kp.tcpAvailable.trim().isEmpty()) {
            LinearLayout tcpCard = UiHelper.makeCard(this);
            tcpCard.addView(UiHelper.makeSectionHeader(this,
                    Lang.t("📶 Thuật toán TCP (Kernel DS-ACK)", "📶 TCP Algorithm (DS-ACK)"), UiHelper.AMBER));
            LinearLayout tRow = new LinearLayout(this);
            tRow.setOrientation(LinearLayout.HORIZONTAL);
            String[] algos = kp.tcpAvailable.trim().split("\\s+");
            for (int ai = 0; ai < algos.length; ai++) {
                final String algo = algos[ai].trim();
                if (algo.isEmpty()) continue;
                boolean cur = algo.equalsIgnoreCase(kp.tcpCurrent);
                TextView btnA = UiHelper.makeButton(this, cur ? ("✓ " + algo) : algo,
                        cur ? UiHelper.AMBER : UiHelper.SURFACE_ALT,
                        cur ? UiHelper.AMBER : UiHelper.SURFACE_ALT,
                        cur ? Color.BLACK : UiHelper.TEXT_PRIMARY,
                        cur ? UiHelper.AMBER : UiHelper.BORDER);
                btnA.setOnClickListener(v -> {
                    if (!ShellBridge.hasKernelAccess()) {
                        Toast.makeText(this, Lang.t("Cần quyền Root để đổi TCP.", "Root required for TCP."), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    showProgress("TCP → " + algo, 50, "/proc/sys/net/ipv4/tcp_congestion_control");
                    bg.execute(() -> {
                        boolean ok = TweakEngine.setTcpAlgorithm(backup, algo);
                        KernelProbe.probe(true);
                        updateProgress(100, ok ? Lang.t("Đã đổi!", "Switched!") : Lang.t("Lỗi", "Failed"));
                        hideProgress(ok ? ("TCP → " + algo) : Lang.t("Không đổi được TCP.", "Failed."));
                    });
                });
                tRow.addView(btnA, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (ai < algos.length - 1) tRow.addView(hSpace(6));
            }
            tcpCard.addView(tRow);
            contentBody.addView(tcpCard);
        }

        // Group tweaks by category
        Map<String, List<TweakEngine.TweakItem>> groups = new LinkedHashMap<>();
        groups.put("display", new ArrayList<>());
        groups.put("cpu", new ArrayList<>());
        groups.put("battery", new ArrayList<>());
        groups.put("system", new ArrayList<>());
        groups.put("network", new ArrayList<>());

        for (TweakEngine.TweakItem t : TweakEngine.getAllTweaks()) {
            List<TweakEngine.TweakItem> list = groups.get(t.cat);
            if (list == null) {
                list = new ArrayList<>();
                groups.put(t.cat, list);
            }
            list.add(t);
        }

        int delay = 0;
        for (Map.Entry<String, List<TweakEngine.TweakItem>> e : groups.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            String catTitle;
            int catColor;
            switch (e.getKey()) {
                case "display":
                    catTitle = Lang.t("🖥️ Màn hình, Độ sáng & AOD", "🖥️ Display, Brightness & AOD");
                    catColor = UiHelper.CYAN;
                    break;
                case "cpu":
                    catTitle = Lang.t("🧠 Chip Exynos 9810 & Kernel", "🧠 Exynos 9810 CPU & Kernel");
                    catColor = UiHelper.ROSE;
                    break;
                case "battery":
                    catTitle = Lang.t("🔋 Pin, Sạc & Bảo vệ Báo thức", "🔋 Battery, Charging & Alarm");
                    catColor = UiHelper.EMERALD;
                    break;
                case "network":
                    catTitle = Lang.t("📡 Mạng & Quét nền", "📡 Network & Scanning");
                    catColor = UiHelper.AMBER;
                    break;
                default:
                    catTitle = Lang.t("⚙️ Hệ thống, Rung & Giao diện", "⚙️ System, Haptics & UI");
                    catColor = UiHelper.LAVENDER;
                    break;
            }

            contentBody.addView(UiHelper.makeSectionHeader(this, catTitle, catColor));
            LinearLayout card = UiHelper.makeCard(this);
            List<TweakEngine.TweakItem> items = e.getValue();
            for (int i = 0; i < items.size(); i++) {
                card.addView(buildTweakRow(items.get(i), catColor));
                if (i < items.size() - 1) card.addView(divider());
            }
            contentBody.addView(card);
            UiHelper.animateIn(card, Math.min(delay, 220));
            delay += 40;
        }
    }

    private void addProfileCard(String id, String title, String desc, int dark1, int dark2, int accent) {
        boolean active = id.equals(backup.getActiveProfile());
        int c1 = UiHelper.DARK ? dark1 : UiHelper.SURFACE;
        int c2 = UiHelper.DARK ? dark2 : UiHelper.SURFACE_ALT;
        LinearLayout card = UiHelper.makeGradientCard(this, c1, c2, active ? accent : UiHelper.BORDER);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(UiHelper.makeText(this, title, 14.5f, active ? accent : UiHelper.TEXT_PRIMARY, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (active) {
            top.addView(UiHelper.makeBadge(this, Lang.t("ĐANG BẬT", "ACTIVE"),
                    UiHelper.DARK ? Color.parseColor("#0B1120") : Color.WHITE, accent, accent));
        }
        card.addView(top);
        card.addView(spacer(4));
        card.addView(UiHelper.makeText(this, desc, 12f, UiHelper.TEXT_MUTED, false));
        card.setOnClickListener(v -> runApplyProfile(id));
        UiHelper.addBounce(card);
        contentBody.addView(card);
    }

    private View buildTweakRow(TweakEngine.TweakItem t, int accent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiHelper.dp(this, 8), 0, UiHelper.dp(this, 8));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        LinearLayout titleLine = new LinearLayout(this);
        titleLine.setOrientation(LinearLayout.HORIZONTAL);
        titleLine.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvTitle = UiHelper.makeText(this, t.emoji + " " + Lang.t(t.titleVi, t.titleEn),
                13.5f, UiHelper.TEXT_PRIMARY, true);
        titleLine.addView(tvTitle);
        textCol.addView(titleLine);

        if (t.extreme || t.rootOnly) {
            LinearLayout tags = new LinearLayout(this);
            tags.setOrientation(LinearLayout.HORIZONTAL);
            tags.setPadding(0, UiHelper.dp(this, 3), 0, UiHelper.dp(this, 2));
            if (t.extreme) {
                tags.addView(UiHelper.makeBadge(this, Lang.t("Mạnh tay", "Extreme"),
                        UiHelper.DARK ? Color.parseColor("#4C0519") : Color.parseColor("#FFE4E6"),
                        UiHelper.ROSE, UiHelper.ROSE));
                tags.addView(hSpace(5));
            }
            if (t.rootOnly) {
                tags.addView(UiHelper.makeBadge(this, "ROOT",
                        UiHelper.DARK ? Color.parseColor("#451A03") : Color.parseColor("#FEF3C7"),
                        UiHelper.AMBER, UiHelper.AMBER));
            }
            textCol.addView(tags);
        }

        TextView tvDesc = UiHelper.makeText(this, Lang.t(t.descVi, t.descEn), 11.8f, UiHelper.TEXT_MUTED, false);
        textCol.addView(tvDesc);

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(hSpace(10));

        UiHelper.NeonToggle toggle = new UiHelper.NeonToggle(this);
        if (t.extreme) toggle.setAccentColors(UiHelper.AMBER, UiHelper.ROSE);
        else toggle.setAccentColors(accent, UiHelper.LAVENDER);
        toggle.setChecked(backup.isTweakEnabled(t.id), false);
        toggle.setOnCheckedChangeListener((sw, on) -> {
            if (busy) return;
            if (!ShellBridge.isAnyAvailable()) {
                sw.setChecked(!on, false);
                showAuthPromptDialog();
                return;
            }
            if (t.rootOnly && !ShellBridge.hasKernelAccess()) {
                sw.setChecked(!on, false);
                Toast.makeText(this, Lang.t("Mục này cần quyền Root (KernelSU Next).", "Requires Root (KernelSU Next)."), Toast.LENGTH_SHORT).show();
                return;
            }
            showProgress(t.emoji + " " + Lang.t(t.titleVi, t.titleEn), 35,
                    on ? Lang.t("Đang áp dụng...", "Applying...") : Lang.t("Đang khôi phục gốc...", "Reverting..."));
            bg.execute(() -> {
                updateProgress(75, Lang.t("Đang ghi cấu hình an toàn...", "Writing safe configuration..."));
                boolean ok = TweakEngine.applySingle(backup, t.id, on);
                updateProgress(100, ok ? Lang.t("Hoàn tất!", "Done!") : Lang.t("Không hỗ trợ trên thiết bị này", "Not supported"));
                hideProgress(ok ? null : Lang.t("Thiết bị/quyền không hỗ trợ mục này.", "Unsupported on this device/mode."));
            });
        });
        row.addView(toggle);
        return row;
    }

    // ==================== TAB 2: CLEAN, DOWNSCALE & APPS ====================
    private void renderCleanAndAppsTab() {
        // Cleaner card
        LinearLayout cleanCard = UiHelper.makeCard(this);
        cleanCard.addView(UiHelper.makeSectionHeader(this,
                Lang.t("🧹 Dọn RAM sâu & Rác hệ thống", "🧹 Deep RAM & System Junk"), UiHelper.EMERALD));

        LinearLayout cRow1 = new LinearLayout(this);
        cRow1.setOrientation(LinearLayout.HORIZONTAL);
        TextView bRam = UiHelper.makeButton(this, Lang.t("🧹 Dọn RAM sâu", "🧹 Deep RAM"),
                Color.parseColor("#0284C7"), Color.parseColor("#22D3EE"), Color.WHITE, 0);
        bRam.setOnClickListener(v -> runDeepRamClean());
        TextView bJunk = UiHelper.makeButton(this, Lang.t("🗑️ Quét & Dọn rác", "🗑️ Scan & Clean"),
                Color.parseColor("#059669"), Color.parseColor("#34D399"), Color.WHITE, 0);
        bJunk.setOnClickListener(v -> runCleanJunk());
        cRow1.addView(bRam, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cRow1.addView(hSpace(8));
        cRow1.addView(bJunk, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cleanCard.addView(cRow1);
        cleanCard.addView(spacer(8));

        LinearLayout cRow2 = new LinearLayout(this);
        cRow2.setOrientation(LinearLayout.HORIZONTAL);
        TextView bArt = UiHelper.makeButton(this, Lang.t("⚡ Biên dịch ART", "⚡ ART Optimize"),
                Color.parseColor("#6D28D9"), Color.parseColor("#A855F7"), Color.WHITE, 0);
        bArt.setOnClickListener(v -> runArt());
        TextView bTrim = UiHelper.makeButton(this, Lang.t("💾 TRIM UFS", "💾 UFS TRIM"),
                UiHelper.SURFACE_ALT, UiHelper.SURFACE_ALT, UiHelper.AMBER, UiHelper.AMBER);
        bTrim.setOnClickListener(v -> runTrim());
        cRow2.addView(bArt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cRow2.addView(hSpace(8));
        cRow2.addView(bTrim, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cleanCard.addView(cRow2);

        contentBody.addView(cleanCard);
        UiHelper.animateIn(cleanCard, 0);

        // Per-App Resolution Downscale Card
        LinearLayout scaleCard = UiHelper.makeCard(this);
        scaleCard.addView(UiHelper.makeSectionHeader(this,
                Lang.t("🎮 Giảm độ phân giải từng app", "🎮 Per-App Resolution Downscale"), UiHelper.CYAN));
        scaleCard.addView(UiHelper.makeText(this,
                Lang.t("Giảm tải GPU Mali-G72 & CPU khi chơi game/xem app nặng (vẫn tự phóng toàn màn hình, hoàn tác về 1.0x bất cứ lúc nào).",
                        "Lowers GPU/CPU render load while staying full-screen. Revert to 1.0x anytime."),
                11.8f, UiHelper.TEXT_MUTED, false));
        scaleCard.addView(spacer(8));

        TextView bPickApp = UiHelper.makeButton(this,
                Lang.t("➕ Chọn app để giảm độ phân giải", "➕ Pick app to downscale"),
                Color.parseColor("#0891B2"), Color.parseColor("#7C3AED"), Color.WHITE, 0);
        bPickApp.setOnClickListener(v -> openDownscalePicker());
        scaleCard.addView(bPickApp);

        List<String> scaled = backup.getScaledPackages();
        if (!scaled.isEmpty()) {
            scaleCard.addView(spacer(8));
            for (String pkg : scaled) {
                float sc = backup.getAppScale(pkg);
                LinearLayout sRow = new LinearLayout(this);
                sRow.setOrientation(LinearLayout.HORIZONTAL);
                sRow.setGravity(Gravity.CENTER_VERTICAL);
                sRow.setPadding(0, UiHelper.dp(this, 6), 0, UiHelper.dp(this, 6));
                sRow.addView(UiHelper.makeText(this, pkg + " (" + sc + "x)", 12f, UiHelper.TEXT_PRIMARY, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView bReset = UiHelper.makeBadge(this, "Reset 1.0x",
                        UiHelper.SURFACE_ALT, UiHelper.ROSE, UiHelper.ROSE);
                bReset.setOnClickListener(v -> {
                    showProgress(Lang.t("Đặt lại độ phân giải", "Resetting resolution"), 50, pkg);
                    bg.execute(() -> {
                        TweakEngine.setAppDownscale(backup, pkg, 1.0f);
                        updateProgress(100, Lang.t("Đã khôi phục 1.0x!", "Restored 1.0x!"));
                        hideProgress(null);
                    });
                });
                sRow.addView(bReset);
                scaleCard.addView(sRow);
            }
        }
        contentBody.addView(scaleCard);
        UiHelper.animateIn(scaleCard, 50);

        // Dynamic Bloatware & Freeze Scanner Card
        LinearLayout appCard = UiHelper.makeCard(this);
        LinearLayout appHeader = new LinearLayout(this);
        appHeader.setOrientation(LinearLayout.HORIZONTAL);
        appHeader.setGravity(Gravity.CENTER_VERTICAL);
        appHeader.addView(UiHelper.makeText(this,
                Lang.t("🧊 Quét Bloatware & Đóng băng", "🧊 Bloatware & Freeze Scanner"),
                14f, UiHelper.LAVENDER, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView bFilter = UiHelper.makeBadge(this,
                showAllApps ? Lang.t("Tất cả app", "All Apps") : Lang.t("Bloat phát hiện", "Bloat Only"),
                UiHelper.SURFACE_ALT, UiHelper.CYAN, UiHelper.CYAN);
        bFilter.setOnClickListener(v -> {
            showAllApps = !showAllApps;
            renderCleanAndAppsTab();
        });
        appHeader.addView(bFilter);
        appCard.addView(appHeader);
        appCard.addView(spacer(4));
        appCard.addView(UiHelper.makeText(this,
                Lang.t("🛡️ Tự động bảo vệ Báo thức, Galaxy Store, Good Lock, Camera & Notes.",
                        "🛡️ Automatically protects Alarm, Galaxy Store, Good Lock, Camera & Notes."),
                11.3f, UiHelper.EMERALD, false));
        appCard.addView(spacer(8));

        TextView bRescan = UiHelper.makeButton(this,
                Lang.t("🔍 Quét lại ứng dụng trên máy", "🔍 Scan installed apps"),
                UiHelper.SURFACE_ALT, UiHelper.SURFACE_ALT, UiHelper.LAVENDER, UiHelper.LAVENDER);
        bRescan.setOnClickListener(v -> scanInstalledAppsAsync());
        appCard.addView(bRescan);
        appCard.addView(spacer(8));

        if (scanningApps) {
            appCard.addView(UiHelper.makeText(this,
                    Lang.t("⏳ Đang quét danh sách gói trên Note9...", "⏳ Scanning installed packages..."),
                    12f, UiHelper.TEXT_MUTED, false));
        } else if (scannedApps.isEmpty()) {
            appCard.addView(UiHelper.makeText(this,
                    Lang.t("Nhấn 'Quét lại' để app tự lọc Bloatware thực tế trên DuhanROM V5.3.",
                            "Tap 'Scan installed apps' to detect actual bloatware on DuhanROM V5.3."),
                    12f, UiHelper.TEXT_MUTED, false));
            scanInstalledAppsAsync();
        } else {
            Set<String> frozenSet = backup.getFrozenPackages();
            int shown = 0;
            for (AppManager.ScannedApp a : scannedApps) {
                if (!showAllApps && !a.isBloat) continue;
                if (shown > 0) appCard.addView(divider());
                appCard.addView(buildAppRow(a, frozenSet.contains(a.pkg)));
                shown++;
                if (shown >= 60) break;
            }
            if (shown == 0) {
                appCard.addView(UiHelper.makeText(this,
                        Lang.t("🎉 Không phát hiện thêm Bloatware nào! Bấm 'Bloat phát hiện' để chuyển sang 'Tất cả app'.",
                                "🎉 No known bloatware detected! Tap 'Bloat Only' to switch to 'All Apps'."),
                        12f, UiHelper.EMERALD, false));
            }
        }
        contentBody.addView(appCard);
        UiHelper.animateIn(appCard, 100);
    }

    private View buildAppRow(AppManager.ScannedApp a, boolean isFrozen) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiHelper.dp(this, 8), 0, UiHelper.dp(this, 8));

        if (a.icon != null) {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(a.icon);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                    UiHelper.dp(this, 38), UiHelper.dp(this, 38));
            ilp.rightMargin = UiHelper.dp(this, 10);
            row.addView(iv, ilp);
        }

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.addView(UiHelper.makeText(this, a.label, 13.5f, UiHelper.TEXT_PRIMARY, true));
        TextView tvPkg = UiHelper.makeText(this, a.pkg, 10.8f, UiHelper.TEXT_MUTED, false);
        tvPkg.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        tvPkg.setSingleLine(true);
        info.addView(tvPkg);

        LinearLayout badges = new LinearLayout(this);
        badges.setOrientation(LinearLayout.HORIZONTAL);
        badges.setPadding(0, UiHelper.dp(this, 3), 0, 0);
        if (a.isProtected) {
            badges.addView(UiHelper.makeBadge(this, Lang.t("🛡️ Bảo vệ", "🛡️ Protected"),
                    UiHelper.DARK ? Color.parseColor("#064E3B") : Color.parseColor("#D1FAE5"),
                    UiHelper.EMERALD, UiHelper.EMERALD));
        } else if (a.isBloat) {
            badges.addView(UiHelper.makeBadge(this, "Bloatware",
                    UiHelper.DARK ? Color.parseColor("#4C0519") : Color.parseColor("#FFE4E6"),
                    UiHelper.ROSE, UiHelper.ROSE));
        } else if (a.isUserApp) {
            badges.addView(UiHelper.makeBadge(this, Lang.t("App người dùng", "User App"),
                    UiHelper.DARK ? Color.parseColor("#164E63") : Color.parseColor("#CFFAFE"),
                    UiHelper.CYAN, UiHelper.CYAN));
        }
        info.addView(badges);

        row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(hSpace(8));

        if (!a.isProtected) {
            UiHelper.NeonToggle tgl = new UiHelper.NeonToggle(this);
            tgl.setAccentColors(UiHelper.CYAN, UiHelper.VIOLET);
            tgl.setChecked(isFrozen, false);
            tgl.setOnCheckedChangeListener((sw, on) -> {
                if (!ShellBridge.isAnyAvailable()) {
                    sw.setChecked(!on, false);
                    showAuthPromptDialog();
                    return;
                }
                showProgress(on ? Lang.t("🧊 Đang đóng băng", "🧊 Freezing") : Lang.t("☀️ Đang mở băng", "☀️ Unfreezing"),
                        50, a.label);
                bg.execute(() -> {
                    boolean ok = AppManager.setFrozen(backup, a.pkg, on);
                    updateProgress(100, ok ? Lang.t("Hoàn tất!", "Done!") : Lang.t("Thất bại", "Failed"));
                    hideProgress(null);
                });
            });
            row.addView(tgl);
        }
        return row;
    }

    private void scanInstalledAppsAsync() {
        if (scanningApps) return;
        scanningApps = true;
        bg.execute(() -> {
            List<AppManager.ScannedApp> list = AppManager.scanBloatAndUserApps(getApplicationContext());
            ui.post(() -> {
                scannedApps = list;
                scanningApps = false;
                if (activeTab == 2 && !isFinishing()) renderCleanAndAppsTab();
            });
        });
    }

    private void openDownscalePicker() {
        if (!ShellBridge.isAnyAvailable()) {
            showAuthPromptDialog();
            return;
        }
        List<AppManager.ScannedApp> candidates = new ArrayList<>();
        List<AppManager.ScannedApp> src = scannedApps.isEmpty()
                ? AppManager.scanBloatAndUserApps(this) : scannedApps;
        for (AppManager.ScannedApp a : src) {
            if (!a.isProtected && a.isUserApp) candidates.add(a);
        }
        if (candidates.isEmpty()) {
            Toast.makeText(this, Lang.t("Chưa tìm thấy app người dùng để chọn.", "No user apps found."), Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = new String[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            names[i] = candidates.get(i).label + "\n" + candidates.get(i).pkg;
        }
        new AlertDialog.Builder(this)
                .setTitle(Lang.t("Chọn ứng dụng cần giảm độ phân giải", "Pick app to downscale"))
                .setItems(names, (d, which) -> showScaleChoiceDialog(candidates.get(which)))
                .show();
    }

    private void showScaleChoiceDialog(AppManager.ScannedApp app) {
        final float[] vals = {1.0f, 0.9f, 0.8f, 0.7f, 0.6f, 0.5f};
        String[] labels = {
                "1.0x (" + Lang.t("Mặc định nét nhất", "Default Native") + ")",
                "0.9x (" + Lang.t("Nhẹ nhàng -10%", "Light -10%") + ")",
                "0.8x (" + Lang.t("Cân bằng mát máy", "Balanced Cool") + ")",
                "0.7x (" + Lang.t("Giảm tải GPU mạnh", "Strong GPU Saving") + ")",
                "0.6x (" + Lang.t("Rất nhẹ / Pin tốt", "Very Light / Battery") + ")",
                "0.5x (" + Lang.t("Siêu nhẹ / Thấy rõ", "Ultra Light / Visible") + ")"
        };
        new AlertDialog.Builder(this)
                .setTitle(app.label)
                .setItems(labels, (d, w) -> {
                    float chosen = vals[w];
                    showProgress(Lang.t("🎮 Áp dụng độ phân giải", "🎮 Applying resolution"), 45,
                            app.label + " → " + chosen + "x (force-stop & xác minh)");
                    bg.execute(() -> {
                        String statusMsg = TweakEngine.setAppDownscaleVerified(backup, app.pkg, chosen);
                        updateProgress(100, statusMsg != null ? Lang.t("Hoàn tất!", "Done!") : Lang.t("Lỗi", "Failed"));
                        hideProgress(statusMsg != null ? statusMsg : Lang.t("Không áp dụng được.", "Failed."));
                    });
                }).show();
    }

    // ==================== TAB 3: SYSTEM & BACKUPS ====================
    private void renderSystemTab() {
        KernelProbe.ProbeInfo k = KernelProbe.getCached();
        LinearLayout kCard = UiHelper.makeCard(this);
        kCard.addView(UiHelper.makeSectionHeader(this,
                Lang.t("🔬 Kernel DS-ACK 4.9.337 (Tự dò)", "🔬 DS-ACK 4.9.337 Kernel Probe"), UiHelper.AMBER));

        String info = k.probed
                ? ("Kernel: " + k.kernelVersion + "\n"
                + "Model: " + k.model + " (" + k.device + ") • Android " + k.androidVersion + "\n"
                + "CPU A55: " + k.littlePolicy + " [" + k.littleGovs + "]\n"
                + "CPU M3: " + k.bigPolicy + " [" + k.bigGovs + "]\n"
                + "schedutil rate_limit: " + (k.hasSchedutilRate ? "✅ OK" : "—") + "\n"
                + "GPU Mali: " + k.gpuNode + " (policy " + (k.gpuPowerPolicy.isEmpty() ? "—" : "✅") + ")\n"
                + "GPU Load node: " + (k.gpuLoadPath.isEmpty() ? "—" : k.gpuLoadPath) + "\n"
                + "zRAM: " + k.zramSizeMb + " MB • TCP: " + k.tcpCurrent + " [" + k.tcpAvailable + "]\n"
                + "SDHMS: " + (k.hasSdhms ? "✅ Detected" : "—"))
                : Lang.t("Chưa dò được (cần Root hoặc Shizuku).", "Not probed yet (needs Root or Shizuku).");

        TextView tvK = UiHelper.makeText(this, info, 11.5f, UiHelper.TEXT_PRIMARY, false);
        tvK.setTypeface(Typeface.MONOSPACE);
        tvK.setPadding(UiHelper.dp(this, 10), UiHelper.dp(this, 10), UiHelper.dp(this, 10), UiHelper.dp(this, 10));
        tvK.setBackground(UiHelper.roundBg(UiHelper.SURFACE_ALT, UiHelper.dp(this, 12), UiHelper.BORDER, UiHelper.dp(this, 1)));
        kCard.addView(tvK);
        kCard.addView(spacer(10));

        TextView bProbe = UiHelper.makeButton(this, Lang.t("🔄 Quét lại Kernel", "🔄 Re-probe Kernel"),
                UiHelper.SURFACE_ALT, UiHelper.SURFACE_ALT, UiHelper.CYAN, UiHelper.CYAN);
        bProbe.setOnClickListener(v -> {
            showProgress(Lang.t("Đang dò Kernel Exynos 9810", "Probing Exynos 9810"), 40, "sysfs & /proc");
            bg.execute(() -> {
                ShellBridge.checkRoot(true);
                KernelProbe.probe(true);
                updateProgress(100, Lang.t("Hoàn tất!", "Done!"));
                hideProgress(null);
            });
        });
        kCard.addView(bProbe);
        contentBody.addView(kCard);
        UiHelper.animateIn(kCard, 0);

        // Settings Card
        LinearLayout sCard = UiHelper.makeCard(this);
        sCard.addView(UiHelper.makeSectionHeader(this,
                Lang.t("⚙️ Cài đặt & Hoàn tác an toàn", "⚙️ Settings & Safe Revert"), UiHelper.LAVENDER));

        // Dark/Light Mode row
        LinearLayout dRow = new LinearLayout(this);
        dRow.setOrientation(LinearLayout.HORIZONTAL);
        dRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout dTxt = new LinearLayout(this);
        dTxt.setOrientation(LinearLayout.VERTICAL);
        dTxt.addView(UiHelper.makeText(this,
                UiHelper.DARK ? Lang.t("🌙 Giao diện Cosmic AMOLED (Tối)", "🌙 Cosmic AMOLED Dark")
                        : Lang.t("☀️ Giao diện Sáng tinh gọn", "☀️ Clean Light Mode"),
                13.5f, UiHelper.TEXT_PRIMARY, true));
        dTxt.addView(UiHelper.makeText(this,
                Lang.t("Đổi nhanh giữa chế độ tối tương lai và sáng dễ nhìn.", "Switch between dark AMOLED and clean light mode."),
                11.5f, UiHelper.TEXT_MUTED, false));
        dRow.addView(dTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        UiHelper.NeonToggle tglDark = new UiHelper.NeonToggle(this);
        tglDark.setAccentColors(UiHelper.LAVENDER, UiHelper.CYAN);
        tglDark.setChecked(backup.isDarkMode(), false);
        tglDark.setOnCheckedChangeListener((sw, on) -> {
            backup.setDarkMode(on);
            UiHelper.applyTheme(on);
            rebuildChromeAndTab();
        });
        dRow.addView(tglDark);
        sCard.addView(dRow);
        sCard.addView(divider());

        // Apply on Boot row
        LinearLayout bRow = new LinearLayout(this);
        bRow.setOrientation(LinearLayout.HORIZONTAL);
        bRow.setGravity(Gravity.CENTER_VERTICAL);
        bRow.setPadding(0, UiHelper.dp(this, 6), 0, UiHelper.dp(this, 6));
        LinearLayout bTxt = new LinearLayout(this);
        bTxt.setOrientation(LinearLayout.VERTICAL);
        bTxt.addView(UiHelper.makeText(this,
                Lang.t("🔁 Tự áp cấu hình khi khởi động", "🔁 Apply on Boot"),
                13.5f, UiHelper.TEXT_PRIMARY, true));
        bTxt.addView(UiHelper.makeText(this,
                Lang.t("Tự bật lại profile, công tắc, độ phân giải & bảo vệ Báo thức.", "Re-applies profile, tweaks, downscale & Alarm guard."),
                11.5f, UiHelper.TEXT_MUTED, false));
        bRow.addView(bTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        UiHelper.NeonToggle tglBoot = new UiHelper.NeonToggle(this);
        tglBoot.setAccentColors(UiHelper.EMERALD, UiHelper.CYAN);
        tglBoot.setChecked(backup.isApplyOnBoot(), false);
        tglBoot.setOnCheckedChangeListener((sw, on) -> backup.setApplyOnBoot(on));
        bRow.addView(tglBoot);
        sCard.addView(bRow);
        sCard.addView(spacer(10));

        TextView bRevert = UiHelper.makeButton(this,
                Lang.t("↩️ Hoàn tác mặc định (" + backup.getBackupCount() + " sao lưu)",
                        "↩️ Revert All (" + backup.getBackupCount() + " backups)"),
                Color.parseColor("#BE123C"), Color.parseColor("#F43F5E"), Color.WHITE, 0);
        bRevert.setOnClickListener(v -> confirmRevertAll());
        sCard.addView(bRevert);
        sCard.addView(spacer(8));

        TextView bLogs = UiHelper.makeButton(this,
                Lang.t("📜 Xem nhật ký lệnh Root / Shizuku", "📜 View Root / Shizuku Logs"),
                UiHelper.SURFACE_ALT, UiHelper.SURFACE_ALT, UiHelper.TEXT_PRIMARY, UiHelper.BORDER);
        bLogs.setOnClickListener(v -> showLogsDialog());
        sCard.addView(bLogs);

        contentBody.addView(sCard);
        UiHelper.animateIn(sCard, 60);
    }

    // ==================== ACTIONS WITH LIVE PROGRESS ====================
    private void runApplyProfile(String id) {
        if (busy) return;
        if (!ShellBridge.isAnyAvailable()) {
            showAuthPromptDialog();
            return;
        }
        String label = TweakEngine.profileLabel(id);
        showProgress(Lang.t("⚡ Áp dụng ", "⚡ Applying ") + label, 10, Lang.t("Khởi động...", "Starting..."));
        bg.execute(() -> {
            boolean ok = TweakEngine.applyProfile(getApplicationContext(), backup, id,
                    this::updateProgress);
            hideProgress(ok ? (Lang.t("✅ Đã áp dụng: ", "✅ Applied: ") + label)
                    : Lang.t("Không thể áp dụng profile.", "Failed to apply profile."));
        });
    }

    private void runDeepRamClean() {
        if (busy) return;
        if (!ShellBridge.isAnyAvailable()) {
            showAuthPromptDialog();
            return;
        }
        showProgress(Lang.t("🧹 Dọn RAM sâu Exynos 9810", "🧹 Deep RAM Clean"), 5, Lang.t("Chuẩn bị...", "Preparing..."));
        bg.execute(() -> {
            String msg = CleanerEngine.cleanRamDeep(this::updateProgress);
            hideProgress(msg);
        });
    }

    private void runCleanJunk() {
        if (busy) return;
        if (!ShellBridge.isAnyAvailable()) {
            showAuthPromptDialog();
            return;
        }
        showProgress(Lang.t("🗑️ Tự động quét & dọn rác sâu", "🗑️ Auto-scan & Clean Junk"), 5, Lang.t("Chuẩn bị...", "Preparing..."));
        bg.execute(() -> {
            String msg = CleanerEngine.scanAndCleanJunk(this::updateProgress);
            hideProgress(msg);
        });
    }

    private void runArt() {
        if (busy) return;
        if (!ShellBridge.isAnyAvailable()) {
            showAuthPromptDialog();
            return;
        }
        showProgress(Lang.t("⚡ Biên dịch ART (bg-dexopt-job)", "⚡ ART Compile"), 10, Lang.t("Đang chạy dexopt...", "Running dexopt..."));
        bg.execute(() -> {
            String msg = CleanerEngine.runArtOptimize(this::updateProgress);
            hideProgress(msg);
        });
    }

    private void runTrim() {
        if (busy) return;
        if (!ShellBridge.isAnyAvailable()) {
            showAuthPromptDialog();
            return;
        }
        showProgress(Lang.t("💾 TRIM bộ nhớ UFS", "💾 UFS TRIM"), 15, Lang.t("Đang chạy fstrim...", "Running fstrim..."));
        bg.execute(() -> {
            String msg = CleanerEngine.runFstrim(this::updateProgress);
            hideProgress(msg);
        });
    }

    private void applyGlobalRes(int w, int h, int dpi, String label) {
        if (!ShellBridge.isAnyAvailable()) {
            showAuthPromptDialog();
            return;
        }
        showProgress(Lang.t("🖥️ Đổi độ phân giải", "🖥️ Changing resolution"), 50, label);
        bg.execute(() -> {
            boolean ok = TweakEngine.setGlobalResolution(backup, w, h, dpi);
            updateProgress(100, ok ? Lang.t("Hoàn tất!", "Done!") : Lang.t("Thất bại", "Failed"));
            hideProgress(ok ? (Lang.t("Đã đổi sang ", "Set to ") + label) : Lang.t("Không đổi được.", "Failed."));
        });
    }

    private void confirmRevertAll() {
        new AlertDialog.Builder(this)
                .setTitle(Lang.t("Hoàn tác về mặc định?", "Revert everything?"))
                .setMessage(Lang.t(
                        "Tất cả giá trị đã sao lưu, công tắc tối ưu, độ phân giải app và app đóng băng sẽ được trả về trạng thái gốc.",
                        "All backed-up values, tweaks, app downscales, and frozen apps will be restored."))
                .setPositiveButton(Lang.t("Hoàn tác ngay", "Revert Now"), (d, w) -> {
                    showProgress(Lang.t("↩️ Đang hoàn tác về gốc", "↩️ Reverting to default"), 10,
                            Lang.t("Đang đọc bản sao lưu...", "Reading backups..."));
                    bg.execute(() -> {
                        TweakEngine.revertAll(backup, this::updateProgress);
                        hideProgress(Lang.t("✅ Đã hoàn tác an toàn về mặc định!", "✅ Safely reverted to default!"));
                    });
                })
                .setNegativeButton(Lang.t("Hủy", "Cancel"), null)
                .show();
    }

    private void showLogsDialog() {
        List<String> logs = ShellBridge.getLogs();
        String body = logs.isEmpty()
                ? Lang.t("Chưa có lệnh nào được thực thi.", "No commands executed yet.")
                : TextUtils.join("\n", logs);
        ScrollView sv = new ScrollView(this);
        TextView tv = UiHelper.makeText(this, body, 10.5f, UiHelper.TEXT_PRIMARY, false);
        tv.setTypeface(Typeface.MONOSPACE);
        int p = UiHelper.dp(this, 14);
        tv.setPadding(p, p, p, p);
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle(Lang.t("Nhật ký Root / Shizuku", "Root / Shizuku Logs"))
                .setView(sv)
                .setPositiveButton("OK", null)
                .setNeutralButton(Lang.t("Xóa log", "Clear"), (d, w) -> ShellBridge.clearLogs())
                .show();
    }

    private View spacer(int dpVal) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, UiHelper.dp(this, dpVal)));
        return v;
    }

    private View hSpace(int dpVal) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(UiHelper.dp(this, dpVal), 1));
        return v;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(UiHelper.DARK ? Color.parseColor("#1D2A4A") : Color.parseColor("#E2E8F0"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, UiHelper.dp(this, 0.8f)));
        lp.topMargin = UiHelper.dp(this, 4);
        lp.bottomMargin = UiHelper.dp(this, 4);
        v.setLayoutParams(lp);
        return v;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (activeTab == 0) startMonitor();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopMonitor();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopMonitor();
        bg.shutdownNow();
        if (shizukuListenerAdded) {
            try {
                Shizuku.removeBinderReceivedListener(binderRecv);
                Shizuku.removeBinderDeadListener(binderDead);
                Shizuku.removeRequestPermissionResultListener(permListener);
            } catch (Throwable ignored) {}
        }
    }
}
