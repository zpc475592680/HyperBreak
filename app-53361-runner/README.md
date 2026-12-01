# 53361 诊断器（最小 App 源码，需在电脑上编译）

给 AAP-AN00 / 6.12.38-gfde 这类“2 秒失败”机型的诊断壳：只做三件事——预检（内核/uhid/enforce）、落盘（run.sh＋profile）、运行并显示 engine 日志。
不含提权魔法，engine 沿用 HyperBreak 2.1.0 包内原版 `cve53361`。

## 源码在哪

`app-53361-runner/` 整套已在 fork 里：`settings.gradle`、`build.gradle`、`app/build.gradle`、
`app/src/main/AndroidManifest.xml`、`app/src/main/java/.../MainActivity.kt`、
`app/src/main/res/layout/activity_main.xml`、`app/src/main/assets/{run.sh（fixed 版）,cve53361.profile（gfde）}`。

## 打包（要一台电脑，二选一）

- Android Studio：打开 `app-53361-runner/` → 等 Gradle 同步完 → Run。需 JDK 17＋AGP 8.5（首次同步要联网下依赖）。
- 命令行：`cd app-53361-runner && gradle :app:assembleDebug`（需本机装 Gradle 8＋＋JDK 17＋Android SDK platform-34/build-tools）。

产物 `app/build/outputs/apk/debug/app-debug.apk`，debug 签名，和 `org.hyperbreak` 不冲突，可共存。

## 在手机上用（给不懂代码的人三步）

1. 先把诊断包 `hb210-gfde-probe.zip` 里的 `cve53361` 拷到 `/data/local/tmp/cve53361` 并 `chmod 755`（用 Stellar 文件功能或 `adb push`；这一步仍要 shell）。
2. 装上这个诊断 App，依次点：`1. 预检` → `2. 落盘` → `3. 运行并显示日志`。
3. 把整屏日志发回分析。重点看 `HB53361_PROFILE=` / `HB53361_ANCHOR=` / `HB53361_RUN tag=selinux-1` 三行。

## 丑话

- 这只是“把手工三条命令装进按钮”，**修不好 gfde 的 safegate 瞬退**：同一 engine 同一 profile，App 里点和 shell 里跑失败原因一样。
- App 自身 uid（非 shell 域）还可能连 `/dev/uhid` 都看不到——若 App 直跑报 `HB53361_ANCHOR=missing` 而 Stellar shell 里 `/dev/uhid` 存在，就实锤是域权限问题，这条结论本身就有用。
- 真修（调 profile/anchor）仍要作者＋真机。debug 包不要当正式 root 工具用。
