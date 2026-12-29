<a id="readme-top"></a>

<div align="center">
  <a href="https://github.com/SenyFish/MiFocusAllowlist">
    <img src="https://raw.githubusercontent.com/SenyFish/MiFocusAllowlist/main/docs/readme/icon.png" alt="破境应用图标" width="96" height="96">
  </a>
  <h1>破境</h1>
  <p>
    小米专注模式的 LSPosed 模块<br>
    <strong>专注时，直接打开白名单应用。</strong>
  </p>
  <p>
    <a href="https://github.com/SenyFish/MiFocusAllowlist/releases/latest"><img src="https://img.shields.io/github/v/release/SenyFish/MiFocusAllowlist?display_name=release&amp;label=APK&amp;labelColor=102435&amp;color=1757B8&amp;style=flat-square" alt="破境最新版" height="21"></a>
    <a href="https://github.com/SenyFish/MiFocusAllowlist/actions/workflows/release.yml"><img src="https://github.com/SenyFish/MiFocusAllowlist/actions/workflows/release.yml/badge.svg?branch=main" alt="构建并发布" height="21"></a>
    <a href="#适配要求"><img src="https://raw.githubusercontent.com/SenyFish/MiFocusAllowlist/main/docs/readme/platform.svg" alt="Android 11 及以上" height="21"></a>
    <a href="#适配要求"><img src="https://raw.githubusercontent.com/SenyFish/MiFocusAllowlist/main/docs/readme/feature.svg" alt="LSPosed Modern API 101 及以上" height="21"></a>
  </p>
  <p>
    <a href="https://github.com/SenyFish/MiFocusAllowlist/releases/latest"><strong>下载最新版 APK »</strong></a>
    <br>
    <a href="#安装与使用">安装使用</a> ·
    <a href="#使用帮助">使用帮助</a> ·
    <a href="https://github.com/SenyFish/MiFocusAllowlist">源码</a> ·
    <a href="https://github.com/SenyFish/MiFocusAllowlist/issues">反馈</a>
  </p>
</div>

<details>
  <summary>目录</summary>
  <ol>
    <li><a href="#适配要求">适配要求</a></li>
    <li><a href="#安装与使用">安装与使用</a></li>
    <li><a href="#功能设置">功能设置</a></li>
    <li><a href="#使用帮助">使用帮助</a></li>
    <li><a href="#从源码构建">从源码构建</a></li>
    <li><a href="#自动发布">自动发布</a></li>
    <li><a href="#反馈与致谢">反馈与致谢</a></li>
  </ol>
</details>

## 适配要求

| 项目 | 要求 |
| --- | --- |
| 系统 | Android 11 及以上，设备须带有小米设置 |
| 小米设置（已验证） | 版本名 `16.3.260120.00`，版本号 `260120300` |
| LSPosed | 支持 Modern API 101 或更高版本 |
| 作用域 | 仅勾选「小米设置」（`com.xiaomi.misettings`） |

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 安装与使用

1. 从 [LSPosed 模块仓库][module-release]或[源码仓库][source-release]的 **Assets** 下载并安装 `PoJing-<版本名>.apk`。同一版本的两个下载入口提供相同的签名安装包，包名为 `io.github.senyfish.mifocus`。
2. 在 LSPosed 中启用「破境」，确认作用域为「小米设置」，然后重启设备。
3. 打开「破境」，在首页确认「LSP 连接状态」显示「已连接」。澎湃 OS 如提示「获取应用列表」，授权后可查看完整的系统应用和组件。
4. 进入底部的「白名单」，点右上角的搜索按钮，按应用名或包名搜索。第一次可以勾选「计算器」，再点「保存」。开始专注后，要等本轮结束才能修改白名单。
5. 打开小米专注模式，选择时长并开始计时。点倒计时时钟下方的「计算器」图标即可打开应用。快捷入口每行三个，每页最多六个，左右滑动可翻页。设备锁屏时仍需先解锁。

<details>
  <summary>核对安装包的 SHA-256</summary>

在下载目录中打开 PowerShell 7，运行下列命令。找到对应文件，将 `Hash` 与同一版本发布页中的 SHA-256 对照，字母大小写不影响结果。

```powershell
Get-ChildItem -File -Filter 'PoJing-*.apk' | Get-FileHash -Algorithm SHA256 | Format-List Path, Hash
```

</details>

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 功能设置

- **扩展自定义时长**　默认开启。在小米专注模式的时长列表末尾点「＋」，可以添加 1 至 180 分钟的整数时长。关闭后恢复为 20 至 180 分钟。
- **倒计时电话图标**　默认开启。点左下角的听筒打开系统默认拨号盘，输入号码后手动拨出。关闭后再次进入倒计时页，听筒图标消失。如需继续使用电话应用，可将其加入白名单。原有的紧急电话和相机入口保留。
- **主题**　默认跟随系统，也可固定为浅色或深色。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 使用帮助

**勾选了应用，为什么没有快捷图标？**

倒计时页只显示有桌面启动入口的应用。没有桌面入口的系统组件可以列在白名单中，但不会生成快捷图标。系统保留条目、当前用户未安装的预装包和 APEX 模块仅供查看。

**怎么查找或移除应用？**

点「筛选」可按用户应用、系统应用和名称顺序筛选或排序。「全部」和「已选」分别保留滚动位置。在「已选」中取消勾选后，该行会留到下次保存，方便核对。暂时无法启动的应用也可以手动移除。

**首页的「重新启动专注模式」有什么作用？**

这个按钮需要单独授予 Root 权限。破境会先停止当前用户的小米设置进程，再打开专注模式设置页。也可以直接从系统设置进入专注模式。

**模块未生效时怎么检查？**

首页的「已连接」仅表示破境已连上 LSPosed。确认已保存白名单，再核对[适配要求](#适配要求)中的框架 API 和作用域。在 LSPosed 日志中搜索 `MiFocusAllowlist`。「小米设置版本未经验证」是兼容性提醒。加载成功时会记录「已加载小米设置」，失败时请查看「无法安装专注模式扩展」后的异常信息。

**白名单保存在哪里？**

应用列表用于在设备上选择白名单。白名单和功能开关通过 LSPosed Remote Preferences 保存在本机。模块 APK 未申请联网权限。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 从源码构建

下载 [main 分支源码][source]，或在[源码仓库的发布页][source-release]下载对应版本的 **Source code**。准备好 JDK 21、Android SDK Platform 37.0 和 Build Tools 37.0.0，在项目根目录运行自带的 Gradle 9.7.0。指定 `-PlsposedRepo=true` 构建与发行版相同包名的 APK。

```sh
./gradlew -PlsposedRepo=true testDebugUnitTest assembleRelease lintRelease
```

在 Windows 的 PowerShell 7 中，将 `./gradlew` 换成 `.\gradlew.bat`。未签名的安装包位于 `build/lsposed/outputs/apk/release/`，签名前可在同目录的 `output-metadata.json` 中核对包名、版本名和版本号。

[构建配置][build]使用 Modern API 102 作为编译依赖，运行时由框架提供实现。模块界面与倒计时组件使用 Kotlin、Jetpack Compose 和 Material 3。Release 构建启用 R8 和资源压缩，[混淆规则][rules]保留了 [LSPosed 模块入口][entry]。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

<!-- source-only -->
## 自动发布

每次推送到 `main`，[GitHub Actions][actions] 都会运行单元测试、构建 Release APK 并执行 Lint。通过后，发布任务核对包名和 LSPosed 入口，签名并验证证书及 APK 对齐方式，再将 APK 和同名的 `.sha256` 文件发布到[源码仓库][source-release]。

发布成功后，[同步工作流][sync] 按本次标签下载已签名的 APK 和校验文件，复核版本、包名、签名和模块入口。它将原文件和发布说明同步到 [LSPosed 模块仓库][module-release]，并对比两边的文件摘要。手动发布的正式版也会触发同步，须使用相同的标签和文件命名规则。草稿和预发布版不会同步。

- **版本**　以最后一次手动发布的 `18-0.14.3` 为基准，版本号和补丁号分别加上工作流运行编号 `N`。首次运行生成 `19-0.14.4`，标签格式为 `<版本号>-<版本名>`。失败后重跑沿用原编号，已发布的版本不会被覆盖。
- **复现版本**　从发布页打开「构建记录」，将运行编号作为 `-PreleaseNumber=N` 传给 Gradle。不传时使用基准版本。未指定 `-PlsposedRepo=true` 的本地构建保留原包名 `io.onefish.mifocus` 和原版本，不能覆盖安装仓库版。
- **签名**　签名步骤使用 `APK_KEYSTORE_BASE64` 和 `APK_KEYSTORE_PASSWORD`，分别保存经过 Base64 编码的单密钥 PKCS#12 文件和密钥库、私钥共用的密码。签名证书须与已发布的仓库版一致。
- **模块说明**　同步最新正式版时，工作流会从对应标签的 README 提取使用说明，更新模块仓库的下载入口和源码链接。内容相同时不提交，补发旧版时保留新版说明。
- **跨仓库授权**　在源码仓库的 Actions Secrets 中设置 `LSPOSED_REPO_TOKEN`，授予发布到 `Xposed-Modules-Repo/io.github.senyfish.mifocus` 的权限。只有写入模块仓库的步骤使用该凭据。
- **补发**　如果源码已发布而同步失败，在 Actions 中重跑失败的作业，或手动运行[同步工作流][sync]并输入完整标签（例如 `20-0.14.5`）。补发沿用原 APK 和版本号。已有文件摘要不一致时任务会报错，不会覆盖文件。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

<!-- /source-only -->
## 反馈与致谢

在 [Issues][issues] 反馈时，请写明设备型号、Android 版本、小米设置版本名和版本号、首页显示的 API 版本，以及复现步骤。如需附日志，请只保留与 `MiFocusAllowlist` 相关的片段并移除个人信息。

感谢 LSPosed 与 libxposed 提供模块运行和配置支持。README 采用 [Best-README-Template][template] 的结构。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

[module-release]: https://github.com/Xposed-Modules-Repo/io.github.senyfish.mifocus/releases/latest
[source-release]: https://github.com/SenyFish/MiFocusAllowlist/releases/latest
[source]: https://github.com/SenyFish/MiFocusAllowlist/archive/refs/heads/main.zip
[actions]: https://github.com/SenyFish/MiFocusAllowlist/actions/workflows/release.yml
[sync]: https://github.com/SenyFish/MiFocusAllowlist/actions/workflows/sync-lsposed.yml
[build]: build.gradle
[rules]: proguard-rules.pro
[entry]: src/main/resources/META-INF/xposed/java_init.list
[issues]: https://github.com/SenyFish/MiFocusAllowlist/issues
[template]: https://github.com/othneildrew/Best-README-Template
