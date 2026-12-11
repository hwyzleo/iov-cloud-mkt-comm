package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.mkt.comm.api.service.CommunitySearchService;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityGroupPageResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityPostSearchPageResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunitySearchResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityTopicSearchPageResponse;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSearchResultView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommStatView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommTopicView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommSearchAppService;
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
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 服务层聚合搜索接口契约测试（MKT-COMM-DSN-CR-008 §20.3）。
 * <p>
 * 覆盖：路径/入参/出参契约、三域同时返回、作者与车系字段可空、三域恒非空；
 * Feign 契约：服务名 {@code mkt-comm}、{@code contextId=communitySearchService}、{@code /search}。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("服务层聚合搜索 - 契约")
class ServiceSearchControllerTest {

    private static final String BASE = "/api/service/comm/v1";

    @Mock
    private CommSearchAppService searchAppService;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ServiceSearchController(searchAppService))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    @DisplayName("聚合搜索：一次返回三域，各域独立分页，作者/车系字段齐备")
    void 聚合搜索() throws Exception {
        when(searchAppService.search("u2", "星舰", 0, 10, 1, 5, 0, 3)).thenReturn(result());
        mockMvc.perform(get(BASE + "/search")
                        .param("keyword", "星舰").param("viewer", "u2")
                        .param("postPage", "0").param("postSize", "10")
                        .param("topicPage", "1").param("topicSize", "5")
                        .param("groupPage", "0").param("groupSize", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posts.total").value(1))
                .andExpect(jsonPath("$.posts.page").value(0))
                .andExpect(jsonPath("$.posts.size").value(10))
                .andExpect(jsonPath("$.posts.items[0].postId").value("cp_1"))
                .andExpect(jsonPath("$.posts.items[0].authorName").value("阿耀"))
                .andExpect(jsonPath("$.posts.items[0].authorAvatarUrl").value("https://oss/u1.png"))
                .andExpect(jsonPath("$.posts.items[0].content").value("星舰提车作业"))
                .andExpect(jsonPath("$.posts.items[0].images[0]").value("https://oss/1.jpg"))
                .andExpect(jsonPath("$.posts.items[0].topics[0]").value("用车"))
                .andExpect(jsonPath("$.posts.items[0].groupId").value(""))
                .andExpect(jsonPath("$.posts.items[0].likeCount").value(2))
                .andExpect(jsonPath("$.posts.items[0].createdAt").exists())
                .andExpect(jsonPath("$.topics.total").value(1))
                .andExpect(jsonPath("$.topics.page").value(1))
                .andExpect(jsonPath("$.topics.size").value(5))
                .andExpect(jsonPath("$.topics.items[0].topicId").value("ct_1"))
                .andExpect(jsonPath("$.topics.items[0].postCount").value(7))
                .andExpect(jsonPath("$.groups.total").value(1))
                .andExpect(jsonPath("$.groups.items[0].groupId").value("g1"))
                .andExpect(jsonPath("$.groups.items[0].memberCount").value(12))
                .andExpect(jsonPath("$.groups.items[0].vehicleSeriesName").value("星舰 7"));
        verify(searchAppService).search("u2", "星舰", 0, 10, 1, 5, 0, 3);
    }

    @Test
    @DisplayName("聚合搜索：空结果三域恒非空（total=0、items=[]），降级才整体 null")
    void 空结果三域非空() throws Exception {
        when(searchAppService.search(null, "星舰", null, null, null, null, null, null))
                .thenReturn(CommSearchResultView.builder()
                        .posts(CommPageView.<CommPostView>builder()
                                .items(List.of()).total(0).page(0).size(10).build())
                        .topics(CommPageView.<CommTopicView>builder()
                                .items(List.of()).total(0).page(0).size(10).build())
                        .groups(CommPageView.<CommGroupView>builder()
                                .items(List.of()).total(0).page(0).size(10).build())
                        .build());
        mockMvc.perform(get(BASE + "/search").param("keyword", "星舰"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posts.total").value(0))
                .andExpect(jsonPath("$.posts.items").isEmpty())
                .andExpect(jsonPath("$.topics.total").value(0))
                .andExpect(jsonPath("$.topics.items").isEmpty())
                .andExpect(jsonPath("$.groups.total").value(0))
                .andExpect(jsonPath("$.groups.items").isEmpty());
    }

    @Test
    @DisplayName("聚合搜索：作者/车系降级为 null 时键仍存在")
    void 降级字段可空() throws Exception {
        when(searchAppService.search(null, "星舰", null, null, null, null, null, null))
                .thenReturn(CommSearchResultView.builder()
                        .posts(CommPageView.<CommPostView>builder()
                                .items(List.of(CommPostView.builder()
                                        .postId("cp_1").userId("u1").content("正文").build()))
                                .total(1).page(0).size(10).build())
                        .topics(CommPageView.<CommTopicView>builder()
                                .items(List.of()).total(0).page(0).size(10).build())
                        .groups(CommPageView.<CommGroupView>builder()
                                .items(List.of(CommGroupView.builder().groupId("g1")
                                        .vehicleSeriesId("CL_1").build()))
                                .total(1).page(0).size(10).build())
                        .build());
        mockMvc.perform(get(BASE + "/search").param("keyword", "星舰"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posts.items[0].authorName").hasJsonPath())
                .andExpect(jsonPath("$.posts.items[0].authorName").value(nullValue()))
                .andExpect(jsonPath("$.posts.items[0].authorAvatarUrl").value(nullValue()))
                .andExpect(jsonPath("$.posts.items[0].images").isEmpty())
                .andExpect(jsonPath("$.posts.items[0].groupId").value(""))
                .andExpect(jsonPath("$.groups.items[0].vehicleSeriesName").value(nullValue()));
    }

    @Test
    @DisplayName("Feign 契约：服务名 mkt-comm、contextId、路径前缀与 /search、返回 CommunitySearchResponse")
    void feign契约() throws Exception {
        FeignClient feignClient = CommunitySearchService.class.getAnnotation(FeignClient.class);
        assertEquals("mkt-comm", feignClient.name());
        assertEquals("communitySearchService", feignClient.contextId());
        assertEquals(BASE, feignClient.path());
        assertEquals(BASE, ServiceSearchController.class.getAnnotation(RequestMapping.class).value()[0]);

        Method search = CommunitySearchService.class.getMethod("search", String.class, String.class,
                Integer.class, Integer.class, Integer.class, Integer.class, Integer.class, Integer.class);
        assertEquals("/search", search.getAnnotation(GetMapping.class).value()[0]);
        assertEquals(CommunitySearchResponse.class, search.getReturnType());
        RequestParam[] params = search.getParameters()[0].getAnnotationsByType(RequestParam.class);
        assertEquals("keyword", params[0].value());
        assertNotNull(search.getParameters()[1].getAnnotation(RequestParam.class));
        assertEquals(CommunityPostSearchPageResponse.class,
                CommunitySearchResponse.class.getDeclaredField("posts").getType());
        assertEquals(CommunityTopicSearchPageResponse.class,
                CommunitySearchResponse.class.getDeclaredField("topics").getType());
        assertEquals(CommunityGroupPageResponse.class,
                CommunitySearchResponse.class.getDeclaredField("groups").getType());
    }

    private CommSearchResultView result() {
        return CommSearchResultView.builder()
                .posts(CommPageView.<CommPostView>builder()
                        .items(List.of(CommPostView.builder()
                                .postId("cp_1").userId("u1").authorName("阿耀")
                                .authorAvatarUrl("https://oss/u1.png").content("星舰提车作业")
                                .images(List.of("https://oss/1.jpg")).topics(List.of("用车"))
                                .createdAt(Instant.parse("2026-12-10T10:00:00Z"))
                                .stat(CommStatView.builder().viewCount(10).likeCount(2).commentCount(1).build())
                                .build()))
                        .total(1).page(0).size(10).build())
                .topics(CommPageView.<CommTopicView>builder()
                        .items(List.of(CommTopicView.builder().topicId("ct_1").name("星舰").postCount(7).build()))
                        .total(1).page(1).size(5).build())
                .groups(CommPageView.<CommGroupView>builder()
                        .items(List.of(CommGroupView.builder().groupId("g1").name("星舰 7 车友群")
                                .groupType("CAR_FRIEND").memberCount(12)
                                .vehicleSeriesId("CL_1").vehicleSeriesName("星舰 7").build()))
                        .total(1).page(0).size(3).build())
                .build();
    }
}
