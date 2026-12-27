# FusionStatusBar 0.5.46

Android 构建号 `260`。本版调整控制中心玻璃、磁贴编辑预览与音量条，沿用原有五个 LSPosed 作用域。

- 柔光、高光和自适应玻璃分别保存折射强度；设为 0% 仅关闭折射。「展开时采样背景」默认关闭。
- 完善编辑器里的磁贴名称、预览图标和形状预览。
- 调整音量条玻璃绘制，避免重叠轨道重复绘制。玻璃渲染警告遵循模块日志开关。

使用原证书覆盖安装后重启 SystemUI。未进行真机安装、LSPosed 注入或目标 ROM 验收。

[正式 APK、源码和验证附件](https://github.com/yudigaga/FusionStatusBar/releases/tag/v0.5.46) · [LSPosed 下载](https://github.com/Xposed-Modules-Repo/io.github.yudigaga.fusionstatusbar/releases/tag/260-0.5.46)
