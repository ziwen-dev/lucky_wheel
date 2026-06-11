# 公司团建幸运大转盘

Java 1.8 + Spring Boot 2.7 + MySQL 5.7 的抽奖系统，包含移动端抽奖页和移动端后台管理页。

## 页面

- 抽奖页：http://localhost:8080/
- 后台管理：http://localhost:8080/admin.html

## 初始化数据库

使用 MySQL 5.7 执行：

```sql
source sql/schema.sql;
```

或把 `sql/schema.sql` 内容复制到 MySQL 客户端执行。

## 配置数据库

修改 `src/main/resources/application.properties`：

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/lucky_wheel?useUnicode=true&characterEncoding=utf8&useSSL=false
spring.datasource.username=root
spring.datasource.password=root
```

## 启动

开发启动：

```bash
mvn spring-boot:run
```

打包启动：

```bash
mvn -DskipTests package
java -jar target/lucky-wheel-1.0.0.jar
```

## 功能

- 后台可新增、编辑、删除奖品，设置奖项、奖品名称、图片、权重、排序、启用状态。
- 后台用户管理可按姓名指定中奖奖品；未指定用户按奖品权重随机。
- 前台用户可自行输入姓名参与抽奖，无需提前导入；后台未配置则随机抽，已配置则按指定奖项。
- 同一姓名只能抽一次；后台清理或删除中奖记录后，用户可重新抽奖，奖品剩余数量同步还原。
- 前台中奖栏自动展示最近中奖记录。
