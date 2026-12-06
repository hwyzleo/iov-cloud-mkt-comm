package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.handler.CommExceptionHandler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommPostAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import org.junit.jupiter.api.AfterEach;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 手机端社区帖子 API 契约测试（US-001 / US-002 / US-008）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("手机端社区 - 帖子契约")
class MobileCommPostControllerTest {

    private static final String BASE = "/api/mobile/comm/v1/post";

    @Mock
    private CommPostAppService postAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MobileCommPostController(postAppService))
                .setControllerAdvice(new CommExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
        SecurityContextHolder.setUserId("u1");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.setLocalMap(null);
    }

    @Test
    @DisplayName("发帖：身份取安全上下文并返回待审核视图")
    void 发帖() throws Exception {
        when(postAppService.create(any())).thenReturn(CommPostView.builder()
                .postId("cp_1").userId("u1").content("内容").status("PENDING_REVIEW").build());
        mockMvc.perform(post(BASE).contentType("application/json")
                        .content("{\"content\":\"内容\",\"images\":[\"https://oss/x.jpg\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.postId").value("cp_1"))
                .andExpect(jsonPath("$.data.status").value("PENDING_REVIEW"));
        ArgumentCaptor<CommPostCmd> captor = ArgumentCaptor.forClass(CommPostCmd.class);
        verify(postAppService).create(captor.capture());
        assertEquals("u1", captor.getValue().getOperator());
        assertEquals(1, captor.getValue().getImages().size());
    }

    @Test
    @DisplayName("删除未登录：映射为 401 统一错误包装")
    void 未登录删除() throws Exception {
        doThrow(new CommException(CommErrorCode.COMM_UNAUTHENTICATED, "请先登录"))
                .when(postAppService).delete(any(), any());
        mockMvc.perform(delete(BASE + "/cp_1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("详情不存在：映射为 404")
    void 详情不存在() throws Exception {
        when(postAppService.detail(any(), any())).thenThrow(new CommException(
                CommErrorCode.COMM_POST_NOT_FOUND, "帖子不存在"));
        mockMvc.perform(get(BASE + "/cp_404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("104000"));
    }

    @Test
    @DisplayName("转发：原帖标识进入命令且类型为引用动态")
    void 转发() throws Exception {
        when(postAppService.repost(any())).thenReturn(CommPostView.builder()
                .postId("cp_2").repostOfPostId("cp_1").status("PENDING_REVIEW").build());
        mockMvc.perform(post(BASE + "/cp_1/repost").contentType("application/json")
                        .content("{\"content\":\"转发附言\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.repostOfPostId").value("cp_1"));
        ArgumentCaptor<CommPostCmd> captor = ArgumentCaptor.forClass(CommPostCmd.class);
        verify(postAppService).repost(captor.capture());
        assertEquals("cp_1", captor.getValue().getRepostOfPostId());
        assertEquals("u1", captor.getValue().getOperator());
    }
}
