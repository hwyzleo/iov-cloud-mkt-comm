package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommGroupCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinRequestStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberRole;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.gateway.CommVehicleSeriesGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupJoinRequest;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupMember;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommVehicleSeries;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupJoinRequestRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupMemberRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 群组应用服务单元测试（MKT-COMM-DSN-CR-002 US-027 / US-028 / US-031 / US-033）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("群组应用服务")
class CommGroupAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T10:00:00Z");

    @Mock
    private CommGroupRepository groupRepository;
    @Mock
    private CommGroupMemberRepository memberRepository;
    @Mock
    private CommGroupJoinRequestRepository joinRequestRepository;
    @Mock
    private CommPostRepository postRepository;
    @Mock
    private CommPostAppService postAppService;
    @Mock
    private CommVehicleSeriesGateway vehicleSeriesGateway;
    @Mock
    private CommNotificationDispatcher notificationDispatcher;
    @Mock
    private CommAuthorResolver authorResolver;

    private CommGroupAppService groupAppService;

    private CommProperties properties;

    @BeforeEach
    void setUp() {
        properties = new CommProperties();
        CommGroupPolicy groupPolicy = new CommGroupPolicy(groupRepository, memberRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
        groupAppService = new CommGroupAppService(groupRepository, memberRepository, joinRequestRepository,
                postRepository, postAppService, vehicleSeriesGateway, groupPolicy, notificationDispatcher,
                authorResolver, properties, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("运营建群：车友群必须绑定车系")
    void 车友群必须绑定车系() {
        CommException exception = assertThrows(CommException.class, () -> groupAppService.create(
                CommGroupCmd.builder().operator("mpt").name("车友群").groupType(GroupType.CAR_FRIEND)
                        .joinMode(GroupJoinMode.FREE).build()));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
        verify(groupRepository, never()).insert(any());
    }

    @Test
    @DisplayName("运营建群：兴趣圈不允许绑定车系")
    void 兴趣圈不允许绑定车系() {
        CommException exception = assertThrows(CommException.class, () -> groupAppService.create(
                CommGroupCmd.builder().operator("mpt").name("兴趣圈").groupType(GroupType.INTEREST)
                        .vehicleSeriesId("CL_1").joinMode(GroupJoinMode.FREE).build()));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("运营建群：默认成员上限 500、群主为建群运营、预占首个成员名额")
    void 建群成功() {
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(CommVehicleSeries.builder()
                .seriesId("CL_1").name("星舰 7").build()));
        when(groupRepository.reserveMemberSlot(anyString(), anyString(), any())).thenReturn(1);
        when(memberRepository.findByGroupAndUser(anyString(), anyString()))
                .thenReturn(Optional.of(member("m1", "g1", "mpt", GroupMemberRole.OWNER)));

        CommGroupView view = groupAppService.create(CommGroupCmd.builder()
                .operator("mpt").name("星舰 7 车友群").groupType(GroupType.CAR_FRIEND)
                .vehicleSeriesId("CL_1").joinMode(GroupJoinMode.REVIEW).build());

        ArgumentCaptor<CommGroup> captor = ArgumentCaptor.forClass(CommGroup.class);
        verify(groupRepository).insert(captor.capture());
        CommGroup saved = captor.getValue();
        assertEquals(500, saved.getMemberLimit());
        assertEquals(0, saved.getMemberCount());
        assertEquals("mpt", saved.getOwnerId());
        assertEquals(GroupStatus.NORMAL, saved.getStatus());
        assertEquals("星舰 7", view.getVehicleSeriesName());
        assertEquals("OWNER", view.getRelation());
        verify(memberRepository).insert(any(CommGroupMember.class));
        verify(groupRepository).reserveMemberSlot(saved.getGroupId(), "mpt", NOW);
    }

    @Test
    @DisplayName("运营建群：车系主数据不可用返回 104017（不返回部分数据）")
    void 车系服务不可用() {
        when(vehicleSeriesGateway.findSeries("CL_1"))
                .thenThrow(new CommException(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE, "不可用"));
        CommException exception = assertThrows(CommException.class, () -> groupAppService.create(
                CommGroupCmd.builder().operator("mpt").name("车友群").groupType(GroupType.CAR_FRIEND)
                        .vehicleSeriesId("CL_1").joinMode(GroupJoinMode.FREE).build()));
        assertEquals(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE.getCode(),
                exception.getErrorCode().getCode());
        verify(groupRepository, never()).insert(any());
    }

    @Test
    @DisplayName("运营建群：指定群主账号不存在时拒绝（104032，fail-closed）")
    void 群主账号不存在拒绝建群() {
        when(authorResolver.resolve(List.of("ghost"))).thenReturn(Map.of());

        CommException exception = assertThrows(CommException.class, () -> groupAppService.create(
                CommGroupCmd.builder().operator("mpt").name("兴趣圈").groupType(GroupType.INTEREST)
                        .joinMode(GroupJoinMode.FREE).ownerId("ghost").build()));

        assertEquals(CommErrorCode.COMM_GROUP_OWNER_NOT_FOUND.getCode(),
                exception.getErrorCode().getCode());
        verify(groupRepository, never()).insert(any());
        verify(memberRepository, never()).insert(any());
    }

    @Test
    @DisplayName("运营建群：指定群主账号命中时写入该群主并回显昵称")
    void 指定群主建群并回显昵称() {
        when(authorResolver.resolve(List.of("u9"))).thenReturn(Map.of("u9", CommUserRef.builder()
                .userId("u9").nickname(" 阿耀 ").build()));
        when(groupRepository.reserveMemberSlot(anyString(), anyString(), any())).thenReturn(1);
        when(memberRepository.findByGroupAndUser(anyString(), anyString()))
                .thenReturn(Optional.of(member("m1", "g1", "u9", GroupMemberRole.OWNER)));

        CommGroupView view = groupAppService.create(CommGroupCmd.builder()
                .operator("mpt").name("兴趣圈").groupType(GroupType.INTEREST)
                .joinMode(GroupJoinMode.FREE).ownerId("u9").build());

        ArgumentCaptor<CommGroup> captor = ArgumentCaptor.forClass(CommGroup.class);
        verify(groupRepository).insert(captor.capture());
        assertEquals("u9", captor.getValue().getOwnerId());
        assertEquals("阿耀", view.getOwnerName());
    }

    @Test
    @DisplayName("运营端群组列表：回填群主昵称（CIAM 不可用时保持空）")
    void 运营端群组列表回填群主昵称() {
        when(groupRepository.search(any())).thenReturn(CommPage.<CommGroup>builder()
                .items(List.of(group("g1", "星舰 7 车友群", GroupType.CAR_FRIEND, GroupJoinMode.REVIEW)))
                .total(1).page(0).size(10).build());
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(
                CommVehicleSeries.builder().seriesId("CL_1").name("星舰 7").build()));
        when(authorResolver.resolve(List.of("owner"))).thenReturn(Map.of("owner", CommUserRef.builder()
                .userId("owner").nickname(" 阿耀 ").build()));

        CommPageView<CommGroupView> page = groupAppService.mptList(null, null, null, 0, 10);

        CommGroupView view = page.getItems().get(0);
        assertEquals("owner", view.getOwnerId());
        assertEquals("阿耀", view.getOwnerName());
    }

    @Test
    @DisplayName("群组列表：正常状态、排除私密群、装配关系与车系展示名（物理分页）")
    void 群组列表() {
        CommGroup group = group("g1", "星舰 7 车友群", GroupType.CAR_FRIEND, GroupJoinMode.REVIEW);
        when(groupRepository.search(any())).thenReturn(CommPage.<CommGroup>builder()
                .items(List.of(group)).total(1).page(0).size(10).build());
        when(vehicleSeriesGateway.findSeries("CL_1")).thenReturn(Optional.of(
                CommVehicleSeries.builder().seriesId("CL_1").name("星舰 7").build()));
        when(memberRepository.findByUserAndGroupIds("u1", List.of("g1"))).thenReturn(List.of());
        when(joinRequestRepository.findPendingByUserAndGroupIds("u1", List.of("g1")))
                .thenReturn(List.of(CommGroupJoinRequest.builder().requestId("r1").groupId("g1")
                        .userId("u1").status(GroupJoinRequestStatus.PENDING).build()));

        CommPageView<CommGroupView> page = groupAppService.list("u1", "CAR_FRIEND", null, 0, 10);

        ArgumentCaptor<CommGroupQuery> query = ArgumentCaptor.forClass(CommGroupQuery.class);
        verify(groupRepository).search(query.capture());
        assertEquals(GroupStatus.NORMAL, query.getValue().getStatus());
        assertEquals(GroupType.CAR_FRIEND, query.getValue().getGroupType());
        assertFalse(query.getValue().isIncludePrivate());
        assertEquals(1, page.getTotal());
        CommGroupView view = page.getItems().get(0);
        assertEquals("PENDING", view.getRelation());
        assertEquals("r1", view.getPendingRequestId());
        assertEquals("星舰 7", view.getVehicleSeriesName());
    }

    @Test
    @DisplayName("群组详情：已解散按不存在处理")
    void 已解散群组不可见() {
        when(groupRepository.findByGroupId("g1")).thenReturn(Optional.of(group("g1", "已解散",
                GroupType.INTEREST, GroupJoinMode.FREE).toBuilder().status(GroupStatus.DISBANDED).build()));
        CommException exception = assertThrows(CommException.class,
                () -> groupAppService.detail("u1", "g1"));
        assertEquals(CommErrorCode.COMM_GROUP_NOT_FOUND.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("群内信息流：匿名/非成员可读（MKT-COMM-DSN-CR-005 只读放开）")
    void 非成员可读群内信息流() {
        when(groupRepository.findByGroupId("g1")).thenReturn(Optional.of(
                group("g1", "群", GroupType.INTEREST, GroupJoinMode.FREE)));
        when(memberRepository.findByGroupAndUser("g1", "u2")).thenReturn(Optional.empty());
        when(postRepository.search(any())).thenReturn(CommPage.<CommPost>builder()
                .items(List.of(CommPost.builder().postId("cp_1").groupId("g1")
                        .status(PostStatus.PUBLISHED).build()))
                .total(1).page(0).size(10).build());
        when(postAppService.toViews(anyList(), isNull(), anyInt())).thenReturn(List.of());

        CommPageView<?> page = groupAppService.posts("", "g1", 0, 10);

        assertEquals(1, page.getTotal());
        verify(memberRepository, never()).findByGroupAndUser(anyString(), anyString());
    }

    @Test
    @DisplayName("群内信息流：群不存在或已解散返回 104019，不查帖子")
    void 不可见群组不可读信息流() {
        when(groupRepository.findByGroupId("g1")).thenReturn(Optional.of(
                group("g1", "群", GroupType.INTEREST, GroupJoinMode.FREE)
                        .toBuilder().status(GroupStatus.DISBANDED).build()));
        CommException exception = assertThrows(CommException.class,
                () -> groupAppService.posts("", "g1", 0, 10));
        assertEquals(CommErrorCode.COMM_GROUP_NOT_FOUND.getCode(), exception.getErrorCode().getCode());
        verify(postRepository, never()).search(any());
    }

    @Test
    @DisplayName("封群/解封：状态迁移，重复操作幂等")
    void 封群与解封() {
        when(groupRepository.findByGroupId("g1")).thenReturn(Optional.of(
                group("g1", "群", GroupType.INTEREST, GroupJoinMode.FREE)));
        when(groupRepository.updateStatus(eq("g1"), any(), eq(GroupStatus.BANNED), eq("mpt"), eq(NOW)))
                .thenReturn(1);
        groupAppService.ban("g1", "mpt");
        verify(groupRepository).updateStatus(eq("g1"), any(), eq(GroupStatus.BANNED), eq("mpt"), eq(NOW));

        when(groupRepository.findByGroupId("g1")).thenReturn(Optional.of(
                group("g1", "群", GroupType.INTEREST, GroupJoinMode.FREE).toBuilder()
                        .status(GroupStatus.BANNED).build()));
        groupAppService.ban("g1", "mpt");
        verify(groupRepository).updateStatus(eq("g1"), any(), eq(GroupStatus.BANNED), eq("mpt"), eq(NOW));
    }

    @Test
    @DisplayName("强制解散：解除全部成员关系并通知")
    void 强制解散() {
        when(groupRepository.findByGroupId("g1")).thenReturn(Optional.of(
                group("g1", "群", GroupType.INTEREST, GroupJoinMode.FREE)));
        when(memberRepository.findActiveUserIds("g1")).thenReturn(List.of("u1", "u2"));
        when(memberRepository.releaseAll(eq("g1"), eq(GroupMemberStatus.REMOVED), eq("mpt"), eq(NOW)))
                .thenReturn(2);
        when(groupRepository.updateStatus(eq("g1"), any(), eq(GroupStatus.DISBANDED), eq("mpt"), eq(NOW)))
                .thenReturn(1);

        groupAppService.forceDisband("g1", "mpt");

        verify(memberRepository).releaseAll("g1", GroupMemberStatus.REMOVED, "mpt", NOW);
        verify(groupRepository).updateStatus(eq("g1"), any(), eq(GroupStatus.DISBANDED), eq("mpt"), eq(NOW));
        verify(groupRepository).releaseMemberSlot("g1", 1, "mpt", NOW);
        verify(notificationDispatcher).notifyAll(List.of("u1", "u2"), "mpt",
                NotificationType.GROUP_MEMBER_ACTION, "g1", "群组「群」已解散");
    }

    @Test
    @DisplayName("群内置顶：仅群主/管理员，且帖子必须属于该群")
    void 群内置顶权限与归属校验() {
        when(groupRepository.findByGroupId("g1")).thenReturn(Optional.of(
                group("g1", "群", GroupType.INTEREST, GroupJoinMode.FREE)));
        when(memberRepository.findByGroupAndUser("g1", "u1"))
                .thenReturn(Optional.of(member("m1", "g1", "u1", GroupMemberRole.MEMBER)));
        CommException denied = assertThrows(CommException.class,
                () -> groupAppService.pin("u1", "g1", "cp_1", true));
        assertEquals(CommErrorCode.COMM_GROUP_PERMISSION_DENIED.getCode(), denied.getErrorCode().getCode());

        when(memberRepository.findByGroupAndUser("g1", "u2"))
                .thenReturn(Optional.of(member("m2", "g1", "u2", GroupMemberRole.ADMIN)));
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(CommPost.builder()
                .postId("cp_1").userId("u1").groupId("g2").status(PostStatus.PUBLISHED).build()));
        CommException notFound = assertThrows(CommException.class,
                () -> groupAppService.pin("u2", "g1", "cp_1", true));
        assertEquals(CommErrorCode.COMM_POST_NOT_FOUND.getCode(), notFound.getErrorCode().getCode());

        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(CommPost.builder()
                .postId("cp_1").userId("u1").groupId("g1").status(PostStatus.PUBLISHED).build()));
        when(postRepository.updateGroupPinned("cp_1", "g1", true, "u2", NOW)).thenReturn(1);
        groupAppService.pin("u2", "g1", "cp_1", true);
        verify(postRepository).updateGroupPinned("cp_1", "g1", true, "u2", NOW);
        assertTrue(true);
    }

    private CommGroup group(String groupId, String name, GroupType type, GroupJoinMode mode) {
        return CommGroup.builder()
                .groupId(groupId)
                .name(name)
                .groupType(type)
                .vehicleSeriesId(type == GroupType.CAR_FRIEND ? "CL_1" : null)
                .joinMode(mode)
                .memberLimit(500)
                .memberCount(1)
                .ownerId("owner")
                .status(GroupStatus.NORMAL)
                .createTime(NOW)
                .modifyTime(NOW)
                .build();
    }

    private CommGroupMember member(String memberId, String groupId, String userId, GroupMemberRole role) {
        return CommGroupMember.builder()
                .memberId(memberId)
                .groupId(groupId)
                .userId(userId)
                .role(role)
                .status(GroupMemberStatus.NORMAL)
                .joinedAt(NOW)
                .build();
    }
}
