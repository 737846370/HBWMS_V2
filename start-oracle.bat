@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist "app\HBWMS_V2.jar" (
  echo 未找到 app\HBWMS_V2.jar，请先构建工程或使用完整交付包。
  pause
  exit /b 1
)
echo 请使用 JDK 8。启动后访问 http://localhost:8080
java -jar "app\HBWMS_V2.jar" --spring.profiles.active=oracle
pause
