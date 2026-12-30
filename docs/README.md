# 文档导航

[返回项目首页](../README.md)

## 使用与版本

- [0.5.58：控制中心统一高光玻璃](release-notes-v0.5.58.md)
- [0.5.57 组合卡片与 5G、高光玻璃和预览](release-notes-v0.5.57.md)
- [0.5.55 控制中心自动补位、异形卡片与逐角编辑](release-notes-v0.5.55.md)
- [0.5.47：截图设置与指纹快捷启动](release-notes-v0.5.47.md)
- [0.5.46：玻璃折射、磁贴预览与音量条](release-notes-v0.5.46.md)
- [0.5.40：状态栏、控制中心与场景切换](release-notes-v0.5.40.md)
- [0.5.39：隐藏全面屏手势提示条](https://github.com/yudigaga/FusionStatusBar/releases/tag/v0.5.39)
- [0.5.38：模块日志、状态栏时钟与高光玻璃](release-notes-v0.5.38.md)
- [0.5.36：闹钟图标淡出与隐私提示退出后的网速布局](release-notes-v0.5.36.md)
- [0.5.34：状态栏图标、通知呈现与玻璃兼容](release-notes-v0.5.34.md)
- [0.5.27：手机管家首页风险与体检提示](release-notes-v0.5.27.md)
- [0.5.25：应用语言与保存保护](release-notes-v0.5.25.md)
- [0.5.24：R8、充电显示、截图剪贴板及手机管家扩展](release-notes-v0.5.24.md)
- [0.3.197：作用域升级与旧版本迁移](release-notes-v0.3.197.md)
- [全部正式发布与旧版说明](https://github.com/yudigaga/FusionStatusBar/releases)

## 功能说明

- [通知可读性与背景回退候选记录](2026-11-16-notification-readability.md)
- [通知时钟布局修订记录](2026-11-17-notification-clock-r3-report.md)
- [通知与双排网速修订记录](2026-11-17-notification-network-r2-report.md)
- [应用语言](2026-11-09_app-languages.md)
- [充电图标开关](2026-11-09_fusion-charging-icon-switch.md)
- [截图剪贴板保护](2026-11-09_screenshot-clipboard.md)
- [手机管家扩展及硬件限制](2026-11-09_security-center-13.8-report.md)
- [手机管家首页风险提醒](2026-11-13_reverse-security-home-reminders-report.md)
- [手机管家“正在体检”显示](2026-11-13_security-home-scanning-report.md)
- [侧边栏把手模式](2026-11-09_sidebar-handle-mode-report.md)

通知时钟、通知/网速报告记录候选实现和此前阶段的失败证据，不是 0.5.34 的测试通过证明。报告中的 `E:\`、`analysis/`、JADX/smali 路径和本机日志不随仓库提供；本版验证范围以[更新说明](release-notes-v0.5.34.md)和正式 Release 附件为准。源码快照内 0.5.28、0.5.29、0.5.30 笔记是本地中间版本记录，不代表这些版本曾单独远端发布。

## 构建与架构

- [构建、签名与发布](building.md)
- [R8 交付约定](2026-11-09_r8-release-builds.md)
- [模块关系与维护](development.md)
- [状态栏与控制中心优化计划（2026-12-26）](optimization-plan-20261226.md)
- [0.5.40 本地候选版实施记录](optimization-implementation-20261226.md) · [集中测试清单](status-control-0.5.40-checklist.md)
- [优化计划](optimization-plan-20261001.md)
- [2026-10-01 实施记录](optimization-implementation-20261001.md)
- [后续优化计划](optimization-plan-20261005.md)
- [2026-10-05 实施记录](optimization-implementation-20261005.md)

## 历史重构记录

- [设置弹窗与 Miuix](settings-sheet-v0.3.132.md)、[冷启动设置页](cold-start-ui-v0.3.133.md)
- [启动协调](startup-coordinator-v0.3.134.md)、[状态栏 Hook](status-bar-hook-installer-v0.3.135.md)
- [控制中心 Hook](control-center-plugin-installer-v0.3.136.md)、[通知中心 Hook](notification-hook-installer-v0.3.137.md)
- [配置生命周期](runtime-config-lifecycle-v0.3.138.md)、[状态栏刷新调度](status-bar-refresh-scheduler-v0.3.139.md)、[Hook 重试](bounded-hook-retry-v0.3.140.md)

历史报告保留当时版本、测试计数与验收边界，不代表当前版本的兼容性结论。
