package com.live.main.user.service.Interface;

import com.live.main.channel.database.dto.ChannelDto;
import com.live.main.channel.database.dto.PostDto;
import com.live.main.user.database.dto.UserDto;
import org.springframework.data.domain.Page;

/**관리자 기능 2026-01-13 */
public interface ManagerServiceInterface {

  /**회원 목록 가져오기*/
  public Page<UserDto> GetUserList(int page, int size, String type, String keyword);

  /**회원 강제 탈퇴 처리(채널·영상·게시글 등 연관 데이터 포함) */
  public boolean ForceDeleteUser(Long userId);

  /**채널 강제 삭제(영상·커버·게시글·구독 정보 포함)*/
  public boolean ForceDeleteChannel(Long channelId);

  /**게시글 강제 삭제*/
  public boolean ForceDeletePost(Long postId);

  /**게시글 목록 가져오기*/
  public Page<PostDto> GetPostList(int page, int size, String type, String keyword);

  /**채널 목록 가져오기*/
  public Page<ChannelDto> GetChannelList(int page, int size, String type, String keyword);

  /**신고된 컨텐츠 검토 및 처리 */
  public boolean ReviewReportedContent(Long contentId, String contentType, String action);

  /**관리자 메시지 전송*/
  public void SendManagerMessage(String title, String content, String publisher, String targetId);
}
