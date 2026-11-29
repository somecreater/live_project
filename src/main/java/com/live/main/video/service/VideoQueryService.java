package com.live.main.video.service;

import com.live.main.channel.database.repository.ChannelRepository;
import com.live.main.common.database.dto.ErrorCode;
import com.live.main.common.exception.CustomException;
import com.live.main.video.database.dto.Query.VideoDetailResponse;
import com.live.main.video.database.dto.Query.VideoSummaryResponse;
import com.live.main.video.database.dto.VideoListRequest;
import com.live.main.video.database.dto.VideoSortType;
import com.live.main.video.database.entity.ProcessingStatus;
import com.live.main.video.database.entity.VideoEntity;
import com.live.main.video.database.entity.Visibility;
import com.live.main.video.database.repository.VideoRepository;
import com.live.main.video.service.Interface.VideoQueryServiceInterface;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class VideoQueryService implements VideoQueryServiceInterface {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_KEYWORD_LENGTH = 100;

    private final VideoRepository videoRepository;
    private final ChannelRepository channelRepository;

    /**
     * 동영상 상세 정보를 조회한다.
     * 채널 소유자가 아닌 경우 재생 가능한(READY) 공개(PUBLIC) 영상만 조회할 수 있으며,
     * 비공개 영상은 존재 여부를 노출하지 않기 위해 NOT_FOUND로 응답한다.
     */
    @Override
    public VideoDetailResponse getVideoDetail(Long videoId, String userLoginId) {
        VideoEntity video = findActiveVideo(videoId);
        boolean owner = isVideoOwner(video, userLoginId);

        if (!owner) {
            boolean viewable =
                    video.getVisibility() == Visibility.PUBLIC
                            && video.getProcessingStatus() == ProcessingStatus.READY;

            if (!viewable) {
                throw new CustomException(ErrorCode.NOT_FOUND);
            }
        }

        return VideoDetailResponse.of(video, owner);
    }

    /**
     * 전체 공개 동영상 목록을 조회한다.
     * channelName이 있으면 해당 채널, keyword가 있으면 제목에 키워드가 포함된 영상만 조회한다.
     */
    @Override
    public Page<VideoSummaryResponse> getPublicVideoList(VideoListRequest request, VideoSortType sortType) {
        VideoListRequest safeRequest = request != null ? request : new VideoListRequest();
        String channelName = normalizeKeyword(safeRequest.getChannelName());

        return videoRepository
                .searchVideos(
                        Visibility.PUBLIC,
                        ProcessingStatus.READY,
                        channelName,
                        escapeLike(normalizeKeyword(safeRequest.getKeyword())),
                        createPageable(safeRequest, sortType)
                )
                .map(VideoSummaryResponse::from);
    }

    /**
     * 특정 채널의 동영상 목록을 조회한다.
     * 채널 소유자는 비공개·업로드 중·실패 영상까지(삭제 제외) 관리 목적으로 조회하고,
     * 그 외 사용자는 공개된 재생 가능 영상만 조회한다.
     */
    @Override
    public Page<VideoSummaryResponse> getChannelVideoList(
            String channelName,
            VideoListRequest request,
            VideoSortType sortType,
            String userLoginId
    ) {
        String normalizedChannelName = normalizeKeyword(channelName);
        if (normalizedChannelName == null) {
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }

        if (channelRepository.findByName(normalizedChannelName).isEmpty()) {
            throw new CustomException(ErrorCode.NOT_FOUND);
        }

        VideoListRequest safeRequest = request != null ? request : new VideoListRequest();
        String keyword = escapeLike(normalizeKeyword(safeRequest.getKeyword()));
        Pageable pageable = createPageable(safeRequest, sortType);

        boolean owner =
                userLoginId != null
                        && !userLoginId.isBlank()
                        && channelRepository.existsByNameAndUsers_LoginId(
                                normalizedChannelName,
                                userLoginId
                        );

        Page<VideoEntity> videos = owner
                ? videoRepository.searchChannelVideosForOwner(
                        normalizedChannelName,
                        ProcessingStatus.DELETED,
                        keyword,
                        pageable
                )
                : videoRepository.searchVideos(
                        Visibility.PUBLIC,
                        ProcessingStatus.READY,
                        normalizedChannelName,
                        keyword,
                        pageable
                );

        return videos.map(VideoSummaryResponse::from);
    }

    /**
     * 영상 ID로 조회하고, 삭제 처리된 영상은 존재하지 않는 것으로 간주한다.
     */
    @Override
    public VideoEntity findActiveVideo(Long videoId) {
        if (videoId == null || videoId <= 0) {
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }

        VideoEntity video = videoRepository
                .findWithChannelById(videoId)
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));

        if (video.getProcessingStatus() == ProcessingStatus.DELETED) {
            throw new CustomException(ErrorCode.NOT_FOUND);
        }

        return video;
    }

    /**
     * 비로그인 사용자도 조회할 수 있어야 하므로
     * ChannelAccessValidator처럼 예외를 던지지 않고 true/false만 반환한다.
     */
    @Override
    public boolean isVideoOwner(VideoEntity video, String userLoginId) {
        if (userLoginId == null || userLoginId.isBlank()) {
            return false;
        }

        if (video == null
                || video.getChannelEntity() == null
                || video.getChannelEntity().getId() == null) {
            return false;
        }

        return channelRepository.existsByIdAndUsers_LoginId(
                video.getChannelEntity().getId(),
                userLoginId
        );
    }

    /**
     * 정렬 기준과 페이지 정보로 Pageable을 생성한다.
     * 같은 값(조회수 등)이 많을 때 페이지 간 중복·누락이 없도록 id를 보조 정렬로 사용한다.
     */
    @Override
    public Pageable createPageable(VideoListRequest request, VideoSortType sortType) {
        int page = Math.max(request.getPage(), 0);
        // size가 0 이하로 들어오면(기본 생성자 등) 기본값 20 사용
        int size = request.getSize() <= 0
                ? DEFAULT_PAGE_SIZE
                : Math.min(request.getSize(), MAX_PAGE_SIZE);

        VideoSortType type = sortType != null ? sortType : VideoSortType.LATEST;

        Sort sort = switch (type) {
            case LATEST -> Sort.by(Sort.Direction.DESC, "createdAt");
            case OLDEST -> Sort.by(Sort.Direction.ASC, "createdAt");
            case VIEW_COUNT -> Sort.by(Sort.Direction.DESC, "view_count");
            case LIKE_COUNT -> Sort.by(Sort.Direction.DESC, "like");
            case DISLIKE_COUNT -> Sort.by(Sort.Direction.DESC, "unlike");
        };

        Sort.Direction idDirection =
                type == VideoSortType.OLDEST ? Sort.Direction.ASC : Sort.Direction.DESC;

        return PageRequest.of(page, size, sort.and(Sort.by(idDirection, "id")));
    }

    /**
     * 검색어 앞뒤 공백을 제거하고, 빈 문자열은 null(필터 미적용)로 처리한다.
     */
    @Override
    public String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }

        String trimmed = keyword.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        if (trimmed.length() > MAX_KEYWORD_LENGTH) {
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }

        return trimmed;
    }

    /**
     * LIKE 검색 시 사용자가 입력한 %, _ 문자가 와일드카드로 동작하지 않도록 이스케이프한다.
     * (VideoRepository 쿼리의 ESCAPE '\' 와 짝을 이룬다)
     */
    private String escapeLike(String keyword) {
        if (keyword == null) {
            return null;
        }
        return keyword
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
