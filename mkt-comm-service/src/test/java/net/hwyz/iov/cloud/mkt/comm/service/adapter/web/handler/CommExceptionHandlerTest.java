package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.handler;

import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 社区域异常 HTTP 映射单元测试。
 *
 * @author hwyz_leo
 */
@DisplayName("社区异常映射")
class CommExceptionHandlerTest {

    private final CommExceptionHandler handler = new CommExceptionHandler();

    @Test
    @DisplayName("错误码映射 401/403/404/409/503/400")
    void 映射() {
        assertStatus(CommErrorCode.COMM_UNAUTHENTICATED, HttpStatus.UNAUTHORIZED);
        assertStatus(CommErrorCode.COMM_NO_PERMISSION, HttpStatus.FORBIDDEN);
        assertStatus(CommErrorCode.COMM_USER_BANNED, HttpStatus.FORBIDDEN);
        assertStatus(CommErrorCode.COMM_BLOCKED, HttpStatus.FORBIDDEN);
        assertStatus(CommErrorCode.COMM_POST_NOT_FOUND, HttpStatus.NOT_FOUND);
        assertStatus(CommErrorCode.COMM_COMMENT_NOT_FOUND, HttpStatus.NOT_FOUND);
        assertStatus(CommErrorCode.COMM_TOPIC_NOT_FOUND, HttpStatus.NOT_FOUND);
        assertStatus(CommErrorCode.COMM_REPORT_NOT_FOUND, HttpStatus.NOT_FOUND);
        assertStatus(CommErrorCode.COMM_DUPLICATE_OPERATION, HttpStatus.CONFLICT);
        assertStatus(CommErrorCode.COMM_REVIEW_ALREADY_HANDLED, HttpStatus.CONFLICT);
        assertStatus(CommErrorCode.COMM_SENSITIVE_WORD_CONFLICT, HttpStatus.CONFLICT);
        assertStatus(CommErrorCode.COMM_TOPIC_BANNED, HttpStatus.CONFLICT);
        assertStatus(CommErrorCode.COMM_STATE_CONFLICT, HttpStatus.CONFLICT);
        assertStatus(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE, HttpStatus.SERVICE_UNAVAILABLE);
        assertStatus(CommErrorCode.COMM_INVALID_ARGUMENT, HttpStatus.BAD_REQUEST);
        assertStatus(CommErrorCode.COMM_CONTENT_EMPTY, HttpStatus.BAD_REQUEST);
        assertStatus(CommErrorCode.COMM_SENSITIVE_HIT, HttpStatus.BAD_REQUEST);
        // 群组错误码段 104019~104028（MKT-COMM-DSN-CR-002）
        assertStatus(CommErrorCode.COMM_GROUP_NOT_FOUND, HttpStatus.NOT_FOUND);
        assertStatus(CommErrorCode.COMM_GROUP_NOT_MEMBER, HttpStatus.FORBIDDEN);
        assertStatus(CommErrorCode.COMM_GROUP_ALREADY_MEMBER, HttpStatus.CONFLICT);
        assertStatus(CommErrorCode.COMM_GROUP_JOIN_NOT_ALLOWED, HttpStatus.FORBIDDEN);
        assertStatus(CommErrorCode.COMM_GROUP_FULL, HttpStatus.CONFLICT);
        assertStatus(CommErrorCode.COMM_GROUP_BANNED, HttpStatus.FORBIDDEN);
        assertStatus(CommErrorCode.COMM_GROUP_MEMBER_MUTED, HttpStatus.FORBIDDEN);
        assertStatus(CommErrorCode.COMM_GROUP_PERMISSION_DENIED, HttpStatus.FORBIDDEN);
        assertStatus(CommErrorCode.COMM_GROUP_JOIN_REQUEST_NOT_FOUND, HttpStatus.NOT_FOUND);
        assertStatus(CommErrorCode.COMM_GROUP_ALREADY_DISBANDED, HttpStatus.CONFLICT);
        // 通用互动错误码（MKT-COMM-DSN-CR-007）
        assertStatus(CommErrorCode.COMM_TARGET_NOT_FOUND, HttpStatus.NOT_FOUND);
        assertStatus(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE, HttpStatus.FORBIDDEN);
    }

    private void assertStatus(CommErrorCode errorCode, HttpStatus expected) {
        MockHttpServletResponse response = new MockHttpServletResponse();
        ResponseEntity<?> result = handler.handleCommException(
                new CommException(errorCode, "detail"), response);
        assertEquals(expected, result.getStatusCode(), errorCode.name());
        assertEquals("no-store", response.getHeader("Cache-Control"));
    }
}
