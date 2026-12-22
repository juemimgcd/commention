-- Fictional local lab notes. Only attach data to the sanitized demo accounts.
SET NAMES utf8mb4;
START TRANSACTION;

-- A cover identifies a sample independently of auto-increment IDs. Keep the
-- pending set so rerunning the script never changes existing notes or likes.
CREATE TEMPORARY TABLE new_demo_notes AS
SELECT d.shop_id, d.author, d.title, d.photos, d.body, d.days_ago, d.fan1, d.fan2
FROM (VALUES
  ROW(8,  1, '运河上街的午休，留给这两贯三文鱼 🍣', '/demo-notes/salmon.jpg,/demo-notes/rolls.jpg',
      '中午一个人逛到浅草屋，坐下先点了两贯三文鱼。凑近看，鱼肉上的纹路和盘子边缘的釉色特别搭。\n\n个人吃法是第一贯原味，第二贯让鱼肉轻轻碰一下酱油。吃完又加了一份小卷。', 1, 2, 4),
  ROW(1,  2, '下午三点，刚好赶上蛋挞和冻奶茶', '/demo-notes/milk-tea.jpg,/demo-notes/toast.jpg',
      '在大关散步遇到阵雨，钻进 103 茶餐厅等雨停。窗边那张绿色桌子太适合拍照了。\n\n蛋挞掰开时酥皮掉了一盘，奶茶里的冰还没化，雨倒先停了。', 2, 4, 5),
  ROW(5,  4, '水晶城晚饭｜一半番茄色，一半蘑菇白', '/demo-notes/hotpot.jpg,/demo-notes/beef.jpg',
      '和完全不能吃辣的室友吃海底捞，鸳鸯锅终于让两个人都满意。她负责菌汤和蔬菜，我守着红锅涮牛肉。\n\n最受欢迎的居然是最后加的那盘土豆片，两边各分了一半。', 3, 5, 6),
  ROW(12, 5, '下班去乐堤港唱歌，蓝紫色包厢好出片', '/demo-notes/karaoke.jpg',
      '吃完饭拐进了魅，进门先被一圈紫色灯带吸引。把手机靠在桌角，用广角拍能把弧形沙发一起收进去。\n\n今天的歌单有个小规则，每个人都要选一首高中时听过的歌。', 4, 1, 6),
  ROW(4,  6, '把窗边的阳光分给草莓蛋糕 🍓', '/demo-notes/cake.jpg,/demo-notes/window.jpg',
      '周末约朋友在 Mamala 碰头。我们点了一块草莓奶油蛋糕，两把叉子从两边往中间吃。\n\n朋友把最上面的那颗草莓留给我，我把靠窗的位置留给她。', 5, 1, 2),
  ROW(7,  1, '拱墅万达吃烤鱼，先抢边上那块鱼皮', '/demo-notes/grilled-fish.jpg,/demo-notes/jelly.jpg',
      '第一次在炉鱼试满盘青椒的口味。上桌先夹边缘那块微焦的鱼皮，再把下面的配菜翻上来。\n\n我们俩一边喊辣一边吃，最后靠一碗冰粉收尾。', 6, 4, 6),
  ROW(3,  4, '带爸妈吃杭帮菜，红烧肉还是要配白饭', '/demo-notes/pork.jpg,/demo-notes/shrimp.jpg',
      '运河边走了一大圈，晚饭选了新白鹿。砂锅端上来时还咕嘟咕嘟响，妈妈第一件事是叫我把米饭端近点。\n\n一勺酱汁拌开，再夹一口清淡的虾仁，刚好。', 7, 2, 5),
  ROW(10, 2, '开乐迪双人局，今晚只点对唱', '/demo-notes/duet.jpg',
      '两个人去运河上街唱歌，平时抢着点的独唱曲目今天全都跳过。先分好高低声部，唱到副歌还是忍不住一起跑调。\n\n拍完这张照片才发现，两个话筒摆得比我们唱得齐。', 8, 1, 5),
  ROW(6,  5, '丝联店涮羊肉，麻酱里加不加韭菜花？', '/demo-notes/lamb.jpg,/demo-notes/copper-pot.jpg',
      '幸福里的铜锅刚端上来，一桌人就为小料争论起来。我喜欢麻酱、腐乳，再点一点韭菜花，朋友只加葱花。\n\n最后交换蘸料试了一卷，清清爽爽那碗也挺好。', 9, 2, 6),
  ROW(1,  6, '一个人吃午饭，叉烧饭加颗太阳蛋', '/demo-notes/rice.jpg',
      '今天的午休只有半小时，直接去 103 点了叉烧饭。叉烧边缘带一点焦色，青菜和鸡蛋刚好占了盘子的另一半。\n\n我习惯把蛋黄拌进米饭，最后再留两片叉烧慢慢吃。', 10, 1, 4),
  ROW(2,  1, '拱宸桥散步结束，钻进一家铜锅店', '/demo-notes/copper-pot.jpg,/demo-notes/noodles.jpg',
      '沿着运河走到上塘路，天刚擦黑就想吃点热的。和朋友在蔡馬洪涛围着铜锅坐下，眼镜一下全是雾。\n\n等肉涮完再下宽面，挂着芝麻酱吃，晚饭就圆满了。', 11, 2, 5),
  ROW(8,  2, '寿司卷拼盘怎么分？从一人一半开始', '/demo-notes/rolls.jpg',
      '和同事在浅草屋点了两种卷，端上桌先按颜色排一排。外面裹着鱼籽的那款，咬下去有细细的颗粒感。\n\n这次搭的是冰绿茶，下一次想留点肚子再试手握。', 12, 4, 6),
  ROW(11, 4, '在 INLOVE，吃鸡翅的人也要负责和声', '/demo-notes/wings.jpg',
      '水晶城这场聚会的分工很明确，三个人轮流唱，一个人选下一首，还有一个人负责分鸡翅。\n\n结果端着盘子的那位唱和声最投入，连蘸酱都忘了拿。', 13, 1, 6),
  ROW(1,  5, '西多士切成九格，边角那块归我', '/demo-notes/toast.jpg,/demo-notes/milk-tea.jpg',
      '路过大关又进了 103 茶餐厅。黄油还没完全融开的时候，把西多士切成九格，再淋一点糖浆。\n\n中间软，四角脆。两个人分一份，专门为最后一块猜了拳。', 14, 2, 4),
  ROW(4,  6, '乐堤港的午后，找到一扇会画画的窗', '/demo-notes/window.jpg',
      '在 Mamala 等朋友，正好看见树影一点点爬上桌面。原本想拍杯子，后来干脆往后退两步，把吊灯和绿植都拍了进去。\n\n喜欢拍环境的朋友可以试试坐在窗户斜对面。', 15, 1, 2),
  ROW(3,  1, '新白鹿午餐笔记｜一盘龙井虾仁的清爽', '/demo-notes/shrimp.jpg',
      '这顿从龙井虾仁开始。白瓷盘、几片绿茶叶，旁边是刚倒好的热茶，颜色看着特别舒服。\n\n平时爱吃浓油赤酱，今天倒是记住了这一口淡淡的茶香。', 16, 4, 5),
  ROW(2,  4, '上塘路夜宵，烤架上的孜然香', '/demo-notes/ribs.jpg',
      '晚场电影散场后和朋友去吃烤肉。坐在烤架旁边，听羊排上的油脂滋滋响，聊天的声音都小了。\n\n我们把带骨的几块分着吃，边角烤得略焦的那块最合我口味。', 17, 2, 6),
  ROW(13, 2, '北城天地周五夜，青柠气泡水碰个杯', '/demo-notes/lime.jpg',
      '在讴K拉约了一场同学小聚。点歌之前先约好，今天每人只能往前插一首，终于轮到平常不太唱歌的朋友开麦。\n\n青柠气泡水里的冰块跟着节拍碰杯壁，意外很搭。', 18, 4, 5),
  ROW(9,  5, '羊蝎子锅端上桌，聊天先暂停五分钟', '/demo-notes/stew.jpg',
      '下雨天的运河上街，几个人围着羊老三的锅坐了一圈。夹起一块带肉的骨头，先放在小碗里晾一晾。\n\n啃完才想起来拍照，好在锅里还留了几块。', 19, 1, 6),
  ROW(6,  6, '这顿涮锅，我特意给双色面留了位置', '/demo-notes/noodles.jpg',
      '朋友说在幸福里吃涮锅一定要记得点面，我们开场就把面放在手边提醒自己。\n\n等到最后，把两种颜色的面条分开下锅，捞起来蘸一点调稀的麻酱，刚好一人一小碗。', 20, 1, 2),
  ROW(14, 1, '星聚会的生日局，橘色灯光和绿色沙发', '/demo-notes/party.jpg',
      '给朋友过生日，选在拱墅万达的星聚会。我们提前到了一会儿，趁包厢里没人，先拍下了气球和这片橘色的光。\n\n寿星推门的时候，所有人都忘了按播放键，只好清唱生日歌。', 21, 2, 5),
  ROW(5,  2, '火锅小料实验，牛肉配哪碗更合适', '/demo-notes/beef.jpg',
      '在水晶城海底捞调了两碗小料，一碗是蒜泥香油，一碗是芝麻酱加葱花。用同一盘牛肉试了两轮。\n\n我投蒜泥香油，朋友把芝麻酱那碗直接端到自己面前。', 22, 1, 4),
  ROW(7,  4, '吃完青椒烤鱼，还有一碗红糖冰粉', '/demo-notes/jelly.jpg',
      '本来是来炉鱼吃晚饭的，最后一张照片却留给了甜品。拌之前先舀一口原味冰粉，再把碗底的红糖慢慢翻上来。\n\n喜欢花生碎和葡萄干挤在同一勺的口感。', 23, 5, 6),
  ROW(10, 5, '运河上街唱到最后，果盘还剩一块西瓜', '/demo-notes/juice.jpg',
      '在开乐迪唱到最后十分钟，大家突然都想起了自己的拿手歌。最后达成一致，选一首每个人都会的，话筒放在桌上一起唱。\n\n最后一块西瓜奖励给了今天负责点歌的人。', 24, 1, 2)
) AS d(shop_id, author, title, photos, body, days_ago, fan1, fan2)
JOIN tb_shop s ON s.id = d.shop_id
JOIN tb_user a ON a.id = d.author AND a.nick_name = CONCAT('demo_', d.author)
JOIN tb_user f1 ON f1.id = d.fan1 AND f1.nick_name = CONCAT('demo_', d.fan1)
JOIN tb_user f2 ON f2.id = d.fan2 AND f2.nick_name = CONCAT('demo_', d.fan2)
LEFT JOIN tb_blog b ON b.images = d.photos COLLATE utf8mb4_general_ci
WHERE b.id IS NULL;

INSERT INTO tb_blog (shop_id, user_id, title, images, content, liked, comments, create_time, update_time)
SELECT shop_id, author, title, photos, body, 2, 0,
       CURRENT_TIMESTAMP - INTERVAL days_ago DAY, CURRENT_TIMESTAMP - INTERVAL days_ago DAY
FROM new_demo_notes
ORDER BY days_ago DESC;

INSERT INTO tb_blog_like (blog_id, user_id, liked_at)
SELECT b.id, u.id, (UNIX_TIMESTAMP(b.create_time) + IF(u.id = d.fan1, 120, 240)) * 1000
FROM new_demo_notes d
JOIN tb_blog b ON b.images = d.photos COLLATE utf8mb4_general_ci
JOIN tb_user u ON u.id IN (d.fan1, d.fan2);

DROP TEMPORARY TABLE new_demo_notes;
COMMIT;
