# screenshot/

本地留存的模拟器冒烟截图，**不提交到仓库**（`.gitignore` 里排除了本目录除本 README 外的一切内容）。

## 为什么要有这个目录

冒烟测试的像素检查只能证明「屏幕上有东西被画出来了」，它判不了布局对不对。最典型的一种失败是静默的：`archivePainterOrPlaceholder` 在 XML vector 解析失败时返回 1×1 透明画笔，界面照样「有内容」、检查照样通过，只有人眼看图才能发现纹饰根本没画出来。

而 GitHub Actions 的产物保留期很短——不到三周的 run 下载就会返回 `410 Artifact has expired`。所以每次跑完冒烟测试要尽快把图抓下来。

## 用法

```bash
# 抓当前分支最新一次 run
.github/scripts/fetch-smoke-screenshots.sh

# 抓指定的 run
.github/scripts/fetch-smoke-screenshots.sh 39979857765

# 看本地已保留哪些
.github/scripts/fetch-smoke-screenshots.sh --list
```

**本机已知问题**：脚本内部用 `gh run download` 抓产物，在这台机器的代理下必然超时（16–25 MB 的 zip 八次全 240s 超时），结果只落下几个非 png 文件。可靠的替代是 `curl -L` 打 `https://api.github.com/repos/LiuLPigeon617/labs-archiveassistant-iOS/actions/artifacts/<id>/zip`（配合 `-C -` 断点续传），再用 `python -c "import zipfile; zipfile.ZipFile('x.zip').extractall('out')"` 解压——本机 bash 没有 `unzip`。

Windows 上用 Git bash 执行：

```bash
"C:/Program Files/Git/bin/bash.exe" .github/scripts/fetch-smoke-screenshots.sh
```

## 保留策略

目录按 `screenshot/<runId>-<shortSha>/` 存放，每次下载成功后只保留**最新两次**，更早的自动删除（可用 `--keep N` 改）。

按 run id 数值排序而不是按文件时间：run id 单调递增，等价于「按抓取时间」，而且不依赖复制或检出过程是否保留了时间戳。

每次归档只保留这些文件：`*.png`、`summary.md`、`screenshot-checks.txt`、`crashes.txt`、`app-log-*.txt`、`console-*.log`。xcodebuild 日志不保留——体积大，而且随时能在 run 页面重新看到。

一次冒烟现在是四张图：`01` iPhone 浅色、`02` iPhone 深色、`03` iPad 竖屏（CI 把关的那张）、`04` iPad 横屏尝试。`04` 只报告不把关——iPad 在可多窗口模式下由系统禁止程序改方向（`当前窗口模式不允许以编程方式更改界面方向`），所以它至今都是竖屏，看到它是竖屏并不代表回归。

## 失败时也可以抓

run 失败时产物的价值通常更高，脚本对红色 run 只提示不拒绝。产物真的过期了才会报错，那时候要么重跑工作流，要么把 `--keep` 保留下来的旧归档翻出来看。
