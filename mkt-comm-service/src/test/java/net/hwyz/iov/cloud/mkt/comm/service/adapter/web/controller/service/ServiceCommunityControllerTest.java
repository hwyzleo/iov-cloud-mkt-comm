package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.mkt.comm.api.service.CommunityFeedService;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityFeedCursorResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityGroupPageResponse;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCursorView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommDiscoverFeedItemView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommStatView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommDiscoverAppService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 探索页只读服务接口契约测试（MKT-COMM-DSN-CR-002 US-034 / MKT-COMM-DSN-CR-003）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("探索页只读服务 - 契约")
class ServiceCommunityControllerTest {

    private static final String BASE = "/api/service/comm/v1";

    @Mock
    private CommDiscoverAppService discoverAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ServiceCommunityController(discoverAppService))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    @DisplayName("信息流：游标分页出参，不含 total/page/size，含作者昵称/头像")
    void 信息流() throws Exception {
        when(discoverAppService.feed("hot", "cursor_1", 2)).thenReturn(
                CommCursorView.<CommDiscoverFeedItemView>builder()
                .items(List.of(CommDiscoverFeedItemView.builder()
                        .post(CommPostView.builder()
                                .postId("cp_1").userId("u1").content("内容")
                                .images(List.of("https://oss/1.jpg")).topics(List.of("用车"))
                                .groupId("g1").createdAt(Instant.parse("2026-12-07T10:00:00Z"))
                                .stat(CommStatView.builder().viewCount(10).likeCount(2).commentCount(1).build())
                                .build())
                        .authorName("阿耀")
                        .authorAvatarUrl("https://oss/u1.png")
                        .build()))
                .nextCursor("next_1").hasMore(true).build());
        mockMvc.perform(get(BASE + "/feed").param("type", "hot")
                        .param("cursor", "cursor_1").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].postId").value("cp_1"))
                .andExpect(jsonPath("$.items[0].userId").value("u1"))
                .andExpect(jsonPath("$.items[0].authorName").value("阿耀"))
                .andExpect(jsonPath("$.items[0].authorAvatarUrl").value("https://oss/u1.png"))
                .andExpect(jsonPath("$.items[0].groupId").value("g1"))
                .andExpect(jsonPath("$.items[0].likeCount").value(2))
                .andExpect(jsonPath("$.items[0].images[0]").value("https://oss/1.jpg"))
                .andExpect(jsonPath("$.nextCursor").value("next_1"))
                .andExpect(jsonPath("$.hasMore").value(true))
                .andExpect(jsonPath("$.total").doesNotExist())
                .andExpect(jsonPath("$.page").doesNotExist())
                .andExpect(jsonPath("$.size").doesNotExist());
        verify(discoverAppService).feed("hot", "cursor_1", 2);
    }

    @Test
    @DisplayName("信息流：作者字段可空（CIAM 降级），键仍存在于出参")
    void 作者字段可空() throws Exception {
        when(discoverAppService.feed(null, null, null)).thenReturn(
                CommCursorView.<CommDiscoverFeedItemView>builder()
                        .items(List.of(CommDiscoverFeedItemView.builder()
                                .post(CommPostView.builder().postId("cp_1").userId("u1").content("内容").build())
                                .build()))
                        .nextCursor(null).hasMore(false).build());
        mockMvc.perform(get(BASE + "/feed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].authorName").hasJsonPath())
                .andExpect(jsonPath("$.items[0].authorName").value(nullValue()))
                .andExpect(jsonPath("$.items[0].authorAvatarUrl").hasJsonPath())
                .andExpect(jsonPath("$.items[0].authorAvatarUrl").value(nullValue()))
                .andExpect(jsonPath("$.items[0].postId").value("cp_1"));
    }

    @Test
    @DisplayName("群组：只读路径与卡片出参（维持 offset 分页）")
    void 群组() throws Exception {
        when(discoverAppService.groups("CAR_FRIEND", 0, 10)).thenReturn(
                CommPageView.<CommGroupView>builder()
                        .items(List.of(CommGroupView.builder()
                                .groupId("g1").name("星舰 7 车友群").groupType("CAR_FRIEND")
                                .avatar("https://oss/g.jpg").description("简介").memberCount(12)
                                .vehicleSeriesId("CL_1").vehicleSeriesName("星舰 7").build()))
                        .total(1).page(0).size(10).build());
        mockMvc.perform(get(BASE + "/group").param("type", "CAR_FRIEND")
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].groupId").value("g1"))
                .andExpect(jsonPath("$.items[0].memberCount").value(12))
                .andExpect(jsonPath("$.items[0].vehicleSeriesName").value("星舰 7"));
        verify(discoverAppService).groups("CAR_FRIEND", 0, 10);
    }

    @Test
    @DisplayName("Feign 契约：服务名 mkt-comm、前缀 /api/service/comm/v1、/feed 游标 + /group offset")
    void feign契约() throws Exception {
        FeignClient feignClient = CommunityFeedService.class.getAnnotation(FeignClient.class);
        assertEquals("mkt-comm", feignClient.name());
        assertEquals(BASE, feignClient.path());
        assertEquals(BASE, ServiceCommunityController.class.getAnnotation(RequestMapping.class).value()[0]);
        Method feed = CommunityFeedService.class.getMethod("listFeed", String.class, String.class, Integer.class);
        assertEquals("/feed", feed.getAnnotation(GetMapping.class).value()[0]);
        assertEquals(CommunityFeedCursorResponse.class, feed.getReturnType());
        Method group = CommunityFeedService.class.getMethod("listGroups", String.class, Integer.class, Integer.class);
        assertEquals("/group", group.getAnnotation(GetMapping.class).value()[0]);
        assertEquals(CommunityGroupPageResponse.class, group.getReturnType());
    }
}
