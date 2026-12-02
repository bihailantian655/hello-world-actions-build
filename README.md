# Hello World · GitHub Actions 自动编译演示

这是一个最小示例：由 GitHub Actions 使用 GCC 编译 C 语言 Hello World，
并把编译产物自动发布到 Releases。

## 文件说明

- `hello.c` —— 源码
- `Makefile` —— 本地编译用（`make`）
- `.github/workflows/build.yml` —— 自动编译 + 发布 Release 的工作流

## 本地编译

```bash
make
./hello-world
```

## 自动编译

向 `main` 分支 push 代码，或在 Actions 页面手动运行 workflow。
每次运行都会：

1. 用 `gcc` 编译出 `hello-world-linux-x64`
2. 运行一次验证输出
3. 打包成 `hello-world-linux-x64.tar.gz`
4. 创建一个 Release（tag 为 `v<运行序号>`）并上传产物

在仓库的 **Releases** 页面即可下载编译好的程序。
