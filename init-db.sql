-- MySQL 建库脚本（表结构由后端启动时自动通过 schema.sql 创建）
CREATE DATABASE IF NOT EXISTS trade_ledger
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- 如修改了 backend/src/main/resources/application-mysql.properties 中的账号密码，
-- 可在此授权（按需取消注释）：
-- CREATE USER IF NOT EXISTS 'root'@'localhost' IDENTIFIED BY 'root';
-- GRANT ALL PRIVILEGES ON trade_ledger.* TO 'root'@'localhost';
-- FLUSH PRIVILEGES;
