---
name: Commention
description: 以探店照片为主的本地生活社区
colors:
  ink: "#222222"
  muted: "#696969"
  white: "#ffffff"
  paper: "#f5f5f5"
  line: "#eeeeee"
  logo: "#ff3154"
  accent: "#ff3154"
  action: "#dc1741"
typography:
  body:
    fontFamily: '"PingFang SC", "Microsoft YaHei", system-ui, sans-serif'
    fontSize: "1rem"
    lineHeight: 1.55
  heading:
    fontSize: "1.65rem"
    lineHeight: 1.35
  section:
    fontSize: "1.35rem"
  navigation:
    fontSize: "1.06rem"
    fontWeight: 500
  title:
    fontSize: "0.95rem"
    fontWeight: 600
    lineHeight: 1.5
  byline:
    fontSize: "0.84rem"
rounded:
  cover: "14px"
  field: "12px"
  button: "30px"
spacing:
  gap: "20px"
  row: "22px"
components:
  button-primary:
    backgroundColor: "{colors.action}"
    textColor: "{colors.white}"
    rounded: "{rounded.button}"
    padding: "9px 20px"
  button-soft:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    rounded: "{rounded.button}"
    padding: "9px 20px"
  search:
    backgroundColor: "{colors.paper}"
    rounded: "28px"
  tabs:
    textColor: "{colors.muted}"
  filter:
    rounded: "24px"
    padding: "0 16px"
  note:
    rounded: "{rounded.cover}"
    typography: "{typography.title}"
---

# Design System: Commention

## Overview

**探店相册**

先让照片吸引目光，再用短标题、作者和点赞数补充线索。白底给不同光线和色调的照片留出空间。

顶部保留笑脸气泡和搜索框。桌面端从左侧进入发现、关注、发布笔记和找店，手机端从底部导航进入。

- 发现页只展示探店笔记，店铺分类和店铺列表放在找店页。
- 标题放在图下，图上仅保留张数和图片来源标记。

## Colors

炭黑（ink）用于标题和正文，中灰（muted）用于署名和辅助信息。浅灰（paper）衬托搜索框与次要操作，细线（line）分隔内容区。玫红用于笑脸气泡（logo）和移动端发布按钮（accent），深玫红用于登录按钮、已点赞状态和评分（action）。

## Typography

中文优先用苹方、微软雅黑，数字等宽。品牌字用 system-ui，字重 800。手机上笔记标题缩至 0.9rem，署名缩至 0.78rem。笔记标题最多两行，店名一行。详情正文保留换行，独立页行高 1.85，弹窗行高 1.7。

## Layout

| 视口宽度 | 图片流 | 页面变化 |
| --- | --- | --- |
| 大于 1260px | 四列，列距 20px | 主体宽 95%，上限 1540px，左侧导航宽 208px |
| 1121–1260px | 四列，列距 16px | 左侧导航缩至 176px |
| 961–1120px | 三列 | 从发现、关注打开笔记时使用双栏弹窗，保留背后的列表 |
| 741–960px | 三列 | 窄侧栏，笔记进入独立页 |
| 740px 及以下 | 两列，列距 12px | 固定底栏，中央加号发布，详情单列 |

图片流根据每项实际高度排列，较短的列先接入下一项。切换到列表时使用单列和方形缩略图。店铺分类超出宽度时横向滚动。

## Elevation & Depth

照片与文字直接排在白底上，用留白分组。登录弹窗以 45% 深色遮罩隔开背景。搜索框获得焦点时显示 2px 玫红外圈，其他控件用 3px 深玫红描边并向外偏移 3px。

## Shapes

手机封面圆角收至 12px。头像和翻图键为圆形。桌面端选中的导航项和分类采用浅灰色胶囊底。

## Components

- **笔记与店铺**　笔记封面按 4∶5 和 1∶1 交替，找店列表的店铺图按 3∶2 裁切。详情中用户上传的照片完整显示。悬停时封面放大至 1.035 倍，过渡 350ms，减少动态效果时取消过渡。
- **导航与筛选**　当前栏目和选中的分类加粗，手机底栏同时加深图标。视图按钮用浅灰底和按下状态标识当前模式。
- **输入与操作**　搜索框内放放大镜。表单输入框保留细边。主按钮悬停加深，次按钮悬停用浅灰底，禁用时不透明度降至 56%。加载失败显示原因与重试入口。

## Do's and Don'ts

### Do

- **Do** 在指定的种子笔记缺图时，将「示意图」标在替代封面右下角。
- **Do** 按接口返回的数据展示店铺评分、人均价格和区域。

### Don't

- **Don't** 用示意图替代加载失败的用户照片或店铺照片，应显示「暂无图片」。
- **Don't** 给每篇笔记加外框或投影，保留照片之间的白色间隙。
