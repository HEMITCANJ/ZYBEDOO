# Z-BEDOO

**A TOOL FOR AIBANGOS** — Android 无线调试 ADB 工具，无需 Root 即可连接、管理与调试设备。

📦 下载：[GitHub Releases](https://github.com/HEMITCANJ/ZYBEDOO/releases)（当前版本 **v0.0.2alphaRC**）

## 功能

### 激活查看（KernelSU 风格状态卡）
- 顶部渐变状态卡一眼查看激活情况：**未激活 = 状态 1**（红），**已激活 = 状态 2**（绿）
- 每种激活方式标注对应引擎名称徽标：配对启动 = **ADB**，Shizuku 启动 = **AdbApi**
- 状态卡提供 **配对 / 启动 / 启动指南** 三个按钮，附分步图文教程

### 两种激活方式
1. **通知配对（ADB）** — 点「配对」自动完成全流程：
   - 弹出假配对码校准窗（114514，与真弹窗同布局）记录坐标后立即退出
   - 自动跳转无线调试设置页
   - 通过通知监听自动搜索**配对端口与本机 IP**
   - 端口检测后 30 秒窗口内截取配对码弹窗截图，**ML Kit 离线 OCR** 自动读取配对码（各机型 / 平板通用）
   - 自动执行配对；另支持 mDNS 扫描（`_adb-tls-pairing._tcp.`）、通知栏回复配对码、手动输入
2. **Shizuku 启动（AdbApi）** — 点击即**直接发送 Shizuku API 授权申请**（不依赖包名检测），适配各类 Shizuku 分支；激活后 shell / 应用管理命令自动改经 AdbApi 通道执行

### 双界面风格（工具页一键切换）
- **Miuix 风格**：HyperOS 卡片风格（基于 [miuix](https://github.com/compose-miuix-ui/miuix)）
- **Material 风格**：Material You / Material 3，支持 Android 12+ 动态取色
- 两套风格均为完整实现（连接 / 应用 / 系统 / 工具四页 + 底部导航 + 弹窗），参考 [KernelSU Style UI Kit](https://github.com/chenaizhang/KernelSU-Style-UI-Kit)

### 其他
- **应用管理**：搜索 / 启动 / 强制停止 / 卸载（ADB）
- **系统信息**：Build / 内存 / 存储等实时读取
- **工具**：一键跳转无线调试、自定义 Intent URI 跳转、ADB shell 执行（带控制台输出）
- **通知配对**：发送可回复通知，通知栏直接回复配对码完成配对

## 构建

```bash
bash build_all.sh        # 环境准备（JDK21 + Android SDK 37.2 + Gradle 9.9.3）+ 编译
bash build_all.sh setup  # 仅环境准备
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

技术栈：Kotlin · Jetpack Compose · miuix · Material 3 · ML Kit Text Recognition · Shizuku API · Android libadb（内置）

## License

[MIT](LICENSE)
