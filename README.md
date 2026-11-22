# 表情坞（StickerBox）

一个完全离线的 Android 本地表情包管理器。界面使用 Jetpack Compose + Material 3，图片只保存在应用私有目录。

## 功能

- **相册导入**：通过系统照片选择器批量导入 JPEG / PNG / GIF，无需申请相册读取权限。
- **动图支持**：GIF 在网格、预览页中均可播放，支持双指缩放和双击还原。
- **分类管理**：新建、重命名、换色、删除分类；删除分类时表情会移到「未分类」，不会被误删。
- **标签管理**：新建、重命名、换色、删除标签；一张表情可以拥有多个标签，标签删除只解除关联。
- **快速查找**：按分类筛选、按标签筛选、只看 GIF、关键词搜索标签/分类。
- **保存到相册**：预览页右上角一键保存，或多选后点「存相册」批量保存，图片写入系统相册的 `Pictures/StickerBox`。
  保存是原样字节复制，GIF 动画帧、PNG 透明通道都不受影响；Android 10+ 走 MediaStore 不需要任何权限。
- **批量操作**：长按表情进入多选，支持全选、批量保存到相册、批量移动分类、批量添加标签、批量永久删除。
- **隐私存储**：
  - 图片复制到 `/data/user/0/com.ouo.stickerbox/files/stickers/`
  - 元数据保存在应用私有 SQLite 数据库
  - `android:allowBackup="false"`，关闭云备份与设备迁移
  - Manifest 不申请相册读取权限，也不申请网络权限
  - 图片默认不会出现在系统相册，只有主动点「存相册」时才复制一份出去
  - Android 8/9 写公共相册需要 `WRITE_EXTERNAL_STORAGE`，已用 `maxSdkVersion="28"` 限定，Android 10+ 不会申请
  - ZIP 导出位置由系统文件选择器决定，应用本身仍不申请存储权限
- **去重导入**：使用 SHA-256 内容哈希跳过重复文件。
- **ZIP 备份与恢复**：一键导出全部图片和分类/标签信息；导入时自动恢复分类、标签及关联关系，重复图片自动跳过。也支持导入只包含 JPEG / PNG / GIF 的普通 ZIP。

## 安装

安装已生成的发行包（构建产物，不纳入 Git）：

```text
StickerBox-1.3.0.apk
```

系统要求：Android 8.0（API 26）及以上。

Release 构建使用本机调试签名证书，适合个人本地安装；如需上架或公开分发，请替换为自己的正式签名。

## 构建

需要 JDK 17 和 Android SDK 35：

```bash
export JAVA_HOME=/path/to/jdk17
./gradlew :app:assembleRelease
```

APK 输出：`app/build/outputs/apk/release/app-release.apk`。

## 技术结构

```text
app/src/main/java/com/ouo/stickerbox/
├── data/          # SQLite + 私有文件导入/删除 + ZIP 备份 + 相册导出
├── ui/            # Compose 页面、ViewModel、状态管理
├── ui/components/ # 卡片、筛选、弹窗、底部操作栏
├── ui/theme/      # 颜色、字体、圆角主题
└── util/          # Coil GIF 加载器、格式化工具
```

- 最低 SDK：26
- 目标 SDK：35
- 数据库：SQLite（带外键约束，分类删除置空、标签关联级联删除）
- 图片加载：Coil + `coil-gif`（API 28+ 使用 ImageDecoder，以下使用 Movie GIF 解码）

## ZIP 备份格式

导出的 ZIP 根目录直接包含所有图片（如 `0001.jpg`、`0002.gif`），并附带一个 `stickerbox-backup.json` 清单文件，用于保存分类、标签和创建时间。图片本身可以直接解压使用；重新导入时，表情坞会读取清单并恢复分类与标签。

导入普通 ZIP 也可以：只要压缩包中包含 JPEG / PNG / GIF，表情坞会逐个识别并导入，忽略 `__MACOSX`、`.DS_Store` 等系统文件。
