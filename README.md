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
    <a href="https://github.com/SenyFish/MiFocusAllowlist/releases/tag/18-0.14.3"><img src="https://raw.githubusercontent.com/SenyFish/MiFocusAllowlist/main/docs/readme/stack.svg" alt="破境 APK 0.14.3" height="21"></a>
    <a href="#适配要求"><img src="https://raw.githubusercontent.com/SenyFish/MiFocusAllowlist/main/docs/readme/platform.svg" alt="Android 11 及以上" height="21"></a>
    <a href="#适配要求"><img src="https://raw.githubusercontent.com/SenyFish/MiFocusAllowlist/main/docs/readme/feature.svg" alt="LSPosed Modern API 101 及以上" height="21"></a>
  </p>
  <p>
    <a href="https://github.com/Xposed-Modules-Repo/io.github.senyfish.mifocus/releases/download/18-0.14.3/PoJing-0.14.3.apk"><strong>下载破境 0.14.3（APK） »</strong></a>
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
    <li><a href="#反馈与致谢">反馈与致谢</a></li>
  </ol>
</details>

## 适配要求

**先核对「小米设置」的版本。** 破境会同时检查版本名和版本号，任一不符就会跳过加载。首页的「已连接」仅表示模块已连上 LSPosed。

| 项目 | 要求 |
| --- | --- |
| 系统 | Android 11 及以上，设备须带有下述版本的小米设置 |
| 小米设置 | 版本名 `16.3.260120.00`，版本号 `260120300` |
| LSPosed | 支持 Modern API 101 或更高版本 |
| 作用域 | 仅勾选「小米设置」（`com.xiaomi.misettings`） |

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 安装与使用

1. 从 [LSPosed 模块仓库][module-release] 或 [源码仓库][source-release] 下载并安装 `PoJing-0.14.3.apk`。两处提供同一个签名安装包，包名为 `io.github.senyfish.mifocus`。
2. 在 LSPosed 中启用「破境」，确认作用域为「小米设置」，然后重启设备。
3. 打开「破境」，在首页确认「LSP 连接状态」显示「已连接」。澎湃 OS 如提示「获取应用列表」，授权后可查看完整的系统应用和组件。
4. 进入底部的「白名单」，点右上角的搜索按钮，按应用名或包名搜索。第一次可以勾选「计算器」，再点「保存」。开始专注后，要等本轮结束才能修改白名单。
5. 打开小米专注模式，选择时长并开始计时。点倒计时时钟下方的「计算器」图标即可打开应用。快捷入口每行三个，每页最多六个，左右滑动可翻页。设备锁屏时仍需先解锁。

<details>
  <summary>核对安装包的 SHA-256</summary>

在下载目录中打开 PowerShell 7，运行以下命令，将输出与下方的校验值对照。

```powershell
(Get-FileHash -Algorithm SHA256 -LiteralPath .\PoJing-0.14.3.apk).Hash
```

```text
505ef72b9818bd4e8a972cf61a65a218815c79365ffb7a1add783b62662fa4d9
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

确认已保存白名单，再核对[适配要求](#适配要求)里的两个版本字段、框架 API 和作用域。日志标签为 `MiFocusAllowlist`，版本不符时会记录「跳过小米设置版本」。

**白名单保存在哪里？**

应用列表用于在设备上选择白名单。白名单和功能开关通过 LSPosed Remote Preferences 保存在本机。模块 APK 未申请联网权限。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 从源码构建

下载 [0.14.3 源码][source]，在项目根目录使用 JDK 21、Android SDK 37 和项目自带的 Gradle 9.7.0。构建与发行版相同包名的 APK 时，需指定 `-PlsposedRepo=true`。

```sh
./gradlew -PlsposedRepo=true testDebugUnitTest assembleRelease lintRelease
```

在 Windows 的 PowerShell 7 中，将 `./gradlew` 换成 `.\gradlew.bat`。未签名的安装包位于 `build/lsposed/outputs/apk/release/`，签名前可在同目录的 `output-metadata.json` 中核对包名、版本名和版本号。

[构建配置][build]使用 Modern API 102 作为编译依赖，运行时由框架提供实现。模块界面与倒计时组件使用 Kotlin、Jetpack Compose 和 Material 3。Release 构建启用 R8 和资源压缩，[混淆规则][rules]保留了 [LSPosed 模块入口][entry]。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

## 反馈与致谢

在 [Issues][issues] 反馈时，请写明设备型号、Android 版本、小米设置版本名和版本号、首页显示的 API 版本，以及复现步骤。如需附日志，请只保留与 `MiFocusAllowlist` 相关的片段并移除个人信息。

感谢 LSPosed 与 libxposed 提供模块运行和配置支持。README 采用 [Best-README-Template][template] 的结构。

<p align="right"><a href="#readme-top">返回顶部 ↑</a></p>

[module-release]: https://github.com/Xposed-Modules-Repo/io.github.senyfish.mifocus/releases/tag/18-0.14.3
[source-release]: https://github.com/SenyFish/MiFocusAllowlist/releases/tag/18-0.14.3
[source]: https://github.com/SenyFish/MiFocusAllowlist/archive/refs/tags/18-0.14.3.zip
[build]: https://github.com/SenyFish/MiFocusAllowlist/blob/18-0.14.3/build.gradle
[rules]: https://github.com/SenyFish/MiFocusAllowlist/blob/18-0.14.3/proguard-rules.pro
[entry]: https://github.com/SenyFish/MiFocusAllowlist/blob/18-0.14.3/src/main/resources/META-INF/xposed/java_init.list
[issues]: https://github.com/SenyFish/MiFocusAllowlist/issues
[template]: https://github.com/othneildrew/Best-README-Template
