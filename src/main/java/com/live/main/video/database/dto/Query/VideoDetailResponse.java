package com.live.main.video.database.dto.Query;

import com.live.main.video.database.entity.ProcessingStatus;
import com.live.main.video.database.entity.VideoEntity;
import com.live.main.video.database.entity.Visibility;

import java.time.LocalDateTime;

/**
 * 동영상 상세 조회 응답 정보
 * 재생 주소는 /{videoId}/playback API(VideoMediaService)에서 별도로 발급한다.
 */
public record VideoDetailResponse(
        Long videoId,
        String title,
        String description,
        String thumbnailUrl,
        int durationSeconds,
        int viewCount,
        int likeCount,
        int unlikeCount,
        boolean allowComments,
        Visibility visibility,
        ProcessingStatus processingStatus,
        Long channelId,
        String channelName,
        boolean owner,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static VideoDetailResponse of(VideoEntity video, boolean owner) {
        return new VideoDetailResponse(
                video.getId(),
                video.getTitle(),
                video.getDescription(),
                video.getThumbnail_url(),
                video.getDuration_seconds(),
                video.getView_count(),
                video.getLike(),
                video.getUnlike(),
                video.isAllow_comments(),
                video.getVisibility(),
                video.getProcessingStatus(),
                video.getChannelEntity() != null ? video.getChannelEntity().getId() : null,
                video.getChannelEntity() != null ? video.getChannelEntity().getName() : null,
                owner,
                video.getCreatedAt(),
                video.getUpdatedAt()
        );
    }
}
