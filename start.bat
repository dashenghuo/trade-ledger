@echo off
chcp 65001 >nul
echo ============================================
echo   货物买卖记录系统  Spring Boot + MyBatis + React
echo ============================================
echo   [1] MySQL 数据库（默认，需先创建 trade_ledger 库）
echo   [2] 本地演示模式（H2 MySQL 兼容，免安装）
echo   [3] Excel 文件存储（免安装，数据存 backend/data/excel）
echo ============================================
set /p MODE=请选择 [1/2/3]，直接回车默认 1：
if "%MODE%"=="2" goto LOCAL
if "%MODE%"=="3" goto EXCEL
goto MYSQL

:MYSQL
set PROFILE=mysql
goto RUN

:LOCAL
set PROFILE=local
goto RUN

:EXCEL
set PROFILE=excel
goto RUN

:RUN
start "trade-backend" cmd /c "cd /d "%~dp0backend" && mvn spring-boot:run -Dspring-boot.run.profiles=%PROFILE%"
echo 后端启动中，等待端口 8080 ...
timeout /t 25 /nobreak >nul
start "trade-frontend" cmd /c "cd /d "%~dp0frontend" && npm install && npm run dev"
echo.
echo 前端地址：http://localhost:5173
echo 后端地址：http://localhost:8080/api/health
echo 关闭弹出的两个窗口即可停止服务。
echo.
pause
