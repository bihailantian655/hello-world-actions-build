package com.example.helloworld;

import android.app.Activity;
import android.app.SearchManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private TextView logView;
    private ScrollView scrollView;
    private final StringBuilder log = new StringBuilder();
    private int lineCount = 0;
    private static final int MAX_LINES = 200;

    // 双击检测阈值（毫秒）
    private static final long DOUBLE_TAP_MS = 450;
    private long lastBackDown = 0;
    private long lastForwardDown = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        logView = new TextView(this);
        logView.setTextSize(16);
        logView.setPadding(24, 24, 24, 24);
        logView.setTextIsSelectable(true);

        scrollView = new ScrollView(this);
        scrollView.addView(logView);
        setContentView(scrollView);

        appendLine("=== 鼠标/键盘输入监视器 v2 ===");
        appendLine("识别：左键 / 右键 / 中键 / 滚轮 / 前进 / 后退侧键");
        appendLine("双击前进键或后退键 → 触发搜索");
        appendLine("提示：蓝牙设备请先在系统设置中配对连接");
        appendLine("----------------------------------");
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice dev = InputDevice.getDevice(id);
            if (dev == null || dev.isVirtual()) continue;
            appendLine("已连接: " + dev.getName() + " [" + dev.getSources() + "]");
        }
        appendLine("----------------------------------");
        appendLine("等待输入…");
    }

    // 触摸 / 鼠标点击、拖动
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        appendLine(describeMotion(ev));
        return super.dispatchTouchEvent(ev);
    }

    // 鼠标悬停、滚轮、以及额外的按键按下/抬起（左右键、侧键）
    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_BUTTON_PRESS
                || action == MotionEvent.ACTION_BUTTON_RELEASE) {
            appendLine("鼠标按键 " + (action == MotionEvent.ACTION_BUTTON_PRESS ? "按下" : "抬起")
                    + " | " + buttonNames(ev.getButtonState())
                    + " | x=" + String.format("%.1f", ev.getX())
                    + ", y=" + String.format("%.1f", ev.getY())
                    + " | 设备=" + deviceName(ev.getDeviceId()));
        } else {
            appendLine(describeMotion(ev));
        }
        return super.dispatchGenericMotionEvent(ev);
    }

    // 键盘，以及被 framework 映射成按键的鼠标右键/侧键
    @Override
    public boolean dispatchKeyEvent(KeyEvent ev) {
        int code = ev.getKeyCode();
        boolean fromMouse = (ev.getSource() & InputDevice.SOURCE_MOUSE) != 0;

        if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_FORWARD) {
            String name = code == KeyEvent.KEYCODE_BACK ? "后退/右键(BACK)" : "前进键(FORWARD)";
            if (ev.getAction() == KeyEvent.ACTION_DOWN) {
                appendLine("★ " + name + " 按下 | 来源=" + (fromMouse ? "鼠标" : "其他")
                        + " | 设备=" + deviceName(ev.getDeviceId()));
                checkDoubleTap(code);
            } else {
                appendLine(name + " 抬起");
            }
            // 来自鼠标的 BACK/FORWARD 必须消费掉，否则系统会当成"返回"退出 App。
            // 物理返回键（非鼠标来源）仍放行，保证能正常退出。
            if (fromMouse) return true;
        }

        String action = ev.getAction() == KeyEvent.ACTION_DOWN ? "按下" : "抬起";
        appendLine("键盘 " + action + " | " + KeyEvent.keyCodeToString(code)
                + " (keycode=" + code + ") | 设备=" + deviceName(ev.getDeviceId()));
        return super.dispatchKeyEvent(ev);
    }

    private void checkDoubleTap(int code) {
        long now = System.currentTimeMillis();
        if (code == KeyEvent.KEYCODE_BACK) {
            if (lastBackDown != 0 && now - lastBackDown < DOUBLE_TAP_MS) {
                lastBackDown = 0;
                onDoubleTap("后退/右键");
            } else {
                lastBackDown = now;
            }
        } else {
            if (lastForwardDown != 0 && now - lastForwardDown < DOUBLE_TAP_MS) {
                lastForwardDown = 0;
                onDoubleTap("前进键");
            } else {
                lastForwardDown = now;
            }
        }
    }

    private void onDoubleTap(String which) {
        String msg = "双击" + which + " → 触发搜索";
        appendLine("★ " + msg);
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        try {
            Intent intent = new Intent(Intent.ACTION_WEB_SEARCH);
            intent.putExtra(SearchManager.QUERY, "搜索");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "无法打开搜索: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String describeMotion(MotionEvent ev) {
        String actionName;
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: actionName = "按下"; break;
            case MotionEvent.ACTION_UP: actionName = "抬起"; break;
            case MotionEvent.ACTION_MOVE: actionName = "移动"; break;
            case MotionEvent.ACTION_HOVER_MOVE: actionName = "悬停移动"; break;
            case MotionEvent.ACTION_SCROLL: actionName = "滚轮"; break;
            case MotionEvent.ACTION_CANCEL: actionName = "取消"; break;
            default: actionName = "动作" + ev.getActionMasked();
        }
        int src = ev.getSource();
        String source;
        if ((src & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE) {
            source = "鼠标";
        } else if ((src & InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS) {
            source = "手写笔";
        } else {
            source = "触摸";
        }
        return source + " " + actionName
                + " | x=" + String.format("%.1f", ev.getX())
                + ", y=" + String.format("%.1f", ev.getY())
                + " | 按钮=" + buttonNames(ev.getButtonState())
                + " | 指针数=" + ev.getPointerCount()
                + " | 设备=" + deviceName(ev.getDeviceId());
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

    private String deviceName(int deviceId) {
        InputDevice dev = InputDevice.getDevice(deviceId);
        if (dev == null) return "id=" + deviceId;
        String name = dev.getName();
        return name == null ? ("id=" + deviceId) : name;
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
        scrollView.post(new Runnable() {
            @Override
            public void run() {
                scrollView.fullScroll(ScrollView.FOCUS_DOWN);
            }
        });
    }
}
