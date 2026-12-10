package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.handler.CommExceptionHandler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommAssetCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUploadView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUploadedImageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommAssetAppService;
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
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 运营端社区图片上传 API 契约测试。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("运营端社区 - 图片上传契约")
class MptCommAssetControllerTest {

    private static final String BASE = "/api/mpt/comm/v1/image";

    @Mock
    private CommAssetAppService assetAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MptCommAssetController(assetAppService))
                .setControllerAdvice(new CommExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    @DisplayName("申请上传：透传文件名/类型/大小并返回预签名地址")
    void 申请上传() throws Exception {
        when(assetAppService.generate(any())).thenReturn(CommUploadView.builder()
                .objectId("obj_1").uploadUrl("https://cos/put").httpMethod("PUT")
                .contentType("image/png").expiresAt(1767225600L).build());

        mockMvc.perform(post(BASE + "/uploads").contentType("application/json")
                        .content("{\"originalFilename\":\"a.png\",\"contentType\":\"image/png\",\"size\":1024}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.objectId").value("obj_1"))
                .andExpect(jsonPath("$.data.uploadUrl").value("https://cos/put"));

        ArgumentCaptor<CommAssetCmd> captor = ArgumentCaptor.forClass(CommAssetCmd.class);
        verify(assetAppService).generate(captor.capture());
        assertEquals("a.png", captor.getValue().getOriginalFilename());
        assertEquals(1024L, captor.getValue().getSize());
    }

    @Test
    @DisplayName("完成确认：返回 accessUrl 供发帖使用")
    void 完成确认() throws Exception {
        when(assetAppService.complete("obj_1")).thenReturn(CommUploadedImageView.builder()
                .objectId("obj_1").accessUrl("https://oss/a.png")
                .contentType("image/png").size(1024L).status("AVAILABLE").build());

        mockMvc.perform(post(BASE + "/uploads/obj_1/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessUrl").value("https://oss/a.png"));
    }

    @Test
    @DisplayName("路由与权限：/api/mpt/comm/v1/image + mkt:comm:publish")
    void 路由与权限() throws Exception {
        RequestMapping mapping = MptCommAssetController.class.getAnnotation(RequestMapping.class);
        assertEquals("/api/mpt/comm/v1/image", mapping.value()[0]);
        for (String name : new String[]{"generate", "complete"}) {
            Method method = MptCommAssetController.class.getMethod(name,
                    name.equals("generate") ? net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request
                            .CommAssetUploadRequest.class : String.class);
            RequiresPermissions permissions = method.getAnnotation(RequiresPermissions.class);
            assertEquals("mkt:comm:publish", permissions.value()[0], name);
        }
    }
}
