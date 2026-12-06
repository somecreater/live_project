package com.live.main.user.service;

import com.live.main.channel.database.dto.ChannelDto;
import com.live.main.channel.service.Interface.ChannelServiceInterface;
import com.live.main.channel.service.Interface.CoverServiceInterface;
import com.live.main.channel.service.Interface.PostServiceInterface;
import com.live.main.profile.service.Interface.ProfileServiceInterface;
import com.live.main.user.database.dto.UserDto;
import com.live.main.user.service.Interface.AccountCleanupServiceInterface;
import com.live.main.user.service.Interface.UserServiceInterface;
import com.live.main.video.service.Interface.VideoManageServiceInterface;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 각 단계는 해당 서비스의 트랜잭션으로 처리된다.
 * 영상 단계가 채널 소유자를 먼저 검증하므로, 다른 사람 채널명으로 요청하면 아무것도 지우지 않고 실패한다.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AccountCleanupService implements AccountCleanupServiceInterface {

  private final ChannelServiceInterface channelService;
  private final CoverServiceInterface coverService;
  private final PostServiceInterface postService;
  private final ProfileServiceInterface profileService;
  private final VideoManageServiceInterface videoManageService;
  private final UserServiceInterface userService;

  @Override
  public boolean deleteChannelWithContents(String channelName, String ownerLoginId) {
    boolean videoDelete = videoManageService.deleteVideosOnChannel(channelName, ownerLoginId);
    boolean coverDelete = coverService.cover_delete_on_channel(channelName);
    boolean postDelete = postService.deletePostOnChannel(channelName);
    boolean subscriptionDelete = channelService.deleteSubscriptionOnChannel(channelName);
    boolean channelDelete = channelService.deleteChannelOnUser(ownerLoginId);

    boolean result = videoDelete && coverDelete && postDelete && subscriptionDelete && channelDelete;
    log.info("채널 연관 데이터 삭제. channel={}, owner={}, result={}", channelName, ownerLoginId, result);
    return result;
  }

  @Override
  public boolean deleteUserWithContents(String userLoginId) {
    //채널은 회원가입과 별도로 만들기 때문에 없는 회원도 있다.
    ChannelDto channelDto = channelService.getChannelInfoUser(userLoginId);
    boolean channelDelete = channelDto == null
        || deleteChannelWithContents(channelDto.getName(), userLoginId);

    boolean profileDelete = profileService.profile_delete_onUser(userLoginId);
    boolean subscriptionDelete = channelService.deleteSubscriptionOnUser(userLoginId);

    UserDto userDto = new UserDto();
    userDto.setLoginId(userLoginId);
    boolean userDelete = userService.DeleteUser(userDto);

    boolean result = channelDelete && profileDelete && subscriptionDelete && userDelete;
    log.info("회원 연관 데이터 삭제. user={}, hasChannel={}, result={}", userLoginId, channelDto != null, result);
    return result;
  }
}
