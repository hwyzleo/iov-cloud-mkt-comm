package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommPostMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPostPo;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 帖子仓储排序口径回归测试（MKT-COMM-DSN-CR-008 缺陷修复）。
 * <p>
 * 缺陷：{@code CommPostQuery.latestFirst} 的字段初始值在 Lombok {@code @Builder} 下不生效（非
 * {@code @Builder.Default}），导致信息流/搜索/主页/收藏等所有未显式设置该标记的查询落到
 * {@code create_time ASC} 升序分支（最早优先）。修复后缺省即最新优先。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("帖子仓储 - 排序口径回归")
class CommPostRepositoryImplTest {

    @Mock
    private CommPostMapper postMapper;

    @Captor
    private ArgumentCaptor<Wrapper<CommPostPo>> wrapperCaptor;

    private CommPostRepositoryImpl postRepository;

    @BeforeEach
    void setUp() {
        postRepository = new CommPostRepositoryImpl(postMapper);
        when(postMapper.selectPage(any(), any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("CommPostQuery 构造器缺省 latestFirst=true（防 Lombok 初始值失效回归）")
    void 查询条件缺省倒序() {
        assertTrue(CommPostQuery.builder().build().isLatestFirst());
    }

    @Test
    @DisplayName("缺省查询：create_time DESC, id DESC（信息流/搜索/主页/收藏/运营列表统一最新优先）")
    void 缺省按发布时间倒序() {
        CommPage<CommPost> page = postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED).page(0).size(10).build());

        assertNotNull(page);
        verify(postMapper).selectPage(any(Page.class), wrapperCaptor.capture());
        assertEquals("ORDER BY create_time DESC,id DESC", orderBy(wrapperCaptor.getValue()));
    }

    @Test
    @DisplayName("显式 latestFirst=false：create_time ASC, id ASC（升序语义保留可用）")
    void 显式升序() {
        postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED).latestFirst(false).page(0).size(10).build());

        verify(postMapper).selectPage(any(Page.class), wrapperCaptor.capture());
        assertEquals("ORDER BY create_time ASC,id ASC", orderBy(wrapperCaptor.getValue()));
    }

    @Test
    @DisplayName("群内信息流：群内置顶优先，其余按发布时间倒序（不受 latestFirst 影响）")
    void 群内置顶优先() {
        postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED).groupId("cg_1").page(0).size(10).build());

        verify(postMapper).selectPage(any(Page.class), wrapperCaptor.capture());
        assertEquals("ORDER BY group_pinned DESC,create_time DESC,id DESC",
                orderBy(wrapperCaptor.getValue()));
    }

    @Test
    @DisplayName("热度优先：热度分 DESC 后按发布时间倒序")
    void 热度优先() {
        postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED).hotFirst(true).page(0).size(10).build());

        verify(postMapper).selectPage(any(Page.class), wrapperCaptor.capture());
        String orderBy = orderBy(wrapperCaptor.getValue());
        assertTrue(orderBy.endsWith("DESC, create_time DESC, id DESC"), orderBy);
        assertTrue(orderBy.contains("comm_post_stat"), orderBy);
    }

    private String orderBy(Wrapper<CommPostPo> wrapper) {
        String segment = wrapper.getSqlSegment();
        int index = segment.lastIndexOf("ORDER BY");
        return index < 0 ? segment : segment.substring(index).trim();
    }
}
