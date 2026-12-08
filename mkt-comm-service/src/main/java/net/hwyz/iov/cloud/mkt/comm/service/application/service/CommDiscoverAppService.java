package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCursorView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommDiscoverFeedItemView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommStatView;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.domain.gateway.CommUserGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommFeedCursor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommFeedCursorCodec;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 探索页只读应用服务（MKT-COMM-DSN-CR-002 US-034 / MKT-COMM-DSN-CR-003）。
 * <p>
 * 供 mkt-cms 探索页编排调用：社区信息流（最新/热门，仅已发布，keyset 游标分页）与
 * 社区群组（正常且非私密，offset 分页，群组低频且排序稳定，无漂移风险）；
 * 只读、无副作用、不在内存分页，不返回当前用户个性化状态。
 * MKT-COMM-DSN-CR-004 §5：信息流单页对去重后的作者 {@code userId} <b>一次</b>批量查 CIAM，
 * 作者信息任何失败（降级/超时/异常/未命中）只把作者字段置 {@code null}，不改变分页结果。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommDiscoverAppService {

    private final CommPostRepository postRepository;
    private final CommPostAppService postAppService;
    private final CommGroupAppService groupAppService;
    private final CommUserGateway userGateway;
    private final CommProperties properties;

    private final CommFeedCursorCodec cursorCodec = new CommFeedCursorCodec();

    /**
     * 社区信息流（US-034，keyset 游标分页）
     * <p>
     * latest 锚定 {@code (createTime, id)} 倒序，翻页不重复、不跳条；
     * hot 锚定 {@code (热度分, createTime, id)} 倒序，接受轻微漂移（MKT-COMM-DSN-CR-003 §2 方案 B）。
     *
     * @param type   排序类型：latest 最新（缺省）/ hot 热门
     * @param cursor 续翻游标（首页为空）
     * @param limit  每批条数（缺省 10、上限 50）
     * @return 游标分页视图（items + nextCursor + hasMore）
     */
    public CommCursorView<CommDiscoverFeedItemView> feed(String type, String cursor, Integer limit) {
        boolean hot = requireHot(type);
        int size = CommGuard.requireLimit(limit, properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommFeedCursor anchor = StringUtils.hasText(cursor) ? cursorCodec.decode(cursor) : null;
        if (anchor != null && anchor.hot() != hot) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "游标与 type 不匹配");
        }
        // 多取一条探测 hasMore，避免额外 count 查询
        List<CommPost> rows = postRepository.searchKeyset(hot, anchor, size + 1);
        boolean hasMore = rows.size() > size;
        List<CommPost> pageRows = hasMore ? rows.subList(0, size) : rows;
        List<CommPostView> views = postAppService.toViews(pageRows, null, properties.getFeedImageLimit());
        List<CommDiscoverFeedItemView> items = assembleItems(views, loadAuthors(pageRows));
        return CommCursorView.<CommDiscoverFeedItemView>builder()
                .items(items)
                .nextCursor(hasMore ? nextCursor(hot, pageRows, items) : null)
                .hasMore(hasMore)
                .build();
    }

    /**
     * 社区群组（US-034：正常状态、公开可见、offset 分页）
     *
     * @param type 群组类型（可空）
     * @param page 页码
     * @param size 页大小
     * @return 群组分页
     */
    public CommPageView<CommGroupView> groups(String type, Integer page, Integer size) {
        return groupAppService.list(null, type, null, page, size);
    }

    private boolean requireHot(String type) {
        if (!StringUtils.hasText(type) || CommFeedCursor.TYPE_LATEST.equalsIgnoreCase(type.trim())) {
            return false;
        }
        if (CommFeedCursor.TYPE_HOT.equalsIgnoreCase(type.trim())) {
            return true;
        }
        throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "type 取值不支持: " + type);
    }

    /**
     * 批量装载本批作者信息（MKT-COMM-DSN-CR-004 §5）
     * <p>
     * 本批 {@code userId} 去重后<b>一次</b>批量调用（禁止 N+1）；空页不发起远程调用。
     * 网关异常/空结果/降级统一降级为空 {@code Map} 并打 WARN（含批次大小），不向上抛。
     */
    private Map<String, CommUserRef> loadAuthors(List<CommPost> pageRows) {
        List<String> userIds = pageRows.stream()
                .map(CommPost::getUserId)
                .filter(StringUtils::hasText)
                .distinct()
                .collect(Collectors.toList());
        if (userIds.isEmpty()) {
            return Map.of();
        }
        try {
            Map<String, CommUserRef> authors = userGateway.findByUserIds(userIds);
            if (authors == null) {
                log.warn("作者信息网关返回 null，作者字段置空: batchSize={}", userIds.size());
                return Map.of();
            }
            if (authors.isEmpty()) {
                log.warn("作者信息批量查询无命中，作者字段置空: batchSize={}", userIds.size());
            }
            return authors;
        } catch (RuntimeException exception) {
            // 作者信息是展示增强，任何失败都不得中断 /feed
            log.warn("作者信息装配失败，作者字段置空: batchSize={}, cause={}",
                    userIds.size(), exception.getMessage());
            return Map.of();
        }
    }

    /**
     * 组装信息流条目：帖子摘要 + 作者昵称/头像（未命中或字段空白一律为 {@code null}）
     */
    private List<CommDiscoverFeedItemView> assembleItems(List<CommPostView> views, Map<String, CommUserRef> authors) {
        return views.stream()
                .map(view -> {
                    CommUserRef author = view.getUserId() == null ? null : authors.get(view.getUserId());
                    return CommDiscoverFeedItemView.builder()
                            .post(view)
                            .authorName(author == null ? null : displayText(author.getNickname()))
                            .authorAvatarUrl(author == null ? null : displayText(author.getAvatarUrl()))
                            .build();
                })
                .collect(Collectors.toList());
    }

    private String displayText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /**
     * 以本批最后一条的排序键编码续翻游标
     * <p>
     * hot 游标的热度分取装配后的统计快照，与查询时的实时热度分存在极小时间差，
     * 属方案 B 允许的轻微漂移。
     */
    private String nextCursor(boolean hot, List<CommPost> pageRows, List<CommDiscoverFeedItemView> items) {
        if (pageRows.isEmpty() || items.size() != pageRows.size()) {
            return null;
        }
        CommPost tail = pageRows.get(pageRows.size() - 1);
        if (!hot) {
            return cursorCodec.encodeLatest(tail.getCreateTime(), tail.getId());
        }
        return cursorCodec.encodeHot(hotScore(items.get(items.size() - 1).getPost().getStat()),
                tail.getCreateTime(), tail.getId());
    }

    private long hotScore(CommStatView stat) {
        if (stat == null) {
            return 0L;
        }
        return stat.getViewCount() + stat.getLikeCount() + stat.getCommentCount() * 2;
    }
}
