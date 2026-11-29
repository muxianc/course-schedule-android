# 课程表 Android

原生 Android 课程表。可查看今日课程和每周课表，手动编辑课程与学期，或登录成都理工大学教务系统同步课表、成绩和考试安排。支持上课提醒、四种桌面小组件，以及两种界面风格和深浅色模式。

## 安装包

[下载 Android 1.0.0 APK（精简版）](https://github.com/muxianc/course-schedule-android/releases/download/v1.0.0/course-schedule-android-1.0.0.apk)

支持 Android 8.0（API 26）及以上。安装包使用调试签名，覆盖安装已有版本需要相同的签名。


## 构建

需要 JDK 17 和 Android SDK Platform 36。用 Android Studio 打开 `course-schedule-native`，或在终端进入该目录运行 Gradle Wrapper。应用最低支持 Android 8.0（API 26）。

### Windows PowerShell

```powershell
cd course-schedule-native
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

### macOS 或 Linux

```sh
cd course-schedule-native
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

发布构建可用 `:app:assembleRelease` 生成，产物位于 `course-schedule-native/app/build/outputs/apk/release/`。自行分发时需要给安装包签名。

项目使用 Kotlin、Jetpack Compose、Room、DataStore 和 WorkManager。更多信息见[项目架构](course-schedule-native/ARCHITECTURE.md)和[内置字体许可](course-schedule-native/design/fonts/README.md)。
