package com.example.helloworld;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.SearchManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int PAGE_COUNT = 3;
    private static final String[] TITLES = {"输入监视器", "测试面板", "关于"};
    private int currentPage = 0;

    private TextView titleView;
    private EditText searchInput;
    private FrameLayout content;
    private TextView logView;
    private ScrollView logScroll;
    private final StringBuilder log = new StringBuilder();
    private int lineCount = 0;
    private static final int MAX_LINES = 150;

    private static final long DOUBLE_TAP_MS = 450;
    private long lastBack = 0;
    private long lastForward = 0;
    private Runnable pendingBack = null;
    private Runnable pendingForward = null;
    private final Handler handler = new Handler();

    // ---- GitHub Release 自更新 ----
    private static final String REPO = "bihailantian655/hello-world-actions-build";
    private static final String RELEASES_API =
            "https://api.github.com/repos/" + REPO + "/releases/latest";
    private volatile boolean downloading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        titleView = new TextView(this);
        titleView.setTextSize(20);
        titleView.setGravity(Gravity.CENTER);
        titleView.setPadding(20, 24, 20, 24);
        titleView.setBackgroundColor(0xFF2E3B8C);
        titleView.setTextColor(0xFFFFFFFF);
        root.addView(titleView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 搜索栏（常驻顶部，鼠标中键聚焦）
        root.addView(buildSearchBar(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.2f));

        logView = new TextView(this);
        logView.setTextSize(13);
        logView.setPadding(16, 16, 16, 16);
        logView.setTextIsSelectable(true);
        logScroll = new ScrollView(this);
        logScroll.addView(logView);
        root.addView(logScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        buildPages();
        showPage(0);

        appendLine("=== 输入测试器 + 自更新 v" + localVersionName() + " ===");
        appendLine("搜索框：顶部长条输入框");
        appendLine("鼠标【中键】= 直接聚焦搜索框");
        appendLine("回车 / 点【搜索】= 用输入内容搜索");
        appendLine("侧键：后退=上一页，前进=下一页；双击=搜索框内容搜索");
        appendLine("更新：启动自动检查，或菜单【检查更新】");
        appendLine("----------------------------------");
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d != null && !d.isVirtual()) {
                appendLine("设备: " + d.getName() + " [" + d.getSources() + "]");
            }
        }

        handler.postDelayed(new Runnable() {
            public void run() { checkForUpdate(true); }
        }, 2000);
    }

    /** 顶部常驻搜索栏：输入框 + 搜索按钮 */
    private View buildSearchBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(16, 12, 16, 4);
        bar.setBackgroundColor(0xFFE8ECF8);

        searchInput = new EditText(this);
        searchInput.setHint("搜索内容…（鼠标中键聚焦此处）");
        searchInput.setTextSize(15);
        searchInput.setSingleLine(true);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                            && event.getAction() == KeyEvent.ACTION_DOWN)) {
                    doSearch();
                    return true;
                }
                return false;
            }
        });
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ilp.rightMargin = 8;
        bar.addView(searchInput, ilp);

        Button go = new Button(this);
        go.setText("搜索");
        go.setTextSize(14);
        go.setAllCaps(false);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { doSearch(); }
        });
        bar.addView(go, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        return bar;
    }

    /** 鼠标中键按下 → 聚焦搜索框并弹出输入法 */
    private void focusSearchInput() {
        if (searchInput == null) return;
        searchInput.requestFocus();
        searchInput.setSelection(searchInput.getText().length());
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT);
        }
        appendLine("★ 鼠标中键 → 聚焦搜索框");
        Toast.makeText(this, "已聚焦搜索框，可直接输入", Toast.LENGTH_SHORT).show();
    }

    private boolean isMiddleButton(MotionEvent ev) {
        int state = ev.getButtonState();
        if ((state & MotionEvent.BUTTON_TERTIARY) != 0) return true;
        if (Build.VERSION.SDK_INT >= 23) {
            if (ev.getActionButton() == MotionEvent.BUTTON_TERTIARY) return true;
        }
        return false;
    }

    private void buildPages() {
        View[] pages = {buildMonitorPage(), buildTestPage(), buildAboutPage()};
        for (View v : pages) {
            content.addView(v, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            v.setVisibility(View.GONE);
        }
    }

    private View buildMonitorPage() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(24, 24, 24, 24);
        TextView t = new TextView(this);
        t.setText("输入监视器\n点下面的按钮，看日志是否记录点击。");
        t.setTextSize(16);
        p.addView(t);
        p.addView(button("测试按钮 ①", new View.OnClickListener() {
            public void onClick(View v) { onTestClick("测试按钮 ①"); }
        }));
        p.addView(button("聚焦搜索框", new View.OnClickListener() {
            public void onClick(View v) { focusSearchInput(); }
        }));
        p.addView(button("打开菜单", new View.OnClickListener() {
            public void onClick(View v) { openMenu(); }
        }));
        p.addView(button("下一页 →", new View.OnClickListener() {
            public void onClick(View v) { showPage(currentPage + 1); }
        }));
        return p;
    }

    private View buildTestPage() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(24, 24, 24, 24);
        TextView t = new TextView(this);
        t.setText("测试面板\n点任意按钮，观察下方日志的坐标记录。");
        t.setTextSize(16);
        p.addView(t);
        p.addView(button("测试按钮 A", new View.OnClickListener() {
            public void onClick(View v) { onTestClick("测试按钮 A"); }
        }));
        p.addView(button("测试按钮 B", new View.OnClickListener() {
            public void onClick(View v) { onTestClick("测试按钮 B"); }
        }));
        p.addView(button("聚焦搜索框", new View.OnClickListener() {
            public void onClick(View v) { focusSearchInput(); }
        }));
        p.addView(button("检查更新", new View.OnClickListener() {
            public void onClick(View v) { checkForUpdate(false); }
        }));
        p.addView(button("← 上一页", new View.OnClickListener() {
            public void onClick(View v) { showPage(currentPage - 1); }
        }));
        p.addView(button("下一页 →", new View.OnClickListener() {
            public void onClick(View v) { showPage(currentPage + 1); }
        }));
        return p;
    }

    private View buildAboutPage() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(24, 24, 24, 24);
        TextView t = new TextView(this);
        t.setText("关于\n\n本 App 由 GitHub Actions 自动编译。\n"
                + "当前版本：v" + localVersionName() + " (" + localVersionCode() + ")\n\n"
                + "· 鼠标中键：聚焦顶部搜索框\n"
                + "· 搜索框回车/按钮：用输入内容搜索\n"
                + "· 侧键：后退/前进翻页，双击搜索\n"
                + "· 更新：从 GitHub Release 下载新版并安装");
        t.setTextSize(16);
        p.addView(t);
        p.addView(button("聚焦搜索框", new View.OnClickListener() {
            public void onClick(View v) { focusSearchInput(); }
        }));
        p.addView(button("检查更新", new View.OnClickListener() {
            public void onClick(View v) { checkForUpdate(false); }
        }));
        p.addView(button("← 上一页", new View.OnClickListener() {
            public void onClick(View v) { showPage(currentPage - 1); }
        }));
        p.addView(button("返回首页", new View.OnClickListener() {
            public void onClick(View v) { showPage(0); }
        }));
        p.addView(button("退出应用", new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        }));
        return p;
    }

    private Button button(String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(16);
        b.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = 12;
        b.setLayoutParams(lp);
        return b;
    }

    private void showPage(int index) {
        if (index < 0 || index >= PAGE_COUNT) {
            Toast.makeText(this, "已经是" + (index < 0 ? "第一页" : "最后一页"), Toast.LENGTH_SHORT).show();
            return;
        }
        for (int i = 0; i < PAGE_COUNT; i++) {
            View child = content.getChildAt(i);
            if (child != null) child.setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        currentPage = index;
        titleView.setText(TITLES[index] + "   (" + (index + 1) + "/" + PAGE_COUNT + ")");
        appendLine(">> 进入 " + TITLES[index]);
    }

    private void onTestClick(String name) {
        String s = "✔ 屏幕点击: " + name;
        appendLine(s);
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void openMenu() {
        final String[] items = {"关闭菜单", "上一页", "下一页", "聚焦搜索框", "检查更新", "返回首页", "退出应用"};
        new AlertDialog.Builder(this)
                .setTitle("菜单")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0: appendLine("菜单已关闭"); break;
                            case 1: showPage(currentPage - 1); break;
                            case 2: showPage(currentPage + 1); break;
                            case 3: focusSearchInput(); break;
                            case 4: checkForUpdate(false); break;
                            case 5: showPage(0); break;
                            case 6: finish(); break;
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
        appendLine("菜单已打开");
    }

    // ======================== 更新检测 / 下载 / 安装 ========================

    private String localVersionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName != null ? pi.versionName : "?";
        } catch (Exception e) {
            return "?";
        }
    }

    private int localVersionCode() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return (int) pi.getLongVersionCode();
        } catch (Exception e) {
            return 0;
        }
    }

    /** 从 tag 解析版本号：apk-v25 / v25 / 25 -> 25 */
    private int parseVersion(String tag) {
        if (tag == null) return -1;
        String digits = tag.replaceAll(".*?(\\d+)$", "$1");
        try {
            return Integer.parseInt(digits);
        } catch (Exception e) {
            return -1;
        }
    }

    private void checkForUpdate(final boolean auto) {
        appendLine(auto ? "自动检查更新..." : "手动检查更新...");
        new Thread(new Runnable() {
            public void run() {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(RELEASES_API);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(15000);
                    conn.setRequestMethod("GET");
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setRequestProperty("User-Agent", "HelloWorld-App");

                    int code = conn.getResponseCode();
                    if (code != 200) {
                        postLog("检查更新失败：HTTP " + code
                                + (code == 404 ? "（仓库未公开或无 Release）" : ""));
                        return;
                    }

                    String body = readAll(conn.getInputStream());
                    JSONObject json = new JSONObject(body);
                    final String tag = json.optString("tag_name", "?");
                    final String published = json.optString("published_at", "");
                    JSONArray assets = json.optJSONArray("assets");
                    String apkUrl = null;
                    long apkSize = 0;
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.getJSONObject(i);
                            String name = a.optString("name", "");
                            if (name.endsWith(".apk")) {
                                apkUrl = a.getString("browser_download_url");
                                apkSize = a.optLong("size", 0);
                                break;
                            }
                        }
                    }

                    if (apkUrl == null) {
                        postLog("最新 Release 里没有 APK 附件");
                        return;
                    }

                    final int remote = parseVersion(tag);
                    final int local = localVersionCode();
                    final String fUrl = apkUrl;
                    final long fSize = apkSize;

                    postLog("最新 Release: " + tag + " (版本号 " + remote + ")"
                            + " | 当前: v" + local);

                    if (remote > 0 && remote <= local) {
                        postLog("✔ 已是最新版本");
                        if (!auto) {
                            handler.post(new Runnable() {
                                public void run() {
                                    Toast.makeText(MainActivity.this,
                                            "已是最新版本 v" + local, Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                        return;
                    }

                    handler.post(new Runnable() {
                        public void run() {
                            if (auto) {
                                appendLine("★ 发现新版本 " + tag + "，开始自动下载...");
                                startDownload(fUrl, tag, fSize);
                            } else {
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle("发现新版本 " + tag)
                                        .setMessage("当前版本：v" + local
                                                + "\n最新版本：" + tag
                                                + "\n发布时间：" + published
                                                + "\n大小：" + (fSize / 1024) + " KB"
                                                + "\n\n是否下载并安装？")
                                        .setPositiveButton("下载安装", new DialogInterface.OnClickListener() {
                                            public void onClick(DialogInterface d, int w) {
                                                startDownload(fUrl, tag, fSize);
                                            }
                                        })
                                        .setNegativeButton("稍后", null)
                                        .show();
                            }
                        }
                    });

                } catch (Exception e) {
                    postLog("检查更新出错: " + e.getMessage());
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }

    private void startDownload(final String url, final String tag, final long size) {
        if (downloading) {
            appendLine("已有下载任务在进行中");
            return;
        }
        downloading = true;
        appendLine("开始下载 " + tag + " (" + (size / 1024) + " KB) ...");

        new Thread(new Runnable() {
            public void run() {
                HttpURLConnection conn = null;
                InputStream in = null;
                FileOutputStream out = null;
                try {
                    File dir = new File(getCacheDir(), "updates");
                    if (!dir.exists()) dir.mkdirs();
                    File apk = new File(dir, "update-" + tag + ".apk");

                    URL u = new URL(url);
                    conn = (HttpURLConnection) u.openConnection();
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(60000);
                    conn.setInstanceFollowRedirects(true);
                    conn.setRequestProperty("User-Agent", "HelloWorld-App");

                    int code = conn.getResponseCode();
                    if (code != 200) {
                        postLog("下载失败：HTTP " + code);
                        return;
                    }

                    long total = conn.getContentLengthLong();
                    in = conn.getInputStream();
                    out = new FileOutputStream(apk);

                    byte[] buf = new byte[8192];
                    long done = 0;
                    int n;
                    long lastPct = -1;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        if (total > 0) {
                            long pct = done * 100 / total;
                            if (pct != lastPct && pct % 10 == 0) {
                                lastPct = pct;
                                postLog("下载进度: " + pct + "% (" + (done / 1024) + " KB)");
                            }
                        }
                    }
                    out.flush();
                    postLog("✔ 下载完成: " + apk.getName() + " (" + (done / 1024) + " KB)");

                    final File fApk = apk;
                    handler.post(new Runnable() {
                        public void run() {
                            downloading = false;
                            promptInstall(fApk, tag);
                        }
                    });

                } catch (Exception e) {
                    downloading = false;
                    postLog("下载出错: " + e.getMessage());
                } finally {
                    try { if (in != null) in.close(); } catch (Exception ignored) {}
                    try { if (out != null) out.close(); } catch (Exception ignored) {}
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }

    private void promptInstall(final File apk, final String tag) {
        appendLine("准备安装 " + tag);
        new AlertDialog.Builder(this)
                .setTitle("安装更新 " + tag + " ?")
                .setMessage("APK 已下载完成，是否现在安装？\n\n"
                        + "如果系统提示「未知来源」，请允许本应用安装应用。")
                .setPositiveButton("安装", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { installApk(apk); }
                })
                .setNegativeButton("稍后", null)
                .show();
    }

    private void installApk(File apk) {
        try {
            Uri uri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", apk);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            appendLine("已调起系统安装器");
        } catch (Exception e) {
            appendLine("安装失败: " + e.getMessage());
            Toast.makeText(this, "安装失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String readAll(InputStream is) throws Exception {
        BufferedReader br = new BufferedReader(
                new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        return sb.toString();
    }

    private void postLog(final String s) {
        handler.post(new Runnable() {
            public void run() { appendLine(s); }
        });
    }

    // ======================== 输入监视 ========================

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            // 中键以 touch 形式到达时，也聚焦搜索框
            if (isMiddleButton(ev)) {
                appendLine("触摸/中键 按下 | x=" + fmt(ev.getX()) + ", y=" + fmt(ev.getY()));
                focusSearchInput();
                return true;
            }
            appendLine("触摸/左键 按下 | x=" + fmt(ev.getX()) + ", y=" + fmt(ev.getY())
                    + " | 按钮=" + buttonNames(ev.getButtonState()));
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        int a = ev.getActionMasked();
        if (a == MotionEvent.ACTION_BUTTON_PRESS || a == MotionEvent.ACTION_BUTTON_RELEASE) {
            boolean press = (a == MotionEvent.ACTION_BUTTON_PRESS);
            appendLine("鼠标按键 " + (press ? "按下" : "抬起")
                    + " | " + buttonNames(ev.getButtonState())
                    + " | x=" + fmt(ev.getX()) + ", y=" + fmt(ev.getY()));
            // 鼠标中键（滚轮按下）→ 聚焦搜索框
            if (press && isMiddleButton(ev)) {
                focusSearchInput();
            }
        } else if (a == MotionEvent.ACTION_SCROLL) {
            appendLine("滚轮 | x=" + fmt(ev.getX()) + ", y=" + fmt(ev.getY())
                    + " | " + deviceName(ev.getDeviceId()));
        }
        return super.dispatchGenericMotionEvent(ev);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent ev) {
        int code = ev.getKeyCode();

        if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_FORWARD) {
            if (ev.getAction() == KeyEvent.ACTION_DOWN) {
                handleSideKey(code == KeyEvent.KEYCODE_BACK);
            }
            return true;
        }

        if (ev.getAction() == KeyEvent.ACTION_DOWN) {
            appendLine("键盘 " + KeyEvent.keyCodeToString(code)
                    + " (keycode=" + code + ") | " + deviceName(ev.getDeviceId()));
        }
        return super.dispatchKeyEvent(ev);
    }

    private void handleSideKey(boolean isBack) {
        long now = System.currentTimeMillis();
        long last = isBack ? lastBack : lastForward;
        if (last != 0 && now - last < DOUBLE_TAP_MS) {
            if (isBack) {
                lastBack = 0;
                if (pendingBack != null) { handler.removeCallbacks(pendingBack); pendingBack = null; }
            } else {
                lastForward = 0;
                if (pendingForward != null) { handler.removeCallbacks(pendingForward); pendingForward = null; }
            }
            appendLine("★ 双击" + (isBack ? "后退" : "前进") + "键 → 搜索");
            doSearch();
        } else {
            appendLine((isBack ? "后退" : "前进") + "侧键按下 → 准备翻页");
            if (isBack) {
                lastBack = now;
                pendingBack = new Runnable() {
                    public void run() { showPage(currentPage - 1); }
                };
                handler.postDelayed(pendingBack, DOUBLE_TAP_MS);
            } else {
                lastForward = now;
                pendingForward = new Runnable() {
                    public void run() { showPage(currentPage + 1); }
                };
                handler.postDelayed(pendingForward, DOUBLE_TAP_MS);
            }
        }
    }

    /** 用搜索框内容搜索；为空则用默认词 */
    private void doSearch() {
        String q = (searchInput != null) ? searchInput.getText().toString().trim() : "";
        if (q.isEmpty()) q = "搜索";
        appendLine("★ 执行搜索: \"" + q + "\"");
        Toast.makeText(this, "搜索: " + q, Toast.LENGTH_SHORT).show();
        try {
            Intent intent = new Intent(Intent.ACTION_WEB_SEARCH);
            intent.putExtra(SearchManager.QUERY, q);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "无法打开搜索: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String fmt(float v) {
        return String.format("%.1f", v);
    }

    private String buttonNames(int state) {
        StringBuilder sb = new StringBuilder();
        if ((state & MotionEvent.BUTTON_PRIMARY) != 0) sb.append("左键 ");
        if ((state & MotionEvent.BUTTON_SECONDARY) != 0) sb.append("右键 ");
        if ((state & MotionEvent.BUTTON_TERTIARY) != 0) sb.append("中键 ");
        if ((state & MotionEvent.BUTTON_BACK) != 0) sb.append("后退侧键 ");
        if ((state & MotionEvent.BUTTON_FORWARD) != 0) sb.append("前进侧键 ");
        return sb.length() == 0 ? "无" : sb.toString().trim();
    }

    private String deviceName(int id) {
        InputDevice d = InputDevice.getDevice(id);
        if (d == null) return "id=" + id;
        String n = d.getName();
        return n == null ? ("id=" + id) : n;
    }

    private void appendLine(String line) {
        if (lineCount >= MAX_LINES) {
            int idx = log.indexOf("\n");
            if (idx >= 0) {
                log.delete(0, idx + 1);
                lineCount--;
            }
        }
        log.append(line).append('\n');
        lineCount++;
        logView.setText(log.toString());
        logScroll.post(new Runnable() {
            public void run() { logScroll.fullScroll(ScrollView.FOCUS_DOWN); }
        });
    }
}
