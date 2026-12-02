# 输入设备监视器 · GitHub Actions 自动编译 APK

一个 Android 小工具：实时显示鼠标坐标位置和键盘按键，由 GitHub Actions 自动编译成 APK 并发布到 Releases。

## 功能

- **鼠标 / 触摸**：显示坐标 (x, y)、动作（按下 / 移动 / 抬起 / 悬停 / 滚轮）、指针数、设备名称
- **键盘**：显示键名、键码、按下 / 抬起、设备名称
- 启动时列出当前已连接的输入设备

## 蓝牙鼠标 / 键盘

蓝牙鼠标、键盘在系统里配对连接后就是标准 HID 输入设备，本 App **无需蓝牙权限**即可接收它们的事件。使用前请先到 Android 系统设置 → 蓝牙中完成配对。屏幕上方会列出已识别的设备名，确认连上后即可操作。

## 文件说明

- `app/src/main/java/com/example/helloworld/MainActivity.java` —— 主界面与输入事件监听
- `app/src/main/AndroidManifest.xml` —— 应用清单
- `app/build.gradle` / `build.gradle` / `settings.gradle` —— Gradle 构建配置
- `.github/workflows/build.yml` —— 自动编译 APK + 发布 Release 的工作流（Gradle 8.7 + JDK 17）

## 自动编译

向 `main` 分支 push 代码，或在 Actions 页面手动运行 workflow。每次运行都会编译出 `app-debug.apk` 并创建一个 Release（tag 为 `apk-v<运行序号>`）。在 **Releases** 页面下载安装即可。
