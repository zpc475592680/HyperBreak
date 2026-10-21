# HyperBreak

面向 **小米 18 Pro / 18 Pro Max** 的临时 root 工具。

HyperBreak 通过 [CVE-2026-64560](https://github.com/Feng1586/CVE-2026-64560-public)
（`posix-cpu-timers` 非 leader `exec` 的 use-after-free）取得内核态代码执行能力，
关闭 SELinux 后加载 KernelSU 内核模块，从而在不改动任何分区的前提下获得 **临时 root**。

> **本仓库只发布成品与文档，不提供源码。**
> 使用步骤见 **[USERGUIDE.md](USERGUIDE.md)**；问题请到
> [Issues](https://github.com/Higanoneko/HyperBreak/issues) 反馈。

---

## 它解决什么问题

小米 18 系列（HyperOS / Android 17）的官方 BL 解锁通道收紧后，
想在自己的设备上做内核侧调试或使用模块化 root 变得困难。HyperBreak 用一条
**纯软件链路**完成：

1. 泄漏 KASLR slide（不需要 kallsyms）
2. 关闭 SELinux（保持 `initialized`，不是粗暴停用）
3. 通过 kprobe 精确读写目标进程的 `cred`
4. 加载 KernelSU 内核模块（LKM late-load）

全程**不写 bootloader、不写 boot/init_boot、不修改任何分区**，
重启即失效。

---

## 主要特性

| 特性 | 说明 |
|---|---|
| **双管理器后端** | KernelSU-Next 3.4.2（默认）与 SukiSU Ultra v4.2.1+ 任选，各自配套 LKM |
| **只读预检** | 「检查准备」一个字节都不写内核，先告诉你会不会卡住 |
| **内置适配方案** | 覆盖 `OS4.0.4.0–4.0.25.0`（`g1d099fcb35e0`）与 `OS4.0.27.0`（`g284297031c53`），启动时按 `uname -r` 自动匹配 |
| **自定义方案** | 换系统/换内核后可导入自己的 `boot.img`，现场生成适配方案 |
| **两套注入内核** | 默认 `V42`（实测稳定），`V43` 作为可选（加载 LKM 时带 `adb_root`） |
| **快速修复** | 模块已加载时只做用户态修复，几秒完成，不重跑漏洞竞态 |
| **su 入口修复** | 用只读 overlay 补齐系统默认 `su` 搜索路径，重启自动消失 |
| **分层诊断** | 「验证 root」分别报告「越狱是否可用」与「本应用是否已授权」 |

---

## 适用设备

| 项 | 要求 |
|---|---|
| 机型 | 小米 18 Pro / 小米 18 Pro Max（`madrid` / `M154FF`） |
| 内核 | `6.18.21-android17-5-g1d099fcb35e0-abogki540753930-4k`（4.0.6.0–4.0.25.0）<br>`6.18.21-android17-5-g284297031c53-abogki555938958-4k`（4.0.27.0） |
| 系统 | 内置覆盖 HyperOS `OS4.0.4.0`～`4.0.25.0` 与 `OS4.0.27.0`；其他版本用「选择方案」→「导入方案」 |
| root 管理器 | KernelSU-Next **3.4.2**（默认）或 SukiSU Ultra **v4.2.1+** |
| 辅助应用 | [Stellar](https://github.com/roro2239/Stellar)（提供 shell 通道） |

> 18 Pro 与 18 Pro Max 的 `kernel.img` **完全一致**；实测 4.0.4.0（18P）与 4.0.24.0（18PM）
> 的 kernel Image sha256 也相同，所以一个内置方案覆盖 4.0.4.0–4.0.25.0。
>
> 内置方案只对上面这两版内核有效。**内核不匹配时程序直接终止，一行内核代码都不执行。**

---

## 工作原理（简述）

```
零特权 shell
   └─▶ posix-cpu-timers UAF（非 leader exec）
        └─▶ 8KB AF_UNIX frag 整页重占
             └─▶ rb-tree 写原语（零写，安全）
                  └─▶ SELinux permissive（保留 initialized）
                       └─▶ kprobe 任意内核读 → 目标 cred
                            └─▶ 写 cred（fsuid=0 / cap_effective）
                                 └─▶ 加载 KernelSU LKM（late-load）
                                      └─▶ su 可用 + 管理器授权
```

关于 LKM 模板的「通用性」：小米 18 Pro Max 与一加 16 不是同一内核构建
（`init_cred` 相差 `0x60000`），但模板内**没有任何硬编码的内核绝对地址**，
设备差异全部经「vermagic 重打 + 未定义符号注入」处理 —— 这一点在发布前
做了机械验证（双模板符号覆盖 228/228、237/237）。

---

## 安全边界

- **临时 root**：不写分区，重启失效。
- **只适配本机**：内核不匹配立刻终止。
- **已知风险**：本机 `CONFIG_PANIC_ON_OOPS=y` 且 `CONFIG_PANIC_TIMEOUT=-1`，
  写错地址会 panic 且**不自动重启**，需要长按电源键。
- 竞态失败可能表现为延迟崩溃，属正常现象。
- **请勿用于未经授权的设备。**

---

## 开源免费 · 禁止倒卖

- 本项目**开源免费**，**禁止任何形式的倒卖**。
- **赞赏完全自愿，不影响任何功能。**
- 收费、代刷、拉群收费均非本项目行为，请直接举报并到 Issue 反馈。
- 赞赏码在应用内「关于 → 免费声明与赞赏码」。

---

## 致谢

- [一加16提权越狱](https://github.com/xingranya/OnePlus16-Jailbreak) —— 程序框架参照
- [CVE-2026-64560-public](https://github.com/Feng1586/CVE-2026-64560-public) —— 漏洞研究与关键参数
- [KernelSU-Next](https://github.com/KernelSU-Next/KernelSU-Next) —— root 内核模块与管理器（默认后端）
- [SukiSU Ultra](https://github.com/SukiSU-Ultra/SukiSU-Ultra) —— root 内核模块与管理器（可选后端）
- [Stellar](https://github.com/roro2239/Stellar) —— shell 通道

---

## 链接

- 下载：[Releases](https://github.com/Higanoneko/HyperBreak/releases)
- 使用教学：**[USERGUIDE.md](USERGUIDE.md)**
- 问题反馈：[Issues](https://github.com/Higanoneko/HyperBreak/issues)

**本项目仅供本人设备的安全研究与漏洞验证使用。**
