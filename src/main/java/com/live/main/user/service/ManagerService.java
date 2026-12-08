package com.live.main.user.service;

import com.live.main.channel.database.dto.ChannelDto;
import com.live.main.channel.database.dto.PostDto;
import com.live.main.channel.database.mapper.ChannelMapper;
import com.live.main.channel.database.mapper.PostMapper;
import com.live.main.channel.database.repository.ChannelRepository;
import com.live.main.channel.database.repository.PostRepository;
import com.live.main.common.database.dto.ManagerMessageEvent;
import com.live.main.user.database.dto.UserDto;
import com.live.main.user.database.entity.UserType;
import com.live.main.user.database.entity.UsersEntity;
import com.live.main.user.database.mapper.UserMapper;
import com.live.main.user.database.repository.UserRepository;
import com.live.main.channel.service.Interface.ChannelServiceInterface;
import com.live.main.channel.service.Interface.PostServiceInterface;
import com.live.main.common.database.dto.ErrorCode;
import com.live.main.common.exception.CustomException;
import com.live.main.user.jwt.JwtService;
import com.live.main.user.service.Interface.AccountCleanupServiceInterface;
import com.live.main.user.service.Interface.ManagerServiceInterface;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;


@Service
@RequiredArgsConstructor
@Slf4j
public class ManagerService implements ManagerServiceInterface {

  private final UserRepository userRepository;
  private final PostRepository postRepository;
  private final ChannelRepository channelRepository;
  private final UserMapper userMapper;
  private final PostMapper postMapper;
  private final ChannelMapper channelMapper;

  private final ApplicationEventPublisher publisher;
  private final AccountCleanupServiceInterface accountCleanupService;
  private final ChannelServiceInterface channelService;
  private final PostServiceInterface postService;
  private final JwtService jwtService;

  @Transactional(readOnly = true)
  @Override
  public Page<UserDto> GetUserList(int page, int size, String type, String keyword) {
    PageRequest pageRequest= PageRequest.of(page,size, Sort.by(Sort.Direction.DESC,"createdAt"));
    Page<UserDto> userList= null;
    switch (type){
      case "all":
        userList= userRepository.findAll(pageRequest).map(userMapper::toDto);
        break;
      case "loginId":
        userList = userRepository.findByLoginIdContains(keyword, pageRequest).map(userMapper::toDto);
        break;
      case "nickname":
        userList = userRepository.findByNicknameContains(keyword, pageRequest).map(userMapper::toDto);
        break;
      case "email":
        userList = userRepository.findByEmailContains(keyword, pageRequest).map(userMapper::toDto);
        break;
      default:
        log.info("관리자 회원 목록 조회 시도 중 잘못된 검색 유형: {}", type);
    }

    return userList;
  }

  /**
   * 회원 강제 탈퇴(기존에는 분기만 있고 아무것도 삭제하지 않은 채 성공을 반환, 2026-12-06)
   * 영상 → 커버 → 게시글 → 구독 → 채널 → 프로필 → 회원 구독 → 회원 순서로 삭제하고 로그인 토큰을 폐기한다.
   */
  @Override
  public boolean ForceDeleteUser(Long userId) {
    UsersEntity user= userId == null ? null : userRepository.findById(userId).orElse(null);
    if(user==null) {
      log.info("관리자에 의한 회원 강제 탈퇴 시도 중 존재하지 않는 회원: {}", userId);
      throw new CustomException(ErrorCode.USER_NOT_FOUND);
    }
    if(user.getUserType() == UserType.MANAGER){
      throw new CustomException(ErrorCode.ACCESS_DENIED, "관리자 계정은 강제 탈퇴할 수 없습니다.");
    }

    String loginId= user.getLoginId();
    boolean result= accountCleanupService.deleteUserWithContents(loginId);
    jwtService.deleteRefreshToken(loginId);
    log.info("관리자에 의한 회원 강제 탈퇴. userId={}, loginId={}, result={}", userId, loginId, result);
    return result;
  }

  /**채널 강제 삭제(영상·커버·게시글·구독 정보 포함)*/
  @Override
  public boolean ForceDeleteChannel(Long channelId) {
    ChannelDto channel= channelId == null ? null : channelService.getChannelInfo(channelId);
    if(channel == null){
      throw new CustomException(ErrorCode.NOT_FOUND);
    }
    boolean result= accountCleanupService.deleteChannelWithContents(channel.getName(), channel.getUser_login_id());
    log.info("관리자에 의한 채널 강제 삭제. channelId={}, name={}, result={}", channelId, channel.getName(), result);
    return result;
  }

  /**게시글 강제 삭제*/
  @Override
  public boolean ForceDeletePost(Long postId) {
    return postService.forceDeletePost(postId);
  }

  @Transactional(readOnly = true)
  @Override
  public Page<PostDto> GetPostList(int page, int size, String type, String keyword){
    PageRequest pageRequest= PageRequest.of(page,size, Sort.by(Sort.Direction.DESC,"createdAt"));
    Page<PostDto> postList= null;
    switch (type){
      case "all":
        postList= postRepository.findAll(pageRequest).map(postMapper::toDto);
        break;
      case "title":
        postList = postRepository.findByTitleContains(keyword, pageRequest).map(postMapper::toDto);
        break;
      case "content":
        postList = postRepository.findByContentContains(keyword, pageRequest).map(postMapper::toDto);
        break;
      case "channel_name":
        postList = postRepository.findByChannelEntity_NameContains(keyword, pageRequest).map(postMapper::toDto);
        break;
      default:
        log.info("관리자 게시글 목록 조회 시도 중 잘못된 검색 유형: {}", type);
    }
    return postList;
  }

  @Transactional(readOnly = true)
  @Override
  public Page<ChannelDto> GetChannelList(int page, int size, String type, String keyword){
    PageRequest pageRequest= PageRequest.of(page,size, Sort.by(Sort.Direction.DESC,"createdAt"));
    Page<ChannelDto> channelList= null;
    switch(type){
      case "all":
        channelList= channelRepository.findAll(pageRequest).map(channelMapper::toDto);
        break;
      case "name":
        channelList = channelRepository.findByNameContains(keyword, pageRequest).map(channelMapper::toDto);
        break;
      case "user_login_id":
        channelList = channelRepository.findByUsers_LoginIdContains(keyword, pageRequest).map(channelMapper::toDto);
        break;
      default:
        log.info("관리자 채널 목록 조회 시도 중 잘못된 검색 유형: {}", type);
    }
    return channelList;
  }

  @Override
  public boolean ReviewReportedContent(Long contentId, String contentType, String action) {

    return false;
  }

  @Override
  public void SendManagerMessage(String title, String content, String sender, String targetId){
    if(title.isBlank() || content.isBlank() || sender.isBlank() || targetId.isBlank()){
      log.info("관리자 메시지 전송 시도 중 잘못된 입력 - title: {}, content: {}, sender: {}, targetId: {}",
        title, content, sender, targetId);
      return;
    }
    ManagerMessageEvent managerMessageEvent=new ManagerMessageEvent(
      null, title, content, sender, targetId, false, LocalDateTime.now());
    publisher.publishEvent(managerMessageEvent);
  }
}
