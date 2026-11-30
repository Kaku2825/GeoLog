# GeoLog Android (Kotlin + Jetpack Compose + CameraX + Room)

纯原生 Android 户外现场拍摄与结构化记录工具。

## 核心特性
- **横竖屏自动锁定**：进入「拍摄」自动横屏，切换「记录 / 导出 / 配置」自动竖屏。
- **极简拍摄主页**：左上角仅保留悬浮展开箭头（无竖框），支持浮动/固定表单抽屉；右侧垂直快门轨 + 3 标签垂直导航。
- **双轨建记录**：拍一张照片即自动创建一条记录，同时也支持随时无图新建记录并在详情页补关联照片。
- **15 类通用多维表字段**：支持日期时间、地理位置、人员、朝向的「● 实况记录」默认值，不绑定特定行业。
- **零 GMS 依赖**：直接调用 Android 原生 `LocationManager` + 磁力计/加速度计罗盘，国内机型离线可用。
- **多格式导出**：支持 CSV (UTF-8 BOM)、JSON、GeoJSON (EPSG:4326 / QGIS)、KML 与自定义 ZIP 数据包（含 `photos/` 原图）。

## 云端编译 APK（无需安装 Android Studio）
1. 在 GitHub 新建一个仓库（Public 或 Private 均可）。
2. 将本压缩包解压后的全部文件推送到仓库根目录（包含 `.github/workflows/build-apk.yml`）。
3. 打开仓库的 **Actions** 页面，等待约 2–4 分钟自动构建完成。
4. 在构建结果的 **Artifacts** 中下载 `GeoLog-Android-APK`，解压后安装 `app-debug.apk` 即可。
