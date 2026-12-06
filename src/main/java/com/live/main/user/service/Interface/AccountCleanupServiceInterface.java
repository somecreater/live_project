package com.live.main.user.service.Interface;

/**
 * 채널 삭제·회원 탈퇴·관리자 강제 삭제에서 공통으로 쓰는 연관 데이터 정리(2026-12-06)
 * FK 순서: 영상 → 커버 → 게시글 → 채널 구독 → 채널 → 프로필 → 회원 구독 → 회원
 */
public interface AccountCleanupServiceInterface {

  /**채널의 영상·커버·게시글·구독 정보와 채널을 삭제(영상 삭제 단계에서 채널 소유자를 검증)*/
  public boolean deleteChannelWithContents(String channelName, String ownerLoginId);

  /**회원의 채널(있을 때만)과 프로필, 구독 정보, 회원 정보를 삭제*/
  public boolean deleteUserWithContents(String userLoginId);
}
