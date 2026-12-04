package com.live.main.common.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis 서비스 클래스
 * Redis와의 상호작용을 위한 유틸리티 메서드들을 제공
 */
@RequiredArgsConstructor
@Service
public class RedisService {

    private static final DefaultRedisScript<Long> COMPARE_AND_DELETE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);
    private static final DefaultRedisScript<String> GET_AND_DELETE_SCRIPT = new DefaultRedisScript<>(
            "local value = redis.call('get', KEYS[1]); if value then redis.call('del', KEYS[1]); end; return value",
            String.class);

    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisTemplate<String, String> stringRedisTemplate;

    /**
     * 문자열 값 저장
     */
    public void set(String key, String value) {
        stringRedisTemplate.opsForValue().set(key, value);
    }

    /**
     * 문자열 값 저장 (만료 시간 설정)
     */
    public void set(String key, String value, long timeout, TimeUnit unit) {
        stringRedisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    /**
     * 문자열 값 저장 (만약 값이 이미 있으면 그대로 유지)
     */
    public void setIfAbsent(String key, String value, long timeout, TimeUnit unit) {
        stringRedisTemplate.opsForValue().setIfAbsent(key, value, timeout, unit);
    }

    /**
     * 문자열 값 조회
     */
    public String get(String key) {
        return stringRedisTemplate.opsForValue().get(key);
    }

    public String getAndDelete(String key) {
        return stringRedisTemplate.execute(GET_AND_DELETE_SCRIPT, List.of(key));
    }

    public boolean compareAndDelete(String key, String expectedValue) {
        Long deleted = stringRedisTemplate.execute(
                COMPARE_AND_DELETE_SCRIPT, List.of(key), expectedValue);
        return Long.valueOf(1).equals(deleted);
    }

    /**
     * 값 증가(+1)
     */
    public Long increment(String key){
        return stringRedisTemplate.opsForValue().increment(key);
    }

    /**
     * 객체 저장
     */
    public void setObject(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    /**
     * 객체 저장 (만료 시간 설정)
     */
    public void setObject(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }
    /**
     * 문자열 값 저장 (만약 값이 이미 있으면 그대로 유지)
     */
    public void setObjectIfAbsent(String key, Object value, long timeout, TimeUnit unit){
        redisTemplate.opsForValue().setIfAbsent(key, value, timeout, unit);
    }

    /**
     * 객체 조회
     */
    public Object getObject(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * 키 존재 여부 확인
     */
    public boolean hasKey(String key) {
        return redisTemplate.hasKey(key);
    }

    /**
     * 키 삭제
     */
    public boolean delete(String key) {
        return redisTemplate.delete(key);
    }

    /**
     * 여러 키 삭제
     */
    public long delete(List<String> keys) {
        return redisTemplate.delete(keys);
    }

    /**
     * 키 만료 시간 설정
     */
    public boolean expire(String key, long timeout, TimeUnit unit) {
        return redisTemplate.expire(key, timeout, unit);
    }

    /**
     * 키 만료 시간 조회
     */
    public long getExpire(String key, TimeUnit unit) {
        return redisTemplate.getExpire(key, unit);
    }

    /**
     * Hash 저장
     */
    public void hSet(String key, String hashKey, Object value) {
        redisTemplate.opsForHash().put(key, hashKey, value);
    }

    /**
     * Hash 조회
     */
    public Object hGet(String key, String hashKey) {
        return redisTemplate.opsForHash().get(key, hashKey);
    }

    /**
     * Hash 전체 조회
     */
    public Map<Object, Object> hGetAll(String key) {
        return redisTemplate.opsForHash().entries(key);
    }

    /**
     * Hash 삭제
     */
    public long hDelete(String key, Object... hashKeys) {
        return redisTemplate.opsForHash().delete(key, hashKeys);
    }

    /**
     * List 조회
     */
    public List<Object> lGet(String key){
      return redisTemplate.opsForList().range(key, 0, -1);
    }

    /**
     * List 왼쪽 삽입
     */
    public long lPush(String key, Object value) {
        return redisTemplate.opsForList().leftPush(key, value);
    }

    /**
     * List 오른쪽 삽입
     */
    public long rPush(String key, Object value) {
        return redisTemplate.opsForList().rightPush(key, value);
    }

    /**
     * List 왼쪽 팝
     */
    public Object lPop(String key) {
        return redisTemplate.opsForList().leftPop(key);
    }

    /**
     * List 오른쪽 팝
     */
    public Object rPop(String key) {
        return redisTemplate.opsForList().rightPop(key);
    }

    /**
     * List 범위 조회
     */
    public List<Object> lRange(String key, long start, long end) {
        return redisTemplate.opsForList().range(key, start, end);
    }

    /**
     * Set 추가
     */
    public long sAdd(String key, Object... values) {
        return redisTemplate.opsForSet().add(key, values);
    }

    /**
     * Set 조회
     */
    public Set<Object> sMembers(String key) {
        return redisTemplate.opsForSet().members(key);
    }

    /**
     * Set 삭제
     */
    public long sRemove(String key, Object... values) {
        return redisTemplate.opsForSet().remove(key, values);
    }

    /**
     * Set 포함 여부 확인
     */
    public boolean sIsMember(String key, Object value) {
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, value));
    }

    /**
     * ZSet 추가
     */
    public boolean zAdd(String key, Object value, double score) {
        return Boolean.TRUE.equals(redisTemplate.opsForZSet().add(key, value, score));
    }

    /**
     * ZSet 범위 조회
     */
    public Set<Object> zRange(String key, long start, long end) {
        return redisTemplate.opsForZSet().range(key, start, end);
    }

    /**
     * ZSet 점수 조회
     */
    public Double zScore(String key, Object value) {
        return redisTemplate.opsForZSet().score(key, value);
    }

    /**
     * Redis 연결 테스트
     */
    public boolean ping() {
        try {
            String result = stringRedisTemplate.getConnectionFactory()
                    .getConnection()
                    .ping();
            return "PONG".equals(result);
        } catch (Exception e) {
            return false;
        }
    }
} 
