# HelloWorld · GitHub Actions 自动编译 APK

一个最小的 Android 示例：由 GitHub Actions 自动编译生成 **APK**，并发布到 Releases。

## 文件说明

- `app/src/main/java/com/example/helloworld/MainActivity.java` —— Android 源码
- `app/src/main/AndroidManifest.xml` —— 应用清单
- `app/build.gradle` / `build.gradle` / `settings.gradle` —— Gradle 构建配置
- `.github/workflows/build.yml` —— 自动编译 APK + 发布 Release 的工作流（用 Gradle 8.7 + JDK 17）

## 自动编译

向 `main` 分支 push 代码，或在 Actions 页面手动运行 workflow。每次运行都会：

1. 用 JDK 17 + Android SDK 编译出 `app-debug.apk`
2. 创建一个 Release（tag 为 `apk-v<运行序号>`）并上传 APK

在仓库的 **Releases** 页面即可下载安装 APK。
