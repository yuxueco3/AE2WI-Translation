# AE2 Web Integration 中文附属模组

为 **Minecraft 1.7.10 / Forge / GTNH 2.9.0** 提供 AE2 Web Integration 中文界面和物品名称补全，不修改上游模组 JAR。

> **0.1.0 测试版：** 自动化测试通过，尚未完成真实服务器和客户端部署验收。

## 功能

- 服务端加载中文语言资源，可使用管理员词典覆盖。
- 客户端可导出物品、流体最终显示名称，补充 GT、IC2 和脚本改名等词典未覆盖的条目。
- 网页界面支持简体中文，终端和合成计划可按中文、拼音、首字母及注册 ID 搜索。

## 兼容要求

- AE2 `rv3-beta-1095-GTNH`；AE2 Web Integration `2.0.0-forge-1.7.10`。
- 使用整合包已有的 UniMixins `0.3.1`，不要重复安装 Mixin 引导。
- 服务端和用于导出名称的客户端安装本附属；普通玩家不需要安装。

## 服务端安装

1. 将 `ae2wi-chinese-0.1.0.jar` 放入服务器 `mods`，不要使用 `-dev` 或 `-sources` 包。
2. 启动一次生成 `config\ae2wichinese\ae2wichinese.cfg`，按需配置后重启。
3. 内嵌 Kiwi 中文资源会自动加载；检查日志中的 `bundled Kiwi translation` 和 `Installed` 计数。

管理员自定义词典路径相对 `config\ae2wichinese`，也可用绝对路径；它会覆盖内嵌词典中的同键条目：

```text
sources {
    S:externalSources <
     >
    S:clientPack=
}
```

支持标准 `assets\<namespace>\lang`、txloader `load` / `forceload` 和 GregTech 语言配置。附属只解析语言文件，不执行其中的脚本。词典优先级为：管理员词典 > 内嵌 Kiwi > 客户端导出词典 > 模组中文 > 原名称。

## 客户端名称导出

1. 在与服务器模组版本一致、已启用简体中文的 GTNH 2.9.0 客户端安装本附属。
2. 等待 NEI 物品目录加载完成，在聊天栏运行：

   ```text
   /ae2wichinese export
   /ae2wichinese status
   /ae2wichinese cancel
   ```

3. 将 `ae2wichinese-exports\names-zh_CN.json` 复制到服务器 `config\ae2wichinese`，并设置：

   ```text
   sources {
       S:externalSources <
        >
       S:clientPack=names-zh_CN.json
   }
   ```

导出不会读取玩家背包；取消或失败会保留旧文件。若报告存在失败条目，不应视为完整导出。精确名称优先级为：玩家改名 > 客户端最终名称 > 中文词典 > 原名称。两端共有模组版本不一致时，精确名称包会被拒绝；更新模组或汉化后应重新导出。格式详见[名称包说明](docs/name-pack.md)。

## 网页中文与排错

网页会跟随浏览器语言，也可在网页设置中保存语言偏好。默认主题的导航、终端、合成计划、CPU、历史和设置页面已翻译；搜索支持中文、拼音和首字母。第三方主题、自定义服务器文字及无 JavaScript 提示不保证翻译。

网页翻译独立注入，不需要客户端名称导出包。中文物品名称仍依赖服务端词典或可选的客户端名称包。拼音数据由本地内置的 pinyin-pro 提供，不访问外部翻译服务。

服务器可运行 `/ae2wichinese-status` 查看名称命中情况。`evaluated` 是词典求值次数，不代表翻译成功率。若仍显示英文，检查词典加载日志、客户端包版本和导出报告；GT/IC2 缓存、未枚举到的动态变体及历史中已保存的旧字符串可能仍显示英文。

## 构建与更新上游

需要 JDK 21 运行 Gradle、JDK 17 供旧版反编译工具使用、Git，以及 Node.js 运行网页测试。Windows PowerShell 示例：

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot'
$env:JAVA17_HOME='C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot'
.\gradlew.bat '-Porg.gradle.java.installations.fromEnv=JAVA17_HOME' test build --console=plain
```

更换上游时，只需在根目录 [gradle.properties](gradle.properties) 修改两个完整提交 SHA：

```properties
kiwiTranslationCommit=完整的40位提交SHA
ae2wiCommit=完整的40位提交SHA
```

构建会自动解析 AE2WI core 子模块、对应的 Minecraft 1.7.10 官方 release 和 JAR，并检查源码布局、运行 Mixin/WebHandler 冒烟测试及网页翻译测试。没有与 `ae2wiCommit` 精确匹配的官方 release 时会失败，不会以其他版本代替。构建日志和 JAR 元数据会记录实际来源。成品位于 `build\libs`；构建和服务端运行都不会启动或修改现有游戏目录。

推送符合 `vX.Y.Z` 格式的 tag 会触发 [GitHub Actions 发布工作流](.github/workflows/release.yml)：测试通过后按 tag 版本构建，并创建 GitHub Release、附上正式 JAR。示例：`git tag v0.1.0` 后执行 `git push origin v0.1.0`。测试或构建失败时不会发布。

## AI 辅助与许可证

开发过程中使用生成式 AI 辅助需求梳理、实现、测试和文档；设计、审查、验证与发布责任由维护者 `yuxueco3` 承担。AI 使用不代表上游认可，也不改变第三方资源的权利归属。

本项目原创代码采用 MIT 许可证，见 [LICENSE](LICENSE)。内嵌 Kiwi 语言资源的上游 README 声明采用 CC BY-NC-SA 4.0，但仓库根许可证为 MIT，且没有逐文件作者/许可证清单，部分译文来源不明。若再分发包含这些资源的 JAR，应遵守适用的上游条款；商业用途或无法接受授权不确定性时，应先取得权利人许可或移除相关资源。JAR 内包含上游声明与来源信息。pinyin-pro 使用 MIT 许可证；第三方资源仍按各自许可证处理。

## 来源

适配基准为 [AE2 Web Integration commit `26dcc564a5fea85f31cf9fc559fd2217fec29e7a`](https://github.com/kuba6000/AE2-Web-Integration/commit/26dcc564a5fea85f31cf9fc559fd2217fec29e7a)。Kiwi 中文资源固定为 [commit `7b66f5491e2894de731d33261d0fa2d75e44931a`](https://github.com/Kiwi233/Translation-of-GTNH/commit/7b66f5491e2894de731d33261d0fa2d75e44931a)。
