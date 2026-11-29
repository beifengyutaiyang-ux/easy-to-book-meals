# 餐易订部署说明（第九阶段实施准备）

单台服务器同源部署：Nginx（HTTPS + 反代）→ Spring Boot jar（内嵌前端）→ MySQL + Redis。
不需要 Docker / K8s；商家与顾客都用浏览器，不依赖 Flutter App。

## 0. 服务器基线

- Ubuntu 24.04，JDK 21、MySQL 8、Redis、Nginx。
- 配置建议 2 核 4G（2 核 2G 需限制 JVM/MySQL/Redis 内存，未做压测前不建议定为正式配置）。
- 防火墙只放行 22（限密钥登录）、80、443；**3306 / 6379 / 8081 不对公网开放**，后端只经 Nginx 访问。
- 创建运行用户与目录：`useradd -r -m food` 或手动建 `/opt/food`（后端工作目录，承载 jar、`files/`、`ip/`）。

## 1. 构建（在开发机或服务器上均可）

```bash
bash deploy/build-prod.sh
```

脚本依次：前端 `npm run build` → 用 dist 替换 `food/src/main/resources/static`（先清旧 assets）→ Maven 打包 → 校验 jar 内含最新前端标记。产物 `food/target/food-*.jar`，拷到服务器 `/opt/food/food.jar`。

## 2. 首次启动前

1. MySQL 建库建号：`CREATE DATABASE food CHARACTER SET utf8mb4; CREATE USER 'food'@'127.0.0.1' IDENTIFIED BY '...'; GRANT ALL ON food.* TO 'food'@'127.0.0.1';`
2. Redis 设置密码（requirepass），仅监听 127.0.0.1。
3. `cp deploy/env.example /etc/food/food.env`，填入真实值，`chmod 600`。**此文件不进 Git。**
   - `FOOD_ADMIN_INIT_PASSWORD`：空库首启创建超管（手机号 13800000000）时使用。不设则 prod 首启生成随机密码并打印在日志中（仅一次）。两种方式都要求**首次登录后立即改密**。
4. `cp deploy/food.service /etc/systemd/system/` 后 `systemctl daemon-reload && systemctl enable --now food`。
5. Nginx 按 `deploy/nginx.conf.example` 配置，域名解析生效后 `certbot --nginx` 签发 HTTPS。

## 3. 上线清单（按顺序）

- [ ] 用初始密码登录平台端，**立即修改超管密码**（R1）
- [ ] 确认前端为最新版：商家菜品列表的「下架/上架」按钮可点、顾客端能打开选规格弹窗（R2 验证点）
- [ ] 建演示门店并过平台审核；建菜品：至少 1 个无规格菜、1 个有规格菜、1 个带分类 + 图片的菜（顺带验证 D-03 上下架往返后分类/图片不丢）
- [ ] 预建演示顾客账号（首发不开放短信注册，验证码仍为日志通道，R3）
- [ ] 建餐桌、打印二维码；真机扫码走免登录堂食全链路：下单 → 接单 → 制作 → 出餐 → 结算 → 模拟支付 → 完成
- [ ] 账号下单全链路再走一条
- [ ] 配置每日备份（见下），并**实测一次恢复**
- [ ] 对外口径：支付为「模拟支付闭环」，不是真实微信/支付宝扣款

## 4. 备份与恢复

- 备份：`crontab` 每天执行 `bash /opt/food/deploy/backup.sh`（仓库 deploy 目录可整体拷到 /opt/food/deploy）。产物含 `db.sql.gz` 与 `files.tar.gz`，保留 7 份，**另行同步一份到服务器之外**。
- 恢复演练（上线后至少做一次）：停服 → `gunzip -c db.sql.gz | mysql food` → 解压 `files.tar.gz` 到 /opt/food → 启服 → 登录验证门店、菜品图片与一笔历史订单可读。

## 5. 日常运维备忘

- 看日志：`journalctl -u food -f`。
- 升级：重新跑 build-prod.sh 出新 jar → 备份 → 替换 /opt/food/food.jar → `systemctl restart food` → 过一遍上线清单中的前端验证点。
- 表结构：prod 当前 ddl-auto=update（首发建表用）；结构稳定后改 validate，变更走手工 SQL。
- 密钥轮换：改 /etc/food/food.env 后重启服务；超管密码在平台端用户管理里改。
