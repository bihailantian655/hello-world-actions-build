# HelloWorld — 输入监视器 + 自更新

由 GitHub Actions 自动编译的 Android APK Demo。

## 功能

- **输入监视**：显示鼠标/触摸坐标、动作、键盘按键、设备名
- **多页面 + 菜单**：3 个页面，屏幕按钮可测试点击识别
- **侧键**：后退=上一页，前进=下一页，双击=搜索
- **App 内自更新**：检测 GitHub Release 新版本，手动/自动下载并安装

## 自更新说明

App 通过 GitHub API 读取本仓库的 [Releases](https://github.com/bihailantian655/hello-world-actions-build/releases)：

| 方式 | 行为 |
|---|---|
| 自动 | 启动 2 秒后检查；发现新版本 → 自动下载 → 弹窗确认安装 |
| 手动 | 菜单 / 第二页 / 关于页的【检查更新】→ 确认后下载安装 |

版本号取自 Release tag（`apk-v<N>`）中的数字 `N`，与 `app/build.gradle` 的 `versionCode` 比较。

**发新版本步骤**（会自动触发 CI 构建）：

1. 改代码
2. 把根目录 `VERSION` 文件改成新数字（如 `26`）
3. 把 `app/build.gradle` 里的 `versionCode` / `versionName` 改成同一个数字
4. push 到 `main` → Actions 自动打 tag `apk-v26` 并上传 APK

## 构建

`.github/workflows/build.yml` 在每次 push 到 `main` 时：

1. 读取 `VERSION` 文件作为版本号
2. 用固定的 `demo.p12` 证书签名（保证各版本 APK 可覆盖安装）
3. 创建/更新 Release `apk-v<VERSION>` 并上传 `app-debug.apk`

## 安装

从 [Releases](https://github.com/bihailantian655/hello-world-actions-build/releases) 下载最新 `app-debug.apk` 安装。
系统若提示「未知来源」，允许本应用安装应用即可。

## 项目结构

- `VERSION` — 版本号（与 versionCode 一致）
- `app/demo.p12` — 固定签名证书（仅供 Demo，勿用于生产）
- `app/src/main/java/.../MainActivity.java` — 主界面 + 输入监视 + 更新逻辑
- `app/src/main/AndroidManifest.xml` — 权限（INTERNET / 安装应用）+ FileProvider
- `.github/workflows/build.yml` — 自动编译 + 发布 Release

## 注意

- 蓝牙鼠标/键盘需先在系统设置里配对；App 不需要蓝牙权限
- 电脑上的安卓模拟器通常**不透传**鼠标侧键/右键，请用真机测试
- `demo.p12` 密码写在 `build.gradle` 里，仅适合 Demo；正式发布请用密钥库 + GitHub Secrets
