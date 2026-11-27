@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist "app\HBWMS_V2.jar" (
  echo 未找到 app\HBWMS_V2.jar，请先构建工程或使用完整交付包。
  pause
  exit /b 1
)
echo 登录 DEMO：不需要连接 Oracle，重启将重置演示数据。
echo 管理员 admin / Admin@123456
echo 操作员 operator / Operator@123456
echo 只读用户 viewer / Viewer@123456
echo 日志目录：logs/demo
echo 请使用 JDK 8。启动后访问 http://localhost:8080/login
java -jar "app\HBWMS_V2.jar" --spring.profiles.active=demo
pause
