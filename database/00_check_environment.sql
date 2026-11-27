-- 用 HBWMS 用户执行。表由程序首次启动创建，也可以手工执行 01_schema_oracle11g.sql。
SELECT USER FROM DUAL;
SELECT banner FROM v$version;
SELECT privilege FROM user_sys_privs WHERE privilege IN ('CREATE SESSION','CREATE TABLE');
SELECT tablespace_name, bytes, max_bytes FROM user_ts_quotas;
SELECT table_name FROM user_tables WHERE table_name LIKE 'HBW2_%' ORDER BY table_name;
-- 若 CREATE TABLE 或表空间额度不足，请由 DBA 按本地表空间授权。
-- 不包含删除表、清库或创建用户操作；不要把 Oracle 数据库账户当成网页登录账户。
