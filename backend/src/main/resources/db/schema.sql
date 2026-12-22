-- 货物买卖记录系统建表脚本（同时兼容 MySQL 8.x 与 H2 MySQL 兼容模式）
-- MySQL 使用前请先执行：CREATE DATABASE IF NOT EXISTS trade_ledger DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS customer (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL COMMENT '客户名字',
    contact     VARCHAR(100)          COMMENT '联系方式',
    wechat      VARCHAR(100)          COMMENT '微信号',
    gender      VARCHAR(20)           COMMENT '性别',
    level       VARCHAR(50)           COMMENT '客户级别',
    remark      VARCHAR(500)          COMMENT '备注',
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_customer_name UNIQUE (name)
);

CREATE TABLE IF NOT EXISTS goods (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    category     VARCHAR(100) NOT NULL COMMENT '商品大类',
    sub_category VARCHAR(100)          COMMENT '商品细类',
    name         VARCHAR(150) NOT NULL COMMENT '商品名称',
    created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_goods_name UNIQUE (name)
);

CREATE TABLE IF NOT EXISTS inbound (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    biz_date       DATE                  COMMENT '日期',
    vessel         VARCHAR(150)          COMMENT '所属船只',
    goods_name     VARCHAR(150) NOT NULL COMMENT '商品名称',
    quantity       DECIMAL(14,3)         COMMENT '数量',
    unit_price     DECIMAL(14,2)         COMMENT '单价',
    amount         DECIMAL(14,2)         COMMENT '金额',
    settled_amount DECIMAL(14,2)         COMMENT '结账金额',
    remark         VARCHAR(500)          COMMENT '备注',
    created_at     DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sales (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_name VARCHAR(100) NOT NULL COMMENT '客户名字',
    goods_name    VARCHAR(150) NOT NULL COMMENT '商品名称',
    quantity      DECIMAL(14,3)         COMMENT '数量',
    document      VARCHAR(150)          COMMENT '单据',
    amount        DECIMAL(14,2)         COMMENT '金额',
    paid          TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否付款',
    payment_date  DATE                  COMMENT '付款日期',
    remark        VARCHAR(500)          COMMENT '备注',
    created_at    DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME DEFAULT CURRENT_TIMESTAMP
);

