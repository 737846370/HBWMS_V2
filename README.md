# 湖北立库仓储管理系统

当前版本包含登录与密码管理、用户与头像、角色授权、菜单维护、操作审计和系统信息。操作审计位于「系统管理」。

## 启动

- 演示环境运行 `start-demo.bat`。演示账号在登录页提供，演示数据存放在内存中。
- Oracle 环境运行 `start-oracle.bat`。通过 `DB_URL`、`DB_USERNAME` 和 `DB_PASSWORD` 配置数据库连接。
- 默认访问地址为 http://localhost:8080/login。

使用 JDK 8，从根目录运行 `mvnw.cmd clean package`。构建包位于 `wms-web/target/HBWMS_V2.jar`，启动脚本使用 `app/HBWMS_V2.jar`。

Java 业务代码位于 `wms-core`，Web 控制器、模板和静态资源位于 `wms-web`。首次安装的数据库结构见 [Oracle 建表脚本](database/01_schema_oracle11g.sql)。运行配置、菜单接入和升级说明见 [开发使用说明书](docs/开发使用说明书.md)。