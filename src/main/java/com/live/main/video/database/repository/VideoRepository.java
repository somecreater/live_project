package com.live.main.video.database.repository;

import com.live.main.video.database.entity.ProcessingStatus;
import com.live.main.video.database.entity.VideoEntity;
import com.live.main.video.database.entity.Visibility;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface VideoRepository extends JpaRepository<VideoEntity, Long> {

    /*
    미업로드 상태의 동영상 정보 삭제 기능
    엔티티 구조변경으로, 미사용 상태(2026/9/15 기준)
    @Modifying
    @Transactional
    @Query("DELETE FROM VideoEntity v WHERE v.status = :status AND v.createdAt < :time")
    int deleteOldPendingVideos(@Param("status") Status status, @Param("time") LocalDateTime time);
     */

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
    UPDATE VideoEntity v
       SET v.processingStatus = :nextStatus
     WHERE v.id = :videoId
       AND v.originalObjectKey = :objectKey
       AND v.processingStatus IN :allowedStatuses
    """)
    int updateProcessingStatusIfAllowed(
            @Param("videoId") Long videoId,
            @Param("objectKey") String objectKey,
            @Param("allowedStatuses")
            Collection<ProcessingStatus> allowedStatuses,
            @Param("nextStatus") ProcessingStatus nextStatus
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
    UPDATE VideoEntity v
       SET v.hlsObjectKey = :masterKey,
           v.processingStatus = :ready
     WHERE v.id = :videoId
       AND v.originalObjectKey = :originalKey
       AND v.processingStatus = :transcoding
    """)
    int completeEncodingIfTranscoding(
            @Param("videoId") Long videoId,
            @Param("originalKey") String originalKey,
            @Param("masterKey") String masterKey,
            @Param("transcoding") ProcessingStatus transcoding,
            @Param("ready") ProcessingStatus ready
    );

    //조회 기능(VideoQueryService, 2026-11-29)

    /**채널 정보를 함께 가져오는 단건 조회*/
    @EntityGraph(attributePaths = {"channelEntity"})
    @Query("SELECT v FROM VideoEntity v WHERE v.id = :videoId")
    Optional<VideoEntity> findWithChannelById(@Param("videoId") Long videoId);

    /**공개 범위·처리 상태 기준 목록 조회(채널명, 제목 키워드는 null이면 필터 미적용)*/
    @EntityGraph(attributePaths = {"channelEntity"})
    @Query(
            value = """
            SELECT v FROM VideoEntity v
             WHERE v.visibility = :visibility
               AND v.processingStatus = :processingStatus
               AND (:channelName IS NULL OR v.channelEntity.name = :channelName)
               AND (:keyword IS NULL OR v.title LIKE CONCAT('%', :keyword, '%') ESCAPE '\\')
            """,
            countQuery = """
            SELECT COUNT(v) FROM VideoEntity v
             WHERE v.visibility = :visibility
               AND v.processingStatus = :processingStatus
               AND (:channelName IS NULL OR v.channelEntity.name = :channelName)
               AND (:keyword IS NULL OR v.title LIKE CONCAT('%', :keyword, '%') ESCAPE '\\')
            """
    )
    Page<VideoEntity> searchVideos(
            @Param("visibility") Visibility visibility,
            @Param("processingStatus") ProcessingStatus processingStatus,
            @Param("channelName") String channelName,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    /**채널 소유자용 목록 조회(비공개·처리 중 영상 포함, 제외 상태만 걸러냄)*/
    @EntityGraph(attributePaths = {"channelEntity"})
    @Query(
            value = """
            SELECT v FROM VideoEntity v
             WHERE v.channelEntity.name = :channelName
               AND v.processingStatus <> :excludedStatus
               AND (:keyword IS NULL OR v.title LIKE CONCAT('%', :keyword, '%') ESCAPE '\\')
            """,
            countQuery = """
            SELECT COUNT(v) FROM VideoEntity v
             WHERE v.channelEntity.name = :channelName
               AND v.processingStatus <> :excludedStatus
               AND (:keyword IS NULL OR v.title LIKE CONCAT('%', :keyword, '%') ESCAPE '\\')
            """
    )
    Page<VideoEntity> searchChannelVideosForOwner(
            @Param("channelName") String channelName,
            @Param("excludedStatus") ProcessingStatus excludedStatus,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    //관리 기능(VideoManageService, 2026-12-05)

    /**채널에 속한 모든 영상 조회(삭제 처리된 영상 포함, 채널 삭제 시 정리용)*/
    @Query("SELECT v FROM VideoEntity v WHERE v.channelEntity.name = :channelName")
    List<VideoEntity> findAllByChannelName(@Param("channelName") String channelName);
}
