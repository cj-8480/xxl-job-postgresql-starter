<div align="center">

# 🐘 xxl-job-postgresql-starter

**为 XXL-JOB Admin 提供零配置的 MySQL → PostgreSQL 透明适配能力**

[![XXL-JOB](https://img.shields.io/badge/XXL--JOB-3.3.2-blue?style=flat-square)](https://github.com/xuxueli/xxl-job)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Compatible-336791?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-AutoConfig-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-GPLv3-red?style=flat-square)](https://www.gnu.org/licenses/gpl-3.0.html)

无需修改 XXL-JOB 源码 · 基于 MyBatis 拦截器自动转换 SQL · 支持 Docker 一键部署

</div>

---

## ✨ 功能特性

### 🔄 SQL 自动兼容转换

通过 MyBatis 拦截器（`MySqlCompatibilityInterceptor`），在 SQL 执行前自动将 MySQL 语法转换为 PostgreSQL 语法：

| MySQL 语法 | PostgreSQL 转换结果 |
| :--- | :--- |
| `` `identifier` `` | `"identifier"`（反引号转双引号） |
| `IFNULL(x, y)` | `COALESCE(x, y)` |
| `DATE_FORMAT(expr, '%Y-%m-%d %H:%i:%s')` | `TO_CHAR(expr, 'YYYY-MM-DD HH24:MI:SS')` |
| `DATE_ADD(expr, INTERVAL n SECOND)` | `(CAST(expr AS timestamp) + (n) * INTERVAL '1 SECOND')` |
| `!(expr)` | `NOT (expr)` |
| `LIMIT offset, count` | `OFFSET offset LIMIT count` |
| `ON DUPLICATE KEY UPDATE ...` | `ON CONFLICT (...) DO UPDATE SET ...` |

> **Note**：`ON CONFLICT` 转换依赖内置表名→唯一键映射（`xxl_job_log_report` → `trigger_day`，`xxl_job_registry` → `registry_group, registry_key, registry_value`）。

### 🌐 环境变量驱动数据源

通过 `DataSourceConfig` 支持从环境变量读取数据库连接信息，适用于 Docker / K8s 部署场景：

| 环境变量 | 说明 | 默认值 |
| :--- | :--- | :---: |
| `DB_JDBCURL` | JDBC 连接地址（必填，触发激活条件） | — |
| `DB_UNAME` | 数据库用户名 | — |
| `DB_UPASS` | 数据库密码 | — |
| `DB_DRIVER` | 驱动类名 | `org.postgresql.Driver` |

> 未设置 `DB_JDBCURL` 时，数据源由 Spring Boot 标准 `spring.datasource.*` 配置管理。

### 📄 PostgreSQL 建表脚本

提供 `tables_xxl_job_pg.sql`，包含完整的 PostgreSQL 建表语句和初始化数据，可直接执行完成数据库初始化。

---

## 🚀 快速开始

### 方式一：源码依赖

**1. 添加 Maven 依赖**

```xml
<dependency>
    <groupId>com.xuxueli</groupId>
    <artifactId>xxl-job-postgresql-starter</artifactId>
    <version>3.3.2</version>
</dependency>
```

**2. 配置数据源**（`application.properties`）

```properties
spring.datasource.url=jdbc:postgresql://host:5432/dbname?currentSchema=xxl_job
spring.datasource.username=user
spring.datasource.password=pass
spring.datasource.driver-class-name=org.postgresql.Driver
```

### 方式二：Docker 部署（⭐ 推荐）

基于官方 `xxl-job-admin` 镜像，通过 Dockerfile 将 starter jar 注入外部 classpath，**无需修改官方镜像**。

**1. 构建**

```bash
# 编译打包
mvn clean package -DskipTests -f pom.xml

# 拉取官方镜像（国内可用代理）
docker pull docker.1ms.run/xuxueli/xxl-job-admin:3.3.2
docker tag docker.1ms.run/xuxueli/xxl-job-admin:3.3.2 xuxueli/xxl-job-admin:3.3.2
docker rmi docker.1ms.run/xuxueli/xxl-job-admin:3.3.2

# 构建镜像
docker build -t xxl-job-admin-pg:3.3.2 .
```

**2. 运行**

```bash
docker run -d \
  -e DB_JDBCURL="jdbc:postgresql://host:5432/dbname?currentSchema=xxl_job" \
  -e DB_UNAME="user" \
  -e DB_UPASS="pass" \
  -e TZ="Asia/Shanghai" \
  -e JAVA_OPTS="-Xms256m -Xmx256m" \
  -e PARAMS="--server.port=8080" \
  -p 8080:8080 \
  xxl-job-admin-pg:3.3.2
```

<details>
<summary>💡 <b>工作原理</b></summary>

Dockerfile 使用 Spring Boot `PropertiesLauncher` 替代默认的 `-jar` 启动方式，通过 `-Dloader.path=/ext-lib` 加载 starter jar，实现不重新打包即可扩展 classpath。

</details>

### 🗄️ 数据库初始化

首次使用前，执行 PostgreSQL 建表脚本：

```bash
psql -h host -U user -d dbname -f tables_xxl_job_pg.sql
```

---

## 📁 工程结构

```
xxl-job-postgresql-starter/
├── 📦 Dockerfile                                    # Docker 构建文件
├── 📄 tables_xxl_job_pg.sql                         # PostgreSQL 建表 & 初始化脚本
├── 📄 pom.xml
└── src/main/
    ├── java/com/xxl/job/postgresql/
    │   ├── PostgreSqlAutoConfiguration.java          # Spring Boot 自动配置入口
    │   ├── config/
    │   │   └── DataSourceConfig.java                 # 环境变量数据源配置
    │   └── interceptor/
    │       ├── MySqlCompatibilityInterceptor.java    # MyBatis 拦截器入口（轻量委托）
    │       ├── ConversionRuleRegistry.java            # Mapper 方法 → 转换器映射注册表
    │       └── converter/
    │           ├── SqlConverter.java                   # 转换器接口
    │           ├── BacktickConverter.java              # 反引号转双引号
    │           ├── IfNullConverter.java                # IFNULL → COALESCE
    │           ├── DateFormatConverter.java            # DATE_FORMAT → TO_CHAR
    │           ├── DateAddConverter.java               # DATE_ADD → INTERVAL 表达式
    │           ├── NotExprConverter.java               # !(expr) → NOT (expr)
    │           ├── LimitOffsetConverter.java           # LIMIT offset,count → OFFSET/LIMIT
    │           └── OnDuplicateKeyConverter.java        # ON DUPLICATE KEY → ON CONFLICT
    └── resources/META-INF/spring/
        └── org.springframework.boot.autoconfigure.AutoConfiguration.imports
```

---

## ✅ SQL 兼容性覆盖报告

基于 xxl-job-admin `3.3.2` 版本全部 8 个 Mapper XML（50+ SQL 方法）逐一检查，结论如下：

| Mapper | 方法数 | 需转换方法 | 覆盖状态 |
| :--- | :---: | :--- | :---: |
| `XxlJobInfoMapper` | 10 | `pageList`（LIMIT_OFFSET） | ✅ |
| `XxlJobLogMapper` | 12 | `pageList` `findClearLogIds`（LIMIT_OFFSET）、`save` `updateTriggerInfo` `updateHandleInfo` `updateAlarmStatus`（BACKTICK）、`findLogReport`（IFNULL）、`findFailJobLogIds`（BACKTICK + NOT_EXPR） | ✅ |
| `XxlJobGroupMapper` | 8 | `save` `update`（BACKTICK）、`pageList`（LIMIT_OFFSET） | ✅ |
| `XxlJobRegistryMapper` | 6 | `findDead` `findAll`（DATE_ADD）、`registrySaveOrUpdate`（BACKTICK + ON_DUPLICATE） | ✅ |
| `XxlJobLogReportMapper` | 3 | `saveOrUpdate`（BACKTICK + ON_DUPLICATE） | ✅ |
| `XxlJobUserMapper` | 8 | `pageList`（LIMIT_OFFSET） | ✅ |
| `XxlJobLogGlueMapper` | 4 | `save` `deleteByJobId`（BACKTICK）、`removeOld`（BACKTICK + LIMIT_OFFSET） | ✅ |
| `XxlJobLockMapper` | 1 | 无（`FOR UPDATE` 为标准 SQL） | ✅ |

> **补充说明**：
> - 单参数 `LIMIT #{n}` 为 PostgreSQL 原生支持语法，无需转换。
> - `CONCAT()` 函数、`BETWEEN ... AND ...`、`FOR UPDATE` 均为标准 SQL，两端兼容。
> - `useGeneratedKeys="true"` 通过 PG JDBC 驱动的 `getGeneratedKeys()` 正常工作。
> - Java 代码中无内嵌 MySQL 特有 SQL，所有 SQL 均在 Mapper XML 中定义。

---

## 📜 License

本项目基于 [GPLv3](https://www.gnu.org/licenses/gpl-3.0.html) 开源，与 XXL-JOB 保持一致。

