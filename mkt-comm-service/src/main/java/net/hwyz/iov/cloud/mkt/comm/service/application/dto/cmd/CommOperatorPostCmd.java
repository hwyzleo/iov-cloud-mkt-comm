package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 运营后台发帖 / 编辑命令（MKT-COMM-DSN-CR-006 US-037）。
 * <p>
 * 与 {@link CommPostCmd} 的关键差异：<b>作者与操作人分离</b> ——
 * {@code authorUserId} 是帖子归属的真实社区账号（CIAM userId），
 * {@code operator} 是后台登录账号（仅用于审计留痕），二者不相等。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommOperatorPostCmd {

    /**
     * 帖子标识（编辑时必填）
     */
    private String postId;

    /**
     * 作者社区账号（真实 CIAM userId，必填）
     */
    private String authorUserId;

    private String content;

    private List<String> images;

    /**
     * 转发原帖标识（可选，空为原创）
     */
    private String repostOfPostId;

    /**
     * 挂载群组标识（可选，空为全局帖子）
     */
    private String groupId;

    /**
     * 后台操作人（审计用，取安全上下文）
     */
    private String operator;
}
