# 货物买卖记录系统

基于 **Java 8 + Spring Boot + Spring + MyBatis + MySQL** 后端与 **React** 前端的进销存台账系统，覆盖客户、商品货物、入库明细、销售明细四类业务数据，每个页面均支持**录入、删除、修改、查询、查看、导出、导入**完整操作。数据访问层做了存储抽象，可零代码改动切换为 **Excel 文件存储**。

## 一、功能一览

| 页面 | 录入 | 删除 | 修改 | 查询 | 查看 | 导出 | 导入 | 专属能力 |
| --- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | --- |
| 客户管理 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | 按关键词、性别、客户级别筛选；名称唯一 |
| 商品货物管理 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | 按大类/细类/名称筛选；名称唯一，供单据联动选择 |
| 入库明细 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | 按日期范围、船只、商品筛选；数量×单价自动算金额；金额/结账金额合计 |
| 销售明细 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | 按付款日期、客户、商品、付款状态筛选；付款状态与付款日期联动；金额合计 |

- **导出**：按当前筛选条件导出 `.xlsx`，带中文表头、加粗表头、冻结首行与合适列宽
- **导入**：解析 `.xlsx`，校验必填项、数字与日期格式；文件含 ID 列且 ID 存在时更新原记录，否则新增；逐行反馈成功/失败明细；提供标准导入模板下载
- **联动输入**：入库/销售表单中的「商品名称」、销售表单中的「客户名字」自动从已有档案联想补全
- **分页与合计**：默认每页 20 条；入库、销售显示当前筛选结果的金额合计

## 二、技术栈

| 层 | 技术 | 版本 |
| --- | --- | --- |
| 后端 | Java + Spring Boot（含 Spring MVC / Spring JDBC） | Java 8 / Spring Boot 2.7.18 |
| 持久层 | MyBatis + MyBatis Spring Boot Starter | 3.5.x / 2.3.1 |
| 数据库 | MySQL（驱动 mysql-connector-java） | MySQL 8.x / 8.0.33 |
| 本地免安装 | H2（MySQL 兼容模式） | 2.2.224 |
| Excel 读写 | Apache POI (poi-ooxml) | 5.2.5 |
| 前端 | React + Vite | React 19 / Vite 8 |

## 三、数据表结构

建表脚本：`backend/src/main/resources/db/schema.sql`（MySQL 与 H2 兼容，启动时自动执行 `CREATE TABLE IF NOT EXISTS`）。

1. **customer 客户表**：`id`、`name` 客户名字（唯一）、`contact` 联系方式、`wechat` 微信号、`gender` 性别、`level` 客户级别、`remark` 备注、`created_at`、`updated_at`
2. **goods 商品货物表**：`id`、`category` 商品大类、`sub_category` 商品细类、`name` 商品名称（唯一）、`created_at`、`updated_at`
3. **inbound 入库明细表**：`id`、`biz_date` 日期、`vessel` 所属船只、`goods_name` 商品名称、`quantity` 数量、`unit_price` 单价、`amount` 金额、`settled_amount` 结账金额、`remark` 备注、`created_at`、`updated_at`
4. **sales 销售明细表**：`id`、`customer_name` 客户名字、`goods_name` 商品名称、`quantity` 数量、`document` 单据、`amount` 金额、`paid` 是否付款、`payment_date` 付款日期、`remark` 备注、`created_at`、`updated_at`

## 四、快速启动

### 方式 1：MySQL 数据库（默认）

1. 安装并启动 MySQL 8.x，执行 `init-db.sql` 创建数据库：
   ```sql
   CREATE DATABASE IF NOT EXISTS trade_ledger DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
2. 按你的实际账号密码修改 `backend/src/main/resources/application-mysql.properties`：
   ```properties
   spring.datasource.username=root
   spring.datasource.password=root
   ```
3. 双击根目录 `start.bat` 选择 `[1]`，或分别启动：
   ```bash
   cd backend  && mvn spring-boot:run -Dspring-boot.run.profiles=mysql
   cd frontend && npm install && npm run dev
   ```
4. 浏览器打开 http://localhost:5173

### 方式 2：免安装本地演示（H2 MySQL 兼容模式）

双击 `start.bat` 选择 `[2]`，或：
```bash
cd backend  && mvn spring-boot:run -Dspring-boot.run.profiles=local
cd frontend && npm install && npm run dev
```
数据保存在 `backend/data/trade.mv.db`，重启不丢失；可访问 `http://localhost:8080/h2-console` 查看表数据。

### 方式 3：切换为 Excel 文件存储

双击 `start.bat` 选择 `[3]`，或：
```bash
cd backend  && mvn spring-boot:run -Dspring-boot.run.profiles=excel
cd frontend && npm install && npm run dev
```
此时**不需要任何数据库**，四张表的数据分别以 `customers.xlsx`、`goods.xlsx`、`inbound.xlsx`、`sales.xlsx` 保存在 `backend/data/excel/`，前端与所有 API 行为完全一致。

Linux/macOS 可用 `./start-dev.sh [mysql|local|excel]`。

## 五、如何切换到 Excel（架构说明）

所有业务请求统一走 `RecordStore<T>` 接口（`backend/src/main/java/com/trade/storage/RecordStore.java`）：

- `DbCustomerStore / DbGoodsStore / DbInboundStore / DbSalesStore`：MyBatis + MySQL 实现
- `ExcelRecordStore<T>`：Apache POI 读写本地 xlsx 的通用实现
- `StorageConfig` 通过 `@ConditionalOnProperty(name = "app.storage.type")` 按配置装配对应实现
- `SchemaConfig` 定义四张表的列元数据，**导入导出、模板下载、Excel 存储、前端表单与表格**共用同一份定义

因此以后要从 MySQL 切到 Excel（或反向切回），只需改启动 profile / `app.storage.type`，**无需修改任何业务代码或前端代码**。若将来需要换成其他数据库，也只需新增一组 `RecordStore` 实现。

## 六、API 文档

基础路径 `/api`，统一返回 `{ "success": true/false, "data": ..., "message": ... }`。`{resource}` 取值为 `customers`、`goods`、`inbound`、`sales`。

| 方法与路径 | 说明 |
| --- | --- |
| `GET /api/health` | 健康检查，返回当前存储模式 |
| `GET /api/meta` | 返回四张表的列定义、筛选字段（前端据此渲染） |
| `GET /api/{resource}?page=1&size=20&keyword=...` | 分页筛选查询，支持各页面专属筛选参数 |
| `GET /api/{resource}/{id}` | 查看单条详情 |
| `POST /api/{resource}` | 录入一条记录（JSON） |
| `PUT /api/{resource}/{id}` | 修改指定记录（JSON） |
| `DELETE /api/{resource}/{id}` | 删除指定记录 |
| `GET /api/{resource}/export?...` | 按筛选条件导出 Excel（支持与列表相同的筛选参数） |
| `GET /api/{resource}/template` | 下载导入模板（含示例行，导入前请删除示例行） |
| `POST /api/{resource}/import` | 上传 `.xlsx` 导入，返回 `{inserted, updated, failed, errors}` |

筛选参数：`keyword`、`gender`、`level`、`category`、`subCategory`、`dateFrom`、`dateTo`（`yyyy-MM-dd`）、`vessel`、`goodsName`、`customerName`、`paid`（`true/false/是/否`）。

## 七、目录结构

```
trade-ledger/
├── init-db.sql                 # MySQL 建库脚本
├── start.bat / start-dev.sh    # 一键启动脚本
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/trade/
│       │   ├── common/         # ExcelSchema、ExcelUtil、统一响应
│       │   ├── config/         # SchemaConfig、StorageConfig、CORS、异常处理
│       │   ├── entity/         # Customer、Goods、Inbound、Sales
│       │   ├── mapper/         # MyBatis Mapper 接口
│       │   ├── storage/        # RecordStore 及数据库/Excel 两套实现
│       │   ├── service/        # DataService 统一 CRUD 与导入导出
│       │   └── controller/     # DataController 统一 REST 接口
│       └── resources/
│           ├── mapper/*.xml    # MyBatis SQL
│           ├── db/schema.sql   # 建表脚本
│           └── application*.properties
└── frontend/
    ├── package.json / vite.config.js
    └── src/
        ├── api.js / config.js / App.jsx / styles.css
        └── components/         # ResourcePage（配置驱动通用页）、Modal
```

## 八、常见问题

- **MySQL 连接被拒绝**：检查 MySQL 服务是否启动、账号密码是否与 `application-mysql.properties` 一致；可先选 `[2]` 本地演示模式验证功能。
- **导入后部分行失败**：导入结果窗口会列出具体行号与原因（必填缺失、数字/日期格式错误、名称重复等），修正后重新导入即可。
- **清空演示数据**：本地 H2 模式停止后端后删除 `backend/data/trade.mv.db`；Excel 模式删除 `backend/data/excel/*.xlsx`；MySQL 模式执行 `TRUNCATE TABLE customer;` 等（注意先清明细表）。
- **端口冲突**：后端默认 8080、前端默认 5173，可在 `application.properties` 与 `vite.config.js` 中修改。
