@echo off
chcp 65001 >nul
title SSE Chat 启动器

:START_ALL
echo 正在停止已有服务...
taskkill /fi "WINDOWTITLE eq SSE-Chat-Backend*" /t /f >nul 2>&1
taskkill /fi "WINDOWTITLE eq SSE-Chat-Frontend*" /t /f >nul 2>&1
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":8080 " ^| findstr "LISTENING" 2^>nul') do taskkill /pid %%a /t /f >nul 2>&1
timeout /t 1 /nobreak >nul

echo 正在启动后端...
start "SSE-Chat-Backend" cmd /k "chcp 65001 >nul && cd /d %~dp0backend && mvn spring-boot:run -Dspring-boot.run.profiles=local -Dspring-boot.run.jvmArguments=-Dfile.encoding=UTF-8^^-Dstdout.encoding=UTF-8"

echo 正在启动前端...
start "SSE-Chat-Frontend" cmd /k "chcp 65001 >nul && cd /d %~dp0frontend && npm run dev"

:MENU
echo.
echo =============================================
echo   SSE Chat 控制台
echo   后端: http://localhost:8080
echo   前端: http://localhost:5173
echo =============================================
echo   [1] 重启后端
echo   [2] 重启前端
echo   [3] 重启全部
echo   [4] 停止全部并退出
echo =============================================
set /p choice=请输入选项:

if "%choice%"=="1" goto RESTART_BACKEND
if "%choice%"=="2" goto RESTART_FRONTEND
if "%choice%"=="3" goto RESTART_ALL
if "%choice%"=="4" goto STOP_ALL
goto MENU

:RESTART_BACKEND
echo 正在重启后端...
taskkill /fi "WINDOWTITLE eq SSE-Chat-Backend*" /t /f >nul 2>&1
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":8080 " ^| findstr "LISTENING" 2^>nul') do taskkill /pid %%a /t /f >nul 2>&1
timeout /t 2 /nobreak >nul
start "SSE-Chat-Backend" cmd /k "chcp 65001 >nul && cd /d %~dp0backend && mvn spring-boot:run -Dspring-boot.run.profiles=local -Dspring-boot.run.jvmArguments=-Dfile.encoding=UTF-8^^-Dstdout.encoding=UTF-8"
goto MENU

:RESTART_FRONTEND
echo 正在重启前端...
taskkill /fi "WINDOWTITLE eq SSE-Chat-Frontend*" /t /f >nul 2>&1
timeout /t 1 /nobreak >nul
start "SSE-Chat-Frontend" cmd /k "cd /d %~dp0frontend && npm run dev"
goto MENU

:RESTART_ALL
echo 正在重启全部服务...
taskkill /fi "WINDOWTITLE eq SSE-Chat-Backend*" /t /f >nul 2>&1
taskkill /fi "WINDOWTITLE eq SSE-Chat-Frontend*" /t /f >nul 2>&1
timeout /t 2 /nobreak >nul
goto START_ALL

:STOP_ALL
echo 正在停止全部服务...
taskkill /fi "WINDOWTITLE eq SSE-Chat-Backend*" /t /f >nul 2>&1
taskkill /fi "WINDOWTITLE eq SSE-Chat-Frontend*" /t /f >nul 2>&1
echo 已停止。
exit
