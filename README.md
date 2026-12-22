# Commention · 黑马点评前后端实战项目

Commention 是黑马点评（HMDP）的个人练习版本，包含 Spring Boot 后端和 Vue 3 前端。你可以浏览探店笔记、查找附近店铺，也可以通过[代码导览](#代码导览)了解 Redis 如何推送关注动态，以及 Redis Lua 和 RabbitMQ 如何配合实现优惠券秒杀。

[本地启动](frontend/README.md#启动) · [桌面端笔记详情](frontend/README.md) · [示例数据](frontend/README.md#探店示例数据)

![桌面端发现页，瀑布流中展示寿司、茶餐厅、火锅和烤鱼等探店笔记](docs/screenshots/discover.jpg)

## 从笔记找到店铺

首页瀑布流只展示笔记。想直接找店时，可以在顶部搜索店名，或进入「找店」按分类浏览附近的店铺。登录后可以点赞、评论、关注作者，也可以在店铺页写一篇自己的探店笔记。

<p align="center">
  <img src="docs/screenshots/mobile-discover.jpg" width="31%" alt="手机端发现页，双列展示热门笔记">
  <img src="docs/screenshots/mobile-note.jpg" width="31%" alt="烤鱼笔记详情，展示多图、正文和作者">
  <img src="docs/screenshots/mobile-shop.jpg" width="31%" alt="笔记关联的炉鱼店铺，展示地址、营业时间和写探店笔记入口">
</p>

截图来自本地示例库。示例笔记使用生成的配图，正文和互动数据仅用于演示。

## 本地运行

准备 JDK 21、Maven、Docker Compose 和 Node.js 22.12+，按[启动指南](frontend/README.md#启动)配置根目录的 `.env`，依次启动 MySQL、Redis、RabbitMQ、Spring Boot 和前端开发服务。

首次使用默认种子库创建数据卷后，打开 [http://127.0.0.1:5173/](http://127.0.0.1:5173/) 即可免登录浏览 28 篇笔记。已有数据卷可单独[补充 24 篇示例笔记](frontend/README.md#探店示例数据)。

本地登录验证码写入 Redis，不发送短信。使用「附近 5 公里」前需要同步店铺坐标，详见[本地登录与附近店铺](frontend/README.md#本地登录与附近店铺)。

## 代码导览

| 功能 | 实现 |
| --- | --- |
| 页面与接口 | [Vue 3 页面](frontend/src/pages/)使用 TypeScript 编写，通过 [API 客户端](frontend/src/api.ts)访问后端。 |
| 关注动态 | [笔记服务](src/main/java/com/hmdp/service/impl/BlogServiceImpl.java)将新笔记写入粉丝的 Redis 有序集合，按时间戳和偏移量滚动分页。 |
| 附近店铺 | [店铺服务](src/main/java/com/hmdp/service/impl/ShopServiceImpl.java)按店铺分类查询 Redis GEO 索引，返回附近店铺及距离。 |
| 优惠券秒杀 | [Lua 脚本](src/main/resources/seckill.lua)检查库存和重复下单，[RabbitMQ 消费者](src/main/java/com/hmdp/mq/VoucherOrderListener.java)异步处理订单。 |
