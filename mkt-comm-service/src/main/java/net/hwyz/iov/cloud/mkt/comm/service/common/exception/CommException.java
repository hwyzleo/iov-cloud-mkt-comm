package net.hwyz.iov.cloud.mkt.comm.service.common.exception;

import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;

/**
 * 社区子域业务异常。
 * <p>
 * 携带统一错误码与可读明细；明细不得包含被删正文或他人隐私内容。
 *
 * @author hwyz_leo
 */
public class CommException extends BusinessException {

    public CommException(ErrorCode errorCode) {
        super(errorCode);
    }

    public CommException(ErrorCode errorCode, String detail) {
        super(errorCode, detail);
    }

    public CommException(ErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }

    public CommException(ErrorCode errorCode, String detail, Throwable cause) {
        super(errorCode, detail);
        initCause(cause);
    }
}
