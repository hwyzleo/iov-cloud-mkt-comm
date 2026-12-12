package net.hwyz.iov.cloud.mkt.comm.service.it;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusLanguageDriverAutoConfiguration;
import net.hwyz.iov.cloud.mkt.comm.api.fallback.CommunitySearchServiceFallbackFactory;
import net.hwyz.iov.cloud.mkt.comm.api.service.CommunitySearchService;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLineResponse;
import net.hwyz.iov.cloud.edd.oss.api.service.ImageService;
import net.hwyz.iov.cloud.framework.mysql.config.MyBatisMetaObjectHandler;
import net.hwyz.iov.cloud.framework.mysql.config.MyBatisPlusConfig;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentBatchReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommGroupCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommOperatorPostCmd;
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
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCursorView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBatchReviewView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommLikeView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommDashboardView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommDiscoverFeedItemView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostDetailView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSearchResultView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSearchView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUserRefView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommCommentAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommDiscoverAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommFeedAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommGroupAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommGroupMemberAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommInteractionAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommNotificationAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommDashboardAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommSearchAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommPostAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommSensitiveWordAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommTopicAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommUserBanAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommProfileAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommReportAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FavoriteVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostSource;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ProfileVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external.ActivityTargetCache;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external.CmsActivityTargetClient;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external.CmsActivityTargetResponse;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external.MdmCarLineClient;
import net.hwyz.iov.cloud.sec.ciam.api.service.CiamUserService;
import net.hwyz.iov.cloud.sec.ciam.api.vo.UserBasicInfo;
import net.hwyz.iov.cloud.sec.ciam.api.vo.UserInfoBatchRequest;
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

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 社区全链路真实 MySQL 集成测试（MKT-COMM-DSN-CR-001 / AT-001～AT-006）。
 * <p>
 * 执行方式（需要本地或 CI MySQL）：
 * <pre>
 * mvn test -Dit.mysql.password=&lt;password&gt; [-Dit.mysql.username=root] \
 *          [-Dit.mysql.host=127.0.0.1] [-Dit.mysql.port=3306] [-Dit.mysql.db=db_comm_it]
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
                "spring.datasource.url=jdbc:mysql://${it.mysql.host:127.0.0.1}:${it.mysql.port:3306}/${it.mysql.db:db_comm_it}"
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
    private CommGroupAppService groupAppService;

    @Autowired
    private CommGroupMemberAppService groupMemberAppService;

    @Autowired
    private CommDiscoverAppService discoverAppService;

    @Autowired
    private CommSearchAppService searchAppService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private ImageService imageService;

    @MockBean
    private MdmCarLineClient mdmCarLineClient;

    /** CIAM 用户信息批量查询（MKT-COMM-DSN-CR-004）：集成测试以 mock 替代，不连真实 CIAM */
    @MockBean
    private CiamUserService ciamUserService;

    /** mkt-cms 活动互动目标只读接口（MKT-COMM-DSN-CR-007）：以 mock 替代，联调由 CMS CR-008 上线后执行 */
    @MockBean
    private CmsActivityTargetClient cmsActivityTargetClient;

    @Autowired
    private ActivityTargetCache activityTargetCache;

    @BeforeEach
    void cleanUp() {
        activityTargetCache.clear();
        jdbcTemplate.update("DELETE FROM comm_interaction_stat");
        jdbcTemplate.update("DELETE FROM comm_group_join_request");
        jdbcTemplate.update("DELETE FROM comm_group_member");
        jdbcTemplate.update("DELETE FROM comm_group");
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
                "comm_report", "comm_post_stat", "comm_sensitive_word", "comm_user_ban", "comm_user_privacy",
                "comm_group", "comm_group_member", "comm_group_join_request"};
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
        assertUnique("comm_group_member", "uk_group_member");
        assertUnique("comm_group_join_request", "uk_group_join_request");
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE()"
                        + " AND table_name = 'comm_post' AND column_name IN ('group_id', 'group_pinned')",
                Integer.class), 2, "comm_post 扩展群组字段");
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
    @DisplayName("AT-006：信息流物理分页（25 条 / 每页 10，最新优先）")
    void 物理分页() {
        List<String> publishedIds = new ArrayList<>();
        for (int index = 0; index < 25; index++) {
            publishedIds.add(publish(post("u1", "分页帖子 " + index)).getPostId());
        }
        CommPageView<CommPostView> first = feedAppService.feed("u2", "LATEST", 0, 10);
        assertEquals(25, first.getTotal());
        assertEquals(10, first.getItems().size());
        // 排序口径回归（MKT-COMM-DSN-CR-008 缺陷修复）：信息流最新优先，而非最早优先
        assertEquals(publishedIds.get(24), first.getItems().get(0).getPostId());
        assertEquals(publishedIds.get(15), first.getItems().get(9).getPostId());
        CommPageView<CommPostView> third = feedAppService.feed("u2", "LATEST", 2, 10);
        assertEquals(5, third.getItems().size());
        assertEquals(publishedIds.get(4), third.getItems().get(0).getPostId());
        assertEquals(publishedIds.get(0), third.getItems().get(4).getPostId());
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

    @Test
    @DisplayName("AT-009：群组自由加入 → 群内发帖 → 群内信息流 → 置顶 → 退出")
    void 群组自由加入与群内内容() {
        CommGroupView group = createGroup("星舰 7 车友群", GroupType.CAR_FRIEND, GroupJoinMode.FREE, 10);
        String groupId = group.getGroupId();
        assertEquals(1, group.getMemberCount(), "建群占用群主名额");
        assertEquals("星舰 7", group.getVehicleSeriesName(), "车系展示名来自 EDM-MDM 只读引用");

        CommGroupView joined = groupMemberAppService.join("u1", groupId, null);
        assertEquals("MEMBER", joined.getRelation());
        assertEquals(2, joined.getMemberCount());
        assertEquals(2, groupAppService.members("u1", groupId, 0, 10).getTotal());

        CommPostView pending = groupAppService.createPost("u1", groupId,
                CommPostCmd.builder().content("群内首发").build());
        assertEquals(groupId, pending.getGroupId());
        assertEquals(0, groupAppService.posts("u1", groupId, 0, 10).getTotal(), "先审后发：待审核不进入群内流");
        CommPostView published = postAppService.review(CommReviewCmd.builder()
                .targetId(pending.getPostId()).approved(true).operator(OPERATOR).build());

        assertEquals(1, groupAppService.posts("u1", groupId, 0, 10).getTotal());
        assertTrue(feedAppService.feed("u3", "LATEST", 0, 10).getItems().stream()
                .anyMatch(item -> pending.getPostId().equals(item.getPostId())), "群内帖子同时进入全局信息流");

        // MKT-COMM-DSN-CR-005：群帖列表与详情公开只读，非成员/匿名可读但互动标志为 false
        CommPageView<CommPostView> publicPosts = groupAppService.posts("u2", groupId, 0, 10);
        assertEquals(1, publicPosts.getTotal(), "非成员可读群帖列表");
        assertFalse(publicPosts.getItems().get(0).isLiked());
        assertFalse(publicPosts.getItems().get(0).isFavorited());
        assertFalse(publicPosts.getItems().get(0).isFollowed());
        CommPostDetailView publicDetail = postAppService.detail("u2", published.getPostId());
        assertEquals(published.getPostId(), publicDetail.getPost().getPostId(), "非成员可读群帖详情");
        assertFalse(publicDetail.getPost().isLiked());
        assertEquals(published.getPostId(),
                postAppService.detail("", published.getPostId()).getPost().getPostId(), "匿名可读群帖详情");
        CommException notMemberPost = assertThrows(CommException.class,
                () -> groupAppService.createPost("u2", groupId,
                        CommPostCmd.builder().content("非成员发帖").build()));
        assertEquals(CommErrorCode.COMM_GROUP_NOT_MEMBER.getCode(),
                notMemberPost.getErrorCode().getCode());
        CommException notMemberComment = assertThrows(CommException.class,
                () -> commentAppService.create(CommCommentCmd.builder()
                        .postId(published.getPostId()).content("非成员评论").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_GROUP_NOT_MEMBER.getCode(),
                notMemberComment.getErrorCode().getCode());

        groupAppService.pin(OPERATOR, groupId, published.getPostId(), true);
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT group_pinned FROM comm_post WHERE post_id = ?", Integer.class,
                published.getPostId()));

        groupMemberAppService.leave("u1", groupId);
        assertEquals("NONE", groupAppService.detail("u1", groupId).getRelation());
        assertEquals(1, groupAppService.detail(OPERATOR, groupId).getMemberCount());
    }

    @Test
    @DisplayName("AT-010：审核制申请 → 群主通过/拒绝 → 通知落库")
    void 群组审核制申请() {
        CommGroupView group = createGroup("审核制兴趣圈", GroupType.INTEREST, GroupJoinMode.REVIEW, 10);
        String groupId = group.getGroupId();

        assertEquals("PENDING", groupMemberAppService.join("u1", groupId, "想加入").getRelation());
        groupMemberAppService.join("u1", groupId, "重复申请");
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comm_group_join_request WHERE group_id = ? AND user_id = 'u1'",
                Integer.class, groupId), "重复申请复用同一行（唯一约束幂等）");
        String requestId = jdbcTemplate.queryForObject(
                "SELECT request_id FROM comm_group_join_request WHERE group_id = ? AND user_id = 'u1'",
                String.class, groupId);

        groupMemberAppService.handleJoinRequest(OPERATOR, groupId, requestId, true, null);
        assertEquals("MEMBER", groupAppService.detail("u1", groupId).getRelation());
        assertTrue(notificationAppService.list("u1", false, 0, 20).getItems().stream()
                .anyMatch(item -> NotificationType.GROUP_JOIN_RESULT.name().equals(item.getType())),
                "申请通过通知申请人");
        assertTrue(notificationAppService.list(OPERATOR, false, 0, 20).getItems().stream()
                .anyMatch(item -> NotificationType.GROUP_JOIN_REQUEST.name().equals(item.getType())),
                "新申请通知群主/管理员");

        assertEquals("PENDING", groupMemberAppService.join("u3", groupId, "也想加入").getRelation());
        String rejectedRequestId = jdbcTemplate.queryForObject(
                "SELECT request_id FROM comm_group_join_request WHERE group_id = ? AND user_id = 'u3'",
                String.class, groupId);
        groupMemberAppService.handleJoinRequest(OPERATOR, groupId, rejectedRequestId, false, "资料不全");
        assertEquals("NONE", groupAppService.detail("u3", groupId).getRelation());
        assertTrue(notificationAppService.list("u3", false, 0, 20).getItems().stream()
                .anyMatch(item -> item.getContent() != null && item.getContent().contains("被拒绝")));
        CommException handled = assertThrows(CommException.class,
                () -> groupMemberAppService.handleJoinRequest(OPERATOR, groupId, rejectedRequestId, true, null));
        assertEquals(CommErrorCode.COMM_GROUP_JOIN_REQUEST_NOT_FOUND.getCode(),
                handled.getErrorCode().getCode());
    }

    @Test
    @DisplayName("AT-011：群禁言 → 发帖拒绝；踢人、管理员、转让群主")
    void 群成员管理与禁言() {
        CommGroupView group = createGroup("管理兴趣圈", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        String groupId = group.getGroupId();
        groupMemberAppService.join("u1", groupId, null);
        groupMemberAppService.join("u2", groupId, null);

        groupMemberAppService.muteMember(OPERATOR, groupId, "u1", 30);
        CommException muted = assertThrows(CommException.class, () -> groupAppService.createPost(
                "u1", groupId, CommPostCmd.builder().content("禁言期间发帖").build()));
        assertEquals(CommErrorCode.COMM_GROUP_MEMBER_MUTED.getCode(), muted.getErrorCode().getCode());
        groupMemberAppService.unmuteMember(OPERATOR, groupId, "u1");
        groupAppService.createPost("u1", groupId, CommPostCmd.builder().content("解除后发帖").build());

        groupMemberAppService.grantAdmin(OPERATOR, groupId, "u2");
        assertEquals("ADMIN", groupAppService.detail("u2", groupId).getRelation());
        groupMemberAppService.removeMember("u2", groupId, "u1");
        assertEquals("NONE", groupAppService.detail("u1", groupId).getRelation());

        groupMemberAppService.transferOwner(OPERATOR, groupId, "u2");
        assertEquals("OWNER", groupAppService.detail("u2", groupId).getRelation());
        assertEquals("ADMIN", groupAppService.detail(OPERATOR, groupId).getRelation());
    }

    @Test
    @DisplayName("AT-012：封群/解封/强制解散与群主解散")
    void 群组封禁与解散() {
        CommGroupView group = createGroup("可封禁兴趣圈", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        String groupId = group.getGroupId();
        groupMemberAppService.join("u1", groupId, null);
        CommPostView pending = groupAppService.createPost("u1", groupId,
                CommPostCmd.builder().content("存量内容").build());
        postAppService.review(CommReviewCmd.builder()
                .targetId(pending.getPostId()).approved(true).operator(OPERATOR).build());

        groupAppService.ban(groupId, OPERATOR);
        assertEquals("BANNED", groupAppService.detail(OPERATOR, groupId).getStatus());
        CommException joinBanned = assertThrows(CommException.class,
                () -> groupMemberAppService.join("u2", groupId, null));
        assertEquals(CommErrorCode.COMM_GROUP_JOIN_NOT_ALLOWED.getCode(),
                joinBanned.getErrorCode().getCode());
        CommException postBanned = assertThrows(CommException.class, () -> groupAppService.createPost(
                "u1", groupId, CommPostCmd.builder().content("封禁期发帖").build()));
        assertEquals(CommErrorCode.COMM_GROUP_BANNED.getCode(), postBanned.getErrorCode().getCode());
        assertEquals(1, groupAppService.posts("u1", groupId, 0, 10).getTotal(), "封禁后存量可查看");

        groupAppService.unban(groupId, OPERATOR);
        assertEquals("NORMAL", groupAppService.detail(OPERATOR, groupId).getStatus());
        groupAppService.createPost("u1", groupId, CommPostCmd.builder().content("解封后发帖").build());

        groupAppService.forceDisband(groupId, OPERATOR);
        assertThrows(CommException.class, () -> groupAppService.detail(OPERATOR, groupId));
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comm_group_member WHERE group_id = ? AND status = 'REMOVED'",
                Integer.class, groupId), "强制解散解除全部成员关系（群主 + 成员）");

        CommGroupView ownerGroup = createGroup("群主解散圈", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        groupMemberAppService.join("u1", ownerGroup.getGroupId(), null);
        groupMemberAppService.disband(OPERATOR, ownerGroup.getGroupId());
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comm_group_member WHERE group_id = ? AND status = 'QUIT'",
                Integer.class, ownerGroup.getGroupId()), "群主解散成员关系标记退出（群主 + 成员）");
        assertThrows(CommException.class,
                () -> groupAppService.detail(OPERATOR, ownerGroup.getGroupId()));
    }

    @Test
    @DisplayName("AT-013：运营群组管理列表（类型/状态筛选、含私密群）")
    void 运营群组列表() {
        CommGroupView carFriend = createGroup("运营车友群", GroupType.CAR_FRIEND, GroupJoinMode.FREE, 10);
        createGroup("运营兴趣圈", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        createGroup("私密兴趣圈", GroupType.INTEREST, GroupJoinMode.PRIVATE, 10);

        assertEquals(3, groupAppService.mptList(null, null, null, 0, 10).getTotal());
        assertEquals(1, groupAppService.mptList("CAR_FRIEND", null, null, 0, 10).getTotal());
        assertEquals(1, groupAppService.mptList("INTEREST", null, "运营", 0, 10).getTotal());
        assertEquals(1, groupAppService.list(null, "INTEREST", null, 0, 10).getTotal(),
                "用户端列表排除私密群");

        groupAppService.ban(carFriend.getGroupId(), OPERATOR);
        assertEquals(1, groupAppService.mptList(null, "BANNED", null, 0, 10).getTotal());
    }

    @Test
    @DisplayName("AT-014：探索页只读服务（仅已发布、仅正常非私密群、群组 offset 分页）")
    void 探索页只读服务() {
        CommPostView published = publish(post("u1", "探索页帖子"));
        postAppService.create(post("u1", "待审核不入流"));

        CommCursorView<CommDiscoverFeedItemView> feed = discoverAppService.feed("latest", null, 10);
        assertEquals(1, feed.getItems().size());
        assertFalse(feed.isHasMore());
        assertNull(feed.getNextCursor());
        assertEquals(published.getPostId(), feed.getItems().get(0).getPost().getPostId());
        assertEquals(1, discoverAppService.feed("hot", null, 10).getItems().size());

        CommGroupView carFriend = createGroup("探索车友群", GroupType.CAR_FRIEND, GroupJoinMode.FREE, 10);
        createGroup("探索兴趣圈", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        createGroup("探索私密圈", GroupType.INTEREST, GroupJoinMode.PRIVATE, 10);
        assertEquals(2, discoverAppService.groups(null, 0, 10).getTotal(), "私密群不进入探索页");
        assertEquals(1, discoverAppService.groups("CAR_FRIEND", 0, 10).getTotal());
        assertEquals(carFriend.getGroupId(),
                discoverAppService.groups("CAR_FRIEND", 0, 10).getItems().get(0).getGroupId());
    }

    @Test
    @DisplayName("AT-015：探索页 /feed 游标翻页不重复不跳条、hot 可翻完、非法游标报错")
    void 探索页游标翻页() {
        for (int index = 0; index < 25; index++) {
            publish(post("u1", "游标帖子 " + index));
        }
        postAppService.create(post("u1", "待审核不入游标流"));

        List<String> latestIds = new ArrayList<>();
        String cursor = null;
        int pages = 0;
        boolean hasMore;
        do {
            CommCursorView<CommDiscoverFeedItemView> page = discoverAppService.feed("latest", cursor, 10);
            assertTrue(page.getItems().size() <= 10);
            page.getItems().forEach(item -> latestIds.add(item.getPost().getPostId()));
            cursor = page.getNextCursor();
            hasMore = page.isHasMore();
            pages++;
            if (hasMore) {
                assertNotNull(cursor, "hasMore 为真时必须返回 nextCursor");
            }
        } while (hasMore && pages < 10);
        assertEquals(25, latestIds.size(), "游标翻页不重复、不跳条");
        assertEquals(25, new HashSet<>(latestIds).size(), "游标翻页无重复条目");
        assertFalse(hasMore, "25 条 / 每批 10 应为 3 批后结束");
        assertEquals(3, pages);

        List<String> hotIds = new ArrayList<>();
        String hotCursor = null;
        int hotPages = 0;
        boolean hotMore;
        do {
            CommCursorView<CommDiscoverFeedItemView> page = discoverAppService.feed("hot", hotCursor, 10);
            page.getItems().forEach(item -> hotIds.add(item.getPost().getPostId()));
            hotCursor = page.getNextCursor();
            hotMore = page.isHasMore();
            hotPages++;
        } while (hotMore && hotPages < 10);
        assertEquals(25, new HashSet<>(hotIds).size(), "hot 游标翻页可翻完且无重复");
        assertFalse(hotMore);

        assertInvalidCursor("not-a-cursor");
        assertInvalidCursor("v1");
        // 真实游标篡改后拒绝
        String tampered = latestIds.isEmpty() ? "v1" : "x" + latestIds.get(0);
        assertInvalidCursor(tampered);
        // 游标与 type 不匹配同样拒绝
        String latestCursor = discoverAppService.feed("latest", null, 10).getNextCursor();
        if (latestCursor != null) {
            CommException mismatch = assertThrows(CommException.class,
                    () -> discoverAppService.feed("hot", latestCursor, 10));
            assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), mismatch.getErrorCode().getCode());
        }
    }

    @Test
    @DisplayName("AT-016：探索页作者信息单页一次批量、降级为空、部分未命中秋默缺省")
    void 探索页作者信息() {
        for (int index = 0; index < 25; index++) {
            publish(post("u" + (index % 3), "作者帖子 " + index));
        }
        // 发帖/审核链路的详情装配也会触发作者解析，计数前先清空调用记录，仅统计 /feed 翻页
        clearInvocations(ciamUserService);
        doAnswer(invocation -> {
            UserInfoBatchRequest request = invocation.getArgument(0);
            return request.getUserIds().stream()
                    .map(id -> UserBasicInfo.builder().userId(id).nickname("nick-" + id)
                            .avatarUrl("https://oss/" + id + ".png").userStatus(1).build())
                    .collect(Collectors.toList());
        }).when(ciamUserService).getUserInfos(any());

        List<String> ids = new ArrayList<>();
        String cursor = null;
        int pages = 0;
        boolean hasMore;
        do {
            CommCursorView<CommDiscoverFeedItemView> page = discoverAppService.feed("latest", cursor, 10);
            page.getItems().forEach(item -> {
                ids.add(item.getPost().getPostId());
                assertEquals("nick-" + item.getPost().getUserId(), item.getAuthorName());
                assertEquals("https://oss/" + item.getPost().getUserId() + ".png", item.getAuthorAvatarUrl());
            });
            cursor = page.getNextCursor();
            hasMore = page.isHasMore();
            pages++;
        } while (hasMore && pages < 10);
        assertEquals(25, ids.size());
        assertEquals(25, new HashSet<>(ids).size(), "作者信息不改变游标翻页结果");
        assertEquals(3, pages);
        // 单页 CIAM 调用次数 = 1（不出现 N+1）
        verify(ciamUserService, times(pages)).getUserInfos(any());

        // CIAM 不可用：/feed 仍正常返回，作者字段全 null
        doThrow(new IllegalStateException("CIAM down")).when(ciamUserService).getUserInfos(any());
        CommCursorView<CommDiscoverFeedItemView> degraded = discoverAppService.feed("latest", null, 10);
        assertEquals(10, degraded.getItems().size(), "CIAM 故障不使 /feed 失败或丢条");
        degraded.getItems().forEach(item -> {
            assertNull(item.getAuthorName());
            assertNull(item.getAuthorAvatarUrl());
        });

        // 部分未命中：缺失用户静默缺省（不伪造、不回退 userId）
        doAnswer(invocation -> {
            UserInfoBatchRequest request = invocation.getArgument(0);
            return List.of(UserBasicInfo.builder()
                    .userId(request.getUserIds().get(0)).nickname("only-one").build());
        }).when(ciamUserService).getUserInfos(any());
        CommCursorView<CommDiscoverFeedItemView> partial = discoverAppService.feed("latest", null, 10);
        String hitUserId = partial.getItems().get(0).getPost().getUserId();
        assertEquals("only-one", partial.getItems().get(0).getAuthorName());
        assertNull(partial.getItems().get(0).getAuthorAvatarUrl());
        partial.getItems().stream()
                .filter(item -> !hitUserId.equals(item.getPost().getUserId()))
                .forEach(item -> assertNull(item.getAuthorName(), "未命中作者静默缺省"));
    }

    @Test
    @DisplayName("AT-017：群帖列表公开只读、作者字段一次批量、置顶优先（MKT-COMM-DSN-CR-005）")
    void 群帖列表公开只读与作者() {
        CommGroupView group = createGroup("兴趣圈公开", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        String groupId = group.getGroupId();
        groupMemberAppService.join("u1", groupId, null);
        CommPostView first = publish(CommPostCmd.builder()
                .operator("u1").groupId(groupId).content("群帖 A").build());
        CommPostView second = publish(CommPostCmd.builder()
                .operator("u1").groupId(groupId).content("群帖 B").build());
        groupAppService.pin(OPERATOR, groupId, first.getPostId(), true);
        // 待审核帖子不入群内流
        groupAppService.createPost("u1", groupId, CommPostCmd.builder().content("待审核群帖").build());
        stubAuthors();

        clearInvocations(ciamUserService);
        CommPageView<CommPostView> page = groupAppService.posts("", groupId, 0, 10);
        assertEquals(2, page.getTotal(), "仅返回已发布帖子，匿名可读");
        assertEquals(first.getPostId(), page.getItems().get(0).getPostId(), "群内置顶优先");
        assertEquals(second.getPostId(), page.getItems().get(1).getPostId());
        page.getItems().forEach(view -> {
            assertEquals("nick-" + view.getUserId(), view.getAuthorName(), "作者昵称来自 CIAM");
            assertEquals("https://oss/" + view.getUserId() + ".png", view.getAuthorAvatarUrl());
            assertFalse(view.isLiked(), "无 viewer 时 liked=false");
            assertFalse(view.isFavorited(), "无 viewer 时 favorited=false");
            assertFalse(view.isFollowed(), "无 viewer 时 followed=false");
        });
        // 单次列表请求对 CIAM 的调用次数 = 1（不出现 N+1）
        verify(ciamUserService, times(1)).getUserInfos(any());

        // 非成员登录态同样可读，互动标志一律 false
        CommPageView<CommPostView> nonMember = groupAppService.posts("u3", groupId, 0, 10);
        assertEquals(2, nonMember.getTotal());
        nonMember.getItems().forEach(view -> {
            assertFalse(view.isLiked());
            assertFalse(view.isFavorited());
            assertFalse(view.isFollowed());
        });
    }

    @Test
    @DisplayName("AT-018：群帖详情匿名只读、帖子∪评论作者合并为一次批量")
    void 群帖详情作者合并() {
        CommGroupView group = createGroup("兴趣圈详情", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        String groupId = group.getGroupId();
        groupMemberAppService.join("u1", groupId, null);
        groupMemberAppService.join("u2", groupId, null);
        CommPostView published = publish(CommPostCmd.builder()
                .operator("u1").groupId(groupId).content("群帖详情").build());
        commentAppService.create(CommCommentCmd.builder()
                .postId(published.getPostId()).content("群内评论").operator("u2").build());
        stubAuthors();

        clearInvocations(ciamUserService);
        CommPostDetailView detail = postAppService.detail("", published.getPostId());
        assertEquals(published.getPostId(), detail.getPost().getPostId());
        assertEquals("nick-u1", detail.getPost().getAuthorName());
        assertEquals("https://oss/u1.png", detail.getPost().getAuthorAvatarUrl());
        assertFalse(detail.getPost().isLiked());
        assertEquals(1, detail.getComments().getItems().size());
        assertEquals("nick-u2", detail.getComments().getItems().get(0).getAuthorName());
        assertEquals("https://oss/u2.png", detail.getComments().getItems().get(0).getAuthorAvatarUrl());
        // 详情：帖子作者 ∪ 评论作者合并后仅一次批量
        verify(ciamUserService, times(1)).getUserInfos(any());
    }

    @Test
    @DisplayName("AT-019：群帖读放开不影响写权限；CIAM 降级作者为 null；群解散 104019")
    void 群帖只读边界() {
        CommGroupView group = createGroup("兴趣圈边界", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        String groupId = group.getGroupId();
        groupMemberAppService.join("u1", groupId, null);
        CommPostView published = publish(CommPostCmd.builder()
                .operator("u1").groupId(groupId).content("边界群帖").build());

        // 写权限不变：非成员发帖/评论/置顶一律 104020
        CommException createDenied = assertThrows(CommException.class,
                () -> groupAppService.createPost("u2", groupId,
                        CommPostCmd.builder().content("非成员发帖").build()));
        assertEquals(CommErrorCode.COMM_GROUP_NOT_MEMBER.getCode(), createDenied.getErrorCode().getCode());
        CommException commentDenied = assertThrows(CommException.class,
                () -> commentAppService.create(CommCommentCmd.builder()
                        .postId(published.getPostId()).content("非成员评论").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_GROUP_NOT_MEMBER.getCode(), commentDenied.getErrorCode().getCode());
        CommException pinDenied = assertThrows(CommException.class,
                () -> groupAppService.pin("u2", groupId, published.getPostId(), true));
        assertEquals(CommErrorCode.COMM_GROUP_NOT_MEMBER.getCode(), pinDenied.getErrorCode().getCode());

        // CIAM 降级：列表仍 200，作者字段全 null
        doThrow(new IllegalStateException("CIAM down")).when(ciamUserService).getUserInfos(any());
        CommPageView<CommPostView> degraded = groupAppService.posts("", groupId, 0, 10);
        assertEquals(1, degraded.getTotal(), "CIAM 故障不使群帖列表失败或丢条");
        assertNull(degraded.getItems().get(0).getAuthorName());
        assertNull(degraded.getItems().get(0).getAuthorAvatarUrl());

        // 群解散后 104019
        groupMemberAppService.disband(OPERATOR, groupId);
        CommException disbanded = assertThrows(CommException.class,
                () -> groupAppService.posts("", groupId, 0, 10));
        assertEquals(CommErrorCode.COMM_GROUP_NOT_FOUND.getCode(), disbanded.getErrorCode().getCode());
    }

    @Test
    @DisplayName("AT-020：运营发帖免审直发、来源落库、话题计数、信息流可见且不入待审")
    void 运营发帖() {
        stubAuthors();
        CommPostView created = postAppService.createByOperator(CommOperatorPostCmd.builder()
                .authorUserId("u_official").operator(OPERATOR).content("官方公告 #活动#").build());

        assertEquals(PostStatus.PUBLISHED.name(), created.getStatus(), "免审直发");
        assertEquals("OPERATOR", created.getSource());
        assertEquals("u_official", created.getUserId(), "作者为选择的账号，不是操作人");
        assertEquals("OPERATOR", jdbcTemplate.queryForObject(
                "SELECT source FROM comm_post WHERE post_id = ?", String.class, created.getPostId()));
        assertEquals(OPERATOR, jdbcTemplate.queryForObject(
                "SELECT review_user FROM comm_post WHERE post_id = ?", String.class, created.getPostId()),
                "审计：审核人记后台操作人");
        assertEquals(OPERATOR, jdbcTemplate.queryForObject(
                "SELECT create_by FROM comm_post WHERE post_id = ?", String.class, created.getPostId()));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT post_count FROM comm_topic WHERE name = '活动'", Integer.class), "话题计数 +1");
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comm_post_stat WHERE post_id = ?", Integer.class, created.getPostId()));

        // 已发布口径：立即进入 APP 信息流
        CommPageView<CommPostView> feed = feedAppService.feed("u_reader", "LATEST", 0, 10);
        assertEquals(1, feed.getTotal());
        assertEquals(created.getPostId(), feed.getItems().get(0).getPostId());

        // 待审列表不含运营直发内容；内容管理可按来源筛选
        assertEquals(0, postAppService.reviewList(PostStatus.PENDING_REVIEW, null, null, null, null, 0, 10)
                .getTotal());
        assertEquals(1, postAppService.reviewList(PostStatus.PUBLISHED, PostSource.OPERATOR,
                null, null, null, 0, 10).getTotal());
        assertEquals(0, postAppService.reviewList(PostStatus.PUBLISHED, PostSource.USER,
                null, null, null, 0, 10).getTotal());

        // 不向作者发「审核结果」通知
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comm_notification WHERE user_id = 'u_official' AND type = 'POST_REVIEW'",
                Integer.class));
    }

    @Test
    @DisplayName("AT-021：运营编辑保持已发布并重算话题；用户发布的帖子拒绝改写")
    void 运营编辑保持已发布() {
        stubAuthors();
        CommPostView created = postAppService.createByOperator(CommOperatorPostCmd.builder()
                .authorUserId("u_official").operator(OPERATOR).content("原标题 #旧话题#").build());
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT post_count FROM comm_topic WHERE name = '旧话题'", Integer.class));

        CommPostView updated = postAppService.updateByOperator(CommOperatorPostCmd.builder()
                .postId(created.getPostId()).authorUserId("u_official").operator(OPERATOR)
                .content("新标题 #新话题#").build());

        assertEquals("新标题 #新话题#", updated.getContent());
        assertEquals(PostStatus.PUBLISHED.name(), updated.getStatus(), "编辑不重新送审");
        assertEquals("OPERATOR", jdbcTemplate.queryForObject(
                "SELECT source FROM comm_post WHERE post_id = ?", String.class, created.getPostId()));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT post_count FROM comm_topic WHERE name = '旧话题'", Integer.class), "旧话题计数回退");
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT post_count FROM comm_topic WHERE name = '新话题'", Integer.class), "新话题计数 +1");

        // 用户发布的帖子不允许通过后台编辑入口改写
        CommPostView userPost = publish(post("u1", "用户帖子"));
        CommException denied = assertThrows(CommException.class,
                () -> postAppService.updateByOperator(CommOperatorPostCmd.builder()
                        .postId(userPost.getPostId()).operator(OPERATOR).content("后台改写").build()));
        assertEquals(CommErrorCode.COMM_NO_PERMISSION.getCode(), denied.getErrorCode().getCode());
    }

    @Test
    @DisplayName("AT-022：作者不存在 104029、作者封禁 104008、封禁群 104024、拦截级敏感词 104005")
    void 运营发帖异常面() {
        // 作者账号不存在（CIAM 未命中）
        doAnswer(invocation -> List.of()).when(ciamUserService).getUserInfos(any());
        CommException authorMissing = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_missing").operator(OPERATOR).content("公告").build()));
        assertEquals(CommErrorCode.COMM_AUTHOR_NOT_FOUND.getCode(), authorMissing.getErrorCode().getCode());
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM comm_post", Integer.class));

        // 作者禁言/封禁生效中（不豁免）
        stubAuthors();
        userBanAppService.ban(CommBanCmd.builder()
                .userId("u_official").banType(BanType.MUTE).reason("刷屏").operator(OPERATOR).build());
        CommException authorBanned = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_official").operator(OPERATOR).content("公告").build()));
        assertEquals(CommErrorCode.COMM_USER_BANNED.getCode(), authorBanned.getErrorCode().getCode());
        userBanAppService.unban("u_official", OPERATOR);

        // 封禁群禁止新增内容（运营非成员也不得绕过）
        CommGroupView group = createGroup("封禁群", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        groupAppService.ban(group.getGroupId(), OPERATOR);
        CommException groupBanned = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_official").operator(OPERATOR)
                        .content("群公告").groupId(group.getGroupId()).build()));
        assertEquals(CommErrorCode.COMM_GROUP_BANNED.getCode(), groupBanned.getErrorCode().getCode());

        // 群不存在/已解散
        CommException groupMissing = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_official").operator(OPERATOR)
                        .content("群公告").groupId("g_missing").build()));
        assertEquals(CommErrorCode.COMM_GROUP_NOT_FOUND.getCode(), groupMissing.getErrorCode().getCode());

        // 拦截级敏感词（免审不等于免检）
        sensitiveWordAppService.create(CommSensitiveWordCmd.builder()
                .word("违禁词").level(SensitiveLevel.BLOCK).operator(OPERATOR).build());
        CommException blocked = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_official").operator(OPERATOR).content("含违禁词公告").build()));
        assertEquals(CommErrorCode.COMM_SENSITIVE_HIT.getCode(), blocked.getErrorCode().getCode());
    }

    private void assertInvalidCursor(String cursor) {
        CommException exception = assertThrows(CommException.class,
                () -> discoverAppService.feed("latest", cursor, 10));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
    }

    private CommGroupView createGroup(String name, GroupType groupType, GroupJoinMode joinMode, int memberLimit) {
        when(mdmCarLineClient.getByCode("CL_1")).thenReturn(CarLineResponse.builder()
                .code("CL_1").name("星舰 7").build());
        return groupAppService.create(CommGroupCmd.builder()
                .operator(OPERATOR)
                .name(name)
                .groupType(groupType)
                .vehicleSeriesId(groupType == GroupType.CAR_FRIEND ? "CL_1" : null)
                .joinMode(joinMode)
                .memberLimit(memberLimit)
                .build());
    }

    private CommPostView publish(CommPostCmd cmd) {
        CommPostView pending = postAppService.create(cmd);
        return postAppService.review(CommReviewCmd.builder()
                .targetId(pending.getPostId()).approved(true).operator(OPERATOR).build());
    }

    private CommPostCmd post(String userId, String content) {
        return CommPostCmd.builder().operator(userId).content(content).build();
    }

    /** CIAM 作者信息 mock：按 userId 返回昵称/头像（MKT-COMM-DSN-CR-005） */
    private void stubAuthors() {
        doAnswer(invocation -> {
            UserInfoBatchRequest request = invocation.getArgument(0);
            return request.getUserIds().stream()
                    .map(id -> UserBasicInfo.builder().userId(id).nickname("nick-" + id)
                            .avatarUrl("https://oss/" + id + ".png").userStatus(1).build())
                    .collect(Collectors.toList());
        }).when(ciamUserService).getUserInfos(any());
    }

    private void assertUnique(String table, String index) {
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT index_name) FROM information_schema.statistics"
                        + " WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?"
                        + " AND non_unique = 0",
                Integer.class, table, index), table + "." + index);
    }

    @Test
    @DisplayName("AT-034：三域聚合搜索——帖子已发布、话题正常且按帖子数倒序、群组正常且非私密，三域 total 准确且独立分页")
    void 聚合搜索三域() {
        CommPostView first = publish(post("u1", "星舰提车作业 #星舰#"));
        CommPostView second = publish(post("u2", "星舰续航实测 #星舰#"));
        CommPostView third = publish(post("u3", "星舰配件清单 #星舰配件#"));
        CommPostView pending = postAppService.create(post("u4", "星舰待审核内容"));
        CommPostView unrelated = publish(post("u5", "完全无关的内容"));

        createGroup("星舰车友群", GroupType.CAR_FRIEND, GroupJoinMode.FREE, 10);
        createGroup("星舰兴趣圈", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        createGroup("星舰私密圈", GroupType.INTEREST, GroupJoinMode.PRIVATE, 10);

        CommSearchResultView result = searchAppService.search(null, "星舰", 0, 2, 0, 10, 0, 10);

        assertEquals(3, result.getPosts().getTotal(), "仅已发布帖子参与搜索");
        List<String> postIds = result.getPosts().getItems().stream()
                .map(CommPostView::getPostId).collect(Collectors.toList());
        assertEquals(2, postIds.size(), "帖子域独立分页生效");
        assertEquals(List.of(third.getPostId(), second.getPostId()), postIds,
                "帖子域按发布时间倒序（同时刻按 id 倒序）");
        assertFalse(postIds.contains(pending.getPostId()), "待审核帖子不得出现在搜索结果");
        assertFalse(postIds.contains(unrelated.getPostId()), "未命中关键词的帖子不得出现");

        CommSearchResultView secondPage = searchAppService.search(null, "星舰", 1, 2, 0, 10, 0, 10);
        assertEquals(1, secondPage.getPosts().getItems().size(), "帖子域第二页剩 1 条");
        assertEquals(3, secondPage.getPosts().getTotal());

        assertEquals(2, result.getTopics().getTotal(), "仅正常状态话题参与搜索");
        assertEquals("星舰", result.getTopics().getItems().get(0).getName(), "话题按帖子数倒序");
        assertEquals(2, result.getTopics().getItems().get(0).getPostCount());
        assertEquals("星舰配件", result.getTopics().getItems().get(1).getName());
        assertEquals(1, result.getTopics().getItems().get(1).getPostCount());

        assertEquals(2, result.getGroups().getTotal(), "私密群不进入聚合搜索");
        assertTrue(result.getGroups().getItems().stream()
                .allMatch(item -> item.getName().contains("星舰")));
        assertTrue(result.getGroups().getItems().stream()
                        .anyMatch(item -> "星舰 7".equals(item.getVehicleSeriesName())),
                "车系展示名复用既有装配（EDD-MDM 只读）");

        CommSearchResultView independent = searchAppService.search(null, "星舰", 0, 1, 0, 1, 1, 1);
        assertEquals(1, independent.getPosts().getItems().size());
        assertEquals(1, independent.getTopics().getItems().size());
        assertEquals(1, independent.getGroups().getItems().size(), "群组域独立翻页到第二页仍有 1 条");
        assertEquals(2, independent.getGroups().getTotal());
    }

    @Test
    @DisplayName("AT-035：帖子搜索排除双向拉黑（有 viewer）、无 viewer 不排除；话题/群组仅返回正常状态")
    void 聚合搜索拉黑与状态() {
        CommPostView mine = publish(post("u1", "星舰拉黑测试一"));
        CommPostView blockedByMe = publish(post("u3", "星舰拉黑测试二"));
        CommPostView blockedMe = publish(post("u4", "星舰拉黑测试三"));

        interactionAppService.block(CommFollowCmd.builder().targetUserId("u3").operator("u1").build());
        interactionAppService.block(CommFollowCmd.builder().targetUserId("u1").operator("u4").build());

        CommSearchResultView withViewer = searchAppService.search("u1", "星舰拉黑测试", 0, 10, 0, 10, 0, 10);
        assertEquals(1, withViewer.getPosts().getTotal(), "双向拉黑内容均被排除");
        assertEquals(mine.getPostId(), withViewer.getPosts().getItems().get(0).getPostId());

        CommSearchResultView anonymous = searchAppService.search(null, "星舰拉黑测试", 0, 10, 0, 10, 0, 10);
        List<String> anonymousIds = anonymous.getPosts().getItems().stream()
                .map(CommPostView::getPostId).collect(Collectors.toList());
        assertEquals(3, anonymous.getPosts().getTotal(), "无 viewer 不排除拉黑");
        assertTrue(anonymousIds.containsAll(List.of(mine.getPostId(), blockedByMe.getPostId(),
                blockedMe.getPostId())));

        // 话题：正常状态可搜到，封禁后不进入搜索
        String topicId = publishTopic("星舰封禁话题");
        assertEquals(1, searchAppService.search(null, "星舰封禁话题", 0, 10, 0, 10, 0, 10)
                .getTopics().getTotal(), "正常状态话题可被搜到");
        topicAppService.ban(topicId, OPERATOR);
        assertEquals(0, searchAppService.search(null, "星舰封禁话题", 0, 10, 0, 10, 0, 10)
                .getTopics().getTotal(), "封禁话题不参与搜索");

        // 群组封禁后不进入搜索
        CommGroupView banned = createGroup("星舰封禁群", GroupType.INTEREST, GroupJoinMode.FREE, 10);
        assertEquals(1, searchAppService.search(null, "星舰封禁群", 0, 10, 0, 10, 0, 10)
                .getGroups().getTotal());
        groupAppService.ban(banned.getGroupId(), OPERATOR);
        assertEquals(0, searchAppService.search(null, "星舰封禁群", 0, 10, 0, 10, 0, 10)
                .getGroups().getTotal(), "封禁群组不参与搜索");
    }

    @Test
    @DisplayName("AT-036：空结果（total=0 且 items=[]）与降级（fallback null）区分；关键词非法/超长 104011")
    void 聚合搜索空结果与降级() {
        CommSearchResultView empty = searchAppService.search("u1", "不存在关键词zzz", 0, 10, 0, 10, 0, 10);
        assertEquals(0, empty.getPosts().getTotal());
        assertEquals(0, empty.getTopics().getTotal());
        assertEquals(0, empty.getGroups().getTotal());
        assertTrue(empty.getPosts().getItems().isEmpty());
        assertTrue(empty.getTopics().getItems().isEmpty());
        assertTrue(empty.getGroups().getItems().isEmpty());

        CommunitySearchService fallback = new CommunitySearchServiceFallbackFactory()
                .create(new IllegalStateException("mkt-comm unavailable"));
        assertNull(fallback.search("星舰", "u1", 0, 10, 0, 10, 0, 10),
                "降级返回 null，可与 total=0 的空结果区分");

        assertSearchInvalidArgument("星");
        assertSearchInvalidArgument("x".repeat(65));
        assertSearchInvalidArgument("   ");
    }

    /**
     * 创建话题（运营建话题）以便验证封禁后不进入搜索
     */
    private String publishTopic(String name) {
        return topicAppService.create(CommTopicCmd.builder()
                .name(name).operator(OPERATOR).build()).getTopicId();
    }

    private void assertSearchInvalidArgument(String keyword) {
        CommException exception = assertThrows(CommException.class,
                () -> searchAppService.search(null, keyword, 0, 10, 0, 10, 0, 10));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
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

    private CmsActivityTargetResponse activityTarget(boolean exists, boolean interactable,
                                                     boolean commentable, boolean likeable) {
        return CmsActivityTargetResponse.builder()
                .activityId("ca_it_1").exists(exists).interactable(interactable)
                .commentable(commentable).likeable(likeable).build();
    }

    private long statCount(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    @Test
    @DisplayName("AT-023：活动评论先审后发——待审不计数、本人可见他人不可见、通过后计数 +1")
    void 活动评论先审后发() {
        when(cmsActivityTargetClient.getTarget("ca_it_1")).thenReturn(activityTarget(true, true, true, true));
        CommCommentView created = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("活动很棒").operator("u_act_1").build());
        assertEquals(CommentStatus.PENDING.name(), created.getStatus());
        assertNull(created.getPostId());
        assertEquals("ACTIVITY", created.getBizType());
        assertEquals(0L, statCount("SELECT COUNT(*) FROM comm_interaction_stat"));
        assertEquals(1L, commentAppService.listByTarget("u_act_1", BizType.ACTIVITY, "ca_it_1", 0, 10).getTotal());
        assertEquals(0L, commentAppService.listByTarget("u_act_2", BizType.ACTIVITY, "ca_it_1", 0, 10).getTotal());

        commentAppService.review(CommReviewCmd.builder()
                .targetId(created.getCommentId()).approved(true).operator(OPERATOR).build());
        assertEquals(1L, statCount("SELECT comment_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
        assertEquals(1L, commentAppService.listByTarget("u_act_2", BizType.ACTIVITY, "ca_it_1", 0, 10).getTotal());
        // 计数隔离：不得写入帖子统计
        assertEquals(0L, statCount("SELECT COUNT(*) FROM comm_post_stat"));

        CommCommentView rejected = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("第二条").operator("u_act_1").build());
        commentAppService.review(CommReviewCmd.builder()
                .targetId(rejected.getCommentId()).approved(false).operator(OPERATOR).build());
        assertEquals(1L, statCount("SELECT comment_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
    }

    @Test
    @DisplayName("AT-024：敏感词矩阵——无命中待审、转人工待审、拦截级拒绝不落库")
    void 活动评论敏感词矩阵() {
        when(cmsActivityTargetClient.getTarget("ca_it_1")).thenReturn(activityTarget(true, true, true, true));
        sensitiveWordAppService.create(CommSensitiveWordCmd.builder()
                .word("活动敏感").level(SensitiveLevel.MANUAL).category("默认").operator(OPERATOR).build());
        sensitiveWordAppService.create(CommSensitiveWordCmd.builder()
                .word("活动违规").level(SensitiveLevel.BLOCK).category("默认").operator(OPERATOR).build());

        CommCommentView manual = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("含活动敏感词").operator("u_act_1").build());
        assertEquals(CommentStatus.PENDING.name(), manual.getStatus());

        CommException blocked = assertThrows(CommException.class, () -> commentAppService.create(
                CommCommentCmd.builder().bizType(BizType.ACTIVITY).bizId("ca_it_1")
                        .content("含活动违规词").operator("u_act_1").build()));
        assertEquals(CommErrorCode.COMM_SENSITIVE_HIT.getCode(), blocked.getErrorCode().getCode());
        assertEquals(1L, statCount("SELECT COUNT(*) FROM comm_comment"));
    }

    @Test
    @DisplayName("AT-025：计数隔离——活动互动不进帖子统计、热榜/信息流不变、看板单列")
    void 活动互动计数隔离() {
        when(cmsActivityTargetClient.getTarget("ca_it_1")).thenReturn(activityTarget(true, true, true, true));
        CommPostView post = postAppService.create(CommPostCmd.builder()
                .content("帖子内容").operator("u_act_1").build());
        postAppService.review(CommReviewCmd.builder()
                .targetId(post.getPostId()).approved(true).operator(OPERATOR).build());
        // 确保帖子统计行存在（帖子统计仅在首次互动时 ensure），再写入一条帖子评论作为对照
        interactionAppService.favorite(CommFavoriteCmd.builder()
                .postId(post.getPostId()).operator("u_act_1").build());
        interactionAppService.unfavorite("u_act_1", post.getPostId());
        commentAppService.create(CommCommentCmd.builder()
                .postId(post.getPostId()).content("帖子评论").operator("u_act_2").build());

        interactionAppService.like(CommTargetCmd.builder()
                .targetType(TargetType.ACTIVITY).targetId("ca_it_1").operator("u_act_1").build());
        interactionAppService.like(CommTargetCmd.builder()
                .targetType(TargetType.ACTIVITY).targetId("ca_it_1").operator("u_act_2").build());
        CommCommentView activityComment = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("活动评论").operator("u_act_2").build());
        commentAppService.review(CommReviewCmd.builder()
                .targetId(activityComment.getCommentId()).approved(true).operator(OPERATOR).build());

        assertEquals(2L, statCount("SELECT like_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
        assertEquals(1L, statCount("SELECT comment_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
        // 帖子统计仅含帖子自身互动：点赞数为 0（活动点赞 2 次全部落在活动统计）
        assertEquals(0L, statCount("SELECT like_count FROM comm_post_stat WHERE post_id = ?", post.getPostId()));
        assertEquals(1L, statCount("SELECT comment_count FROM comm_post_stat WHERE post_id = ?", post.getPostId()));

        // 热榜/信息流只统计帖子：活动目标不在帖子流中
        List<String> hotIds = discoverAppService.feed("hot", null, 20).getItems().stream()
                .map(item -> item.getPost().getPostId()).collect(Collectors.toList());
        assertTrue(hotIds.contains(post.getPostId()));
        assertFalse(hotIds.contains("ca_it_1"));

        CommDashboardView dashboard = dashboardAppService.dashboard("DAY", 30);
        assertEquals(1L, dashboard.getCommentCount());
        assertEquals(1L, dashboard.getActivityInteraction().getCommentCount());
        assertEquals(2L, dashboard.getActivityInteraction().getLikeCount());
        assertNotNull(dashboard.getLikeCount());
    }

    @Test
    @DisplayName("AT-026：同用户并发点赞活动仅一条关系、计数为 1")
    void 活动点赞并发幂等() throws Exception {
        when(cmsActivityTargetClient.getTarget("ca_it_1")).thenReturn(activityTarget(true, true, true, true));
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int index = 0; index < threads; index++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                interactionAppService.like(CommTargetCmd.builder()
                        .targetType(TargetType.ACTIVITY).targetId("ca_it_1").operator("u_act_1").build());
                return null;
            }));
        }
        ready.await();
        start.countDown();
        for (Future<?> future : futures) {
            future.get();
        }
        pool.shutdown();
        assertEquals(1L, statCount("SELECT COUNT(*) FROM comm_like WHERE target_id = ?", "ca_it_1"));
        assertEquals(1L, statCount("SELECT like_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
        CommLikeView unlike = interactionAppService.unlike("u_act_1", TargetType.ACTIVITY, "ca_it_1");
        assertFalse(unlike.isLiked());
        assertEquals(0L, statCount("SELECT like_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
        interactionAppService.unlike("u_act_1", TargetType.ACTIVITY, "ca_it_1");
        assertEquals(0L, statCount("SELECT like_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
    }

    @Test
    @DisplayName("AT-027：降级 fail-closed——不存在/不可互动/上游异常均拒绝且零落库")
    void 活动目标降级() {
        when(cmsActivityTargetClient.getTarget("ca_it_1"))
                .thenReturn(activityTarget(false, false, false, false));
        assertEquals(CommErrorCode.COMM_TARGET_NOT_FOUND.getCode(),
                assertThrows(CommException.class, () -> interactionAppService.like(CommTargetCmd.builder()
                        .targetType(TargetType.ACTIVITY).targetId("ca_it_1").operator("u_act_1").build()))
                        .getErrorCode().getCode());

        activityTargetCache.clear();
        when(cmsActivityTargetClient.getTarget("ca_it_1"))
                .thenReturn(activityTarget(true, false, true, true));
        assertEquals(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE.getCode(),
                assertThrows(CommException.class, () -> commentAppService.create(CommCommentCmd.builder()
                        .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("评论").operator("u_act_1").build()))
                        .getErrorCode().getCode());

        activityTargetCache.clear();
        when(cmsActivityTargetClient.getTarget("ca_it_1")).thenThrow(new IllegalStateException("timeout"));
        assertEquals(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE.getCode(),
                assertThrows(CommException.class, () -> interactionAppService.like(CommTargetCmd.builder()
                        .targetType(TargetType.ACTIVITY).targetId("ca_it_1").operator("u_act_1").build()))
                        .getErrorCode().getCode());

        assertEquals(0L, statCount("SELECT COUNT(*) FROM comm_comment"));
        assertEquals(0L, statCount("SELECT COUNT(*) FROM comm_like"));
        assertEquals(0L, statCount("SELECT COUNT(*) FROM comm_interaction_stat"));
    }

    @Test
    @DisplayName("AT-028：举报边界——活动本体不可举报，活动评论可举报并下架且只回减活动计数")
    void 活动评论举报边界() {
        when(cmsActivityTargetClient.getTarget("ca_it_1")).thenReturn(activityTarget(true, true, true, true));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(),
                assertThrows(CommException.class, () -> reportAppService.report(CommReportCmd.builder()
                        .targetType(TargetType.ACTIVITY).targetId("ca_it_1").reason("违规")
                        .operator("u_act_2").build())).getErrorCode().getCode());
        assertEquals(0L, statCount("SELECT COUNT(*) FROM comm_report"));

        CommCommentView comment = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("被举报评论").operator("u_act_1").build());
        commentAppService.review(CommReviewCmd.builder()
                .targetId(comment.getCommentId()).approved(true).operator(OPERATOR).build());
        assertEquals(1L, statCount("SELECT comment_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));

        reportAppService.report(CommReportCmd.builder()
                .targetType(TargetType.COMMENT).targetId(comment.getCommentId())
                .reason("违规").operator("u_act_2").build());
        String reportId = jdbcTemplate.queryForObject(
                "SELECT report_id FROM comm_report WHERE target_id = ?", String.class, comment.getCommentId());
        reportAppService.handle(CommReportCmd.builder().reportId(reportId)
                .handleResult(ReportHandleResult.OFFLINE).operator(OPERATOR).build());
        assertEquals(0L, statCount("SELECT comment_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
        assertEquals(0L, statCount("SELECT COUNT(*) FROM comm_post_stat"));
        assertEquals("HIDDEN", jdbcTemplate.queryForObject(
                "SELECT status FROM comm_comment WHERE comment_id = ?", String.class, comment.getCommentId()));
    }

    @Test
    @DisplayName("AT-029：活动下线后历史评论只读，写路径拒绝且读路径不调用 mkt-cms")
    void 活动下线只读() {
        when(cmsActivityTargetClient.getTarget("ca_it_1")).thenReturn(activityTarget(true, true, true, true));
        CommCommentView comment = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("历史评论").operator("u_act_1").build());
        commentAppService.review(CommReviewCmd.builder()
                .targetId(comment.getCommentId()).approved(true).operator(OPERATOR).build());

        activityTargetCache.clear();
        when(cmsActivityTargetClient.getTarget("ca_it_1"))
                .thenReturn(activityTarget(true, false, false, false));
        org.mockito.Mockito.clearInvocations(cmsActivityTargetClient);

        assertEquals(1L, commentAppService.listByTarget("u_act_2", BizType.ACTIVITY, "ca_it_1", 0, 10).getTotal());
        assertEquals(0L, commentAppService.replies("u_act_2", comment.getCommentId(), 0, 10).getTotal());
        assertEquals(1L, statCount("SELECT comment_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
        verify(cmsActivityTargetClient, never()).getTarget(anyString());

        assertEquals(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE.getCode(),
                assertThrows(CommException.class, () -> commentAppService.create(CommCommentCmd.builder()
                        .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("新评论").operator("u_act_2").build()))
                        .getErrorCode().getCode());
        assertEquals(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE.getCode(),
                assertThrows(CommException.class, () -> interactionAppService.like(CommTargetCmd.builder()
                        .targetType(TargetType.ACTIVITY).targetId("ca_it_1").operator("u_act_2").build()))
                        .getErrorCode().getCode());
    }

    @Test
    @DisplayName("AT-030：V1.3.0 迁移——列/索引/统计表落地，回填与幂等约束正确")
    void 迁移结构核对() {
        assertEquals(2L, statCount("SELECT COUNT(*) FROM information_schema.columns"
                + " WHERE table_schema = DATABASE() AND table_name = 'comm_comment'"
                + " AND column_name IN ('biz_type','biz_id')"));
        assertEquals("YES", jdbcTemplate.queryForObject("SELECT is_nullable FROM information_schema.columns"
                + " WHERE table_schema = DATABASE() AND table_name = 'comm_comment' AND column_name = 'post_id'",
                String.class));
        assertEquals(2L, statCount("SELECT COUNT(DISTINCT index_name) FROM information_schema.statistics"
                + " WHERE table_schema = DATABASE() AND table_name = 'comm_comment'"
                + " AND index_name IN ('idx_comment_biz_root','idx_comment_biz_status_time')"));
        assertNotNull(jdbcTemplate.queryForObject("SELECT description FROM flyway_schema_history"
                + " WHERE version = '1.3.0'", String.class));
        assertEquals(1L, statCount("SELECT COUNT(DISTINCT index_name) FROM information_schema.statistics"
                + " WHERE table_schema = DATABASE() AND table_name = 'comm_interaction_stat'"
                + " AND index_name = 'uk_interaction_stat_target'"));

        CommPostView post = postAppService.create(CommPostCmd.builder()
                .content("迁移核对").operator("u_act_1").build());
        postAppService.review(CommReviewCmd.builder()
                .targetId(post.getPostId()).approved(true).operator(OPERATOR).build());
        CommCommentView comment = commentAppService.create(CommCommentCmd.builder()
                .postId(post.getPostId()).content("帖子评论").operator("u_act_2").build());
        assertEquals("POST", jdbcTemplate.queryForObject(
                "SELECT biz_type FROM comm_comment WHERE comment_id = ?", String.class, comment.getCommentId()));
        assertEquals(post.getPostId(), jdbcTemplate.queryForObject(
                "SELECT biz_id FROM comm_comment WHERE comment_id = ?", String.class, comment.getCommentId()));
        assertEquals(post.getPostId(), jdbcTemplate.queryForObject(
                "SELECT post_id FROM comm_comment WHERE comment_id = ?", String.class, comment.getCommentId()));

        // 索引可命中（FORCE INDEX 验证索引定义可用）
        List<java.util.Map<String, Object>> plans = jdbcTemplate.queryForList(
                "EXPLAIN SELECT comment_id FROM comm_comment FORCE INDEX (idx_comment_biz_root)"
                        + " WHERE biz_type = 'POST' AND biz_id = ? AND root_id = '0'"
                        + " AND status = 'VISIBLE' ORDER BY create_time DESC", post.getPostId());
        assertFalse(plans.isEmpty());
        assertEquals("idx_comment_biz_root", plans.get(0).get("key"));
    }

    @Test
    @DisplayName("AT-031：评论审核「来源」筛选仅传 bizType 也生效（仓储层 SQL）")
    void 评论审核来源筛选() {
        when(cmsActivityTargetClient.getTarget("ca_it_1")).thenReturn(activityTarget(true, true, true, true));
        CommPostView post = postAppService.create(CommPostCmd.builder()
                .content("帖子内容").operator("u_act_1").build());
        postAppService.review(CommReviewCmd.builder()
                .targetId(post.getPostId()).approved(true).operator(OPERATOR).build());
        commentAppService.create(CommCommentCmd.builder()
                .postId(post.getPostId()).content("帖子评论").operator("u_act_2").build());
        commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("活动评论").operator("u_act_1").build());

        // 仅按来源筛选（MPT-UI「来源」下拉只传 bizType，不传 bizId）
        CommPageView<CommCommentView> onlyActivity = commentAppService.reviewList(
                null, BizType.ACTIVITY, null, null, 0, 20);
        assertEquals(1L, onlyActivity.getTotal());
        assertEquals("ACTIVITY", onlyActivity.getItems().get(0).getBizType());

        CommPageView<CommCommentView> onlyPost = commentAppService.reviewList(
                null, BizType.POST, null, null, 0, 20);
        assertEquals(1L, onlyPost.getTotal());
        assertEquals("POST", onlyPost.getItems().get(0).getBizType());

        CommPageView<CommCommentView> all = commentAppService.reviewList(null, null, null, null, 0, 20);
        assertEquals(2L, all.getTotal());
    }

    @Test
    @DisplayName("AT-032：批量审核逐条独立事务——部分成功仍落库且不影响其它条目")
    void 批量审核部分成功() {
        when(cmsActivityTargetClient.getTarget("ca_it_1")).thenReturn(activityTarget(true, true, true, true));
        CommCommentView first = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("待审一").operator("u_act_1").build());
        CommCommentView second = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("待审二").operator("u_act_2").build());
        CommBatchReviewView result = commentAppService.reviewBatch(CommCommentBatchReviewCmd.builder()
                .commentIds(java.util.Arrays.asList(first.getCommentId(), "cc_not_exist",
                        second.getCommentId()))
                .approved(true).operator(OPERATOR).build());
        assertEquals(2, result.getSuccess());
        assertEquals(1, result.getFailed());
        assertEquals(java.util.List.of("cc_not_exist"), result.getFailures());
        assertEquals(2L, statCount("SELECT comment_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
        assertEquals(2L, statCount("SELECT COUNT(*) FROM comm_comment WHERE status = 'VISIBLE'"));
    }

    @Test
    @DisplayName("AT-033：楼中楼回复列表本人可见待审回复，他人仅见可见回复")
    void 楼中楼本人待审可见() {
        when(cmsActivityTargetClient.getTarget("ca_it_1")).thenReturn(activityTarget(true, true, true, true));
        CommCommentView root = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("根评论").operator("u_act_1").build());
        commentAppService.review(CommReviewCmd.builder()
                .targetId(root.getCommentId()).approved(true).operator(OPERATOR).build());
        CommCommentView reply = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_it_1").content("待审回复")
                .parentId(root.getCommentId()).operator("u_act_2").build());

        assertEquals(1L, commentAppService.replies("u_act_2", root.getCommentId(), 0, 20).getTotal());
        assertEquals(0L, commentAppService.replies("u_act_3", root.getCommentId(), 0, 20).getTotal());

        commentAppService.review(CommReviewCmd.builder()
                .targetId(reply.getCommentId()).approved(true).operator(OPERATOR).build());
        assertEquals(1L, commentAppService.replies("u_act_3", root.getCommentId(), 0, 20).getTotal());
        assertEquals(2L, statCount("SELECT comment_count FROM comm_interaction_stat WHERE biz_id = ?", "ca_it_1"));
    }

    @Test
    @DisplayName("AT-037：粉丝/关注列表补齐昵称头像与关注状态，单请求一次批量（MKT-COMM-DSN-CR-009）")
    void 粉丝关注列表装配() {
        follow("u2", "u1");
        follow("u3", "u1");
        follow("u1", "u4");
        follow("u1", "u5");
        follow("v1", "u2");
        follow("v1", "u4");
        stubAuthors();

        // 粉丝列表（他人视角）：昵称/头像来自 CIAM，followed 按查看者真实关系判定
        clearInvocations(ciamUserService);
        CommPageView<CommUserRefView> followers = profileAppService.followers("v1", "u1", 0, 10);
        assertEquals(2, followers.getTotal());
        Map<String, CommUserRefView> followerMap = followers.getItems().stream()
                .collect(Collectors.toMap(CommUserRefView::getUserId, item -> item));
        assertEquals("nick-u2", followerMap.get("u2").getNickname());
        assertEquals("https://oss/u2.png", followerMap.get("u2").getAvatarUrl());
        assertTrue(followerMap.get("u2").isFollowed(), "查看者 v1 已关注 u2");
        assertEquals("nick-u3", followerMap.get("u3").getNickname());
        assertFalse(followerMap.get("u3").isFollowed(), "查看者 v1 未关注 u3");
        verify(ciamUserService, times(1)).getUserInfos(any());

        // 粉丝列表（未登录）：昵称/头像照常，followed 恒 false
        clearInvocations(ciamUserService);
        CommPageView<CommUserRefView> anonymous = profileAppService.followers("", "u1", 0, 10);
        assertEquals(2, anonymous.getTotal());
        anonymous.getItems().forEach(item -> {
            assertEquals("nick-" + item.getUserId(), item.getNickname());
            assertFalse(item.isFollowed(), "未登录 followed 恒 false");
        });
        verify(ciamUserService, times(1)).getUserInfos(any());

        // 关注列表（本人视角）：批量判定天然全 true
        CommPageView<CommUserRefView> self = profileAppService.following("u1", "u1", 0, 10);
        assertEquals(2, self.getTotal());
        self.getItems().forEach(item -> assertTrue(item.isFollowed(), "本人关注列表 followed 恒 true"));

        // 关注列表（他人视角）：按 viewer 真实关系（v1 关注 u4、未关注 u5），不恒 true
        CommPageView<CommUserRefView> other = profileAppService.following("v1", "u1", 0, 10);
        Map<String, CommUserRefView> followeeMap = other.getItems().stream()
                .collect(Collectors.toMap(CommUserRefView::getUserId, item -> item));
        assertTrue(followeeMap.get("u4").isFollowed());
        assertFalse(followeeMap.get("u5").isFollowed());
        assertEquals("nick-u5", followeeMap.get("u5").getNickname());

        // CIAM 降级：昵称/头像置 null，列表不中断、关注状态照常
        doThrow(new IllegalStateException("CIAM down")).when(ciamUserService).getUserInfos(any());
        CommPageView<CommUserRefView> degraded = profileAppService.followers("v1", "u1", 0, 10);
        assertEquals(2, degraded.getTotal(), "CIAM 故障不使粉丝列表失败或丢条");
        degraded.getItems().forEach(item -> {
            assertNull(item.getNickname());
            assertNull(item.getAvatarUrl());
        });
    }

    @Test
    @DisplayName("AT-038：搜索用户域补齐昵称头像与关注状态，帖子/用户两域各自一次批量（MKT-COMM-DSN-CR-009）")
    void 搜索用户域装配() {
        publish(post("u_search_a", "u_search 用户检索帖 A"));
        publish(post("u_search_b", "u_search 用户检索帖 B"));
        follow("v1", "u_search_a");
        stubAuthors();

        // 未登录：昵称/头像正常、followed 恒 false；帖子域 + 用户域各一次批量
        clearInvocations(ciamUserService);
        CommSearchView anonymous = feedAppService.search(null, "u_search", 0, 10);
        assertEquals(2, anonymous.getPosts().getTotal());
        assertEquals(2, anonymous.getUsers().getTotal());
        anonymous.getUsers().getItems().forEach(item -> {
            assertEquals("nick-" + item.getUserId(), item.getNickname());
            assertEquals("https://oss/" + item.getUserId() + ".png", item.getAvatarUrl());
            assertFalse(item.isFollowed(), "未登录 followed 恒 false");
        });
        verify(ciamUserService, times(2)).getUserInfos(any());

        // 登录态：关注状态按真实关系返回，用户域仍为单次批量
        clearInvocations(ciamUserService);
        CommSearchView withViewer = feedAppService.search("v1", "u_search", 0, 10);
        Map<String, CommUserRefView> userMap = withViewer.getUsers().getItems().stream()
                .collect(Collectors.toMap(CommUserRefView::getUserId, item -> item));
        assertEquals("nick-u_search_a", userMap.get("u_search_a").getNickname());
        assertTrue(userMap.get("u_search_a").isFollowed(), "查看者已关注该用户");
        assertFalse(userMap.get("u_search_b").isFollowed(), "查看者未关注该用户");
        verify(ciamUserService, times(2)).getUserInfos(any());

        // CIAM 降级：用户域昵称/头像 null，结果不中断
        doThrow(new IllegalStateException("CIAM down")).when(ciamUserService).getUserInfos(any());
        CommSearchView degraded = feedAppService.search("v1", "u_search", 0, 10);
        assertEquals(2, degraded.getUsers().getTotal(), "CIAM 故障不使搜索结果失败或丢条");
        degraded.getUsers().getItems().forEach(item -> {
            assertNull(item.getNickname());
            assertNull(item.getAvatarUrl());
        });
    }

    @Test
    @DisplayName("AT-039：个人主页补齐昵称头像（单请求一次），CIAM 降级置 null 且计数/关系/可见性不变（MKT-COMM-DSN-CR-010）")
    void 个人主页昵称头像() {
        publish(post("u1", "主页昵称头像帖 A"));
        publish(post("u1", "主页昵称头像帖 B"));
        follow("u2", "u1");
        follow("u1", "u3");
        stubAuthors();

        // 他人视角：昵称/头像命中，计数与关系照常，CIAM 单请求 1 次（无 N+1）
        clearInvocations(ciamUserService);
        var profile = profileAppService.profile("u2", "u1");
        assertEquals("nick-u1", profile.getNickname());
        assertEquals("https://oss/u1.png", profile.getAvatarUrl());
        assertEquals(2L, profile.getPostCount());
        assertEquals(1L, profile.getFollowerCount());
        assertEquals(1L, profile.getFolloweeCount());
        assertTrue(profile.isFollowed(), "u2 已关注 u1");
        assertFalse(profile.isSelf());
        verify(ciamUserService, times(1)).getUserInfos(any());

        // 未登录：昵称/头像照常，仍为单请求 1 次
        clearInvocations(ciamUserService);
        var anonymous = profileAppService.profile(null, "u1");
        assertEquals("nick-u1", anonymous.getNickname());
        assertEquals("https://oss/u1.png", anonymous.getAvatarUrl());
        assertFalse(anonymous.isSelf());
        assertFalse(anonymous.isFollowed());
        verify(ciamUserService, times(1)).getUserInfos(any());

        // 本人视角：同样装配昵称头像
        var self = profileAppService.profile("u1", "u1");
        assertEquals("nick-u1", self.getNickname());
        assertTrue(self.isSelf());

        // CIAM 降级：昵称/头像 null（不回退 userId），计数/关系/可见性照常且不中断
        doThrow(new IllegalStateException("CIAM down")).when(ciamUserService).getUserInfos(any());
        var degraded = profileAppService.profile("u2", "u1");
        assertNull(degraded.getNickname());
        assertNull(degraded.getAvatarUrl());
        assertEquals(2L, degraded.getPostCount());
        assertEquals(1L, degraded.getFollowerCount());
        assertEquals(1L, degraded.getFolloweeCount());
        assertEquals("PUBLIC", degraded.getProfileVisibility());
        assertEquals("PUBLIC", degraded.getFavoriteVisibility());
        assertTrue(degraded.isFollowed());

        // 主页不可见：仍直接拒绝，降级不削弱可见性判定
        profileAppService.updatePrivacy(CommPrivacyCmd.builder()
                .profileVisibility(ProfileVisibility.PRIVATE)
                .favoriteVisibility(FavoriteVisibility.PRIVATE)
                .operator("u1").build());
        assertThrows(CommException.class, () -> profileAppService.profile("u2", "u1"));
    }

    /** 建立关注关系（followerId 关注 followeeId） */
    private void follow(String followerId, String followeeId) {
        interactionAppService.follow(CommFollowCmd.builder()
                .targetUserId(followeeId).operator(followerId).build());
    }
}
