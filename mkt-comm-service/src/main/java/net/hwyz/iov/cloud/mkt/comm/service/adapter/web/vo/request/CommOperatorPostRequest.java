package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 运营后台发帖 / 编辑请求（MKT-COMM-DSN-CR-006 US-037）。
 * <p>
 * 作者账号 {@code authorUserId} 必须是真实社区账号（CIAM userId），
 * 后台不接受手写昵称/头像；操作人由安全上下文解析，不在请求体中出现。
 *
 * @author hwyz_leo
 */
@Data
public class CommOperatorPostRequest {

    /**
     * 作者社区账号（真实 CIAM userId；编辑时不可变更）
     */
    @NotBlank(message = "作者账号不能为空")
    private String authorUserId;

    /**
     * 正文（≤500 字，可空：仅图片或纯转发）
     */
    private String content;

    /**
     * 图片访问地址（EDD-OSS accessUrl）
     */
    private List<String> images;

    /**
     * 转发原帖标识（可空：原创）
     */
    private String repostOfPostId;

    /**
     * 挂载群组标识（可空：全局帖子；编辑时不可变更）
     */
    private String groupId;
}
