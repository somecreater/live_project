package com.live.main.video.service.Interface;

import com.live.main.video.database.dto.Query.VideoDetailResponse;
import com.live.main.video.database.dto.Query.VideoSummaryResponse;
import com.live.main.video.database.dto.VideoListRequest;
import com.live.main.video.database.dto.VideoSortType;
import com.live.main.video.database.entity.VideoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 동영상 조회 기능(2026-11-29)
 * 업로드(VideoUploadService), 검증·재생(VideoMediaService)과 분리된 읽기 전용 서비스
 */
public interface VideoQueryServiceInterface {

    /**동영상 상세 정보 조회(공개 영상은 누구나, 비공개·처리 중 영상은 채널 소유자만)*/
    public VideoDetailResponse getVideoDetail(Long videoId, String userLoginId);

    /**전체 공개 동영상 목록 조회(재생 가능한 PUBLIC 영상만, 채널명·제목 키워드 필터 선택)*/
    public Page<VideoSummaryResponse> getPublicVideoList(VideoListRequest request, VideoSortType sortType);

    /**특정 채널의 동영상 목록 조회(소유자는 비공개·처리 중 영상 포함, 그 외는 공개 영상만)*/
    public Page<VideoSummaryResponse> getChannelVideoList(String channelName, VideoListRequest request, VideoSortType sortType, String userLoginId);


    //내부 처리
    /**영상 ID로 조회하고 삭제된 영상은 존재하지 않는 것으로 처리*/
    public VideoEntity findActiveVideo(Long videoId);

    /**로그인 사용자가 영상이 속한 채널의 소유자인지 확인(예외 없이 true/false 반환)*/
    public boolean isVideoOwner(VideoEntity video, String userLoginId);

    /**페이지 번호, 크기, 정렬 기준으로 Pageable 생성*/
    public Pageable createPageable(VideoListRequest request, VideoSortType sortType);

    /**검색 키워드 정규화(공백 제거, 빈 문자열은 null 처리)*/
    public String normalizeKeyword(String keyword);
}
