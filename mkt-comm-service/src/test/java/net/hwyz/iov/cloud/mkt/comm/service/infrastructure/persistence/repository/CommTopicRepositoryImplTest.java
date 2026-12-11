package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopicQuery;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommTopicMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommTopicPo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 话题仓储排序分支单元测试（MKT-COMM-DSN-CR-008 §20.10）。
 * <p>
 * 关键门禁：{@code orderByPostCount=true} 时按 {@code post_count DESC, id DESC}；
 * 默认 {@code false} 必须保持既有 {@code is_top → create_time → id} 排序逐字不变（MPT/用户端话题列表回归）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("话题仓储 - 搜索排序分支")
class CommTopicRepositoryImplTest {

    @Mock
    private CommTopicMapper topicMapper;

    @Captor
    private ArgumentCaptor<Wrapper<CommTopicPo>> wrapperCaptor;

    private CommTopicRepositoryImpl topicRepository;

    @BeforeEach
    void setUp() {
        topicRepository = new CommTopicRepositoryImpl(topicMapper);
        when(topicMapper.selectPage(any(), any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("orderByPostCount=true：按 post_count DESC, id DESC（不含置顶，不查 is_top）")
    void 按帖子数排序() {
        CommPage<CommTopic> page = topicRepository.search(CommTopicQuery.builder()
                .status(TopicStatus.NORMAL).keyword("星舰").orderByPostCount(true)
                .page(0).size(10).build());

        assertNotNull(page);
        verify(topicMapper).selectPage(any(Page.class), wrapperCaptor.capture());
        String orderBy = orderBy(wrapperCaptor.getValue());
        assertTrue(orderBy.contains("post_count DESC"), orderBy);
        assertTrue(orderBy.contains("id DESC"), orderBy);
        assertFalse(orderBy.contains("is_top"), "搜索排序不得引入置顶语义");
        assertFalse(orderBy.contains("create_time"), orderBy);
        // status=NORMAL + keyword LIKE(name) 过滤条件保持
        String where = wrapperCaptor.getValue().getSqlSegment();
        assertTrue(where.contains("status"), where);
        assertTrue(where.contains("name LIKE"), where);
    }

    @Test
    @DisplayName("orderByPostCount=false（默认）：维持 is_top → create_time → id 既有排序")
    void 默认排序回归() {
        topicRepository.search(CommTopicQuery.builder()
                .status(TopicStatus.NORMAL).page(0).size(10).build());

        verify(topicMapper).selectPage(any(Page.class), wrapperCaptor.capture());
        String orderBy = orderBy(wrapperCaptor.getValue());
        assertEquals("ORDER BY is_top DESC,create_time DESC,id DESC", orderBy);
    }

    @Test
    @DisplayName("显式 orderByPostCount=false 与缺省行为一致")
    void 显式关闭排序() {
        topicRepository.search(CommTopicQuery.builder()
                .status(TopicStatus.NORMAL).orderByPostCount(false).page(0).size(10).build());

        verify(topicMapper).selectPage(any(Page.class), wrapperCaptor.capture());
        assertEquals("ORDER BY is_top DESC,create_time DESC,id DESC",
                orderBy(wrapperCaptor.getValue()));
    }

    /**
     * 取出 ORDER BY 子句（MP 的 orderBy 片段以 " ORDER BY " 前缀拼接）
     */
    private String orderBy(Wrapper<CommTopicPo> wrapper) {
        String segment = wrapper.getSqlSegment();
        int index = segment.lastIndexOf("ORDER BY");
        return index < 0 ? segment : segment.substring(index).trim();
    }
}
