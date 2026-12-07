package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 探索页只读应用服务单元测试（MKT-COMM-DSN-CR-002 US-034）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("探索页只读服务")
class CommDiscoverAppServiceTest {

    @Mock
    private CommPostRepository postRepository;
    @Mock
    private CommPostAppService postAppService;
    @Mock
    private CommGroupAppService groupAppService;

    private CommDiscoverAppService discoverAppService;

    private CommProperties properties;

    @BeforeEach
    void setUp() {
        properties = new CommProperties();
        discoverAppService = new CommDiscoverAppService(postRepository, postAppService,
                groupAppService, properties);
        when(postRepository.search(any())).thenReturn(CommPage.<CommPost>builder()
                .items(List.of(CommPost.builder().postId("cp_1").status(PostStatus.PUBLISHED).build()))
                .total(1).page(0).size(10).build());
        when(postAppService.toViews(any(), isNull(), anyInt())).thenReturn(
                List.of(CommPostView.builder().postId("cp_1").build()));
    }

    @Test
    @DisplayName("信息流：缺省最新、仅已发布、物理分页")
    void 最新信息流() {
        CommPageView<CommPostView> page = discoverAppService.feed(null, 0, 10);
        ArgumentCaptor<CommPostQuery> query = ArgumentCaptor.forClass(CommPostQuery.class);
        verify(postRepository).search(query.capture());
        assertEquals(PostStatus.PUBLISHED, query.getValue().getStatus());
        assertFalse(query.getValue().isHotFirst());
        assertEquals(1, page.getTotal());
    }

    @Test
    @DisplayName("信息流：hot 使用热度排序")
    void 热门信息流() {
        discoverAppService.feed("hot", 0, 10);
        ArgumentCaptor<CommPostQuery> query = ArgumentCaptor.forClass(CommPostQuery.class);
        verify(postRepository).search(query.capture());
        assertTrue(query.getValue().isHotFirst());
    }

    @Test
    @DisplayName("信息流：非法 type 拒绝")
    void 非法类型() {
        CommException exception = assertThrows(CommException.class,
                () -> discoverAppService.feed("recommend", 0, 10));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("群组：复用用户端列表（正常且非私密）")
    void 群组() {
        when(groupAppService.list(null, "CAR_FRIEND", null, 0, 10)).thenReturn(
                CommPageView.<CommGroupView>builder()
                        .items(List.of(CommGroupView.builder().groupId("g1").build()))
                        .total(1).page(0).size(10).build());
        CommPageView<CommGroupView> page = discoverAppService.groups("CAR_FRIEND", 0, 10);
        assertEquals(1, page.getTotal());
        verify(groupAppService).list(null, "CAR_FRIEND", null, 0, 10);
    }
}
