package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.handler.CommExceptionHandler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommGroupCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommGroupAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupType;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 运营端群组管理 API 契约测试（MKT-COMM-DSN-CR-002 US-027 / US-033）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("运营端社区 - 群组契约")
class MptCommGroupControllerTest {

    private static final String BASE = "/api/mpt/comm/v1/group";

    @Mock
    private CommGroupAppService groupAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MptCommGroupController(groupAppService))
                .setControllerAdvice(new CommExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
        SecurityContextHolder.setUserName("mpt");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.setLocalMap(null);
    }

    @Test
    @DisplayName("建群：类型/加入方式枚举解析，操作人取安全上下文")
    void 建群() throws Exception {
        when(groupAppService.create(org.mockito.ArgumentMatchers.any())).thenReturn(
                CommGroupView.builder().groupId("g1").name("星舰 7 车友群").build());
        mockMvc.perform(post(BASE).contentType("application/json")
                        .content("{\"name\":\"星舰 7 车友群\",\"groupType\":\"CAR_FRIEND\","
                                + "\"vehicleSeriesId\":\"CL_1\",\"joinMode\":\"REVIEW\",\"memberLimit\":300}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groupId").value("g1"));
        ArgumentCaptor<CommGroupCmd> captor = ArgumentCaptor.forClass(CommGroupCmd.class);
        verify(groupAppService).create(captor.capture());
        assertEquals(GroupType.CAR_FRIEND, captor.getValue().getGroupType());
        assertEquals(GroupJoinMode.REVIEW, captor.getValue().getJoinMode());
        assertEquals(300, captor.getValue().getMemberLimit());
        assertEquals("mpt", captor.getValue().getOperator());
    }

    @Test
    @DisplayName("管理列表：类型/状态透传")
    void 管理列表() throws Exception {
        when(groupAppService.mptList("INTEREST", "BANNED", null, 0, 10)).thenReturn(
                CommPageView.<CommGroupView>builder()
                        .items(List.of(CommGroupView.builder().groupId("g1").status("BANNED").build()))
                        .total(1).page(0).size(10).build());
        mockMvc.perform(get(BASE + "/list").param("type", "INTEREST")
                        .param("status", "BANNED").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].status").value("BANNED"));
        verify(groupAppService).mptList("INTEREST", "BANNED", null, 0, 10);
    }

    @Test
    @DisplayName("编辑/封群/解封/强制解散路径")
    void 管理动作() throws Exception {
        when(groupAppService.update(org.mockito.ArgumentMatchers.any())).thenReturn(
                CommGroupView.builder().groupId("g1").build());
        mockMvc.perform(put(BASE + "/g1").contentType("application/json")
                        .content("{\"name\":\"改\",\"groupType\":\"INTEREST\",\"joinMode\":\"FREE\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post(BASE + "/g1/ban")).andExpect(status().isOk());
        verify(groupAppService).ban("g1", "mpt");
        mockMvc.perform(post(BASE + "/g1/unban")).andExpect(status().isOk());
        verify(groupAppService).unban("g1", "mpt");
        mockMvc.perform(post(BASE + "/g1/disband")).andExpect(status().isOk());
        verify(groupAppService).forceDisband("g1", "mpt");
    }

    @Test
    @DisplayName("权限点与设计 §13.3 一致")
    void 权限点() throws Exception {
        assertPermissions("create", "mkt:comm:group");
        assertPermissions("update", "mkt:comm:group");
        assertPermissions("list", "mkt:comm:query");
        assertPermissions("ban", "mkt:comm:group");
        assertPermissions("unban", "mkt:comm:group");
        assertPermissions("forceDisband", "mkt:comm:group");
        assertPermissions("posts", "mkt:comm:query");

        Method update = MptCommGroupController.class.getMethod("update", String.class,
                net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupUpdateRequest.class);
        assertEquals("/{groupId}", update.getAnnotation(PutMapping.class).value()[0]);
        Method ban = MptCommGroupController.class.getMethod("ban", String.class);
        assertEquals("/{groupId}/ban", ban.getAnnotation(PostMapping.class).value()[0]);
        Method posts = MptCommGroupController.class.getMethod("posts", String.class, String.class,
                Integer.class, Integer.class);
        assertEquals("/{groupId}/posts", posts.getAnnotation(GetMapping.class).value()[0]);
    }

    private void assertPermissions(String methodName, String permission) {
        for (Method method : MptCommGroupController.class.getDeclaredMethods()) {
            if (method.getName().equals(methodName)) {
                assertArrayEquals(new String[]{permission},
                        method.getAnnotation(RequiresPermissions.class).value(), methodName);
                return;
            }
        }
        throw new AssertionError("未找到方法: " + methodName);
    }
}
