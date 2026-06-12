<p align="center">
  <img src="src/main/resources/icons/yaozhi.svg" width="80" height="80" alt="YaoZhi Code Logo">
</p>

<h1 align="center">🚀 YaoZhi Code</h1>

<p align="center">
  <b>JetBrains IDE 智能 AI 编程助手插件</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-0.1.60--223-blue" alt="版本">
  <img src="https://img.shields.io/badge/platform-JetBrains%20IDE-orange" alt="平台">
  <img src="https://img.shields.io/badge/language-Kotlin%202.1-purple" alt="语言">
  <img src="https://img.shields.io/badge/license-Apache%202.0-green" alt="许可证">
  <img src="https://img.shields.io/badge/author-Cherish--RSran-red" alt="作者">
</p>

<p align="center">
  <a href="#-核心功能">核心功能</a> •
  <a href="#-快速开始">快速开始</a> •
  <a href="#-安装">安装</a> •
  <a href="#-支持的模型">支持的模型</a> •
  <a href="#-项目结构">项目结构</a> •
  <a href="#-构建打包">构建打包</a> •
  <a href="#-文档">文档</a> •
  <a href="#-许可证">许可证</a>
</p>

---

## ✨ 核心功能

<table>
  <tr>
    <td width="50%">
      <h3>💬 AI 智能对话</h3>
      <ul>
        <li>⚡ <b>流式输出</b> — 逐字实时展现在对话窗口</li>
        <li>🎨 <b>代码块高亮</b> — 自动识别语言并标注</li>
        <li>📋 <b>一键复制</b> — 代码块/整条消息快速复制</li>
        <li>📥 <b>插入编辑器</b> — 代码直接插入到光标位置，<b>自动匹配缩进</b></li>
        <li>🔄 <b>重新生成</b> — 换一种风格回答</li>
      </ul>
    </td>
    <td width="50%">
      <h3>🔍 右键智能菜单</h3>
      <ul>
        <li>📖 <b>解释代码</b> — 详细分析功能逻辑</li>
        <li>📝 <b>生成注释</b> — 自动添加行内注释</li>
        <li>🐛 <b>查找 Bug</b> — 分析潜在问题和风险</li>
        <li>🧪 <b>生成测试</b> — 自动生成单元测试</li>
        <li>⚡ <b>优化代码</b> — 改进质量和性能</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td>
      <h3>🔀 多模型自由切换</h3>
      <ul>
        <li>🔵 <b>OpenAI</b> — GPT-4o / GPT-4 / 兼容 API</li>
        <li>🟣 <b>Anthropic</b> — Claude Opus 4 / Sonnet 4 / Haiku</li>
        <li>🟢 <b>DeepSeek</b> — 内置默认，注册送额度</li>
        <li>🟡 <b>自定义</b> — 任何兼容 API 端点</li>
      </ul>
    </td>
    <td>
      <h3>🛠 更多特性</h3>
      <ul>
        <li>📝 <b>自定义系统提示词</b> — 定义 AI 行为风格</li>
        <li>💬 <b>常用语快捷输入</b> — 可编辑的短语列表</li>
        <li>📥 <b>Markdown 导出</b> — 对话保存为 MD 文件</li>
        <li>📋 <b>历史会话</b> — 自动保存，随时切换</li>
        <li>🎨 <b>IDE 背景色跟随</b> — 完美融入编辑器</li>
      </ul>
    </td>
  </tr>
</table>

---

## 🚀 快速开始

### 1️⃣ 安装插件

```
File → Settings → Plugins → ⚙ → Install Plugin from Disk...
→ 选择 yaozhi-code-0.1.60-223.zip → 重启 IDE
```

### 2️⃣ 配置 API Key

```
File → Settings → yaozhi-code
→ 添加模型 → 填写 API Key → 测试连接 → 设为默认
```

> 💡 **推荐**: [DeepSeek](https://platform.deepseek.com) 注册即送额度，国内访问快！

### 3️⃣ 开始使用

- **对话**: 点击右侧边栏 <b>`yaozhi-code Chat`</b>
- **右键**: 选中代码 → 右键 → <b>`yaozhi-code AI`</b>

---

## 📦 安装

| 方式 | 步骤 |
|------|------|
| **磁盘安装** | `Settings → Plugins → ⚙ → Install Plugin from Disk → 选择 zip` |
| **开发运行** | `./gradlew runIde` |

**兼容 IDE**: IntelliJ IDEA 2022.3+ / PyCharm 2022.3+ / WebStorm 2022.3+ / 其他 JetBrains IDE

---

## 🔧 支持的模型

| 提供商 | 模型示例 | API 地址 |
|--------|---------|----------|
| **OpenAI** | gpt-4o, gpt-4, gpt-3.5-turbo | `https://api.openai.com` |
| **Anthropic** | claude-sonnet-4-20250514 | `https://api.anthropic.com` |
| **DeepSeek** | deepseek-chat | `https://api.deepseek.com` |
| **Ollama** | llama3, codellama | `http://localhost:11434` |
| **vLLM / LM Studio** | 任意 | 自定义地址 |

---

## 📁 项目结构

```
yaozhi-code/
├── build.gradle.kts              # Gradle 构建
├── settings.gradle.kts
├── gradlew / gradlew.bat         # Gradle Wrapper
├── logo.png                      # 插件图标
├── README.md                     # 本文件
├── 使用说明.md                    # 用户手册
├── 开发文档.md                    # 开发者文档
└── src/main/
    ├── kotlin/com/hypercode/
    │   ├── HyperCodePlugin.kt          # 插件入口
    │   ├── api/                        # AI API 抽象层
    │   │   ├── AIProvider.kt           # 接口定义
    │   │   ├── OpenAIProvider.kt       # OpenAI 实现
    │   │   ├── AnthropicProvider.kt    # Anthropic 实现
    │   │   ├── ProviderFactory.kt      # 工厂 + 连接测试
    │   │   └── AIException.kt          # 异常类型
    │   ├── chat/                       # 对话系统
    │   │   ├── ChatWebView.kt          # JCEF 浏览器 + HTML/JS UI
    │   │   ├── ChatService.kt          # 对话逻辑 + 会话管理
    │   │   └── ChatToolWindowFactory.kt
    │   ├── settings/                   # 设置面板
    │   │   ├── SettingsState.kt        # 持久化状态
    │   │   ├── SettingsConfigurable.kt # UI 表单
    │   │   └── ChatModelConfig.kt      # 模型配置
    │   └── actions/                    # 右键菜单
    │       ├── BaseCodeAction.kt       # 基类
    │       ├── ExplainCodeAction.kt
    │       ├── GenerateCommentAction.kt
    │       ├── FindBugsAction.kt
    │       ├── GenerateTestAction.kt
    │       └── OptimizeCodeAction.kt
    └── resources/
        ├── META-INF/
        │   ├── plugin.xml              # 插件配置
        │   └── pluginIcon.png          # 插件 Logo
        └── icons/
            └── yaozhi.svg              # 工具窗口图标
```

---

## 🔨 构建打包

### 环境要求

- **JDK 17+**
- 网络（首次需下载 Gradle 依赖）

### 编译

```bash
cd yaozhi-code/
./gradlew compileKotlin
```

### 打包

```bash
./gradlew clean buildPlugin
```

**输出**: `build/distributions/yaozhi-code-0.1.60-223.zip`

### 调试运行

```bash
./gradlew runIde
```

---

## 📖 文档

| 文档 | 内容 |
|------|------|
| [使用说明.md](./使用说明.md) | 用户手册：安装、配置、功能详解、常见问题 |
| [开发文档.md](./开发文档.md) | 技术文档：架构、扩展指南、构建说明 |

---

## 🛠 技术栈

| 技术 | 版本 | 用途 |
|------|------|------|
| Kotlin | 2.1.0 | 主语言 |
| IntelliJ Platform SDK | IC-2022.3 | IDE 扩展 |
| OkHttp | 4.12.0 | HTTP 通信 |
| kotlinx-serialization-json | 1.7.3 | JSON |
| JCEF | 平台内置 | 聊天 UI 浏览器 |

---

## 👤 作者

<table>
  <tr>
    <td><b>名称</b></td><td>Cherish-RSran</td>
  </tr>
  <tr>
    <td><b>博客</b></td><td><a href="https://rsran.blog.csdn.net">rsran.blog.csdn.net</a></td>
  </tr>
  <tr>
    <td><b>版本</b></td><td>0.1.60-223</td>
  </tr>
</table>

---

## 📄 许可证

本项目基于 [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0) 开源。

---

<p align="center">
  Made with ❤️ by Cherish-RSran
</p>
