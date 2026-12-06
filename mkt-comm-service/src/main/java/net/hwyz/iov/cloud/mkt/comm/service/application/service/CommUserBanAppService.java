package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommBanCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBanView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommIdGenerator;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommBanQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserBan;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommUserBanRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.stream.Collectors;

/**
 * 用户禁言 / 封禁应用服务（US-023）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommUserBanAppService {

    private final CommUserBanRepository userBanRepository;
    private final CommProperties properties;
    private final Clock commClock;

    /**
     * 禁言 / 封禁用户（US-023）
     *
     * @param cmd 处置命令
     * @return 处置视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommBanView ban(CommBanCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String userId = CommGuard.requireText(cmd.getUserId(), "用户标识", 64);
        if (cmd.getBanType() == null) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "处置类型不能为空");
        }
        Instant now = Instant.now(commClock);
        if (cmd.getEndTime() != null && !cmd.getEndTime().isAfter(now)) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "失效时间必须晚于当前时间");
        }
        if (userBanRepository.findActive(userId, now).isPresent()) {
            throw new CommException(CommErrorCode.COMM_DUPLICATE_OPERATION, "该用户已有生效中的处置");
        }
        CommUserBan ban = CommUserBan.builder()
                .banId(CommIdGenerator.banId())
                .userId(userId)
                .banType(cmd.getBanType())
                .reason(CommGuard.optionalText(cmd.getReason(), "处置原因", 255) == null
                        ? "" : CommGuard.optionalText(cmd.getReason(), "处置原因", 255))
                .startTime(now)
                .endTime(cmd.getEndTime())
                .status(BanStatus.ACTIVE)
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
        userBanRepository.insert(ban);
        log.info("社区用户处置生效: userId={}, banType={}, operator={}", userId, ban.getBanType(), operator);
        return CommViewAssembler.toBanView(ban);
    }

    /**
     * 解除处置（US-023）
     *
     * @param userId   用户标识
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void unban(String userId, String operator) {
        String userIdValue = CommGuard.requireText(userId, "用户标识", 64);
        String operatorValue = CommGuard.requireOperator(operator);
        if (userBanRepository.release(userIdValue, operatorValue, Instant.now(commClock)) == 0) {
            throw new CommException(CommErrorCode.COMM_DUPLICATE_OPERATION, "该用户没有生效中的处置");
        }
        log.info("社区用户处置解除: userId={}, operator={}", userIdValue, operatorValue);
    }

    /**
     * 处置记录列表（US-023：物理分页）
     *
     * @param userId 用户标识（可空）
     * @param status 状态（可空）
     * @param page   页码
     * @param size   页大小
     * @return 处置分页
     */
    public CommPageView<CommBanView> list(String userId, BanStatus status, Integer page, Integer size) {
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommUserBan> result = userBanRepository.search(CommBanQuery.builder()
                .userId(CommGuard.optionalText(userId, "用户标识", 64))
                .status(status)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(result.getItems().stream()
                        .map(CommViewAssembler::toBanView).collect(Collectors.toList()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }
}
