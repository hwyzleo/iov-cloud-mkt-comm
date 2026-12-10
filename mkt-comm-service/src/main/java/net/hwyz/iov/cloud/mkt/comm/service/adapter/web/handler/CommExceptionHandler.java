package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.handler;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 社区域异常处理器。
 * <p>
 * 参数错误 400、未登录 401、无权限/处置中 403、内容不存在 404、
 * 幂等/状态冲突 409、服务暂不可用 503；响应体仍是平台统一错误包装（含 traceId）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class CommExceptionHandler {

    /**
     * 社区域业务异常
     *
     * @param exception 业务异常
     * @param response  HTTP 响应（写入 no-store，避免错误被缓存）
     * @return 统一错误包装
     */
    @ExceptionHandler(CommException.class)
    public ResponseEntity<ApiResponse<Void>> handleCommException(CommException exception,
                                                                HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        ErrorCode errorCode = exception.getErrorCode();
        log.warn("社区域业务异常: code={}, message={}", errorCode.getCode(), exception.getMessage());
        return ResponseEntity.status(statusOf(errorCode))
                .body(ApiResponse.fail(errorCode, exception.getMessage()));
    }

    /**
     * 请求体字段校验失败
     *
     * @param exception 校验异常
     * @return 400 + 参数校验错误码
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<ApiResponse<Void>> handleValidation(BindException exception) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("请求参数校验失败");
        return badRequest(detail);
    }

    /**
     * 缺少必填请求参数
     *
     * @param exception 缺参异常
     * @return 400 + 参数校验错误码
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParameter(
            MissingServletRequestParameterException exception) {
        return badRequest("缺少必填参数: " + exception.getParameterName());
    }

    /**
     * 参数类型不匹配
     *
     * @param exception 类型异常
     * @return 400 + 参数校验错误码
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return badRequest("参数类型不合法: " + exception.getName());
    }

    /**
     * 请求体不可解析
     *
     * @param exception 解析异常
     * @return 400 + 参数校验错误码
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadable(HttpMessageNotReadableException exception) {
        log.warn("社区请求体解析失败: {}", exception.getMessage());
        return badRequest("请求体格式不合法");
    }

    private ResponseEntity<ApiResponse<Void>> badRequest(String detail) {
        log.warn("社区请求参数错误: {}", detail);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.fail(CommErrorCode.COMM_INVALID_ARGUMENT, detail));
    }

    private HttpStatus statusOf(ErrorCode errorCode) {
        String code = errorCode.getCode();
        if (CommErrorCode.COMM_UNAUTHENTICATED.getCode().equals(code)) {
            return HttpStatus.UNAUTHORIZED;
        }
        if (CommErrorCode.COMM_NO_PERMISSION.getCode().equals(code)
                || CommErrorCode.COMM_USER_BANNED.getCode().equals(code)
                || CommErrorCode.COMM_BLOCKED.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_NOT_MEMBER.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_JOIN_NOT_ALLOWED.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_BANNED.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_MEMBER_MUTED.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_PERMISSION_DENIED.getCode().equals(code)
                || CommErrorCode.COMM_TARGET_NOT_INTERACTABLE.getCode().equals(code)) {
            return HttpStatus.FORBIDDEN;
        }
        if (CommErrorCode.COMM_POST_NOT_FOUND.getCode().equals(code)
                || CommErrorCode.COMM_COMMENT_NOT_FOUND.getCode().equals(code)
                || CommErrorCode.COMM_TOPIC_NOT_FOUND.getCode().equals(code)
                || CommErrorCode.COMM_REPORT_NOT_FOUND.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_NOT_FOUND.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_JOIN_REQUEST_NOT_FOUND.getCode().equals(code)
                || CommErrorCode.COMM_AUTHOR_NOT_FOUND.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_OWNER_NOT_FOUND.getCode().equals(code)
                || CommErrorCode.COMM_TARGET_NOT_FOUND.getCode().equals(code)) {
            return HttpStatus.NOT_FOUND;
        }
        if (CommErrorCode.COMM_DUPLICATE_OPERATION.getCode().equals(code)
                || CommErrorCode.COMM_REVIEW_ALREADY_HANDLED.getCode().equals(code)
                || CommErrorCode.COMM_SENSITIVE_WORD_CONFLICT.getCode().equals(code)
                || CommErrorCode.COMM_TOPIC_BANNED.getCode().equals(code)
                || CommErrorCode.COMM_STATE_CONFLICT.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_ALREADY_MEMBER.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_FULL.getCode().equals(code)
                || CommErrorCode.COMM_GROUP_ALREADY_DISBANDED.getCode().equals(code)) {
            return HttpStatus.CONFLICT;
        }
        if (CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE.getCode().equals(code)) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        return HttpStatus.BAD_REQUEST;
    }
}
