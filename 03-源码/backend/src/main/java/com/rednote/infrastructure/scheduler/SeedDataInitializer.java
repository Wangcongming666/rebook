package com.rednote.infrastructure.scheduler;

import com.rednote.domain.analytics.AnalyticsRepository;
import com.rednote.domain.analytics.AnalyticsRepository.CreatorDailyStat;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.port.InfrastructurePorts.PasswordHasherPort;
import com.rednote.domain.user.User;
import com.rednote.domain.user.UserRepository;
import com.rednote.domain.user.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 首次启动自动初始化演示账号、小红书风格图文笔记与 7 日统计宽表
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeedDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final NoteRepository noteRepository;
    private final AnalyticsRepository analyticsRepository;
    private final PasswordHasherPort passwordHasher;

    @Override
    public void run(String... args) {
        String defaultHash = passwordHasher.hash("RedNote@123");
        User admin = ensureDemoUser("admin", "超级管理员", UserRole.SUPER_ADMIN, defaultHash, "平台最高权限治理与运营负责人");
        User reviewer = ensureDemoUser("reviewer", "社区审核官", UserRole.REVIEWER, defaultHash, "守护社区内容合规与清朗氛围");
        User creator = ensureDemoUser("user", "林小橘的日常", UserRole.USER, defaultHash, "旅行 / 咖啡 / 极简穿搭博主 ✨");

        if (noteRepository.countAll() > 0) {
            ensureRecentSevenDayStats(creator.getId());
            log.info("RedNote 演示账号与近 7 日统计宽表已校验就绪（user / reviewer / admin，密码均为 RedNote@123）");
            return;
        }
        log.info("检测到空笔记库，开始初始化 RedNote 演示笔记与统计数据...");

        seedNote(creator.getId(), "京都秋日 Citywalk 暴走 3 万步攻略｜这 4 处枫叶与手冲咖啡太绝了！",
                "趁着红叶季去了一趟京都，避开人山人海的清水寺，整理了一条沿着鸭川的宝藏步行路线（附 4 张实拍图，左滑看细节）：\n\n📸 图1｜哲学之道清晨光影：7:30 到达几乎包场，阳光穿过枫叶绝美\n☕ 图2｜河原町手冲咖啡馆：必点浅烘耶加雪菲 + 焦糖布丁\n🌅 图3｜鸭川傍晚日落：坐在河岸吹风听吉他超级治愈\n🍡 图4｜街角抹茶甜品店：抹茶芭菲微苦不腻，走累了刚好补能量！\n\n💡 Tips：全程步行约 12km，一定要穿防滑轻便运动鞋～",
                List.of(
                        "https://images.unsplash.com/photo-1493976040374-85c8e12f0c0e?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1509042239860-f550ce710b93?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1528360983277-13d401cdc186?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&auto=format&fit=crop"
                ),
                "旅行", NoteStatus.PUBLISHED, 1840, 236, 158, 42, List.of(1L));

        seedNote(creator.getId(), "早秋极简风通勤穿搭｜3 套基础款公式穿出松弛感",
                "打工人一周不重样穿搭公式来啦（3 套实拍左滑切换）：\n\nLOOK 1：米白针织开衫 + 垂感卡其阔腿裤，全身不超过三个颜色\nLOOK 2：浅灰廓形西装 + 白T + 直筒牛仔裤，通勤约会无缝切换\nLOOK 3：燕麦色长风衣 + 乐福鞋，早晚温差大超实用\n\n预算全部在百元级，学生党和刚入职场的姐妹闭眼抄作业～",
                List.of(
                        "https://images.unsplash.com/photo-1483985988355-763728e1935b?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1490481651871-ab68de25d43d?w=800&auto=format&fit=crop"
                ),
                "穿搭", NoteStatus.PUBLISHED, 1520, 194, 141, 28, List.of(2L));

        seedNote(creator.getId(), "15 分钟快手减脂餐合集｜4 款连吃两周都不腻的高蛋白能量碗",
                "减脂期千万别只啃水煮菜！整理了我最常做的 4 款超级碗（每张图对应一款食谱）：\n\n🥗 图1｜香煎鸡胸肉牛油果碗：黑胡椒腌制 10 分钟嫩煎 + 藜麦\n🍣 图2｜炙烤三文鱼波奇饭：配毛豆、芒果丁和低脂焙煎芝麻酱\n🥣 图3｜蓝莓奇亚籽隔夜燕麦杯：提前一晚放冰箱，早上 1 分钟带走\n🍳 图4｜羽衣甘蓝温泉蛋沙拉：补充膳食纤维，饱腹感超强！",
                List.of(
                        "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1490645935967-10de6ba17061?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1540189549336-e6e99c3679fe?w=800&auto=format&fit=crop"
                ),
                "美食", NoteStatus.PUBLISHED, 2260, 318, 265, 51, List.of(3L));

        seedNote(creator.getId(), "程序员极简书桌改造｜2026 效率翻倍的 4 件桌面好物清单",
                "前前后后折腾了一个月的桌面终于定型！核心思路是「无线化 + 护眼色温」：\n\n💻 图1｜4K 显示器 + 屏幕挂灯：夜间写代码眼睛不酸涩\n⌨️ 图2｜75% 静音机械键盘：深夜赶架构文档也不吵室友\n🎧 图3｜降噪头戴耳机 + 桌面音箱：瞬间进入心流模式\n🔌 图4｜桌下理线槽收纳：彻底告别桌面蜘蛛网！",
                List.of(
                        "https://images.unsplash.com/photo-1498050108023-c5249f4df085?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1587829741301-dc798b83add3?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1518770660439-4636190af475?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?w=800&auto=format&fit=crop"
                ),
                "科技", NoteStatus.PUBLISHED, 1980, 275, 210, 39, List.of(4L));

        seedNote(creator.getId(), "【视频Vlog】春日花园慢镜头｜60 秒治愈系自然白噪音",
                "戴上耳机看这段微距花开视频 🌸\n最近赶项目压力有点大，周末去植物园拍了一段延时和慢镜头，阳光洒在花瓣上的瞬间真的太治愈了！建议点开声音循环播放，祝刷到的每一位小红薯今天都有好心情～",
                List.of(
                        "/media/flower.mp4",
                        "https://images.unsplash.com/photo-1490750967868-88aa4486c946?w=800&auto=format&fit=crop"
                ),
                "视频", NoteStatus.PUBLISHED, 3120, 428, 315, 64, List.of(1L));

        seedNote(creator.getId(), "【视频实拍】海边日落与浪花延时｜下班后看一眼瞬间解压",
                "把周末在海边录到的绝美橘子海日落分享给大家 🌊🌅\n没有任何滤镜，原片直出！录视频的时候海风特别温柔，感觉一整周的疲惫都被海浪卷走了。评论区告诉我你最想和谁一起看海？",
                List.of(
                        "/media/sunset-ocean.mp4",
                        "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800&auto=format&fit=crop"
                ),
                "视频", NoteStatus.PUBLISHED, 2890, 386, 290, 58, List.of(1L));

        seedNote(creator.getId(), "大三软件工程学习路线｜我是如何用五视图法啃下架构课的",
                "很多同学觉得软件体系架构很抽象，分享我的三步学习法：\n1. 先拿一个熟悉 App（比如小红书）拆解业务上下文\n2. 用 Mermaid 画逻辑/数据/开发/运行/物理五视图并做横向追溯\n3. 写一个 Python 脚本在 CI 里校验分层依赖，理论瞬间落地！",
                List.of(
                        "https://images.unsplash.com/photo-1456513080510-7bf3a84b82f8?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1517694712202-14dd9538aa97?w=800&auto=format&fit=crop"
                ),
                "学习", NoteStatus.PUBLISHED, 1340, 215, 189, 33, List.of(5L));

        seedNote(creator.getId(), "租房 500 元氛围感改造｜3 处细节让下班回家幸福感拉满",
                "不想大动硬装的租房党看过来（左滑看 3 个角落细节）：\n💡 图1｜暖白纸灯落地灯（89元），瞬间柔化冰冷白炽光\n🪟 图2｜亚麻质感纱帘（120元），下午阳光透进来超有电影感\n🪴 图3｜床头绿植与香薰角（95元），花小钱也能拥有杂志感小家！",
                List.of(
                        "https://images.unsplash.com/photo-1513694203232-719a280e022f?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1484101403633-562f891dc89a?w=800&auto=format&fit=crop"
                ),
                "生活", NoteStatus.PUBLISHED, 980, 142, 110, 19, List.of(6L));

        // 额外构造 1 篇待审核笔记 + 1 篇草稿笔记，方便直接演示审核员工作台与用户草稿箱
        seedNote(creator.getId(), "周末露营装备避坑指南（待审核演示）",
                "第一次轻量化露营买装备踩了不少坑，这篇总结了帐篷、天幕、蛋卷桌和露营灯的真实选购建议，适合新手参考。",
                List.of(
                        "https://images.unsplash.com/photo-1504280390367-361c6d9f38f4?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1478131143081-80f7f84ca84d?w=800&auto=format&fit=crop"
                ),
                "旅行", NoteStatus.PENDING_REVIEW, 0, 0, 0, 0, List.of(1L));

        seedNote(creator.getId(), "冰美式自制合集（草稿箱演示）",
                "整理 5 款夏天在家 3 分钟就能做的特调冰咖啡：橙C美式、生椰拿铁、芭乐冷萃...",
                List.of("https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=800&auto=format&fit=crop"),
                "美食", NoteStatus.DRAFT, 0, 0, 0, 0, List.of(3L));

        // 预填充近 7 天创作者统计宽表（便于 ECharts 看板立即展示趋势）
        ensureRecentSevenDayStats(creator.getId());
        log.info("RedNote 演示数据初始化完成（user / reviewer / admin，密码均为 RedNote@123）");
    }

    /**
     * 确保演示创作者在近 7 天内始终拥有连续的每日统计样本（避免数据卷跨周后图表退化为孤立单点），
     * 仅补齐缺失的历史日期，不覆盖已有日期数据。
     */
    private void ensureRecentSevenDayStats(Long creatorId) {
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(6);
        Set<LocalDate> existingDates = analyticsRepository.findCreatorTrend(creatorId, from).stream()
                .map(CreatorDailyStat::getStatDate)
                .collect(Collectors.toSet());

        int[] views = {620, 840, 1120, 980, 1450, 1890, 2120};
        int[] likes = {75, 102, 148, 121, 188, 240, 286};
        int[] favs = {52, 68, 95, 84, 130, 165, 198};
        int[] comments = {14, 19, 25, 22, 34, 41, 49};
        int[] followers = {8, 12, 19, 15, 27, 35, 42};
        for (int i = 0; i < 7; i++) {
            LocalDate statDate = today.minusDays(6 - i);
            if (existingDates.contains(statDate)) {
                continue;
            }
            CreatorDailyStat s = new CreatorDailyStat();
            s.setCreatorId(creatorId);
            s.setStatDate(statDate);
            s.setNoteCount(i == 0 ? 2 : 1);
            s.setViewCount(views[i]);
            s.setLikeCount(likes[i]);
            s.setFavoriteCount(favs[i]);
            s.setCommentCount(comments[i]);
            s.setNewFollowerCount(followers[i]);
            analyticsRepository.upsertCreatorDailyStat(s);
        }
    }

    private User ensureDemoUser(String username, String nickname, UserRole role, String hash, String bio) {
        return userRepository.findByUsername(username).map(existing -> {
            if (existing.getRole() != role || existing.getStatus() != 1) {
                existing.setRole(role);
                existing.setStatus(1);
                existing.setUpdatedAt(LocalDateTime.now());
                userRepository.update(existing);
            }
            return existing;
        }).orElseGet(() -> createUser(username, nickname, role, hash, bio));
    }

    private User createUser(String username, String nickname, UserRole role, String hash, String bio) {
        User u = new User();
        u.setUsername(username);
        u.setNickname(nickname);
        u.setPasswordHash(hash);
        u.setAvatarUrl("https://api.dicebear.com/9.x/avataaars/svg?seed=" + username);
        u.setBio(bio);
        u.setRole(role);
        u.setStatus(1);
        u.setFollowerCount(role == UserRole.USER ? 158 : 12);
        u.setFollowingCount(18);
        u.setCreatedAt(LocalDateTime.now());
        u.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(u);
    }

    private void seedNote(Long authorId, String title, String content, List<String> mediaUrls, String channel,
                          NoteStatus status, int views, int likes, int favs, int comments, List<Long> topicIds) {
        Note n = new Note();
        n.setAuthorId(authorId);
        n.setTitle(title);
        n.setContent(content);
        String cover = mediaUrls.stream()
                .filter(u -> !u.matches("(?i).*\\.(mp4|webm|mov)(\\?.*)?$"))
                .findFirst()
                .orElse(mediaUrls.get(0));
        n.setCoverUrl(cover);
        n.setImageUrls(mediaUrls);
        n.setChannel(channel);
        n.setStatus(status);
        n.setViewCount(views);
        n.setLikeCount(likes);
        n.setFavoriteCount(favs);
        n.setCommentCount(comments);
        n.recalculateHotScore();
        n.setPublishedAt(status == NoteStatus.PUBLISHED ? LocalDateTime.now().minusHours(6) : null);
        n.setCreatedAt(LocalDateTime.now().minusHours(8));
        n.setUpdatedAt(LocalDateTime.now());
        Note saved = noteRepository.save(n);
        if (topicIds != null && !topicIds.isEmpty()) {
            noteRepository.bindTopics(saved.getId(), topicIds);
        }
    }
}
