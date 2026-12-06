package com.live.main.video.service.Interface;

import com.live.main.video.database.dto.Query.VideoDetailResponse;
import com.live.main.video.database.dto.VideoUpdateRequest;

import java.util.List;

/**
 * 동영상 수정·삭제 기능(2026-12-05)
 * 업로드(VideoUploadService), 검증·재생(VideoMediaService), 조회(VideoQueryService)와 분리된 관리 서비스
 */
public interface VideoManageServiceInterface {

    /**채널 소유자가 영상의 제목, 설명, 공개 범위, 댓글 허용 여부를 수정*/
    public VideoDetailResponse updateVideo(Long videoId, String userLoginId, VideoUpdateRequest request);

    /**채널 소유자가 영상을 삭제(DB는 DELETED 상태로 변경, R2 원본·HLS 파일과 진행 중인 업로드는 정리)*/
    public void deleteVideo(Long videoId, String userLoginId);

    /**채널 삭제·회원 탈퇴 시 채널 소유자를 확인한 뒤 채널의 모든 영상 레코드와 업로드 세션, R2 파일을 삭제*/
    public boolean deleteVideosOnChannel(String channelName, String userLoginId);

    //내부 처리

    /**원본 Object Key에서 영상 단위 R2 Prefix(원본, 트랜스코딩 결과)를 계산(형식이 다르면 빈 목록)*/
    public List<String> resolveStoragePrefixes(Long videoId, String originalObjectKey);

    /**R2 정리 대상 정보(영상 ID, 원본 Object Key, 취소할 Multipart 업로드 목록)*/
    public record StorageCleanupTarget(
            Long videoId,
            String originalObjectKey,
            List<PendingMultipart> pendingMultiparts
    ) {
    }

    /**취소할 Multipart 업로드(Object Key, Upload ID)*/
    public record PendingMultipart(
            String objectKey,
            String uploadId
    ) {
    }
}
