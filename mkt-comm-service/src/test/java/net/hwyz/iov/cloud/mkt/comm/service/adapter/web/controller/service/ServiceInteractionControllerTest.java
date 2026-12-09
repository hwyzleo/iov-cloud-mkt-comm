package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.mkt.comm.api.service.InteractionService;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.InteractionCountResponse;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommInteractionCountView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommInteractionStatAppService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 通用互动只读服务接口契约测试（MKT-COMM-DSN-CR-007 §19.5.1）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("通用互动只读服务 - 契约")
class ServiceInteractionControllerTest {

    private static final String BASE = "/api/service/comm/v1";

    @Mock
    private CommInteractionStatAppService interactionStatAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new ServiceInteractionController(interactionStatAppService))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    @DisplayName("批量计数：出参为 bizId/likeCount/commentCount 数组")
    void 批量计数() throws Exception {
        when(interactionStatAppService.counts("ACTIVITY", List.of("ca_1", "ca_2"))).thenReturn(List.of(
                CommInteractionCountView.builder().bizId("ca_1").likeCount(3L).commentCount(2L).build(),
                CommInteractionCountView.builder().bizId("ca_2").likeCount(0L).commentCount(0L).build()));
        mockMvc.perform(get(BASE + "/interaction/counts")
                        .param("bizType", "ACTIVITY").param("bizIds", "ca_1", "ca_2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bizId").value("ca_1"))
                .andExpect(jsonPath("$[0].likeCount").value(3))
                .andExpect(jsonPath("$[0].commentCount").value(2))
                .andExpect(jsonPath("$[1].bizId").value("ca_2"))
                .andExpect(jsonPath("$[1].likeCount").value(0));
        verify(interactionStatAppService).counts("ACTIVITY", List.of("ca_1", "ca_2"));
    }

    @Test
    @DisplayName("Feign 契约：服务名 mkt-comm、前缀 /api/service/comm/v1、路径 /interaction/counts")
    void feign契约() throws Exception {
        FeignClient feignClient = InteractionService.class.getAnnotation(FeignClient.class);
        assertEquals("mkt-comm", feignClient.name());
        assertEquals(BASE, feignClient.path());
        assertEquals(BASE, ServiceInteractionController.class
                .getAnnotation(org.springframework.web.bind.annotation.RequestMapping.class).value()[0]);
        Method counts = InteractionService.class.getMethod("counts", String.class, List.class);
        assertEquals("/interaction/counts",
                counts.getAnnotation(org.springframework.web.bind.annotation.GetMapping.class).value()[0]);
        assertEquals(List.class, counts.getReturnType());
        assertEquals(InteractionCountResponse.class, counts.getGenericReturnType()
                .getTypeName().contains("InteractionCountResponse") ? InteractionCountResponse.class : null);
    }
}
