package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinRequestStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberRole;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupJoinRequest;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupMember;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupJoinRequestRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupMemberRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 群成员应用服务单元测试（MKT-COMM-DSN-CR-002 US-029 / US-030 / US-032）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("群成员应用服务")
class CommGroupMemberAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T10:00:00Z");

    @Mock
    private CommGroupRepository groupRepository;
    @Mock
    private CommGroupMemberRepository memberRepository;
    @Mock
    private CommGroupJoinRequestRepository joinRequestRepository;
    @Mock
    private CommGroupPolicy groupPolicy;
    @Mock
    private CommBanPolicy banPolicy;
    @Mock
    private CommNotificationDispatcher notificationDispatcher;
    @Mock
    private CommGroupAppService groupAppService;

    private CommGroupMemberAppService memberAppService;

    @BeforeEach
    void setUp() {
        memberAppService = new CommGroupMemberAppService(groupRepository, memberRepository,
                joinRequestRepository, groupPolicy, banPolicy, notificationDispatcher, groupAppService,
                new CommProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
        when(groupAppService.detail(anyString(), anyString())).thenReturn(CommGroupView.builder()
                .groupId("g1").build());
    }

    @Test
    @DisplayName("自由加入：立即入群并预占名额")
    void 自由加入() {
        when(groupPolicy.requireViewable("g1")).thenReturn(group(GroupJoinMode.FREE, 0, 500));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.empty());
        when(groupRepository.reserveMemberSlot("g1", "u1", NOW)).thenReturn(1);

        CommGroupView view = memberAppService.join("u1", "g1", null);

        assertEquals("g1", view.getGroupId());
        verify(memberRepository).insert(any(CommGroupMember.class));
        verify(groupRepository).reserveMemberSlot("g1", "u1", NOW);
        verify(joinRequestRepository, never()).insert(any());
    }

    @Test
    @DisplayName("重复加入：已是成员返回 104021")
    void 已是成员() {
        when(groupPolicy.requireViewable("g1")).thenReturn(group(GroupJoinMode.FREE, 1, 500));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.of(
                member("m1", "u1", GroupMemberRole.MEMBER)));

        CommException exception = assertThrows(CommException.class,
                () -> memberAppService.join("u1", "g1", null));
        assertEquals(CommErrorCode.COMM_GROUP_ALREADY_MEMBER.getCode(), exception.getErrorCode().getCode());
        verify(groupRepository, never()).reserveMemberSlot(anyString(), anyString(), any());
    }

    @Test
    @DisplayName("群已满：拒绝加入并返回 104023")
    void 群已满() {
        when(groupPolicy.requireViewable("g1")).thenReturn(group(GroupJoinMode.FREE, 500, 500));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.empty());

        CommException exception = assertThrows(CommException.class,
                () -> memberAppService.join("u1", "g1", null));
        assertEquals(CommErrorCode.COMM_GROUP_FULL.getCode(), exception.getErrorCode().getCode());
        verify(groupRepository, never()).reserveMemberSlot(anyString(), anyString(), any());
    }

    @Test
    @DisplayName("并发占位失败且群已封禁：返回 104022")
    void 并发占位失败() {
        when(groupPolicy.requireViewable("g1")).thenReturn(group(GroupJoinMode.FREE, 0, 500));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.empty());
        when(groupRepository.reserveMemberSlot("g1", "u1", NOW)).thenReturn(0);
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.FREE, 0, 500)
                .toBuilder().status(GroupStatus.BANNED).build());

        CommException exception = assertThrows(CommException.class,
                () -> memberAppService.join("u1", "g1", null));
        assertEquals(CommErrorCode.COMM_GROUP_JOIN_NOT_ALLOWED.getCode(),
                exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("邀请制/私密群：拒绝自助加入")
    void 邀请制与私密群() {
        when(groupPolicy.requireViewable("g1")).thenReturn(group(GroupJoinMode.INVITE, 0, 500));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.empty());
        CommException invite = assertThrows(CommException.class,
                () -> memberAppService.join("u1", "g1", null));
        assertEquals(CommErrorCode.COMM_GROUP_JOIN_NOT_ALLOWED.getCode(),
                invite.getErrorCode().getCode());

        when(groupPolicy.requireViewable("g2")).thenReturn(group(GroupJoinMode.PRIVATE, 0, 500));
        when(memberRepository.findByGroupAndUser("g2", "u1")).thenReturn(Optional.empty());
        CommException priv = assertThrows(CommException.class,
                () -> memberAppService.join("u1", "g2", null));
        assertEquals(CommErrorCode.COMM_GROUP_JOIN_NOT_ALLOWED.getCode(),
                priv.getErrorCode().getCode());
    }

    @Test
    @DisplayName("审核制：生成待审核申请并通知群主/管理员")
    void 审核制申请() {
        when(groupPolicy.requireViewable("g1")).thenReturn(group(GroupJoinMode.REVIEW, 0, 500));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.empty());
        when(joinRequestRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.empty());
        when(memberRepository.findManagerUserIds("g1")).thenReturn(List.of("owner", "admin"));

        memberAppService.join("u1", "g1", "想加入");

        verify(joinRequestRepository).insert(any(CommGroupJoinRequest.class));
        verify(notificationDispatcher).notifyAll(List.of("owner", "admin"), "u1",
                NotificationType.GROUP_JOIN_REQUEST, "g1", "群组「群」有新的加入申请");
        verify(groupRepository, never()).reserveMemberSlot(anyString(), anyString(), any());
    }

    @Test
    @DisplayName("审核制：重复提交申请幂等返回，不重复落库")
    void 重复申请幂等() {
        when(groupPolicy.requireViewable("g1")).thenReturn(group(GroupJoinMode.REVIEW, 0, 500));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.empty());
        when(joinRequestRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.of(
                CommGroupJoinRequest.builder().requestId("r1").groupId("g1").userId("u1")
                        .status(GroupJoinRequestStatus.PENDING).build()));

        memberAppService.join("u1", "g1", null);

        verify(joinRequestRepository, never()).insert(any());
        verify(joinRequestRepository, never()).reopen(anyString(), any(), anyString(), any());
    }

    @Test
    @DisplayName("退出群组：群主必须先转让或解散")
    void 群主退出受限() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.FREE, 1, 500));
        when(groupPolicy.requireMember("g1", "u1")).thenReturn(member("m1", "u1", GroupMemberRole.OWNER));
        CommException exception = assertThrows(CommException.class,
                () -> memberAppService.leave("u1", "g1"));
        assertEquals(CommErrorCode.COMM_STATE_CONFLICT.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("退出群组：普通成员解除关系并释放名额")
    void 普通成员退出() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.FREE, 1, 500));
        when(groupPolicy.requireMember("g1", "u1")).thenReturn(member("m1", "u1", GroupMemberRole.MEMBER));
        when(memberRepository.updateStatus("g1", "u1", GroupMemberStatus.QUIT, "u1", NOW)).thenReturn(1);

        memberAppService.leave("u1", "g1");

        verify(memberRepository).updateStatus("g1", "u1", GroupMemberStatus.QUIT, "u1", NOW);
        verify(groupRepository).releaseMemberSlot("g1", 1, "u1", NOW);
    }

    @Test
    @DisplayName("移除成员：管理员不能操作其他管理员")
    void 管理员互操作受限() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.FREE, 2, 500));
        when(groupPolicy.requireManager("g1", "admin1")).thenReturn(
                member("m1", "admin1", GroupMemberRole.ADMIN));
        when(memberRepository.findByGroupAndUser("g1", "admin2")).thenReturn(Optional.of(
                member("m2", "admin2", GroupMemberRole.ADMIN)));
        CommException exception = assertThrows(CommException.class,
                () -> memberAppService.removeMember("admin1", "g1", "admin2"));
        assertEquals(CommErrorCode.COMM_GROUP_PERMISSION_DENIED.getCode(),
                exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("移除成员：群主踢人成功并通知")
    void 群主踢人() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.FREE, 2, 500));
        when(groupPolicy.requireManager("g1", "owner")).thenReturn(
                member("m0", "owner", GroupMemberRole.OWNER));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.of(
                member("m1", "u1", GroupMemberRole.MEMBER)));
        when(memberRepository.updateStatus("g1", "u1", GroupMemberStatus.REMOVED, "owner", NOW)).thenReturn(1);

        memberAppService.removeMember("owner", "g1", "u1");

        verify(memberRepository).updateStatus("g1", "u1", GroupMemberStatus.REMOVED, "owner", NOW);
        verify(groupRepository).releaseMemberSlot("g1", 1, "owner", NOW);
        verify(notificationDispatcher).notify("u1", "owner", NotificationType.GROUP_MEMBER_ACTION,
                "g1", "你已被移出群组「群」");
    }

    @Test
    @DisplayName("群内禁言：时长校验与到期时间计算")
    void 群内禁言() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.FREE, 2, 500));
        when(groupPolicy.requireManager("g1", "owner")).thenReturn(
                member("m0", "owner", GroupMemberRole.OWNER));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.of(
                member("m1", "u1", GroupMemberRole.MEMBER)));

        CommException invalid = assertThrows(CommException.class,
                () -> memberAppService.muteMember("owner", "g1", "u1", 0));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), invalid.getErrorCode().getCode());

        when(memberRepository.mute("g1", "u1", NOW.plusSeconds(30 * 60L), "owner", NOW)).thenReturn(1);
        memberAppService.muteMember("owner", "g1", "u1", 30);
        verify(memberRepository).mute("g1", "u1", NOW.plusSeconds(30 * 60L), "owner", NOW);
        verify(notificationDispatcher).notify(eq("u1"), eq("owner"),
                eq(NotificationType.GROUP_MEMBER_ACTION), eq("g1"), anyString());
    }

    @Test
    @DisplayName("任命/撤销管理员")
    void 任命与撤销管理员() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.FREE, 2, 500));
        when(groupPolicy.requireManager("g1", "owner")).thenReturn(
                member("m0", "owner", GroupMemberRole.OWNER));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.of(
                member("m1", "u1", GroupMemberRole.MEMBER)));
        when(memberRepository.updateRole("g1", "u1", GroupMemberRole.ADMIN, "owner", NOW)).thenReturn(1);

        memberAppService.grantAdmin("owner", "g1", "u1");
        verify(memberRepository).updateRole("g1", "u1", GroupMemberRole.ADMIN, "owner", NOW);

        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.of(
                member("m1", "u1", GroupMemberRole.ADMIN)));
        when(memberRepository.updateRole("g1", "u1", GroupMemberRole.MEMBER, "owner", NOW)).thenReturn(1);
        memberAppService.revokeAdmin("owner", "g1", "u1");
        verify(memberRepository).updateRole("g1", "u1", GroupMemberRole.MEMBER, "owner", NOW);
    }

    @Test
    @DisplayName("转让群主：更新群主与双方角色")
    void 转让群主() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.FREE, 2, 500));
        when(groupPolicy.requireOwner("g1", "owner")).thenReturn(
                member("m0", "owner", GroupMemberRole.OWNER));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.of(
                member("m1", "u1", GroupMemberRole.MEMBER)));
        when(groupRepository.updateOwner("g1", "u1", "owner", NOW)).thenReturn(1);

        memberAppService.transferOwner("owner", "g1", "u1");

        verify(groupRepository).updateOwner("g1", "u1", "owner", NOW);
        verify(memberRepository).updateRole("g1", "u1", GroupMemberRole.OWNER, "owner", NOW);
        verify(memberRepository).updateRole("g1", "owner", GroupMemberRole.ADMIN, "owner", NOW);
        verify(notificationDispatcher).notify("u1", "owner", NotificationType.GROUP_MEMBER_ACTION,
                "g1", "你已成为群组「群」的群主");
    }

    @Test
    @DisplayName("审批通过：占位、入群、回写申请并通知申请人")
    void 审批通过() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.REVIEW, 1, 500));
        when(groupPolicy.requireManager("g1", "owner")).thenReturn(
                member("m0", "owner", GroupMemberRole.OWNER));
        when(joinRequestRepository.findByRequestId("r1")).thenReturn(Optional.of(
                CommGroupJoinRequest.builder().requestId("r1").groupId("g1").userId("u1")
                        .status(GroupJoinRequestStatus.PENDING).build()));
        when(memberRepository.findByGroupAndUser("g1", "u1")).thenReturn(Optional.empty());
        when(groupRepository.reserveMemberSlot("g1", "owner", NOW)).thenReturn(1);

        memberAppService.handleJoinRequest("owner", "g1", "r1", true, null);

        verify(groupRepository).reserveMemberSlot("g1", "owner", NOW);
        verify(memberRepository).insert(any(CommGroupMember.class));
        verify(joinRequestRepository).handle("r1", GroupJoinRequestStatus.APPROVED, "owner", NOW, "owner");
        verify(notificationDispatcher).notify("u1", "owner", NotificationType.GROUP_JOIN_RESULT,
                "g1", "你的入群申请已通过");
    }

    @Test
    @DisplayName("审批拒绝：回写申请并通知申请人原因")
    void 审批拒绝() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.REVIEW, 1, 500));
        when(groupPolicy.requireManager("g1", "owner")).thenReturn(
                member("m0", "owner", GroupMemberRole.OWNER));
        when(joinRequestRepository.findByRequestId("r1")).thenReturn(Optional.of(
                CommGroupJoinRequest.builder().requestId("r1").groupId("g1").userId("u1")
                        .status(GroupJoinRequestStatus.PENDING).build()));

        memberAppService.handleJoinRequest("owner", "g1", "r1", false, "资料不全");

        verify(joinRequestRepository).handle("r1", GroupJoinRequestStatus.REJECTED, "owner", NOW, "owner");
        verify(notificationDispatcher).notify("u1", "owner", NotificationType.GROUP_JOIN_RESULT,
                "g1", "你的入群申请被拒绝: 资料不全");
    }

    @Test
    @DisplayName("审批：申请不存在或已处理返回 104027")
    void 申请不存在() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.REVIEW, 1, 500));
        when(groupPolicy.requireManager("g1", "owner")).thenReturn(
                member("m0", "owner", GroupMemberRole.OWNER));
        when(joinRequestRepository.findByRequestId("r1")).thenReturn(Optional.empty());
        CommException exception = assertThrows(CommException.class,
                () -> memberAppService.handleJoinRequest("owner", "g1", "r1", true, null));
        assertEquals(CommErrorCode.COMM_GROUP_JOIN_REQUEST_NOT_FOUND.getCode(),
                exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("群主解散：委托群组服务解除成员关系")
    void 群主解散() {
        when(groupPolicy.requireActive("g1")).thenReturn(group(GroupJoinMode.FREE, 2, 500));
        when(groupPolicy.requireOwner("g1", "owner")).thenReturn(
                member("m0", "owner", GroupMemberRole.OWNER));

        memberAppService.disband("owner", "g1");

        verify(groupAppService).disband("owner", "g1", GroupMemberStatus.QUIT);
    }

    private CommGroup group(GroupJoinMode mode, int memberCount, int memberLimit) {
        return CommGroup.builder()
                .groupId("g1")
                .name("群")
                .groupType(GroupType.INTEREST)
                .joinMode(mode)
                .memberLimit(memberLimit)
                .memberCount(memberCount)
                .ownerId("owner")
                .status(GroupStatus.NORMAL)
                .build();
    }

    private CommGroupMember member(String memberId, String userId, GroupMemberRole role) {
        return CommGroupMember.builder()
                .memberId(memberId)
                .groupId("g1")
                .userId(userId)
                .role(role)
                .status(GroupMemberStatus.NORMAL)
                .joinedAt(NOW)
                .build();
    }
}
