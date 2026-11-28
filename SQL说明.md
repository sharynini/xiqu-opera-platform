# SQL 脚本说明

项目只有 **一个** 数据库脚本：[xiqu.sql](xiqu.sql)，位于项目根目录（与 `xiqu-backend`、`xiqu-frontend` 同级）。

## 一、脚本内容

`xiqu.sql` 是一个**幂等**的完整初始化脚本，可重复执行：

| 部分 | 内容 |
|---|---|
| 建库 | `CREATE DATABASE IF NOT EXISTS xiqu_db`（不再使用 `DROP DATABASE`，避免误删数据） |
| 表结构 | 10 张表全部 `CREATE TABLE IF NOT EXISTS`，索引内联在建表语句中：`user`、`user_interest`、`opera`、`recommend_feedback`、`post`、`comment`、`user_favorite`、`ai_chat_log`、`user_like`、`admin_audit_log` |
| 补索引 | 存储过程检查 `information_schema`，为**已存在的旧表**补齐缺失索引（含 `opera(category)`、`opera(view_count)`、`post(status, created_at)`、`comment(post_id, status)`、`recommend_feedback(user_id, feedback_type)`、`ai_chat_log(created_at)`） |
| 演示数据 | SQL 脚本含 20 部经典剧目、2 个演示用户（shary / admin）、5 篇帖子、3 条评论；应用启动时再从 seed 导入 60 部剧目，合计 80 部。**仅在对应表为空时插入**，重复执行不会产生重复数据 |

## 二、执行方式

### 本地 / 已有数据库

```bash
mysql -u root -p < xiqu.sql
```

首次执行会建库、建表、写入演示数据；再次执行只补缺失的表与索引，不会重复插入数据。

### Docker 部署

`docker-compose.yml` 已自动挂载该脚本，MySQL 容器**首次启动**时自动执行，无需手动导入：

```yaml
volumes:
  - ./xiqu.sql:/docker-entrypoint-initdb.d/00_init.sql:ro
```

> 注意：`docker-entrypoint-initdb.d` 仅在数据卷为空（首次启动）时执行。若需在已有数据卷上重新执行，请手动导入：
> ```bash
> docker exec -i xiqu-mysql mysql -uroot -p你的密码 < xiqu.sql
> ```

## 三、注意事项

- 演示账号：`shary`（普通用户）与 `admin`（管理员）均已内置，密码向维护者索取；上线前请删除演示账号。
- 如需新增管理员，先注册后手动提升角色：
  ```sql
  UPDATE user SET role = 'admin' WHERE username = '你的管理员账号';
  ```
- **修改表结构时请直接修改 `xiqu.sql` 中的建表语句**，并使用 `IF NOT EXISTS` 保持幂等；新增字段可另加 `ALTER TABLE ... ADD COLUMN IF NOT EXISTS`（MySQL 8.0 不支持该语法时需自行判断字段是否存在）。
- 若后续要做多环境版本化发布，建议引入 Flyway 或 Liquibase 管理迁移。
