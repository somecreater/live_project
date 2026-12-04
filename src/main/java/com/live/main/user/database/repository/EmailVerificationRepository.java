package com.live.main.user.database.repository;

import com.live.main.common.service.RedisService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@Repository
public class EmailVerificationRepository {

  private final RedisService redisService;
  private static final String PREFIX="VERIFY_EMAIL:";
  private static final String VERIFIED_PREFIX="CACHE_MAIL:";
  private static final String ACCOUNT_VERIFIED_PREFIX="ACCOUNT_VERIFIED_EMAIL:";
  private static final String LIMIT_PREFIX="LIMIT_VERIFY_EMAIL:";

  @Value("${app.verification-limit}")
  private int LIMIT_EMAIL_NUM;

  public void save(String email, String token){
    redisService.set(PREFIX+email, token, 120, TimeUnit.SECONDS);
  }

  public String get(String email){
    return redisService.get(PREFIX+email);
  }

  public void delete(String email){
      redisService.delete(PREFIX+email);
  }

  public boolean consumeVerificationCode(String email, String token) {
    return email != null && token != null
        && redisService.compareAndDelete(PREFIX + email, token);
  }

  public void markAccountEmailVerified(String email) {
    redisService.set(ACCOUNT_VERIFIED_PREFIX + email, "verified", 10, TimeUnit.MINUTES);
  }

  public boolean consumeAccountEmailVerification(String email) {
    return email != null
        && redisService.getAndDelete(ACCOUNT_VERIFIED_PREFIX + email) != null;
  }

  public void saveMailCache(String email, String LoginId){
    redisService.setIfAbsent(VERIFIED_PREFIX+email,LoginId,7,TimeUnit.DAYS);
  }

  public String getMailCache(String email){
    return redisService.get(VERIFIED_PREFIX+email);
  }

  public void deleteMailCache(String email){
    redisService.delete(VERIFIED_PREFIX+email);
  }

  public int limit_save(String email){
    String countStr= limit_get(email);
    int count= (countStr == null ? 0 : Integer.parseInt(countStr));

    if(count == LIMIT_EMAIL_NUM){
      return Integer.MAX_VALUE;
    }

    Long newCount=redisService.increment(LIMIT_PREFIX+email);
    if(redisService.getExpire(LIMIT_PREFIX+email, TimeUnit.SECONDS) == -1){
      long ttl_value= Duration.between(LocalDateTime.now(),
        LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.MIDNIGHT)).getSeconds();
      redisService.expire(LIMIT_PREFIX+email,ttl_value,TimeUnit.SECONDS);
    }
    return newCount.intValue();
  }

  public String limit_get(String email){
    return redisService.get(LIMIT_PREFIX+email);
  }

  public void limit_delete(String email){
    redisService.delete(LIMIT_PREFIX+email);
  }
}
