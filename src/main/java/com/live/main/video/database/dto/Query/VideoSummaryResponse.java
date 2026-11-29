package com.live.main.video.database.dto.Query;

import com.live.main.video.database.entity.ProcessingStatus;
import com.live.main.video.database.entity.VideoEntity;
import com.live.main.video.database.entity.Visibility;

import java.time.LocalDateTime;

/**
 * 동영상 목록 조회 시 한 건의 응답 정보
 * R2 Object Key 등 내부 저장 경로는 노출하지 않는다.
 */
public record VideoSummaryResponse(
        Long videoId,
        String title,
        String thumbnailUrl,
        int durationSeconds,
        int viewCount,
        int likeCount,
        Visibility visibility,
        ProcessingStatus processingStatus,
        Long channelId,
        String channelName,
        LocalDateTime createdAt
) {
    public static VideoSummaryResponse from(VideoEntity video) {
        return new VideoSummaryResponse(
                video.getId(),
                video.getTitle(),
                video.getThumbnail_url(),
                video.getDuration_seconds(),
                video.getView_count(),
                video.getLike(),
                video.getVisibility(),
                video.getProcessingStatus(),
                video.getChannelEntity() != null ? video.getChannelEntity().getId() : null,
                video.getChannelEntity() != null ? video.getChannelEntity().getName() : null,
                video.getCreatedAt()
        );
    }
}
