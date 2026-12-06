package com.live.main.video.controller;

import com.live.main.common.database.dto.ErrorCode;
import com.live.main.common.exception.CustomException;
import com.live.main.user.database.dto.CustomUserDetails;
import com.live.main.video.database.dto.*;
import com.live.main.video.database.dto.Query.VideoDetailResponse;
import com.live.main.video.database.dto.Query.VideoPageResponse;
import com.live.main.video.database.dto.Query.VideoSummaryResponse;
import com.live.main.video.database.dto.Upload.MultipartUploadResponse;
import com.live.main.video.database.dto.Upload.SingleUploadResponse;
import com.live.main.video.service.Interface.VideoManageServiceInterface;
import com.live.main.video.service.Interface.VideoMediaServiceInterface;
import com.live.main.video.service.Interface.VideoQueryServiceInterface;
import com.live.main.video.service.Interface.VideoUploadServiceInterface;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v2/video")
@RequiredArgsConstructor
@Slf4j
public class VideoRefactoringController {

    private final VideoUploadServiceInterface videoUploadService;
    private final VideoMediaServiceInterface videoMediaService;
    private final VideoQueryServiceInterface videoQueryService;
    private final VideoManageServiceInterface videoManageService;

    @PostMapping("/single")
    /**
     * 단일 PUT 방식 영상 업로드를 시작하고 Presigned URL을 반환한다.
     */
    public ResponseEntity<SingleUploadResponse> createSingleUpload(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam String channelName,
            @RequestParam String userLoginId,
            @Valid @RequestBody VideoDto request
    ) {
        log.info("[POST] /api/v2/video/single - {}", channelName);
        if(principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        return ResponseEntity.ok(
                videoUploadService.createSingleUploadUrl(
                        channelName,
                        userLoginId,
                        request
                )
        );
    }

    @PostMapping("/multipart")
    /**
     * 대용량 영상용 Multipart Upload 세션을 생성한다.
     */
    public ResponseEntity<MultipartUploadResponse> createMultipart(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam String channelName,
            @RequestParam String userLoginId,
            @Valid @RequestBody VideoDto request
    ) {
        log.info("[POST] /api/v2/video/multipart - {}", channelName);
        if(principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        return ResponseEntity.ok(
                videoUploadService.createMultipartUpload(
                        channelName,
                        userLoginId,
                        request
                )
        );
    }


    @PostMapping("/multipart/parts")
    /**
     * 요청한 Multipart Part 번호별 업로드 URL을 발급한다.
     */
    public ResponseEntity<List<PartPresignedUrlResponse>> createPartUrls(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam String userLoginId,
            @Valid @RequestBody PresignPartsRequest request
    ) {
        log.info("[POST] /api/v2/video/multipart/parts - {} {}", request.getKey(), request.getUploadId());
        if(principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        return ResponseEntity.ok(
                videoUploadService.createPartUrls(
                        request,
                        userLoginId
                )
        );
    }

    @PostMapping("/multipart/complete")
    /**
     * 모든 Part 업로드가 끝난 Multipart Upload를 최종 완료 처리한다.
     */
    public ResponseEntity<Void> completeMultipart(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam String userLoginId,
            @Valid @RequestBody CompleteUploadRequest request
    ) {
        log.info("[POST] /api/v2/video/multipart/complete - {} {}", request.getKey(), request.getUploadId());
        if(principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        videoUploadService.completeMultipartUpload(
                request,
                userLoginId
        );

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/multipart/abort")
    /**
     * 진행 중인 Multipart Upload를 사용자가 명시적으로 취소한다.
     */
    public ResponseEntity<Void> abortMultipart(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam String userLoginId,
            @Valid @RequestBody AbortUploadRequest request
    ) {
        log.info("[POST] /api/v2/video/multipart/abort - {} {}", request.getKey(), request.getUploadId());
        if(principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        videoUploadService.abortMultipartUpload(
                request,
                userLoginId
        );

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{videoId}/validate")
    /**
     * 업로드된 원본 영상의 기본 무결성을 검사하고 트랜스코딩 단계로 넘긴다.
     */
    public ResponseEntity<Void> validateUpload(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long videoId,
            @RequestParam String channelName,
            @RequestParam String userLoginId
    ) {
        log.info("[POST] /api/v2/video/{}/validate - {} {}", videoId, channelName, userLoginId);
        if(principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        videoMediaService.validateUploadedVideo(
                videoId,
                channelName,
                userLoginId
        );

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{videoId}/playback")
    /**
     * 재생 가능한 영상의 Cloudflare CDN HLS 주소를 반환한다.
     */
    public ResponseEntity<VideoPlaybackResponse> getPlayback(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long videoId,
            @RequestParam(required = false) String userLoginId
    ) {
        log.info("[GET] /api/v2/video/{}/playback - {}", videoId, userLoginId);
        // 비공개 영상 권한 검사는 클라이언트가 보낸 값이 아닌 인증된 사용자 ID로만 수행한다.
        // (userLoginId를 임의로 넣어 다른 채널의 비공개 영상 재생 주소를 받는 것을 차단)
        if(userLoginId != null && principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        return ResponseEntity.ok(
                videoMediaService.getPlaybackUrl(
                        videoId,
                        principal.getUserid()
                )
        );
    }


    //조회 기능(2026-11-29)

    @GetMapping("/list")
    /**
     * 전체 공개 동영상 목록을 조회한다.(채널명, 제목 키워드, 정렬 기준 선택)
     */
    public ResponseEntity<VideoPageResponse<VideoSummaryResponse>> getVideoList(
            @Valid @ModelAttribute VideoListRequest request,
            @RequestParam(defaultValue = "LATEST") VideoSortType sort
    ) {
        log.info("[GET] /api/v2/video/list - channel:{} keyword:{} page:{} size:{} sort:{}",
                request.getChannelName(), request.getKeyword(), request.getPage(), request.getSize(), sort);
        return ResponseEntity.ok(
                VideoPageResponse.from(
                        videoQueryService.getPublicVideoList(
                                request,
                                sort
                        )
                )
        );
    }

    @GetMapping("/channel")
    /**
     * 특정 채널의 동영상 목록을 조회한다.
     * 채널 소유자는 비공개·처리 중 영상까지, 그 외 사용자는 공개 영상만 조회된다.
     */
    public ResponseEntity<VideoPageResponse<VideoSummaryResponse>> getChannelVideoList(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam String channelName,
            @RequestParam String userLoginId,
            @Valid @ModelAttribute VideoListRequest request,
            @RequestParam(defaultValue = "LATEST") VideoSortType sort
    ) {
        log.info("[GET] /api/v2/video/channel - {} keyword:{} page:{} size:{} sort:{}",
                channelName, request.getKeyword(), request.getPage(), request.getSize(), sort);
        if(principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        return ResponseEntity.ok(
                VideoPageResponse.from(
                        videoQueryService.getChannelVideoList(
                                channelName,
                                request,
                                sort,
                                userLoginId
                        )
                )
        );
    }

    @GetMapping("/{videoId}")
    /**
     * 동영상 상세 정보를 조회한다.(재생 주소는 /{videoId}/playback 에서 별도 발급)
     */
    public ResponseEntity<VideoDetailResponse> getVideoDetail(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long videoId,
            @RequestParam String userLoginId
    ) {
        log.info("[GET] /api/v2/video/{} - {}", videoId, userLoginId);
        if(principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        return ResponseEntity.ok(
                videoQueryService.getVideoDetail(
                        videoId,
                        userLoginId
                )
        );
    }

    //수정·삭제 기능(2026-12-05)

    @PatchMapping("/{videoId}")
    /**
     * 채널 소유자가 동영상 정보(제목, 설명, 공개 범위, 댓글 허용 여부)를 수정한다.
     */
    public ResponseEntity<VideoDetailResponse> updateVideo(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long videoId,
            @RequestParam String userLoginId,
            @Valid @RequestBody VideoUpdateRequest request
    ) {
        log.info("[PATCH] /api/v2/video/{} - {}", videoId, userLoginId);
        if(principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        return ResponseEntity.ok(
                videoManageService.updateVideo(
                        videoId,
                        userLoginId,
                        request
                )
        );
    }

    @DeleteMapping("/{videoId}")
    /**
     * 채널 소유자가 동영상을 삭제한다.(R2 원본·HLS 파일도 함께 정리)
     */
    public ResponseEntity<Void> deleteVideo(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long videoId,
            @RequestParam String userLoginId
    ) {
        log.info("[DELETE] /api/v2/video/{} - {}", videoId, userLoginId);
        if(principal.getUserid().compareTo(userLoginId) != 0){
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
        videoManageService.deleteVideo(
                videoId,
                userLoginId
        );

        return ResponseEntity.noContent().build();
    }
}
