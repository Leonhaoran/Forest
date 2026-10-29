# 习惯森林 Android MVP

面向小米/Redmi 真机验证的原生 Android 项目。当前版本支持：

- 最多创建 3 个习惯；
- 每个习惯对应一棵自绘小树；
- 每天一键浇水一次；
- 种子、萌芽、幼苗、小树、茂盛、开花 6 个阶段；
- 缺水、休眠、复苏、枯萎状态；
- 数据保存在手机本地，无需账号和网络。

## 用 Android Studio 运行

1. 用 Android Studio 打开本目录 `C:\Users\Leon\Desktop\codex_forest`。
2. 等待 Gradle Sync 完成。如果提示选择 SDK，选择已安装的 Android API 33。
3. 小米手机进入“设置 → 我的设备 → 全部参数”，连续点击 OS/MIUI 版本开启开发者选项。
4. 在“更多设置 → 开发者选项”开启“USB 调试”和“USB 安装”。
5. 用数据线连接手机，在手机上允许这台电脑调试。
6. Android Studio 顶部选择手机，点击绿色 Run 按钮。

之后修改 Java 代码，点击 Run 或 Apply Changes 即可把变化增量更新到手机，不需要手动发送 APK。修改 Manifest、SDK 或部分资源配置时，Android Studio 会自动重新构建并安装。

## 状态规则

- 今天浇水：健康；
- 距上次浇水 1 天：缺水；
- 2～3 天：休眠；
- 4 天及以上：枯萎；
- 休眠或枯萎后再次浇水：当天显示复苏。

长按习惯卡片可以删除习惯。
