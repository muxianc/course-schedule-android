# 启动图标

方案：P5 · 浅灰蓝底 + 书签。浅灰蓝底上一张倾斜 -5° 的亮蓝课程卡，白色课程名、亮黄标签，
顶上垂下一条珊瑚色书签，右下角一点亮黄星光。颜色全部取自 App 主题：

| 颜色 | 用在哪 | 出处 |
| --- | --- | --- |
| `#F3F4F8` 浅灰蓝底 | 背景 | `Theme.kt` 浅色 background |
| `#2F5BFF` 亮蓝 | 课程卡、卡片阴影（16%） | `Theme.kt` primary |
| `#FFC83D` 亮黄 | 标签 | `Theme.kt` tertiaryContainer |
| `#FFC83D` 亮黄 | 星光 | 小组件 |
| `#E0876A` 珊瑚 | 书签 | `CourseColors.darkMarkers[0]` |

| 文件 | 用途 |
| --- | --- |
| `ic_launcher_full.svg` | 108dp 完整画布（背景 + 前景），外圈 18dp 只在桌面视差动画时露出 |
| `ic_launcher_visible.svg` | 桌面上实际能看到的中间 72dp |
| `ic_launcher_monochrome.svg` | 主题图标单色层，系统着色，这里用深色示意 |
| `play-store-512.png` | 应用商店上传用，不带圆角 |

App 实际用的是 `app/src/main/res/drawable/ic_launcher_{background,foreground,monochrome}.xml`
和 `mipmap-anydpi-v26/ic_launcher*.xml`。应用最低支持 Android 8.0（API 26），可直接使用自适应图标。
