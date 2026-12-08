package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.handler.CommExceptionHandler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommGroupAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommGroupMemberAppService;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 手机端群组 API 契约测试（MKT-COMM-DSN-CR-002 US-028 / US-029 / US-031 / US-032）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("手机端社区 - 群组契约")
class MobileCommGroupControllerTest {

    private static final String BASE = "/api/mobile/comm/v1/group";

    @Mock
    private CommGroupAppService groupAppService;
    @Mock
    private CommGroupMemberAppService memberAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new MobileCommGroupController(groupAppService, memberAppService))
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
    @DisplayName("群组列表：路径与分页参数透传")
    void 群组列表() throws Exception {
        when(groupAppService.list("u1", "CAR_FRIEND", "星舰", 0, 10))
                .thenReturn(CommPageView.<CommGroupView>builder()
                        .items(List.of(CommGroupView.builder().groupId("g1").name("星舰 7 车友群").build()))
                        .total(1).page(0).size(10).build());
        mockMvc.perform(get(BASE).param("type", "CAR_FRIEND").param("keyword", "星舰")
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].groupId").value("g1"));
        verify(groupAppService).list("u1", "CAR_FRIEND", "星舰", 0, 10);
    }

    @Test
    @DisplayName("群内信息流：匿名可读，作者字段存在且互动标志为 false（MKT-COMM-DSN-CR-005）")
    void 匿名群内信息流() throws Exception {
        SecurityContextHolder.setUserId(null);
        when(groupAppService.posts("", "g1", 0, 10)).thenReturn(CommPageView.<CommPostView>builder()
                .items(List.of(CommPostView.builder().postId("cp_1").userId("u1")
                        .authorName("阿耀").authorAvatarUrl(null)
                        .liked(false).favorited(false).followed(false).build()))
                .total(1).page(0).size(10).build());

        mockMvc.perform(get(BASE + "/g1/posts").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].authorName").value("阿耀"))
                .andExpect(jsonPath("$.data.items[0].authorAvatarUrl")
                        .value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.items[0].liked").value(false))
                .andExpect(jsonPath("$.data.items[0].favorited").value(false))
                .andExpect(jsonPath("$.data.items[0].followed").value(false));
        verify(groupAppService).posts("", "g1", 0, 10);
    }

    @Test
    @DisplayName("加入群组：身份取安全上下文，理由透传")
    void 加入群组() throws Exception {
        when(memberAppService.join("u1", "g1", "想加入")).thenReturn(
                CommGroupView.builder().groupId("g1").relation("PENDING").build());
        mockMvc.perform(post(BASE + "/g1/join").contentType("application/json")
                        .content("{\"applyReason\":\"想加入\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.relation").value("PENDING"));
        verify(memberAppService).join("u1", "g1", "想加入");
    }

    @Test
    @DisplayName("群内发帖：复用发帖并挂 groupId、身份取安全上下文")
    void 群内发帖() throws Exception {
        when(groupAppService.createPost(anyString(), anyString(), any())).thenReturn(
                CommPostView.builder().postId("cp_1").groupId("g1").status("PENDING_REVIEW").build());
        mockMvc.perform(post(BASE + "/g1/post").contentType("application/json")
                        .content("{\"content\":\"群内动态\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groupId").value("g1"));
        ArgumentCaptor<CommPostCmd> captor = ArgumentCaptor.forClass(CommPostCmd.class);
        verify(groupAppService).createPost(org.mockito.ArgumentMatchers.eq("u1"),
                org.mockito.ArgumentMatchers.eq("g1"), captor.capture());
        assertEquals("u1", captor.getValue().getOperator());
        assertEquals("群内动态", captor.getValue().getContent());
    }

    @Test
    @DisplayName("群内置顶/取消置顶路径")
    void 群内置顶() throws Exception {
        mockMvc.perform(post(BASE + "/g1/post/cp_1/pin")).andExpect(status().isOk());
        verify(groupAppService).pin("u1", "g1", "cp_1", true);
        mockMvc.perform(post(BASE + "/g1/post/cp_1/unpin")).andExpect(status().isOk());
        verify(groupAppService).pin("u1", "g1", "cp_1", false);
    }

    @Test
    @DisplayName("审批加入申请：通过与拒绝路径")
    void 审批申请() throws Exception {
        when(memberAppService.handleJoinRequest("u1", "g1", "r1", true, null)).thenReturn(
                CommGroupView.builder().groupId("g1").build());
        mockMvc.perform(post(BASE + "/g1/join-request/r1/approve")).andExpect(status().isOk());
        verify(memberAppService).handleJoinRequest("u1", "g1", "r1", true, null);

        when(memberAppService.handleJoinRequest("u1", "g1", "r2", false, "资料不全")).thenReturn(
                CommGroupView.builder().groupId("g1").build());
        mockMvc.perform(post(BASE + "/g1/join-request/r2/reject").contentType("application/json")
                        .content("{\"approved\":false,\"reason\":\"资料不全\"}"))
                .andExpect(status().isOk());
        verify(memberAppService).handleJoinRequest("u1", "g1", "r2", false, "资料不全");
    }

    @Test
    @DisplayName("群成员管理：踢人/禁言/解禁/任命/撤销/转让")
    void 成员管理() throws Exception {
        when(memberAppService.removeMember("u1", "g1", "u2")).thenReturn(
                CommGroupView.builder().groupId("g1").build());
        mockMvc.perform(post(BASE + "/g1/member/u2/remove")).andExpect(status().isOk());
        verify(memberAppService).removeMember("u1", "g1", "u2");

        when(memberAppService.muteMember("u1", "g1", "u2", 30)).thenReturn(
                CommGroupView.builder().groupId("g1").build());
        mockMvc.perform(post(BASE + "/g1/member/u2/mute").contentType("application/json")
                        .content("{\"durationMinutes\":30}"))
                .andExpect(status().isOk());
        verify(memberAppService).muteMember("u1", "g1", "u2", 30);

        when(memberAppService.unmuteMember("u1", "g1", "u2")).thenReturn(
                CommGroupView.builder().groupId("g1").build());
        mockMvc.perform(post(BASE + "/g1/member/u2/unmute")).andExpect(status().isOk());
        verify(memberAppService).unmuteMember("u1", "g1", "u2");

        when(memberAppService.grantAdmin("u1", "g1", "u2")).thenReturn(
                CommGroupView.builder().groupId("g1").build());
        mockMvc.perform(post(BASE + "/g1/member/u2/admin")).andExpect(status().isOk());
        verify(memberAppService).grantAdmin("u1", "g1", "u2");

        when(memberAppService.revokeAdmin("u1", "g1", "u2")).thenReturn(
                CommGroupView.builder().groupId("g1").build());
        mockMvc.perform(post(BASE + "/g1/member/u2/unadmin")).andExpect(status().isOk());
        verify(memberAppService).revokeAdmin("u1", "g1", "u2");

        when(memberAppService.transferOwner("u1", "g1", "u2")).thenReturn(
                CommGroupView.builder().groupId("g1").build());
        mockMvc.perform(post(BASE + "/g1/transfer").contentType("application/json")
                        .content("{\"targetUserId\":\"u2\"}"))
                .andExpect(status().isOk());
        verify(memberAppService).transferOwner("u1", "g1", "u2");
    }
}
