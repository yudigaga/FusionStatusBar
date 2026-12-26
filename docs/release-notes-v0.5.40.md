# FusionStatusBar 0.5.40

Android 构建号 `254`。本版更新状态栏监测、控制中心布局和快捷操作，沿用原有五个 LSPosed 作用域。

- **状态栏**：可设置监测项的显示条件和优先级，开启动态刷新、智能避让、通知折叠计数和自动对比度。空白区域可配置双击、长按和滑动手势。
- **控制中心**：支持独立横屏布局、拖动吸附、随壁纸变化的玻璃材质及音乐卡片自动折叠。快捷磁贴支持单击、双击和长按，可配置各自的动作。
- **场景与快捷操作**：按应用、方向或时段切换已选配置。指纹快捷启动可以编辑快捷项，实际启动仍依赖宿主和目标应用。

使用原正式证书覆盖更新。更新后重启 SystemUI；首次安装或补选 System 作用域时整机重启。正式 APK、源码和验证报告见 [GitHub Release](https://github.com/yudigaga/FusionStatusBar/releases/tag/v0.5.40)。未进行真机安装、LSPosed 注入或目标 ROM 验收。

[完整功能说明](optimization-implementation-20261226.md) · [集中测试清单](status-control-0.5.40-checklist.md) · [LSPosed 下载](https://github.com/Xposed-Modules-Repo/io.github.yudigaga.fusionstatusbar/releases/tag/254-0.5.40)
