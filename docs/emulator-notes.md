# 模拟器启动排障笔记（无头环境）

2026-12-25 在无显示器/服务器环境启动 Android 模拟器时遇到的问题与解决办法，
供后续复现崩溃、跑插桩测试时参考。

## 环境

- AVD：`medium_phone`（system image：android-36 google_apis_playstore x86_64）
- 宿主机 KVM 可用（`/dev/kvm`）

## 问题与解法

1. **GUI 无法启动**：Qt xcb 平台插件初始化失败（缺 `xcb-cursor0` / `libxcb-cursor0`）。
   解法：无头模式 `-no-window -no-audio`。

2. **QEMU 段错误（SIGSEGV）**：AVD 默认 `hw.camera.back=virtualscene` 会触发 3D
   虚拟场景初始化，`qemu-system-x86_64-headless` 随后崩溃（`coredumpctl list`
   可见 core dump，堆栈无符号）。
   解法：`-camera-back none -camera-front none` 禁用摄像头。

3. **进程随调用会话被杀**：普通 `nohup ... &` 启动的模拟器会在工具调用结束后消失。
   解法：`setsid` 或 `systemd-run --user --scope` 脱离会话启动。

4. **完整启动命令**：

   ```bash
   $ANDROID_HOME/emulator/emulator -avd medium_phone \
     -no-window -no-audio -no-boot-anim \
     -gpu off -camera-back none -camera-front none -no-snapshot &
   ```

5. **开机确认**：

   ```bash
   adb wait-for-device
   adb shell getprop sys.boot_completed   # 等到输出 1
   ```

## 插桩测试的必要性

本地单元测试对加密使用软件密钥的 fake provider，覆盖不到 Keystore2 的行为差异
（如新系统拒绝调用方提供的 IV，曾导致添加实例保存闪退，见 PR #6）。
涉及 Keystore / 硬件能力的改动，务必用 `./gradlew connectedDebugAndroidTest`
在模拟器或真机上验证。