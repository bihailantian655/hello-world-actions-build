package com.example.helloworld;

import android.app.Activity;
import android.os.Bundle;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView logView;
    private ScrollView scrollView;
    private final StringBuilder log = new StringBuilder();
    private int lineCount = 0;
    private static final int MAX_LINES = 200;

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

        appendLine("=== 输入设备监视器 ===");
        appendLine("鼠标/触摸：显示坐标与动作");
        appendLine("键盘：显示键名与键码");
        appendLine("提示：蓝牙鼠标/键盘请先在系统设置中配对连接");
        appendLine("----------------------------------");
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice dev = InputDevice.getDevice(id);
            if (dev == null || dev.isVirtual()) continue;
            appendLine("已连接设备: " + dev.getName() + "  [" + dev.getSources() + "]");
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

    // 鼠标悬停、滚轮等非触摸指针事件
    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        appendLine(describeMotion(ev));
        return super.dispatchGenericMotionEvent(ev);
    }

    // 键盘（含蓝牙键盘）
    @Override
    public boolean dispatchKeyEvent(KeyEvent ev) {
        String action = ev.getAction() == KeyEvent.ACTION_DOWN ? "按下" : "抬起";
        appendLine("键盘 " + action + " | " + KeyEvent.keyCodeToString(ev.getKeyCode())
                + " (keycode=" + ev.getKeyCode() + ")"
                + " | 设备=" + deviceName(ev.getDeviceId()));
        return super.dispatchKeyEvent(ev);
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
                + " | 指针数=" + ev.getPointerCount()
                + " | 设备=" + deviceName(ev.getDeviceId());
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
