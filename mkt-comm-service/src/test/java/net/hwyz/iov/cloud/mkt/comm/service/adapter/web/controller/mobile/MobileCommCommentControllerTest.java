package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.handler.CommExceptionHandler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommCommentAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 手机端评论 API 契约测试（MKT-COMM-DSN-CR-007 §19.5.2）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("手机端社区 - 评论契约")
class MobileCommCommentControllerTest {

    private static final String BASE = "/api/mobile/comm/v1/comment";

    @Mock
    private CommCommentAppService commentAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MobileCommCommentController(commentAppService))
                .setControllerAdvice(new CommExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    @DisplayName("按互动目标分页查询：路径/参数透传，活动评论 postId 为 null")
    void 目标评论列表() throws Exception {
        when(commentAppService.listByTarget(anyViewer(), eq(BizType.ACTIVITY), eq("ca_1"),
                eq(0), eq(10))).thenReturn(CommPageView.<CommCommentView>builder()
                .items(List.of(CommCommentView.builder()
                        .commentId("cc_1").bizType("ACTIVITY").bizId("ca_1").postId(null)
                        .userId("u2").content("内容").status("PENDING").build()))
                .total(1).page(0).size(10).build());
        mockMvc.perform(get(BASE + "/list").param("bizType", "ACTIVITY").param("bizId", "ca_1")
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].bizType").value("ACTIVITY"))
                .andExpect(jsonPath("$.data.items[0].bizId").value("ca_1"))
                .andExpect(jsonPath("$.data.items[0].postId").doesNotExist())
                .andExpect(jsonPath("$.data.total").value(1));
        verify(commentAppService).listByTarget(anyViewer(), eq(BizType.ACTIVITY), eq("ca_1"),
                eq(0), eq(10));
    }

    @Test
    @DisplayName("缺 bizId 返回 400")
    void 缺目标标识() throws Exception {
        mockMvc.perform(get(BASE + "/list"))
                .andExpect(status().isBadRequest());
    }

    private String anyViewer() {
        return org.mockito.ArgumentMatchers.nullable(String.class);
    }
}
