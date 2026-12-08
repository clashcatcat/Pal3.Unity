# Android 高刷新率真机核对

日期：2026-12-08。设备：OnePlus 13 / ColorOS 17（Android 17）。游戏 0.82，高刷补丁提交 `537f782`，成功构建流程提交 `9a107c2`。

## 已确认

用户安装测试 APK 后，通过已授权的 USB ADB 只读检查；没有修改手机全局设置、队伍或存档。

- PAL3 窗口在前台，`preferredRefreshRate=120.00001`，`preferredDisplayMode=4`。
- ColorOS `mIsGame:true` 保持游戏分类；其当前选中刷新率 `mCurrentPickRate=120.00001`，窗口投票为 `120Hz`。
- `PAL3RefreshRate` 日志：`target=120`、`requestedHz=120.00001`、`surface=true`；延迟观察 `observedHz=120.00001`。
- SurfaceFlinger 返回屏幕刷新周期 `8333333ns`，与 120Hz 一致。
- 刷新率历史记录包含 PAL3 从 60Hz 切到 90Hz、再从 90Hz 切到 120Hz；本次当前值核对为 120Hz。

结论：本机原先进入游戏屏幕锁在 60Hz 的问题，在此次采样中已解除；不需要为当前结果去掉游戏分类。

## 尚未确认

SurfaceFlinger 没有返回可用的该游戏图层呈现时间戳，不能把 120Hz 显示模式当成已测到稳定 120 个独立游戏帧。长时间运行、其他温度/省电状态、其他设备及系统版本仍需分别验证。恢复前台后本次日志有一次 120Hz 请求记录，但没有操作手机来完成完整生命周期回归。

## Actions 产物与缓存

运行 `47974488724` 已成功，产物 `PAL3-game-Android-3` 已上传。

通过 GitHub API 确认保存了 Unity Library 缓存 `3448497804` 字节和机器级 Bee 缓存 `30590289` 字节。后续兼容构建可恢复这些缓存；实际耗时降低幅度尚需下一轮构建记录验证。
