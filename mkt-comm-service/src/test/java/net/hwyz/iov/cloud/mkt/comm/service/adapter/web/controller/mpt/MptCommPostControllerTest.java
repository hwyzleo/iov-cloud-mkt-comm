package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.handler.CommExceptionHandler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommPostAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 运营端社区帖子 API 契约测试（US-019 / US-022）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("运营端社区 - 帖子契约")
class MptCommPostControllerTest {

    private static final String BASE = "/api/mpt/comm/v1/post";

    @Mock
    private CommPostAppService postAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MptCommPostController(postAppService))
                .setControllerAdvice(new CommExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    @DisplayName("审核列表：路径与分页参数透传")
    void 审核列表() throws Exception {
        when(postAppService.reviewList(any(), any(), any(), any(), any(), any()))
                .thenReturn(CommPageView.<CommPostView>builder()
                        .items(List.of(CommPostView.builder().postId("cp_1").build()))
                        .total(1).page(0).size(10).build());
        mockMvc.perform(get(BASE + "/review/list")
                        .param("status", "PENDING_REVIEW").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));
        verify(postAppService).reviewList(PostStatus.PENDING_REVIEW, null, null, null, 0, 10);
    }

    @Test
    @DisplayName("审核：通过结论进入命令并带审核人")
    void 审核() throws Exception {
        when(postAppService.review(any())).thenReturn(CommPostView.builder()
                .postId("cp_1").status("PUBLISHED").build());
        mockMvc.perform(post(BASE + "/cp_1/review").contentType("application/json")
                        .content("{\"approved\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));
        ArgumentCaptor<CommReviewCmd> captor = ArgumentCaptor.forClass(CommReviewCmd.class);
        verify(postAppService).review(captor.capture());
        assertEquals("cp_1", captor.getValue().getTargetId());
        assertEquals(Boolean.TRUE, captor.getValue().getApproved());
    }

    @Test
    @DisplayName("权限点与设计 §5.2 一致")
    void 权限点() throws Exception {
        assertPermissions("reviewList", "mkt:comm:query");
        assertPermissions("review", "mkt:comm:review");
        assertPermissions("batchReview", "mkt:comm:review");
        assertPermissions("detail", "mkt:comm:query");
        assertPermissions("offline", "mkt:comm:manage");
        assertPermissions("restore", "mkt:comm:manage");
        assertPermissions("forceDelete", "mkt:comm:manage");
        Method reviewList = MptCommPostController.class.getMethod("reviewList", String.class, String.class,
                java.time.Instant.class, java.time.Instant.class, Integer.class, Integer.class);
        assertEquals("/review/list", reviewList.getAnnotation(GetMapping.class).value()[0]);
        Method review = MptCommPostController.class.getMethod("review", String.class,
                net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommReviewRequest.class);
        assertEquals("/{postId}/review", review.getAnnotation(PostMapping.class).value()[0]);
    }

    private void assertPermissions(String methodName, String permission) throws Exception {
        for (Method method : MptCommPostController.class.getDeclaredMethods()) {
            if (method.getName().equals(methodName)) {
                assertArrayEquals(new String[]{permission},
                        method.getAnnotation(RequiresPermissions.class).value(), methodName);
                return;
            }
        }
        throw new AssertionError("未找到方法: " + methodName);
    }
}
