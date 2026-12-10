package net.hwyz.iov.cloud.mkt.comm.service.common.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;

/**
 * MKT-COMM 社区子域错误码（COMM 104000 错误码段）。
 * <p>
 * MKT-COMM-DSN-CR-001 §5：104000～104018 与语义一一对应，段范围 104000～104999；
 * 认证/授权失败复用平台统一认证错误码，不在本枚举重复占号。
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public enum CommErrorCode implements ErrorCode {

    /**
     * 帖子不存在、已删除或不可见
     */
    COMM_POST_NOT_FOUND("104000", "帖子不存在或不可见"),

    /**
     * 评论不存在、已删除或不可见
     */
    COMM_COMMENT_NOT_FOUND("104001", "评论不存在或不可见"),

    /**
     * 非作者、非运营或越权操作
     */
    COMM_NO_PERMISSION("104002", "无权限执行该操作"),

    /**
     * 正文超过长度上限
     */
    COMM_CONTENT_TOO_LONG("104003", "内容超过长度上限"),

    /**
     * 正文与图片均为空
     */
    COMM_CONTENT_EMPTY("104004", "内容不能为空"),

    /**
     * 命中拦截级敏感词
     */
    COMM_SENSITIVE_HIT("104005", "内容包含违规信息"),

    /**
     * 重复操作（举报/重复处置等）
     */
    COMM_DUPLICATE_OPERATION("104006", "重复操作"),

    /**
     * 审核已处理（重复审核或状态已变更）
     */
    COMM_REVIEW_ALREADY_HANDLED("104007", "该内容已审核处理"),

    /**
     * 用户处于禁言/封禁中
     */
    COMM_USER_BANNED("104008", "账号处于禁言或封禁状态"),

    /**
     * 敏感词已存在
     */
    COMM_SENSITIVE_WORD_CONFLICT("104009", "敏感词已存在"),

    /**
     * 话题已封禁
     */
    COMM_TOPIC_BANNED("104010", "话题已封禁，禁止发布新帖"),

    /**
     * 参数、分页、时间范围非法
     */
    COMM_INVALID_ARGUMENT("104011", "社区参数校验失败"),

    /**
     * 缺少登录身份
     */
    COMM_UNAUTHENTICATED("104012", "请先登录"),

    /**
     * 话题不存在
     */
    COMM_TOPIC_NOT_FOUND("104013", "话题不存在"),

    /**
     * 举报记录不存在
     */
    COMM_REPORT_NOT_FOUND("104014", "举报记录不存在"),

    /**
     * 禁止对自身执行该操作（关注/拉黑/私信类）
     */
    COMM_SELF_OPERATION_NOT_ALLOWED("104015", "不能对自己执行该操作"),

    /**
     * 状态机不允许该迁移或并发修改
     */
    COMM_STATE_CONFLICT("104016", "当前状态不允许该操作"),

    /**
     * 素材服务或数据源暂不可用，不返回部分数据
     */
    COMM_TEMPORARILY_UNAVAILABLE("104017", "社区服务暂不可用"),

    /**
     * 被拉黑关系阻断可见或互动（不泄露对方内容）
     */
    COMM_BLOCKED("104018", "对方已将你拉黑或你已拉黑对方"),

    /**
     * 群组不存在或已解散
     */
    COMM_GROUP_NOT_FOUND("104019", "群组不存在或已解散"),

    /**
     * 非群成员
     */
    COMM_GROUP_NOT_MEMBER("104020", "非群成员，无权访问或操作"),

    /**
     * 已是群成员
     */
    COMM_GROUP_ALREADY_MEMBER("104021", "已是群成员"),

    /**
     * 群组不允许加入（私密 / 封禁 / 邀请制未受邀）
     */
    COMM_GROUP_JOIN_NOT_ALLOWED("104022", "该群组不允许加入"),

    /**
     * 群成员已达上限
     */
    COMM_GROUP_FULL("104023", "群成员已达上限"),

    /**
     * 群组已封禁
     */
    COMM_GROUP_BANNED("104024", "群组已封禁"),

    /**
     * 群内禁言中
     */
    COMM_GROUP_MEMBER_MUTED("104025", "你在本群处于禁言状态"),

    /**
     * 非群主/管理员
     */
    COMM_GROUP_PERMISSION_DENIED("104026", "非群主或管理员，无权执行该操作"),

    /**
     * 加入申请不存在或已处理
     */
    COMM_GROUP_JOIN_REQUEST_NOT_FOUND("104027", "加入申请不存在或已处理"),

    /**
     * 群组已解散
     */
    COMM_GROUP_ALREADY_DISBANDED("104028", "群组已解散"),

    /**
     * 作者账号不存在或账号服务不可用（运营后台发帖 fail-closed，MKT-COMM-DSN-CR-006）
     */
    COMM_AUTHOR_NOT_FOUND("104029", "作者账号不存在或暂不可用"),

    /**
     * 互动目标不存在（MKT-COMM-DSN-CR-007：活动目标校验）
     */
    COMM_TARGET_NOT_FOUND("104030", "互动目标不存在"),

    /**
     * 互动目标当前不可互动（已下线/未开始/已结束/评论或点赞开关关闭）
     */
    COMM_TARGET_NOT_INTERACTABLE("104031", "互动目标当前不可互动"),

    /**
     * 群主账号不存在或账号服务不可用（运营建群 fail-closed，MKT-COMM-DSN-CR-002 修订）
     */
    COMM_GROUP_OWNER_NOT_FOUND("104032", "群主账号不存在或暂不可用");

    private final String code;
    private final String message;
}
