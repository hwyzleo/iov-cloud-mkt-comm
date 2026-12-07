package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 探索页只读应用服务（MKT-COMM-DSN-CR-002 US-034）。
 * <p>
 * 供 mkt-cms 探索页编排调用：社区信息流（最新/热门，仅已发布）与社区群组（正常且非私密）；
 * 只读、无副作用、物理分页下沉数据库，不返回当前用户个性化状态。
 *
 * @author hwyz_leo
 */
@Service
@RequiredArgsConstructor
public class CommDiscoverAppService {

    private static final String HOT = "hot";
    private static final String LATEST = "latest";

    private final CommPostRepository postRepository;
    private final CommPostAppService postAppService;
    private final CommGroupAppService groupAppService;
    private final CommProperties properties;

    /**
     * 社区信息流（US-034）
     *
     * @param type 排序类型：latest 最新（缺省）/ hot 热门
     * @param page 页码
     * @param size 页大小
     * @return 已发布帖子分页
     */
    public CommPageView<CommPostView> feed(String type, Integer page, Integer size) {
        boolean hot;
        if (!StringUtils.hasText(type) || LATEST.equalsIgnoreCase(type.trim())) {
            hot = false;
        } else if (HOT.equalsIgnoreCase(type.trim())) {
            hot = true;
        } else {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "type 取值不支持: " + type);
        }
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommPost> result = postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED)
                .hotFirst(hot)
                .latestFirst(true)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(postAppService.toViews(result.getItems(), null,
                        properties.getFeedImageLimit()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 社区群组（US-034：正常状态、公开可见、物理分页）
     *
     * @param type 群组类型（可空）
     * @param page 页码
     * @param size 页大小
     * @return 群组分页
     */
    public CommPageView<CommGroupView> groups(String type, Integer page, Integer size) {
        return groupAppService.list(null, type, null, page, size);
    }
}
