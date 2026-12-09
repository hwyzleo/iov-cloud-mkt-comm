package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.handler.CommExceptionHandler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBatchReviewView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommCommentAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 运营端社区评论 API 契约测试（US-020 / MKT-COMM-DSN-CR-007 §19.5.3）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("运营端社区 - 评论契约")
class MptCommCommentControllerTest {

    private static final String BASE = "/api/mpt/comm/v1/comment";

    @Mock
    private CommCommentAppService commentAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MptCommCommentController(commentAppService))
                .setControllerAdvice(new CommExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    @DisplayName("审核列表：来源（bizType/bizId）与状态、关键词透传，出参含来源字段")
    void 审核列表来源筛选() throws Exception {
        when(commentAppService.reviewList(any(), any(), any(), any(), any(), any())).thenReturn(
                CommPageView.<CommCommentView>builder()
                        .items(List.of(CommCommentView.builder()
                                .commentId("cc_1").bizType("ACTIVITY").bizId("ca_1")
                                .postId(null).userId("u2").content("内容").status("PENDING").build()))
                        .total(1).page(0).size(10).build());
        mockMvc.perform(get(BASE + "/review/list")
                        .param("status", "PENDING").param("bizType", "ACTIVITY")
                        .param("bizId", "ca_1").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].bizType").value("ACTIVITY"))
                .andExpect(jsonPath("$.data.items[0].bizId").value("ca_1"))
                .andExpect(jsonPath("$.data.items[0].postId").doesNotExist())
                .andExpect(jsonPath("$.data.total").value(1));
        verify(commentAppService).reviewList(eq(CommentStatus.PENDING), eq(BizType.ACTIVITY),
                eq("ca_1"), eq(null), eq(0), eq(10));
    }

    @Test
    @DisplayName("批量审核：请求体透传与结果返回")
    void 批量审核() throws Exception {
        when(commentAppService.reviewBatch(any())).thenReturn(CommBatchReviewView.builder()
                .success(2).failed(1).failures(List.of("cc_3")).build());
        mockMvc.perform(post(BASE + "/review/batch")
                        .contentType("application/json")
                        .content("{\"commentIds\":[\"cc_1\",\"cc_2\",\"cc_3\"],\"approved\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.success").value(2))
                .andExpect(jsonPath("$.data.failed").value(1))
                .andExpect(jsonPath("$.data.failures[0]").value("cc_3"));
        verify(commentAppService).reviewBatch(any());
    }

    @Test
    @DisplayName("批量审核：空标识列表返回 400")
    void 批量审核参数校验() throws Exception {
        mockMvc.perform(post(BASE + "/review/batch")
                        .contentType("application/json")
                        .content("{\"commentIds\":[],\"approved\":true}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("批量审核需 mkt:comm:review 权限注解")
    void 批量审核权限注解() throws Exception {
        Method method = MptCommCommentController.class.getMethod("batchReview",
                net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommCommentBatchReviewRequest.class);
        RequiresPermissions permissions = method.getAnnotation(RequiresPermissions.class);
        assertEquals("mkt:comm:review", permissions.value()[0]);
        PostMapping mapping = method.getAnnotation(PostMapping.class);
        assertEquals("/review/batch", mapping.value()[0]);
    }

    @Test
    @DisplayName("审核列表需 mkt:comm:query 权限注解")
    void 审核列表权限注解() throws Exception {
        Method method = MptCommCommentController.class.getMethod("reviewList", String.class, String.class,
                String.class, String.class, Integer.class, Integer.class);
        assertEquals("mkt:comm:query", method.getAnnotation(RequiresPermissions.class).value()[0]);
    }
}
