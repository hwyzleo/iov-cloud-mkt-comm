package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 双向拉黑排除口径（MKT-COMM-DSN-CR-008 §20.5）。
 * <p>
 * 「我拉黑的人 ∪ 拉黑我的人」两向都不可见，作为<b>唯一</b>拉黑排除口径同时供
 * C 端信息流/帖子搜索（{@link CommFeedAppService}）与服务层聚合搜索（{@link CommSearchAppService}）复用，
 * 避免两处各自拼接导致口径漂移；无 viewer（未登录）时不排除。
 *
 * @author hwyz_leo
 */
@Component
@RequiredArgsConstructor
public class CommBlockedUserResolver {

    private final CommBlockRepository blockRepository;

    /**
     * 解析需在查询中排除的用户标识集合
     *
     * @param viewer 查看者 userId（可空）
     * @return 去重后的稳定顺序排除集合（无 viewer 返回空列表）
     */
    public List<String> excludedUserIds(String viewer) {
        if (!StringUtils.hasText(viewer)) {
            return List.of();
        }
        Set<String> excluded = new LinkedHashSet<>();
        excluded.addAll(blockRepository.findBlockedUserIds(viewer));
        excluded.addAll(blockRepository.findBlockerUserIds(viewer));
        return new ArrayList<>(excluded);
    }
}
