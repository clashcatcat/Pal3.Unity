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

目前这是一份游戏基线构建入口，尚未加入高刷补丁，也没有生成或验证测试 APK。Unity 首次完整导入和构建明显重于存档工坊；GitHub 公共仓库标准托管 runner 的计费按 GitHub 当时的账户规则执行，缓存/产物仍占空间。

## 需要先配置 Unity 激活

该流程沿用游戏现有 GameCI 流程的激活方式。请在本游戏 fork 中配置以下 Actions secrets；Secrets 不会从原游戏或存档工坊仓库自动继承，流程会在下载大型编辑器镜像前检查并停止：

- `UNITY_LICENSE`：有效 Unity Personal `.ulf` 许可证文件的完整内容。
- `UNITY_EMAIL`：对应 Unity 账号邮箱。
- `UNITY_PASSWORD`：对应 Unity 账号密码。

请在 `https://github.com/clashcatcat/Pal3.Unity/settings/secrets/actions`，即游戏 fork 的 **Settings → Secrets and variables → Actions → New repository secret** 中自行填写，不要在聊天、源码或工作流明文中发送这些信息。这里需要的是许可证配置，不是重新授权提交代码。

GameCI 当前文档建议通过 Unity Hub 登录并获取免费 Personal 许可证；Mac 常见许可证路径为 `/Library/Application Support/Unity/Unity_lic.ulf`。能否生成/激活以实际账号与 Hub 为准。可先安装 Hub 处理激活，不必为了设置 CI 先下载完整 Android 编译环境。如果 Hub 无法生成 `.ulf`，不能假定空文件或只填账号就能构建，应按 GameCI 当前激活说明处理。

配置完成后手动运行工作流，成功产物在该次运行的 Artifacts 中。当前没有配置游戏原作者的签名密钥，测试 APK 不应被当作可直接覆盖原游戏的更新包；需要先安排存档和游戏数据的保留/测试安装方式。

参考：

- https://docs.unity.com/en-us/engine/6000.6/manual/platform-specific/android/getting-started/sdksetup
- https://game.ci/docs/github/activation/
- 游戏原 Android 工作流：`.github/workflows/build-pal3-mono-android.yml`
