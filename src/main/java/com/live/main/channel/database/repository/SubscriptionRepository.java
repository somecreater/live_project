package com.live.main.channel.database.repository;

import com.live.main.channel.database.entity.SubscriptionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository extends JpaRepository<SubscriptionEntity, Long> {

    Page<SubscriptionEntity> findByChannelName(String channel_name, Pageable pageable);

    List<SubscriptionEntity> findByChannelName(String channel_name);

    Page<SubscriptionEntity> findByUserLoginId(String user_login_id, Pageable pageable);

    Page<SubscriptionEntity> findByUserLoginIdAndChannelNameContaining(String user_login_id, String channel_name, Pageable pageable);

    Page<SubscriptionEntity> findByChannelNameAndUserLoginIdLike(String channel_name, String user_login_id, Pageable pageable);

    long deleteByUserLoginIdAndChannelName(String user_login_id, String channel_name);

    long deleteByUserLoginId(String user_login_id);

    long deleteByChannelName(String channel_name);

    boolean existsByUserLoginIdAndChannelName(String user_login_id, String channel_name);

    Optional<SubscriptionEntity> findByUserLoginIdAndChannelName(String userLoginId, String channelName);

    /**채널 이름 변경 시 구독 정보의 채널 이름도 함께 변경(구독은 채널을 이름 문자열로 참조)*/
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update SubscriptionEntity s set s.channelName = :newName where s.channelName = :oldName")
    int updateChannelName(@Param("oldName") String oldName, @Param("newName") String newName);
}
