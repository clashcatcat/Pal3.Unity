# PAL3 游戏的安卓构建环境

核对日期：2026-12-08。此文和 `build-pal3-refresh-android.yml` 用于此游戏 fork 的 Android 构建。

## 本地安装量

游戏 0.82 当前源码提交 `6ef136ecf7a4d47d4acfdcfc6d0f95ade300e743` 使用 Unity `6000.6.12f1`。Mac Apple Silicon 使用 ARM64 编辑器。

根据 Unity 官方 Editor Release API 当日返回的安装元数据：

| 组件 | 下载量（约，十进制 GB） | 安装量（约） |
| --- | --- | --- |
| Unity 编辑器 | 4.98 GB | 10.16 GB |
| Android Build Support | 1.84 GB | 5.76 GB |
| Android NDK r27c | 0.92 GB | 2.57 GB |
| OpenJDK 与 SDK 子组件 | 0.60 GB | 1.08 GB |
| 合计 | 8.33 GB | 19.57 GB |

还没包含 Unity Hub、下载临时文件、工程导入后的 Library、Gradle 和包缓存。实际建议预留至少 30～40 GB，这部分是容量规划估算，不是实测的最终工程体积。SDK/NDK/JDK 由 Unity Hub 的 Android Build Support 一并选择安装；已有存档工坊的 SDK 不能代替 Unity 编辑器和安卓模块。安卓构建不需要安装完整 Android Studio 或 Xcode。

元数据来源：https://services.api.unity.com/unity/editor/release/v1/releases?version=6000.6.12f1

## 已准备的 Actions 入口

游戏 fork `clashcatcat/Pal3.Unity` 的 Actions 中 **Build PAL3 game APK (Unity)** 只支持手动触发，在 Run workflow 中选择要构建的分支。

流程构建当前游戏 fork 所选分支的源码，按工程要求使用 GameCI 构建 Android APK，后续高刷修改也放在此 fork 中。Unity Library 缓存用于后续构建，产物保留 7 天。原版游戏资源、用户存档不参与构建或上传。

目前已加入安卓高刷请求测试改动，尚待 Unity 完整构建和真机验证。Unity 首次完整导入和构建明显重于存档工坊；GitHub 公共仓库标准托管 runner 的计费按 GitHub 当时的账户规则执行，缓存/产物仍占空间。

## 需要先配置 Unity 激活

该流程沿用游戏现有 GameCI 流程的激活方式。请在本游戏 fork 中配置以下 Actions secrets；Secrets 不会从原游戏或存档工坊仓库自动继承，流程会在下载大型编辑器镜像前检查并停止：

- `UNITY_LICENSE`：此前文件激活方案使用；当前 Personal 在线激活不需要，可保留已有值。
- `UNITY_EMAIL`：对应 Unity 账号邮箱。
- `UNITY_PASSWORD`：对应 Unity 账号密码。

请在 `https://github.com/clashcatcat/Pal3.Unity/settings/secrets/actions`，即游戏 fork 的 **Settings → Secrets and variables → Actions → New repository secret** 中自行填写，不要在聊天、源码或工作流明文中发送这些信息。这里需要的是许可证配置，不是重新授权提交代码。

先通过 Unity Hub 登录并获取免费 Personal 许可证，确保账号已有有效 Personal 权益；Mac 常见许可证路径为 `/Library/Application Support/Unity/Unity_lic.ulf`。能否生成/激活以实际账号与 Hub 为准。可先安装 Hub 处理激活，不必为了设置 CI 先下载完整 Android 编译环境。如果 Hub 无法生成 `.ulf`，不能假定空文件或只填账号就能构建，应按 GameCI 当前激活说明处理。

当前只要求 `UNITY_EMAIL` 与 `UNITY_PASSWORD` 两项。配置完成后手动运行工作流，成功产物在该次运行的 Artifacts 中。当前没有配置游戏原作者的签名密钥，测试 APK 不应被当作可直接覆盖原游戏的更新包；需要先安排存档和游戏数据的保留/测试安装方式。

参考：

- https://docs.unity.com/en-us/engine/6000.6/manual/platform-specific/android/getting-started/sdksetup
- https://game.ci/docs/github/activation/
- 游戏原 Android 工作流：`.github/workflows/build-pal3-mono-android.yml`


## 高刷测试改动

本次保留原游戏分类、包名和原来的 30/60/90/120 设置。增加 `DisplayRefreshRate.java` / `AndroidDisplayRefreshRate.cs`：

- 按当前物理分辨率枚举 Android Display.Mode，优先选择满足目标且能均匀显示游戏帧的模式；没有对应高刷模式时使用实际支持的回退，不改变分辨率。
- 同时设置窗口 `preferredDisplayModeId` / `preferredRefreshRate`，并对最大的 SurfaceView 提交 `Surface.setFrameRate`（Android 11+）。Surface 重建时重新提交画面请求。
- 设置改变、回到前台和分辨率改变时重新请求；不逐帧调用 JNI 或反复强制切显示模式。
- 只使用公开 API，不改系统全局设置，不要求 Root/Shizuku；系统仍可根据自身策略拒绝请求。
- `PAL3RefreshRate` 日志包括 target、supported、requestedMode、requestedHz、currentHz 和延迟观察的 observedHz。读日志必须区分请求值与实际值，120Hz 也不代表已经测到 120 个独立游戏帧。

本地 Android 35 API 编译及 12 项独立模式选择检查已通过。完整 Unity 编译、OnePlus 13 / ColorOS 17 刷新率和实际渲染帧率仍需验证。

测试 APK 的包名保持不变，以减少包名分类差异对结果的影响；但本仓库没有原游戏签名密钥，所以不能保证能覆盖安装。安装前先保留原存档及游戏数据，不要为了签名冲突直接卸载唯一一份游戏。

手机已安装测试包并进入可移动场景、选择 120 帧后，电脑可收集：

```sh
adb logcat -d -s PAL3RefreshRate > pal3-refresh-test.txt
adb shell dumpsys display > pal3-display-test.txt
adb shell dumpsys window windows > pal3-window-test.txt
adb shell dumpsys oplusscreenmode > pal3-oplus-test.txt
```

若请求日志显示 120Hz、实际模式仍为 60Hz，并且仍有 Oplus 窗口覆盖，再单独测试不声明游戏分类的版本；当前没有修改这一项。


### Unity 6 Personal 云端激活更新

首轮运行 47967256828 使用原项目的 v0.1.73 文件激活路径，加载 Windows `.ulf` 时返回 `Code 400: TimeStamp validation failed`，没有进入工程编译。现改用 GameCI CLI v0.1.77，并只向构建步骤传入 Unity 账号，走其内置 Personal 在线激活；不再把本机绑定的 `.ulf` 导入云端编辑器。已有 `UNITY_LICENSE` Secret 可保留，但当前构建步骤不使用它。此流程仍须账号有有效 Personal 权益，服务器、账号或席位限制可能导致激活失败。


## 2026-12-08：产物权限与缓存保存修复

运行 `47968408269` 的 Unity 步骤成功（约 36 分 45 秒，含环境/激活），内部 BuildScript 报告打包约 30 分 17 秒；其中双架构 IL2CPP/Bee 原生编译有一段耗时 22 分 17 秒。随后普通 runner 用户在 Docker 生成的 `build/Android` 中写 SHA256SUMS 时遭遇 PermissionError，APK 上传与默认 cache action 的 post-job 保存被跳过。

查到该次运行只保留构建日志，没有 APK artifact；当时仓库缓存也只有 GameCI CLI 下载缓存，没有 Unity Library。已结束的临时 runner 不能靠“只重跑最后一行”取回，因此需要用新流程重新构建一次。不要对旧运行直接 Re-run，它仍会使用旧工作流。

修复后：

- Unity 退出后统一修复 `build`、`Library` 及存在的机器级 Bee 缓存的属主与用户读写权限。
- APK 复制到 runner 创建的 `ci-output/android`，在副本目录计算 SHA-256，不在容器输出目录写文件；保持 APK 原字节和签名。
- 打包失败时仍尝试上传原始 APK，避免校验步骤再次阻断唯一的安装包。
- 使用独立的 `actions/cache/restore` 和 `actions/cache/save`，显式 `always()` 保存成功 Unity 构建的 Library，即使后续打包/上传失败也执行。
- Library 包含导入、ShaderCache、Bee 和 IL2CPP 编译结果；另外在机器级 Bee 目录存在时单独保存。按 Unity/包版本分隔兼容前缀，每个提交保存新的增量状态，避免一个固定 key 永远不更新。
- 新增只读目录打包、同名 APK 子目录和损坏/缺失产物回归检查。

首次修复运行仍没有之前的 Unity 缓存，会冷构建；只有这次完成缓存保存后，后续兼容构建才能复用。更换 Unity、依赖包或编译配置仍可能造成部分或全部重编译，不能承诺固定几分钟。Docker 编辑器镜像没有整份缓存，以免把大型镜像重复占用缓存空间；缓存也不能省掉必要的许可激活、打包和签名步骤。
