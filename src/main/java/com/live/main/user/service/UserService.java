package com.live.main.user.service;

import com.live.main.common.database.dto.ErrorCode;
import com.live.main.common.exception.CustomException;
import com.live.main.user.database.dto.CustomUserDetails;
import com.live.main.user.database.dto.UserDto;
import com.live.main.user.database.entity.LoginType;
import com.live.main.user.database.entity.UserType;
import com.live.main.user.database.entity.UsersEntity;
import com.live.main.user.database.mapper.UserMapper;
import com.live.main.user.database.repository.EmailVerificationRepository;
import com.live.main.user.database.repository.LoginRepository;
import com.live.main.user.database.repository.UserRepository;
import com.live.main.user.service.Interface.UserServiceInterface;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Optional;

/**추후 여러 기능이 추가됨에 따라 수정될 수도 있음 2025-11-17 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserService implements UserServiceInterface, UserDetailsService {

  private final PasswordEncoder passwordEncoder;
  private final UserRepository userRepository;
  private final LoginRepository loginRepository;
  private final UserMapper userMapper;
  private final EmailVerificationRepository emailVerificationRepository;

  /**사용자 아이디로 사용자 인증 객체 생성 */
  @Transactional(readOnly = true)
  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    Optional<UsersEntity> optionalUsers= userRepository.findByLoginId(username);
    if(optionalUsers.isEmpty()){
      throw new CustomException(ErrorCode.FAILURE_LOGIN);
    }
    return new CustomUserDetails(optionalUsers.get());
  }

  @Transactional
  @Override
  public UserDto RegisterUser(UserDto userDto) {
    UsersEntity users;
    if( userDto == null
      || userDto.getEmail() == null
      || userDto.getLoginId() == null
      || userDto.getNickname() == null
      || userDto.getPassword() == null){
      log.info("회원 등록을 시도하려고 했고 일부 정보가 누락되었습니다");
      throw new CustomException(ErrorCode.SIGN_BAD_REQUEST);
    }
    if(userRepository.existsByLoginIdOrNickname(
        userDto.getLoginId(),
        userDto.getNickname()
    )){
      throw new CustomException(ErrorCode.SIGN_BAD_REQUEST);
    }
    if(userRepository.findByEmail(userDto.getEmail()).isPresent()){
      log.info("회원 등록에 사용된 이메일이 이미 존재하거나, 미인증 상태입니다.");
      throw new CustomException(ErrorCode.SIGN_BAD_REQUEST);
    }
    if (!emailVerificationRepository.consumeAccountEmailVerification(userDto.getEmail())) {
      log.info("회원 등록에 사용된 이메일이 서버에서 인증되지 않았습니다.");
      throw new CustomException(ErrorCode.SIGN_BAD_REQUEST);
    }

    userDto.setCreatedAt(LocalDateTime.now());
    userDto.setUpdatedAt(LocalDateTime.now());
    users=userMapper.toEntity(userDto);
    users.setPassword(passwordEncoder.encode(userDto.getPassword()));
    users.setId(null);
    users.setEmailVerification(true);
    users.setLoginType(LoginType.NORMAL);
    if(users.getUserType() == UserType.MANAGER){
        throw new CustomException(ErrorCode.SIGN_BAD_REQUEST);
    }
    if(users.getUserType() == null){
        users.setUserType(UserType.NORMAL);
    }
    UsersEntity newUser = userRepository.save(users);

    UserDto newUserInfo= userMapper.toDto(newUser);
    newUserInfo.setPassword(null);
    return newUserInfo;
  }

  @Transactional
  @Override
  public UserDto RegisterOAuthUser(UserDto userDto) {
    if(userDto == null
      || userDto.getEmail() == null
      || userDto.getLoginId() == null
      || userDto.getNickname() == null
      || userDto.getLoginType() == null
      || userDto.getLoginType() == LoginType.NORMAL){
      throw new CustomException(ErrorCode.SIGN_BAD_REQUEST);
    }
    if(userRepository.findByEmail(userDto.getEmail()).isPresent()
      || userRepository.existsByLoginIdOrNickname(userDto.getLoginId(), userDto.getLoginId())){
      log.info("소셜 로그인 가입 시 이미 사용 중인 이메일 또는 아이디: {}", userDto.getEmail());
      throw new CustomException(ErrorCode.SIGN_BAD_REQUEST);
    }

    //제공자 닉네임이 겹치면 숫자를 붙여 고유하게 만든다.
    String baseNickname= userDto.getNickname();
    String nickname= baseNickname;
    for(int i=1; userRepository.existsByLoginIdOrNickname(nickname, nickname); i++){
      nickname= baseNickname + "_" + i;
    }

    UsersEntity users=userMapper.toEntity(userDto);
    users.setId(null);
    users.setNickname(nickname);
    users.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
    users.setEmailVerification(true);
    users.setLoginType(userDto.getLoginType());
    users.setUserType(UserType.NORMAL);
    users.setCreatedAt(LocalDateTime.now());
    users.setUpdatedAt(LocalDateTime.now());
    UsersEntity newUser = userRepository.save(users);
    log.info("소셜 로그인 최초 가입. loginId={}, loginType={}", newUser.getLoginId(), newUser.getLoginType());

    UserDto newUserInfo= userMapper.toDto(newUser);
    newUserInfo.setPassword(null);
    return newUserInfo;
  }

  @Transactional(readOnly = true)
  @Override
  public UserDto LoginUser(String id, String pass) {
    UsersEntity loginUser=userRepository.findByLoginId(id).orElse(null);
    if(loginUser == null){
      log.info("{} 에 대한 정보가 없습니다.",id);
      throw new CustomException(ErrorCode.FAILURE_LOGIN);
    }
    if(!passwordEncoder.matches(pass, loginUser.getPassword())){
      log.info("{} 이 로그인을 시도하였고 비밀번호가 틀렸습니다", id);
      int login_try=loginRepository.save(id);

      if(login_try == Integer.MAX_VALUE){
        log.info("{}의 로그인 시도 횟수가 너무 많습니다. 메일 인증으로 비밀번호 초기화 필요합니다.", id);
        throw new CustomException(ErrorCode.LOGIN_LIMIT);
      }
      throw new CustomException(ErrorCode.FAILURE_LOGIN);
    }

    //비밀번호가 맞아도 실패 횟수 제한에 걸린 계정은 로그인할 수 없다(기존에는 항상 통과, 2026-12-06)
    if(loginRepository.isLocked(id)){
      log.info("{}의 로그인 시도 횟수가 너무 많습니다. 메일 인증으로 비밀번호 초기화 필요합니다.", id);
      throw new CustomException(ErrorCode.LOGIN_LIMIT);
    }
    loginRepository.delete(id);
    return userMapper.toDto(loginUser);
  }

  @Transactional(readOnly = true)
  @Override
  public UserDto GetUserInfo(String LoginId) {
    UsersEntity usersEntity = null;
    if(LoginId != null){
      usersEntity = userRepository.findByLoginId(LoginId).orElse(null);
    }

    if(usersEntity == null){
      log.info("{} 아이디에 대한 정보가 없습니다.",LoginId);
      throw new CustomException(ErrorCode.USER_NOT_FOUND);
    }
    return userMapper.toDto(usersEntity);
  }

  public UserDto GetUserInfoByEmail(String email){
    UsersEntity users=userRepository.findByEmail(email).orElse(null);
    if(users == null){
      return null;
    }
    return userMapper.toDto(users);
  }

  @Transactional
  @Override
  public UserDto UpdateUser(String userId, UserDto userDto) {
      try {
          if (userDto == null
                  || userId == null
                  || userDto.getEmail() == null
                  || userDto.getNickname() == null
                  || userDto.getPhone() == null) {
              log.info("회원 정보 수정을 시도하려고 했고 일부 정보가 누락되었습니다");
              throw new CustomException(ErrorCode.USER_BAD_REQUEST);
          }
          UsersEntity users = userRepository.findByLoginId(userId).orElse(null);
          if (users == null) {
              log.info("존재하지 않는 회원입니다.");
              throw new CustomException(ErrorCode.USER_BAD_REQUEST);
          }
          if ((users.getLoginType() == LoginType.GOOGLE ||
                  users.getLoginType() == LoginType.KAKAO)
                  && !users.getEmail().equals(userDto.getEmail())) {
              log.info("Google, Kakao 회원은 이메일 변경이 불가능합니다.");
              throw new CustomException(ErrorCode.USER_BAD_REQUEST);

          }
          if (!users.getEmail().equals(userDto.getEmail())) {
              Optional<UsersEntity> emailOwner = userRepository.findByEmail(userDto.getEmail());
              if (emailOwner.isPresent() && !emailOwner.get().getLoginId().equals(userId)) {
                  throw new CustomException(ErrorCode.USER_BAD_REQUEST);
              }
              if (!emailVerificationRepository.consumeAccountEmailVerification(userDto.getEmail())) {
                  throw new CustomException(ErrorCode.USER_BAD_REQUEST);
              }
              users.setEmail(userDto.getEmail());
              users.setEmailVerification(true);
          }

          users.setNickname(userDto.getNickname());
          users.setPhone(userDto.getPhone());
          users.setUpdatedAt(LocalDateTime.now());
          UsersEntity updateUser = userRepository.save(users);
          UserDto update = userMapper.toDto(updateUser);
          update.setPassword(null);
          return update;
      } catch (CustomException e) {
          throw e;
      } catch (Exception e) {
          log.info("{}님의 정보를 수정하는 과정에서 오류 발생", userId);
          throw new CustomException(ErrorCode.USER_BAD_REQUEST);
      }
  }

  @Transactional
  @Override
  public boolean UpdatePassword(String userId, String oldPass, String newPass) {
    try {
      if (oldPass.compareTo(newPass) == 0) {
        log.info("기존 비밀번호와 새로운 비밀번호가 동일합니다.");
        throw new CustomException(ErrorCode.USER_BAD_REQUEST);
      }
      UsersEntity user = userRepository.findByLoginId(userId).orElse(null);
      if (user == null) {
        log.info("존재하지 않는 회원입니다.");
        throw new CustomException(ErrorCode.USER_BAD_REQUEST);
      }
      //토큰만으로 비밀번호를 바꾸지 못하도록 기존 비밀번호를 확인(2026-12-06)
      if (oldPass == null || !passwordEncoder.matches(oldPass, user.getPassword())) {
        log.info("{} 비밀번호 변경 시 기존 비밀번호가 일치하지 않습니다.", userId);
        throw new CustomException(ErrorCode.USER_BAD_REQUEST, "기존 비밀번호가 일치하지 않습니다.");
      }

      String encode = passwordEncoder.encode(newPass);
      user.setPassword(encode);
      userRepository.save(user);
      loginRepository.delete(userId);

      return true;
    }catch (CustomException e){
      throw e;
    }catch (Exception e){
      e.printStackTrace();
      log.info("비밀번호 변경 중 오류 발생");
      return false;
    }
  }

  @Transactional
  @Override
  public boolean DeleteUser(UserDto userDto) {
    try {
      userRepository.deleteByLoginId(userDto.getLoginId());
      return true;
    } catch (Exception e) {
      e.printStackTrace();
      throw new CustomException(ErrorCode.USER_BAD_REQUEST);
    }
  }
}
