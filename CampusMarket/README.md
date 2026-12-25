# 校园集市（CampusMarket）

《移动应用开发技术》课程项目实战作品，选题 6：**校园集市 / 综合商城**。

一款面向校园的二手闲置交易 Android 应用：支持账号注册登录、商品分类与搜索、发布 / 编辑 / 删除商品（含图片压缩保存）、购物车与数量增减、调用系统通讯录选择收货人、下单结算与订单快照、订单状态管理、订单提醒 Service 通知、联网 JSON 公告以及版权说明。

- **开发者**：杨凡浩
- **学号**：202434075624
- **课程**：移动应用开发技术 · 项目实战
- **版本**：1.0

## 一、开发环境

| 项目 | 版本 / 说明 |
| --- | --- |
| 开发工具 | Android Studio（支持 Android Gradle Plugin 9.3.0 的版本） |
| 开发语言 | Java 17 |
| 构建工具 | Gradle 9.5.0 + Android Gradle Plugin 9.3.0 |
| 编译 SDK | compileSdk 37 |
| 目标 SDK | targetSdk 36 |
| 最低 SDK | minSdk 24（Android 7.0） |
| 数据库 | SQLite 3（SQLiteOpenHelper 封装） |
| 第三方依赖 | androidx.recyclerview:1.0.0、androidx.core:1.10.1、androidx.annotation:1.1.0 |
| 测试设备 | Android 16（API 36.1）Medium Phone 模拟器，1080×2400 |

## 二、编译与运行

### 方式 A：Android Studio 一键运行（推荐）

1. 用 Android Studio 打开本目录（`CampusMarket`）。
2. 等待 Gradle Sync 完成（首次需要联网下载 Gradle 9.5 与 AndroidX 依赖；SDK 路径会自动写入 `local.properties`）。
3. 选择 `app` 配置，点击 **Run**，安装到 API 24 及以上的模拟器或真机。

### 方式 B：命令行构建 APK

需要 JDK 17 及以上，并配置好 Android SDK（设置环境变量 `ANDROID_HOME`，或在工程根目录新建 `local.properties` 写入 `sdk.dir=你的 SDK 路径`）。

```bat
:: Windows
gradlew.bat assembleDebug

:: macOS / Linux
./gradlew assembleDebug
```

构建产物：`app/build/outputs/apk/debug/app-debug.apk`。
提交物中另附 `202434075624_杨凡浩.apk`（与源码同版本的 debug 签名安装包），可直接执行 `adb install 202434075624_杨凡浩.apk` 安装。

> 提示：首次构建需要联网下载依赖，请保持网络畅通。如果解压路径包含中文字符导致 aapt2 报路径错误，请将工程放到纯英文路径下再用 Android Studio 打开。

## 三、演示账号

| 账号 | 密码 | 昵称 | 说明 |
| --- | --- | --- | --- |
| yfh | 123456 | 杨凡浩 | 演示主账号：初始购物车 2 种商品、2 笔订单（1 笔已完成、1 笔待发货） |
| linxm | 123456 | 林小满 | 普通卖家账号 |
| chenym | 123456 | 陈一鸣 | 普通卖家账号 |

也可以在注册页新建账号（密码以 SHA-256 摘要形式保存，不存明文）。
首次安装或清除应用数据后，会自动创建数据库并写入 3 个用户、10 件商品、2 条购物车记录和 2 笔订单的演示数据。

## 四、功能模块说明

| 模块 | 页面 / 组件 | 说明 |
| --- | --- | --- |
| 欢迎与账号 | SplashActivity、LoginActivity、RegisterActivity | 欢迎页 1.2 秒后按 SharedPreferences 会话分流；注册逐项校验并通过 setResult 回传账号；登录支持“记住我”，密码为 SHA-256 摘要；退出登录通过 AlertDialog 确认后清空会话 |
| 商品浏览 | MainActivity | 顶部搜索框 + 6 个分类筛选；RecyclerView 展示 ContentProvider 查询出的真实数据；底部导航：首页 / 购物车 / ＋发布 / 订单 / 我的；注册 ContentObserver 与动态广播接收者，数据变化后自动刷新并显示绿色提示 |
| 商品详情 | ProductDetailActivity | 通过 Intent 传入 product_id 查询单条商品；展示封面、价格、分类、成色、描述、卖家昵称与手机号；非卖家可加入购物车 / 立即购买；卖家本人可编辑、删除（AlertDialog 二次确认） |
| 发布与编辑 | PublishActivity | 表单校验（名称 2-30 字、价格 0-99999、描述 ≤200 字、必须选择封面）；相册选图经 ImageUtil 采样、缩放、JPEG 压缩后保存到 `files/covers`；也可选择内置示例封面；保存成功后 setResult 返回并触发列表刷新 |
| 我的发布 | MyProductsActivity | 只查询当前用户发布的商品，每条可编辑（带 product_id 跳转发布页）或删除（AlertDialog 确认） |
| 购物车 | CartActivity | 展示购物车条目；“－ / ＋”实时修改数量并更新小计与合计；数量为 1 时继续减或点击删除都会弹出移除确认框 |
| 订单结算 | CheckoutActivity | 支持购物车结算与立即购买；点击“从通讯录选择”通过隐式 Intent `ACTION_PICK` 打开系统通讯录，再用 ContentResolver 查询联系人姓名与电话并自动回填；校验收货人、11 位手机号、地址后调用 OrderDao 事务下单 |
| 订单管理 | OrderListActivity、OrderDetailActivity | 订单列表按时间倒序；订单详情展示订单信息与 order_item 商品快照；待发货订单可“确认收货”（状态变为已完成）、“提醒卖家发货”（启动提醒 Service 发通知） |
| 我的与设置 | SettingsActivity | 展示用户资料；订单提醒开关（写入 SharedPreferences，重启后保持）；显示提醒 Service 最近检查时间与待发货订单数；“我发布的商品”入口；退出登录；版权说明入口 |
| 版权说明 | AboutActivity | 展示开发作者姓名、学号、课程、选题、开发环境与版权声明 |
| 数据与机制 | MarketProvider、MarketDBHelper、DAO、Service、Receiver | 自定义 Content Provider 统一读写 5 张表；Provider 每次写操作后 notifyChange + 发送应用内广播；OrderReminderService 检查待发货订单并发送通知；BootReceiver 静态监听开机广播；NetworkUtil 通过 HTTP 获取 JSON 公告并缓存 |

## 五、数据库表结构

| 表名 | 说明 | 主要字段 | 外键 |
| --- | --- | --- | --- |
| user | 用户表 | _id、account(唯一)、password_hash、nickname、phone、created_at | — |
| product | 商品表 | _id、name、price、category、condition、description、cover_path、seller_id、status、created_at | seller_id → user._id |
| cart | 购物车表 | _id、user_id、product_id、quantity | user_id → user._id（级联删除）；product_id → product._id（级联删除）；UNIQUE(user_id, product_id) |
| orders | 订单表 | _id、order_no(唯一)、user_id、receiver、phone、address、total_amount、status、created_at | user_id → user._id |
| order_item | 订单明细（商品快照） | _id、order_id、product_id、product_name、price、quantity、cover_path | order_id → orders._id（级联删除）；product_id 仅作逻辑引用，不设外键，保证商品删除后历史订单仍完整 |

## 六、目录结构

```
CampusMarket/
├── build.gradle                 顶层构建文件
├── settings.gradle              仓库与模块配置
├── gradle.properties            构建属性
├── gradlew / gradlew.bat        Gradle Wrapper 启动脚本
├── gradle/wrapper/              Wrapper 配置与 jar
├── README.md                    本说明
└── app/
    ├── build.gradle             应用模块构建脚本
    ├── proguard-rules.pro       混淆规则（未开启）
    └── src/main/
        ├── AndroidManifest.xml  组件、权限、queries 声明
        ├── java/com/example/campusmarket/
        │   ├── MarketApplication.java     启动时触发建库与初始数据
        │   ├── ui/                        13 个 Activity
        │   ├── adapter/                   Product / Cart / Order / MyProduct 适配器
        │   ├── data/                      MarketDBHelper、model/、dao/
        │   ├── provider/                  MarketContract、MarketProvider
        │   ├── service/                   OrderReminderService
        │   ├── receiver/                  MarketReceiver（动态）、BootReceiver（静态）
        │   └── util/                      SPUtil、PasswordUtil、ImageUtil、NetworkUtil
        └── res/
            ├── layout/                    14 个页面布局 + 5 个列表项/行布局
            ├── drawable/                  圆角卡片、按钮、标签、输入框等 shape 背景
            ├── drawable-nodpi/            10 张内置商品封面 + 应用图标
            └── values/                    colors、strings、themes
```

## 七、权限与组件说明

| 权限 / 配置 | 用途 |
| --- | --- |
| `android.permission.READ_CONTACTS` | 结算页通过 `ACTION_PICK` 读取系统通讯录联系人姓名与电话 |
| `android.permission.POST_NOTIFICATIONS` | Android 13+ 发送订单提醒通知（运行时动态申请） |
| `android.permission.RECEIVE_BOOT_COMPLETED` | 静态广播接收者监听开机广播，恢复订单提醒服务 |
| `android.permission.INTERNET` | 首页通过 HttpURLConnection 获取 JSON 公告 |
| `<queries>` | Android 11+ 包可见性：声明要跳转的系统通讯录与文件选择器 |

- 自定义 Content Provider：authority 为 `com.example.campusmarket.provider`，对外暴露 `content://com.example.campusmarket.provider/products` 等 5 个 URI（已设置 `android:exported="true"`），其他应用可通过 `adb shell content query --uri content://com.example.campusmarket.provider/products` 读取商品数据。
- 服务：`OrderReminderService` 为 Started Service，`startService` 后检查待发货订单并发送通知，执行完自动 `stopSelf()`。
- 广播接收者：`MarketReceiver` 在页面中动态注册，接收 Provider 发出的 `ACTION_DATA_CHANGED` 与 Service 的 `ACTION_REMIND_RESULT`；`BootReceiver` 在清单中静态注册，监听 `BOOT_COMPLETED`。

## 八、常见问题

1. **首次打开不需要手动建库**：`MarketApplication.onCreate()` 会触发 `MarketDBHelper` 建库建表并写入初始数据；想恢复初始数据可清除应用数据或卸载重装。
2. **收不到订单通知**：Android 13+ 请允许通知权限；确认设置页“订单提醒”开关处于打开状态，待发货订单数大于 0 时才会弹出通知。
3. **首页公告显示“网络暂不可用”**：公告接口需要联网（`https://v1.hitokoto.cn/?encode=json&c=d&c=k`）；失败时会展示上次成功缓存的公告或本地提示，不影响其他功能。
4. **图片保存在哪里**：相册选择的封面压缩后保存在应用私有目录 `files/covers/img_*.jpg`，数据库 `cover_path` 字段只保存绝对路径。
