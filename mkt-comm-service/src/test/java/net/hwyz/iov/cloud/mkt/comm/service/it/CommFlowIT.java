package net.hwyz.iov.cloud.mkt.comm.service.it;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusLanguageDriverAutoConfiguration;
import net.hwyz.iov.cloud.edd.oss.api.service.ImageService;
import net.hwyz.iov.cloud.framework.mysql.config.MyBatisMetaObjectHandler;
import net.hwyz.iov.cloud.framework.mysql.config.MyBatisPlusConfig;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommFavoriteCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommFollowCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommBanCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommSensitiveWordCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommTopicCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPrivacyCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReportCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommTargetCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostDetailView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommCommentAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommFeedAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommInteractionAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommNotificationAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommDashboardAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommPostAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommSensitiveWordAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommTopicAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommUserBanAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommProfileAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommReportAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FavoriteVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ProfileVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration;
import org.springframework.boot.autoconfigure.transaction.TransactionAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 社区全链路真实 MySQL 集成测试（MKT-COMM-DSN-CR-001 / AT-001～AT-006）。
 * <p>
 * 执行方式（需要本地或 CI MySQL）：
 * <pre>
 * mvn test -Dit.mysql.password=&lt;password&gt; [-Dit.mysql.username=root] \
 *          [-Dit.mysql.host=127.0.0.1] [-Dit.mysql.db=db_comm_it]
 * </pre>
 * 未提供密码时显式跳过（不伪造通过）。
 *
 * @author hwyz_leo
 */
@EnabledIfSystemProperty(named = "it.mysql.password", matches = ".+")
@SpringBootTest(classes = CommFlowIT.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.cloud.nacos.config.enabled=false",
                "spring.cloud.nacos.discovery.enabled=false",
                "spring.datasource.url=jdbc:mysql://${it.mysql.host:127.0.0.1}:3306/${it.mysql.db:db_comm_it}"
                        + "?useUnicode=true&characterEncoding=utf8&allowMultiQueries=true"
                        + "&allowPublicKeyRetrieval=true&useSSL=false&connectionTimeZone=UTC"
                        + "&forceConnectionTimeZoneToSession=true&preserveInstants=true&createDatabaseIfNotExist=true",
                "spring.datasource.username=${it.mysql.username:root}",
                "spring.datasource.password=${it.mysql.password:}",
                "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
                "spring.flyway.enabled=true",
                "spring.flyway.locations=classpath:db/migration",
                "spring.flyway.baseline-on-migrate=true",
                "spring.flyway.baseline-version=0",
                "spring.flyway.validate-on-migrate=true",
                "iov.web.jackson.zone-id=UTC",
                "iov.mysql.mapper-validation.mode=fail",
                "mybatis-plus.mapper-locations=classpath*:mappers/*.xml"
        })
class CommFlowIT {

    private static final String OPERATOR = "tester";

    @Autowired
    private CommPostAppService postAppService;

    @Autowired
    private CommCommentAppService commentAppService;

    @Autowired
    private CommInteractionAppService interactionAppService;

    @Autowired
    private CommFeedAppService feedAppService;

    @Autowired
    private CommProfileAppService profileAppService;

    @Autowired
    private CommReportAppService reportAppService;

    @Autowired
    private CommNotificationAppService notificationAppService;

    @Autowired
    private CommSensitiveWordAppService sensitiveWordAppService;

    @Autowired
    private CommUserBanAppService userBanAppService;

    @Autowired
    private CommTopicAppService topicAppService;

    @Autowired
    private CommDashboardAppService dashboardAppService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private ImageService imageService;

    @BeforeEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM comm_notification");
        jdbcTemplate.update("DELETE FROM comm_report");
        jdbcTemplate.update("DELETE FROM comm_like");
        jdbcTemplate.update("DELETE FROM comm_favorite");
        jdbcTemplate.update("DELETE FROM comm_follow");
        jdbcTemplate.update("DELETE FROM comm_block");
        jdbcTemplate.update("DELETE FROM comm_post_topic");
        jdbcTemplate.update("DELETE FROM comm_comment");
        jdbcTemplate.update("DELETE FROM comm_post_stat");
        jdbcTemplate.update("DELETE FROM comm_post_image");
        jdbcTemplate.update("DELETE FROM comm_post");
        jdbcTemplate.update("DELETE FROM comm_topic");
        jdbcTemplate.update("DELETE FROM comm_user_privacy");
        jdbcTemplate.update("DELETE FROM comm_user_ban");
        jdbcTemplate.update("DELETE FROM comm_sensitive_word");
    }

    @Test
    @DisplayName("AT-001：Flyway 建表 15 张与幂等唯一约束")
    void 迁移建表() {
        String[] tables = {"comm_post", "comm_post_image", "comm_topic", "comm_post_topic", "comm_comment",
                "comm_like", "comm_follow", "comm_favorite", "comm_block", "comm_notification",
                "comm_report", "comm_post_stat", "comm_sensitive_word", "comm_user_ban", "comm_user_privacy"};
        for (String table : tables) {
            assertEquals(1, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE()"
                            + " AND table_name = ?", Integer.class, table), table);
        }
        assertUnique("comm_like", "uk_like_user_target");
        assertUnique("comm_follow", "uk_follow_relation");
        assertUnique("comm_favorite", "uk_favorite_user_post");
        assertUnique("comm_block", "uk_block_relation");
        assertUnique("comm_post_topic", "uk_post_topic");
    }

    @Test
    @DisplayName("AT-002：发帖待审核 → 审核通过进入信息流 → 拒绝不可见并有审核通知")
    void 发帖与审核() {
        CommPostView pending = postAppService.create(post("u1", "第一篇 #用车# 帖子"));
        assertEquals(PostStatus.PENDING_REVIEW.name(), pending.getStatus());
        assertEquals(0, feedAppService.feed("u2", "LATEST", 0, 10).getTotal(), "待审核帖子不得进入信息流");
        assertEquals(1, pending.getTopics().size(), "解析 #话题# 并建立关联");

        postAppService.review(CommReviewCmd.builder()
                .targetId(pending.getPostId()).approved(true).operator(OPERATOR).build());
        CommPageView<CommPostView> feed = feedAppService.feed("u2", "LATEST", 0, 10);
        assertEquals(1, feed.getTotal());
        assertEquals(pending.getPostId(), feed.getItems().get(0).getPostId());
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT post_count FROM comm_topic WHERE name = '用车'", Integer.class));

        CommPostView second = postAppService.create(post("u1", "第二篇"));
        postAppService.review(CommReviewCmd.builder()
                .targetId(second.getPostId()).approved(false).reason("含违规内容").operator(OPERATOR).build());
        assertEquals(2, notificationAppService.list("u1", false, 0, 10).getItems().stream()
                .filter(item -> NotificationType.POST_REVIEW.name().equals(item.getType())).count(),
                "首帖通过与次帖拒绝各产生一条审核结果通知");
        assertThrows(CommException.class, () -> postAppService.detail("u2", second.getPostId()));
    }

    @Test
    @DisplayName("AT-003：互动幂等、评论计数、楼中楼与通知")
    void 互动与评论() {
        CommPostView published = publish(post("u1", "互动帖"));
        String postId = published.getPostId();

        interactionAppService.like(CommTargetCmd.builder()
                .targetType(TargetType.POST).targetId(postId).operator("u2").build());
        interactionAppService.like(CommTargetCmd.builder()
                .targetType(TargetType.POST).targetId(postId).operator("u2").build());
        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT like_count FROM comm_post_stat WHERE post_id = ?", Long.class, postId));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comm_like WHERE target_id = ?", Integer.class, postId));

        interactionAppService.favorite(CommFavoriteCmd.builder().postId(postId).operator("u2").build());
        interactionAppService.favorite(CommFavoriteCmd.builder().postId(postId).operator("u2").build());
        assertEquals(1L, jdbcTemplate.queryForObject(
                "SELECT favorite_count FROM comm_post_stat WHERE post_id = ?", Long.class, postId));

        interactionAppService.follow(CommFollowCmd.builder().targetUserId("u1").operator("u2").build());
        interactionAppService.follow(CommFollowCmd.builder().targetUserId("u1").operator("u2").build());
        assertEquals(1L, profileAppService.profile("u2", "u1").getFollowerCount());

        CommCommentView root = commentAppService.create(CommCommentCmd.builder()
                .postId(postId).content("一级评论").operator("u2").build());
        CommCommentView reply = commentAppService.create(CommCommentCmd.builder()
                .postId(postId).content("楼中楼回复").parentId(root.getCommentId()).operator("u3").build());
        assertEquals(root.getCommentId(), reply.getRootId());
        assertEquals(2L, jdbcTemplate.queryForObject(
                "SELECT comment_count FROM comm_post_stat WHERE post_id = ?", Long.class, postId));
        assertEquals(1, commentAppService.replies("u3", root.getCommentId(), 0, 10).getTotal());
        assertEquals(1, notificationAppService.list("u1", false, 0, 20).getItems().stream()
                .filter(item -> NotificationType.COMMENT.name().equals(item.getType())).count(),
                "评论通知帖子作者");

        CommPostDetailView detail = postAppService.detail("u3", postId);
        assertEquals(2, detail.getPost().getStat().getCommentCount());
        assertEquals(1, detail.getComments().getTotal());
    }

    @Test
    @DisplayName("AT-004：关注流、拉黑排除与隐私可见性")
    void 信息流与隐私() {
        CommPostView fromU1 = publish(post("u1", "u1 的帖子"));
        CommPostView fromU2 = publish(post("u2", "u2 的帖子"));

        assertEquals(0, feedAppService.feed("u3", "FOLLOWING", 0, 10).getTotal(), "未关注时关注流为空");
        interactionAppService.follow(CommFollowCmd.builder().targetUserId("u1").operator("u3").build());
        CommPageView<CommPostView> following = feedAppService.feed("u3", "FOLLOWING", 0, 10);
        assertEquals(1, following.getTotal());
        assertEquals(fromU1.getPostId(), following.getItems().get(0).getPostId());

        interactionAppService.block(CommFollowCmd.builder().targetUserId("u1").operator("u3").build());
        CommPageView<CommPostView> afterBlock = feedAppService.feed("u3", "LATEST", 0, 10);
        assertEquals(1, afterBlock.getTotal(), "拉黑后仅排除被拉黑用户的内容");
        assertEquals(fromU2.getPostId(), afterBlock.getItems().get(0).getPostId());

        profileAppService.updatePrivacy(CommPrivacyCmd.builder()
                .profileVisibility(ProfileVisibility.PRIVATE)
                .favoriteVisibility(FavoriteVisibility.PRIVATE)
                .operator("u1").build());
        assertThrows(CommException.class, () -> profileAppService.profile("u2", "u1"));
        assertEquals("PRIVATE", profileAppService.profile("u1", "u1").getProfileVisibility());
    }

    @Test
    @DisplayName("AT-005：举报进入队列、处理下架并回执举报人")
    void 举报处理() {
        CommPostView published = publish(post("u1", "被举报内容"));
        String postId = published.getPostId();
        reportAppService.report(CommReportCmd.builder()
                .targetType(TargetType.POST).targetId(postId).reason("广告").operator("u2").build());
        CommException duplicate = assertThrows(CommException.class, () -> reportAppService.report(
                CommReportCmd.builder().targetType(TargetType.POST).targetId(postId)
                        .reason("广告").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_DUPLICATE_OPERATION.getCode(), duplicate.getErrorCode().getCode());

        var pendingReports = reportAppService.list(ReportStatus.PENDING, TargetType.POST, 0, 10);
        assertEquals(1, pendingReports.getTotal());
        String reportId = pendingReports.getItems().get(0).getReportId();
        reportAppService.handle(CommReportCmd.builder().reportId(reportId)
                .handleResult(ReportHandleResult.OFFLINE).operator(OPERATOR).build());

        assertEquals("OFFLINE", jdbcTemplate.queryForObject(
                "SELECT status FROM comm_post WHERE post_id = ?", String.class, postId));
        assertEquals(0, feedAppService.feed("u3", "LATEST", 0, 10).getTotal());
        assertTrue(notificationAppService.list("u2", false, 0, 10).getItems().stream()
                .anyMatch(item -> NotificationType.REPORT_RESULT.name().equals(item.getType())));
    }

    @Test
    @DisplayName("AT-006：信息流物理分页（25 条 / 每页 10）")
    void 物理分页() {
        for (int index = 0; index < 25; index++) {
            publish(post("u1", "分页帖子 " + index));
        }
        CommPageView<CommPostView> first = feedAppService.feed("u2", "LATEST", 0, 10);
        assertEquals(25, first.getTotal());
        assertEquals(10, first.getItems().size());
        CommPageView<CommPostView> third = feedAppService.feed("u2", "LATEST", 2, 10);
        assertEquals(5, third.getItems().size());
        assertFalse(first.getItems().get(0).getPostId().equals(third.getItems().get(0).getPostId()));
    }

    @Test
    @DisplayName("AT-008：我的页四项统计（关注/粉丝/发布/收藏，收藏仅计可见）")
    void 我的页统计() {
        CommPostView published = publish(post("u1", "我的统计帖子"));
        publish(post("u2", "关注对象的帖子"));
        interactionAppService.follow(CommFollowCmd.builder().targetUserId("u2").operator("u1").build());
        interactionAppService.favorite(CommFavoriteCmd.builder()
                .postId(published.getPostId()).operator("u1").build());
        interactionAppService.favorite(CommFavoriteCmd.builder()
                .postId(published.getPostId()).operator("u2").build());

        var profile = profileAppService.profile("u1", "u1");
        assertEquals(1L, profile.getPostCount());
        assertEquals(1L, profile.getFolloweeCount());
        assertEquals(0L, profile.getFollowerCount());
        assertEquals(1L, profile.getFavoriteCount());

        // 收藏的帖子下架后不计入可见收藏（与收藏列表 total 一致）
        postAppService.offline(published.getPostId(), OPERATOR);
        assertEquals(0L, profileAppService.profile("u1", "u1").getFavoriteCount());
        assertEquals(0, profileAppService.favorites("u1", "u1", 0, 10).getTotal());
    }

    @Test
    @DisplayName("AT-007：敏感词拦截/转人工、禁言封禁、话题封禁与看板聚合")
    void 运营处置与看板() {
        // 敏感词：拦截级拒绝提交；转人工级进入待审核并标记
        sensitiveWordAppService.create(CommSensitiveWordCmd.builder()
                .word("违禁词").level(SensitiveLevel.BLOCK).operator(OPERATOR).build());
        sensitiveWordAppService.create(CommSensitiveWordCmd.builder()
                .word("广告词").level(SensitiveLevel.MANUAL).operator(OPERATOR).build());
        CommException blocked = assertThrows(CommException.class,
                () -> postAppService.create(post("u1", "含违禁词")));
        assertEquals(CommErrorCode.COMM_SENSITIVE_HIT.getCode(), blocked.getErrorCode().getCode());
        CommPostView manual = postAppService.create(post("u1", "含广告词"));
        assertEquals(PostStatus.PENDING_REVIEW.name(), manual.getStatus());
        assertTrue(manual.isSensitiveHit());
        sensitiveWordAppService.delete("违禁词", OPERATOR);
        sensitiveWordAppService.delete("广告词", OPERATOR);

        // 禁言：拒绝发帖；解除后恢复
        userBanAppService.ban(CommBanCmd.builder()
                .userId("u1").banType(BanType.MUTE).reason("刷屏").operator(OPERATOR).build());
        CommException muted = assertThrows(CommException.class,
                () -> postAppService.create(post("u1", "禁言中发帖")));
        assertEquals(CommErrorCode.COMM_USER_BANNED.getCode(), muted.getErrorCode().getCode());
        userBanAppService.unban("u1", OPERATOR);
        assertEquals(PostStatus.PENDING_REVIEW.name(),
                postAppService.create(post("u1", "解除后发帖")).getStatus());

        // 话题封禁：禁止新帖引用该话题
        String topicId = topicAppService.create(CommTopicCmd.builder()
                .name("封禁话题").operator(OPERATOR).build()).getTopicId();
        topicAppService.ban(topicId, OPERATOR);
        CommException topicBanned = assertThrows(CommException.class,
                () -> postAppService.create(post("u1", "参与 #封禁话题#")));
        assertEquals(CommErrorCode.COMM_TOPIC_BANNED.getCode(), topicBanned.getErrorCode().getCode());

        // 看板：数据库侧聚合出总量与趋势
        publish(post("u1", "看板样本"));
        var dashboard = dashboardAppService.dashboard("DAY", 30);
        assertTrue(dashboard.getPostCount() >= 1);
        assertTrue(dashboard.getApprovedCount() >= 1);
        assertFalse(dashboard.getTrend().isEmpty());
        assertEquals(1, dashboard.getTrend().stream()
                .filter(item -> item.getPostCount() > 0).count());
    }

    private CommPostView publish(CommPostCmd cmd) {
        CommPostView pending = postAppService.create(cmd);
        return postAppService.review(CommReviewCmd.builder()
                .targetId(pending.getPostId()).approved(true).operator(OPERATOR).build());
    }

    private CommPostCmd post(String userId, String content) {
        return CommPostCmd.builder().operator(userId).content(content).build();
    }

    private void assertUnique(String table, String index) {
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT index_name) FROM information_schema.statistics"
                        + " WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?"
                        + " AND non_unique = 0",
                Integer.class, table, index), table + "." + index);
    }

    @SpringBootConfiguration
    @ImportAutoConfiguration({
            DataSourceAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class,
            JdbcTemplateAutoConfiguration.class,
            TransactionAutoConfiguration.class,
            MybatisPlusAutoConfiguration.class,
            MybatisPlusLanguageDriverAutoConfiguration.class,
            FlywayAutoConfiguration.class
    })
    @ComponentScan(basePackages = "net.hwyz.iov.cloud.mkt.comm.service",
            excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                    classes = net.hwyz.iov.cloud.mkt.comm.service.CommApplication.class))
    @Import({MyBatisPlusConfig.class, MyBatisMetaObjectHandler.class})
    @MapperScan("net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper")
    static class TestApplication {
    }
}
