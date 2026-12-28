<a id="readme-top"></a>

<div align="center">
  <a href="https://github.com/SenyFish/MiFocusAllowlist">
    <img src="docs/readme/icon.png" alt="破境应用图标" width="96" height="96">
  </a>
  <h1>破境</h1>
  <p>
    小米专注模式的 LSPosed 模块<br>
    <strong>专注时，直接打开白名单应用。</strong>
  </p>
  <p>
    <a href="https://github.com/Xposed-Modules-Repo/io.github.senyfish.mifocus/releases/tag/18-0.14.3"><img src="docs/readme/stack.svg" alt="破境 APK 0.14.3" height="21"></a>
    <a href="#适配要求"><img src="docs/readme/platform.svg" alt="Android 11 及以上" height="21"></a>
    <a href="#适配要求"><img src="docs/readme/feature.svg" alt="LSPosed Modern API 101 及以上" height="21"></a>
  </p>
  <p>
    <a href="https://github.com/Xposed-Modules-Repo/io.github.senyfish.mifocus/releases/download/18-0.14.3/PoJing-0.14.3.apk"><strong>下载破境 0.14.3（APK） »</strong></a>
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

> [!IMPORTANT]
> **先核对「小米设置」的版本。** 破境会同时检查版本名和版本号，任一不符就会跳过加载。首页的「已连接」仅表示模块已连上 LSPosed。

| 项目 | 要求 |
| --- | --- |
| Android | 11 及以上（API 30+） |
| 小米设置 | 版本名 `16.3.260120.00`，版本号 `260120300` |
| LSPosed | 支持 Modern API 101 或更高版本 |
| [作用域][scope] | 仅勾选「小米设置」（`com.xiaomi.misettings`） |

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 安装与升级

首次安装请从 [LSPosed 仓库][repo] 下载 [破境 0.14.3][apk]。在 LSPosed 中启用「破境」，勾选「小米设置」，然后重启设备。

| 发行渠道 | 包名 | 下载 |
| --- | --- | --- |
| [LSPosed 仓库版 0.14.3][release] | `io.github.senyfish.mifocus` | [PoJing-0.14.3.apk][apk] |
| [本仓库原版 0.3.0][original] | `io.onefish.mifocus` | [MiFocusAllowlist-0.3.0.apk][original-apk] |

**从原版切换到仓库版时，请先在 LSPosed 中停用原版。** 两个版本可以共存，但不能互相覆盖安装，也不共享设置和白名单。切换后请重新授权并选择应用，只启用一个版本。

<details>
  <summary>原版 0.3.0 的安装与迁移说明</summary>

| 当前版本 | 安装方式 | 原有白名单 |
| --- | --- | --- |
| 首次安装 | 直接安装 APK | 在首页勾选应用并保存 |
| 0.2.0 | 签名相同，直接覆盖安装 | 继续使用已保存的白名单 |
| 0.1.0 | 先结束专注，卸载旧测试签名的 APK，再安装原版 0.3.0 | 首次保存前点「导入旧版白名单」，核对后再保存 |

原版 0.3.0 在 LSPosed 中仍显示为「小米专注白名单」。启用原版，勾选「小米设置」，然后重启设备。使用时点「打开小米专注模式」，在倒计时页左下角点列表图标选择应用。

从 0.1.0 迁移时，原名单仍保存在「小米设置」的数据目录。首次保存前，专注模式会继续读取这份名单。导入只会勾选当前可用的应用，点「保存白名单」后才会写入 LSPosed Remote Preferences。

</details>

<details>
  <summary>核对破境 0.14.3 的 SHA-256</summary>

在下载目录中打开 PowerShell 7，运行以下命令，将输出与下方的校验值对照。

```powershell
(Get-FileHash -Algorithm SHA256 -LiteralPath .\PoJing-0.14.3.apk).Hash
```

```text
505ef72b9818bd4e8a972cf61a65a218815c79365ffb7a1add783b62662fa4d9
```

</details>

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 首次使用

1. 打开「破境」，在首页确认「LSP 连接状态」显示「已连接」。澎湃 OS 如提示「获取应用列表」，授权后可查看完整的系统应用和组件。
2. 进入底部的「白名单」，点右上角的搜索按钮，搜索并勾选「计算器」，点「保存」。开始专注后，要等本轮结束才能修改白名单。
3. 从系统设置打开小米专注模式，选择时长并开始计时。也可在破境首页点「重新启动专注模式」，这个按钮需要单独授予 Root 权限，会先停止小米设置进程再打开专注模式设置页。
4. 点倒计时时钟下方的「计算器」图标。快捷入口每行三个，每页最多六个，左右滑动可翻页。设备锁屏时，打开应用仍需先解锁。

在「设置」中可以调整两项默认开启的功能。

- **扩展自定义时长**　点小米专注模式时长列表末尾的「＋」，可新增 1 至 180 分钟的整数时长。关闭后恢复为 20 至 180 分钟。
- **倒计时电话图标**　点左下角的听筒打开默认拨号盘，输入号码后手动拨出。关闭后再次进入倒计时页，听筒图标消失，原有的紧急电话和相机入口保留。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 常见问题

| 现象 | 检查方法 |
| --- | --- |
| 首页显示「未连接」 | 检查框架 API、模块启用状态和「小米设置」作用域，确认启用后已重启设备 |
| 已连接，但倒计时页没有任何应用 | 确认白名单已保存，对照[适配要求](#适配要求)核对小米设置的两个版本字段。版本不符时，`MiFocusAllowlist` 日志会记录「跳过小米设置版本」 |
| 勾选了系统组件，却没有快捷图标 | 倒计时页只显示有桌面启动入口的应用。没有桌面入口的组件可在白名单中查看 |
| 找不到「导入旧版白名单」 | 仓库版独立保存配置，请在「白名单」里重新勾选应用 |

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 从源码构建

本仓库的源码对应**原版 0.3.0**。如需安装破境 0.14.3，请使用 [LSPosed 仓库发行版][release]。

准备 JDK 17 和 Android SDK 37。解压 [0.3.0 源码包][source]，进入 `MiFocusAllowlist` 目录，使用随附的 Gradle Wrapper（Gradle 9.7.0）构建调试包。

```sh
./gradlew assembleDebug
```

在 Windows 的 PowerShell 7 中使用 `.\gradlew.bat assembleDebug`。调试包输出到 `build/outputs/apk/debug/`。模块包名为 `io.onefish.mifocus`。

[构建配置][build]使用 Modern API 102 作为编译依赖，运行时由框架提供实现。[模块首页][editor]和[倒计时面板][panel]采用 Kotlin、Jetpack Compose 和 Material 3。[模块声明][module]列出最低和目标框架 API。

## 反馈与致谢

在 [Issues][issues] 反馈时，请写明模块版本和发行渠道、设备型号、Android 版本、小米设置版本名和版本号、首页显示的 API 版本，以及出现问题的步骤。如需附日志，请只保留与 `MiFocusAllowlist` 相关的片段并移除个人信息。

感谢 LSPosed 与 libxposed 提供模块运行和配置支持。README 采用 [Best-README-Template][template] 的结构。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

[repo]: https://github.com/Xposed-Modules-Repo/io.github.senyfish.mifocus
[release]: https://github.com/Xposed-Modules-Repo/io.github.senyfish.mifocus/releases/tag/18-0.14.3
[apk]: https://github.com/Xposed-Modules-Repo/io.github.senyfish.mifocus/releases/download/18-0.14.3/PoJing-0.14.3.apk
[original]: https://github.com/SenyFish/MiFocusAllowlist/releases/tag/v0.3.0
[original-apk]: https://github.com/SenyFish/MiFocusAllowlist/releases/download/v0.3.0/MiFocusAllowlist-0.3.0.apk
[source]: https://github.com/SenyFish/MiFocusAllowlist/releases/download/v0.3.0/MiFocusAllowlist-0.3.0-source.zip
[issues]: https://github.com/SenyFish/MiFocusAllowlist/issues
[build]: build.gradle
[editor]: src/main/kotlin/io/onefish/mifocus/AllowlistEditor.kt
[panel]: src/main/kotlin/io/onefish/mifocus/FocusUi.kt
[module]: src/main/resources/META-INF/xposed/module.prop
[scope]: src/main/resources/META-INF/xposed/scope.list
[template]: https://github.com/othneildrew/Best-README-Template
