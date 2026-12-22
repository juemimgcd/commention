# Commention 前端

前端使用 Vue 3、TypeScript、Vue Router 和 Vite，需要 Node.js 22.12+。[项目首页](../README.md)展示了发现页和手机端浏览流程。

桌面端点击笔记后，左侧可翻看照片，右侧可阅读正文、进入关联店铺或参与评论。

![桌面端笔记详情，左侧展示蛋挞和冻奶茶，右侧展示探店体验和茶餐厅入口](../docs/screenshots/note.jpg)

## 启动

后端沿用仓库的 `lab.sh`。在项目根目录准备好本地 `.env`，需要 `LAB_ROOT`、`LAB_DB`、`LAB_REDIS`、`HMDP_MQ_USER` 和 `HMDP_MQ_PASSWORD`。如 Maven 不在 PATH 中，另设 `LAB_MVN` 为其可执行文件路径。需要 JDK 21 和 Docker Compose。

在项目根目录启动本地练习环境。以下命令使用独立的 Compose 项目名和脱敏种子库，使用已有实验环境时请沿用原项目名和数据卷。MySQL 只在首次创建数据卷时导入种子数据。

```sh
source ./lab.sh
export COMPOSE_PROJECT_NAME=commention-web
export HMDP_SEED_FILE=./sql/hmdp.sql
docker compose up -d --wait
run_lab
```

在第二个终端启动网页。

```sh
cd frontend
npm ci
npm run dev
```

打开终端显示的地址，默认是 [http://127.0.0.1:5173/](http://127.0.0.1:5173/)。开发和预览服务都将 `/api/` 代理至 `http://127.0.0.1:18081`，去掉 `/api` 前缀。直接运行 Spring Boot 默认配置时使用 `API_TARGET=http://127.0.0.1:8081 npm run dev`。

## 探店示例数据

发现页只展示笔记，店铺列表和分类在「找店」页。首次按上面的步骤初始化脱敏练习库时，Compose 会在原有 4 篇笔记后自动导入 [24 篇示例笔记](../sql/demo-notes.sql)。共 28 篇，点击「加载更多」可依次浏览 10、10、8 篇。

已初始化的脱敏练习库可以在项目根目录执行以下命令补齐数据，无需重建数据卷。

```sh
source ./lab.sh
export COMPOSE_PROJECT_NAME=commention-web
db < sql/demo-notes.sql
```

脚本按示例图片路径跳过已导入的笔记，使用现有的 5 个 demo 账号和 14 家店铺，每篇新增笔记配 2 条示例点赞记录。正文和互动均为虚构的本地练习数据，仅用于展示和联调。直接导入不会推送到 Redis 关注动态。

## 本地登录与附近店铺

当前后端只把验证码写入 Redis，不发送短信。点击「获取验证码」后，在项目根目录打开一个本地终端，替换下面的手机号占位符。验证码在两分钟内有效，首次登录会创建账号。

```sh
source ./lab.sh
export COMPOSE_PROJECT_NAME=commention-web
rds GET 'user:code:你的测试手机号'
```

种子 SQL 只导入 MySQL。首次使用「找店 → 分类 → 附近 5 公里」前，在同一终端将店铺坐标同步到练习环境的 Redis。浏览器需允许定位，示例店铺在杭州。

```sh
db -e 'SELECT type_id, x, y, id FROM tb_shop' |
while read -r kind longitude latitude sid; do
  rds GEOADD "shop:geo:$kind" "$longitude" "$latitude" "$sid" </dev/null
done
```

## 构建与图片

`npm run build` 先运行 vue-tsc，再输出 `dist/`。用 `npm run preview` 本地预览构建产物。正式部署静态文件时，Web 服务器还需配置上述 API 代理，并将 `/blogs/<用户编号>/<UUID>.jpg` 和 `.png` 映射到后端上传目录下的同名文件。只提供照片读取，关闭目录列表。默认根目录为项目的 `uploads/`，自定义时给前后端进程传入相同的 `HMDP_UPLOAD_DIR` 绝对路径。

仓库未附带种子笔记引用的旧图。前端用 ImageGen 生成的 [四格示意图](src/assets/sample-covers.jpg) 展示这四篇笔记，界面标注「示意图」。新增示例使用 [24 张本地示意图](public/demo-notes/)，同样由 ImageGen 生成。用户发布的笔记展示实际上传的照片。商铺图片由后端数据中的外部地址提供，需联网访问。
