package com.example.helloworld;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.SearchManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int PAGE_COUNT = 3;
    private static final String[] TITLES = {"输入监视器", "测试面板", "关于"};
    private int currentPage = 0;

    private TextView titleView;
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

        appendLine("=== 输入测试器 v3 ===");
        appendLine("屏幕按钮：测试点击是否被识别");
        appendLine("菜单：点第一页的【打开菜单】");
        appendLine("侧键：后退=上一页，前进=下一页");
        appendLine("双击侧键：触发搜索");
        appendLine("----------------------------------");
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d != null && !d.isVirtual()) {
                appendLine("设备: " + d.getName() + " [" + d.getSources() + "]");
            }
        }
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
        t.setText("关于\n\n本 App 由 GitHub Actions 自动编译。\n\n"
                + "· 屏幕按钮：测试点击识别\n"
                + "· 菜单：第一页的【打开菜单】\n"
                + "· 侧键：后退翻上一页，前进翻下一页\n"
                + "· 双击侧键：触发搜索");
        t.setTextSize(16);
        p.addView(t);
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
        final String[] items = {"关闭菜单", "上一页", "下一页", "返回首页", "退出应用"};
        new AlertDialog.Builder(this)
                .setTitle("菜单")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0: appendLine("菜单已关闭"); break;
                            case 1: showPage(currentPage - 1); break;
                            case 2: showPage(currentPage + 1); break;
                            case 3: showPage(0); break;
                            case 4: finish(); break;
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
        appendLine("菜单已打开");
    }

    // 触摸 / 左键点击
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            appendLine("触摸/左键 按下 | x=" + fmt(ev.getX()) + ", y=" + fmt(ev.getY())
                    + " | 按钮=" + buttonNames(ev.getButtonState()));
        }
        return super.dispatchTouchEvent(ev);
    }

    // 滚轮、额外按键、悬停
    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        int a = ev.getActionMasked();
        if (a == MotionEvent.ACTION_BUTTON_PRESS || a == MotionEvent.ACTION_BUTTON_RELEASE) {
            appendLine("鼠标按键 " + (a == MotionEvent.ACTION_BUTTON_PRESS ? "按下" : "抬起")
                    + " | " + buttonNames(ev.getButtonState())
                    + " | x=" + fmt(ev.getX()) + ", y=" + fmt(ev.getY()));
        } else if (a == MotionEvent.ACTION_SCROLL) {
            appendLine("滚轮 | x=" + fmt(ev.getX()) + ", y=" + fmt(ev.getY())
                    + " | " + deviceName(ev.getDeviceId()));
        }
        return super.dispatchGenericMotionEvent(ev);
    }

    // 键盘，以及被 framework 映射成按键的鼠标右键/侧键
    @Override
    public boolean dispatchKeyEvent(KeyEvent ev) {
        int code = ev.getKeyCode();

        // 所有后退/前进键都当作侧键处理并拦截，避免被系统当成"返回"退出 App。
        // 不再依赖 SOURCE_MOUSE 判断——很多设备映射后来源信息会丢失。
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
            // 双击：取消待执行的单击翻页，改为搜索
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

    private void doSearch() {
        Toast.makeText(this, "双击侧键 → 触发搜索", Toast.LENGTH_SHORT).show();
        try {
            Intent intent = new Intent(Intent.ACTION_WEB_SEARCH);
            intent.putExtra(SearchManager.QUERY, "搜索");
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
