<a id="readme-top"></a>

<div align="center">
  <a href="https://github.com/SenyFish/MiFocusAllowlist">
    <img src="docs/readme/icon.svg" alt="小米专注白名单图标" width="80" height="80">
  </a>
  <h1>小米专注白名单</h1>
  <p>
    小米专注模式的 LSPosed 模块<br>
    <strong>计时前选好应用，倒计时里直接打开。</strong>
  </p>
  <p>
    <a href="https://github.com/SenyFish/MiFocusAllowlist/releases/tag/v0.3.0"><img src="docs/readme/stack.svg" alt="APK 0.3.0" height="21"></a>
    <a href="#适配要求"><img src="docs/readme/platform.svg" alt="Android 11 及以上" height="21"></a>
    <a href="#适配要求"><img src="docs/readme/feature.svg" alt="LSPosed Modern API 101 及以上" height="21"></a>
  </p>
  <p>
    <a href="https://github.com/SenyFish/MiFocusAllowlist/releases/download/v0.3.0/MiFocusAllowlist-0.3.0.apk"><strong>下载小米专注白名单 0.3.0（APK） »</strong></a>
    <br>
    <a href="#适配要求">适配要求</a> ·
    <a href="#安装与升级">安装升级</a> ·
    <a href="#首次使用">首次使用</a> ·
    <a href="https://github.com/SenyFish/MiFocusAllowlist/issues">反馈</a>
  </p>
</div>

<details>
  <summary>目录</summary>
  <ol>
    <li><a href="#适配要求">适配要求</a></li>
    <li><a href="#安装与升级">安装与升级</a></li>
    <li><a href="#首次使用">首次使用</a></li>
    <li><a href="#常见问题">常见问题</a></li>
    <li><a href="#从源码构建">从源码构建</a></li>
    <li><a href="#反馈与致谢">反馈与致谢</a></li>
  </ol>
</details>

## 适配要求

想在专注时用计算器，先把它加入白名单。计时期间，点倒计时页左下角的列表图标，选「计算器」即可打开。要增删应用，需等本轮专注结束。

> [!IMPORTANT]
> **先核对「小米设置」的版本。** 模块会同时检查版本名和版本号，任一不符就会跳过加载。首页显示「已连接 LSPosed」只说明模块连上了框架。

| 项目 | 0.3.0 的要求 |
| --- | --- |
| Android | 11 及以上（API 30+） |
| 小米设置 | 版本名 `16.3.260120.00`，版本号 `260120300` |
| LSPosed | 支持 Modern API 101 或更高版本 |
| 作用域 | 小米设置 |

[作用域文件][scope]中指定的包名为 `com.xiaomi.misettings`。

[0.3.0 发行记录][release]列出的构建、Lint 和两项离线界面回归均已通过，发布时尚未完成真机复测。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 安装与升级

用有仓库访问权限的账号登录 GitHub，下载 [MiFocusAllowlist-0.3.0.apk][apk]（约 22 MiB），按下表选择安装方式。

| 当前版本 | 安装方式 | 原有白名单 |
| --- | --- | --- |
| 首次安装 | 直接安装 APK | 在首页勾选应用并保存 |
| 0.2.0 | 签名相同，直接覆盖安装 | 继续使用已保存的白名单 |
| 0.1.0 | 先结束专注，卸载旧测试签名的 APK，再安装新版 | 首次保存前点「导入旧版白名单」，核对后再保存 |

安装完成后，在 LSPosed 中启用「小米专注白名单」，勾选「小米设置」，然后重启设备。打开模块首页，确认出现「已连接 LSPosed」和 API 版本。

从 0.1.0 迁移时，原名单仍保存在「小米设置」的数据目录。首次保存前，专注模式会继续读取这份名单。导入只会勾选当前可用的应用，点「保存白名单」后才会写入 LSPosed Remote Preferences。

<details>
  <summary>核对 APK 的 SHA-256</summary>

在下载目录中打开 PowerShell 7，运行以下命令，将输出与下方的校验值对照。

```powershell
(Get-FileHash -Algorithm SHA256 -LiteralPath .\MiFocusAllowlist-0.3.0.apk).Hash
```

```text
f085fc30c52025ccf31ba3237898118efba86e4e9a246cb8197598b3501256c6
```

</details>

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 首次使用

1. 在首页按应用名或包名搜索。全新安装时，可以只勾选「计算器」，点「保存白名单」，确认提示「已保存 1 个应用」。从旧版迁移时保留已导入的勾选项，核对总数后再保存。
2. 点「打开小米专注模式」，选择最短时长开始计时。
3. 点倒计时页左下角、与相机图标相对的列表图标。在「白名单应用」中点「计算器」或已勾选的其他应用。如果设备已锁屏，先按系统提示解锁。
4. 从应用返回倒计时页，再次打开同一个应用并停留到计时结束，检查系统导航能否恢复。

如果要检查重启后的表现，在专注期间重启设备，等倒计时页重新出现，再检查能否打开同一份白名单。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 常见问题

| 现象 | 检查方法 |
| --- | --- |
| 首页一直显示「等待 LSPosed 连接」 | 检查框架 API、模块启用状态和「小米设置」作用域，确认启用后已重启设备 |
| 已连接，但倒计时页没有列表图标 | 对照[适配要求](#适配要求)核对小米设置的两个版本字段。日志标签为 `MiFocusAllowlist`，版本不符时会记录「跳过小米设置版本」 |
| 搜不到某个应用 | 名单只列出当前用户可从桌面启动的应用，并排除桌面本身、系统设置、相机等。[查看筛选规则][filter] |
| 「打开小米专注模式」不可点 | 检查已选数量旁是否显示「未保存」，先保存改动 |
| 不能修改或导入名单 | 专注期间无法编辑。旧版导入入口只在框架已连接且尚未首次保存时显示，手动勾选前先导入 |

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 从源码构建

准备 JDK 17 和 Android SDK 37。解压 [0.3.0 源码包][source]，进入 `MiFocusAllowlist` 目录，使用随附的 Gradle Wrapper（Gradle 9.7.0）构建调试包。

```sh
./gradlew assembleDebug
```

在 Windows 的 PowerShell 7 中使用 `.\gradlew.bat assembleDebug`。调试包输出到 `build/outputs/apk/debug/`。模块包名为 `io.onefish.mifocus`。

[构建配置][build]使用 Modern API 102 作为编译依赖，运行时由框架提供实现。[模块首页][editor]和[倒计时面板][panel]采用 Kotlin、Jetpack Compose 和 Material 3。[模块声明][module]列出最低和目标框架 API。

## 反馈与致谢

在 [Issues][issues] 反馈时，请写明设备型号、Android 版本、小米设置版本名和版本号、首页显示的 API 版本，以及出现问题的步骤。如需附日志，请只保留与 `MiFocusAllowlist` 相关的片段并移除个人信息。

感谢 LSPosed 与 libxposed 提供模块运行和配置支持。README 采用 [Best-README-Template][template] 的结构。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

[release]: https://github.com/SenyFish/MiFocusAllowlist/releases/tag/v0.3.0
[apk]: https://github.com/SenyFish/MiFocusAllowlist/releases/download/v0.3.0/MiFocusAllowlist-0.3.0.apk
[source]: https://github.com/SenyFish/MiFocusAllowlist/releases/download/v0.3.0/MiFocusAllowlist-0.3.0-source.zip
[issues]: https://github.com/SenyFish/MiFocusAllowlist/issues
[filter]: src/main/java/io/onefish/mifocus/Allowlist.java
[build]: build.gradle
[editor]: src/main/kotlin/io/onefish/mifocus/AllowlistEditor.kt
[panel]: src/main/kotlin/io/onefish/mifocus/FocusUi.kt
[module]: src/main/resources/META-INF/xposed/module.prop
[scope]: src/main/resources/META-INF/xposed/scope.list
[template]: https://github.com/othneildrew/Best-README-Template
