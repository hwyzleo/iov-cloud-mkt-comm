package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSearchView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommTopicView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommFeedAppService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区手机端信息流 / 话题 / 搜索 API（US-010 / US-013 / US-014）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mobile/comm/v1")
public class MobileCommFeedController {

    private final CommFeedAppService feedAppService;

    /**
     * 信息流（following / recommend / latest，物理分页）
     *
     * @param type 信息流类型
     * @param page 页码（从 0 开始）
     * @param size 页大小
     * @return 帖子分页
     */
    @GetMapping("/feed")
    public ApiResponse<CommPageView<CommPostView>> feed(
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(feedAppService.feed(SecurityContextHolder.getUserId(), type, page, size));
    }

    /**
     * 话题列表（置顶优先）
     *
     * @param page 页码
     * @param size 页大小
     * @return 话题分页
     */
    @GetMapping("/topic")
    public ApiResponse<CommPageView<CommTopicView>> topics(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(feedAppService.topics(page, size));
    }

    /**
     * 话题下帖子（物理分页）
     *
     * @param topicId 话题标识
     * @param page    页码
     * @param size    页大小
     * @return 帖子分页
     */
    @GetMapping("/topic/{topicId}/posts")
    public ApiResponse<CommPageView<CommPostView>> topicPosts(
            @PathVariable("topicId") String topicId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(feedAppService.topicPosts(
                SecurityContextHolder.getUserId(), topicId, page, size));
    }

    /**
     * 搜索帖子与用户（物理分页）
     *
     * @param keyword 关键词
     * @param page    页码
     * @param size    页大小
     * @return 搜索结果
     */
    @GetMapping("/search")
    public ApiResponse<CommSearchView> search(@RequestParam("keyword") String keyword,
                                              @RequestParam(value = "page", required = false) Integer page,
                                              @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(feedAppService.search(
                SecurityContextHolder.getUserId(), keyword, page, size));
    }
}
