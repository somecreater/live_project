package com.live.main.video.service;

import com.live.main.common.database.dto.ErrorCode;
import com.live.main.common.exception.CustomException;
import com.live.main.video.config.VideoConfigProperties;
import com.live.main.video.database.dto.Query.VideoDetailResponse;
import com.live.main.video.database.dto.VideoUpdateRequest;
import com.live.main.video.database.entity.ProcessingStatus;
import com.live.main.video.database.entity.UploadSessionEntity;
import com.live.main.video.database.entity.UploadSessionStatus;
import com.live.main.video.database.entity.VideoEntity;
import com.live.main.video.database.repository.UploadSessionRepository;
import com.live.main.video.database.repository.VideoRepository;
import com.live.main.video.service.Interface.ChannelAccessValidator;
import com.live.main.video.service.Interface.R2ServiceInterface;
import com.live.main.video.service.Interface.VideoManageServiceInterface;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class VideoManageService implements VideoManageServiceInterface {

    /**아직 끝나지 않은 업로드 세션 상태(영상 삭제 시 R2 Multipart 업로드를 취소해야 함, FAILED는 재시도 가능하므로 포함)*/
    private static final List<UploadSessionStatus> ACTIVE_UPLOAD_STATUSES = List.of(
            UploadSessionStatus.INITIATED,
            UploadSessionStatus.UPLOADING,
            UploadSessionStatus.COMPLETING,
            UploadSessionStatus.FAILED
    );

    private final VideoRepository videoRepository;
    private final UploadSessionRepository uploadSessionRepository;
    private final ChannelAccessValidator accessValidator;
    private final R2ServiceInterface r2Service;
    private final VideoConfigProperties properties;
    private final TransactionTemplate transactionTemplate;

    /**
     * 채널 소유자만 영상 정보를 수정할 수 있다.
     * 처리 중이거나 실패한 영상도 메타데이터는 수정할 수 있다.
     */
    @Override
    public VideoDetailResponse updateVideo(Long videoId, String userLoginId, VideoUpdateRequest request) {
        if (request == null
                || request.getTitle() == null
                || request.getTitle().isBlank()
                || request.getVisibility() == null
                || request.getAllowComments() == null) {
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }

        return transactionTemplate.execute(status -> {
            VideoEntity video = findActiveVideoForOwner(videoId, userLoginId);

            String description = request.getDescription() != null
                    ? request.getDescription().trim()
                    : null;

            video.setTitle(request.getTitle().trim());
            video.setDescription(description == null || description.isEmpty() ? null : description);
            video.setVisibility(request.getVisibility());
            video.setAllow_comments(request.getAllowComments());

            videoRepository.saveAndFlush(video);
            log.info("동영상 정보 수정 완료. videoId={}, visibility={}", videoId, video.getVisibility());

            return VideoDetailResponse.of(video, true);
        });
    }

    /**
     * 영상을 DELETED 상태로 바꿔 조회·재생 대상에서 즉시 제외하고,
     * 커밋 후 진행 중인 Multipart 업로드 취소와 R2 원본·HLS 파일 삭제를 수행한다.
     * 트랜스코딩 중에 삭제된 영상은 인코딩 완료 이벤트 수신 시 결과물을 정리한다(VideoMediaService).
     */
    @Override
    public void deleteVideo(Long videoId, String userLoginId) {
        StorageCleanupTarget target = transactionTemplate.execute(status -> {
            VideoEntity video = findActiveVideoForOwner(videoId, userLoginId);

            List<PendingMultipart> pendingMultiparts = abortActiveSessions(video.getId());

            video.setProcessingStatus(ProcessingStatus.DELETED);
            videoRepository.saveAndFlush(video);

            return new StorageCleanupTarget(
                    video.getId(),
                    video.getOriginalObjectKey(),
                    pendingMultiparts
            );
        });

        log.info("동영상 삭제 처리 완료. videoId={}", videoId);
        cleanupStorage(target);
    }

    /**
     * 채널의 영상은 channel_id FK로 채널을 참조하므로 채널 삭제 전에 레코드를 먼저 지운다.
     * DB 삭제가 실패하면 예외를 던져 채널 삭제가 진행되지 않도록 하고,
     * R2 파일 정리 실패는 로그만 남긴다(레코드가 없는 파일은 재생 경로가 없음).
     * 채널명이 요청 본문에서 오므로 채널 소유자 검증을 이 메서드 안에서 수행한다.
     */
    @Override
    public boolean deleteVideosOnChannel(String channelName, String userLoginId) {
        if (channelName == null || channelName.isBlank()) {
            return true;
        }

        // 요청 본문의 채널명으로 다른 사람 채널의 영상을 지우지 못하도록 소유자를 먼저 확인한다.
        accessValidator.validateChannelOwner(channelName, userLoginId);

        List<StorageCleanupTarget> targets = transactionTemplate.execute(status -> {
            List<VideoEntity> videos = videoRepository.findAllByChannelName(channelName);
            if (videos.isEmpty()) {
                return List.of();
            }

            List<StorageCleanupTarget> result = new ArrayList<>();
            List<Long> videoIds = new ArrayList<>();

            for (VideoEntity video : videos) {
                result.add(new StorageCleanupTarget(
                        video.getId(),
                        video.getOriginalObjectKey(),
                        findActiveMultiparts(video.getId())
                ));
                videoIds.add(video.getId());
            }

            uploadSessionRepository.deleteByVideoIdIn(videoIds);
            videoRepository.deleteAllByIdInBatch(videoIds);

            return result;
        });

        if (targets == null) {
            throw new CustomException(ErrorCode.SERVER_ERROR);
        }

        log.info("채널 동영상 레코드 삭제 완료. channel={}, count={}", channelName, targets.size());
        targets.forEach(this::cleanupStorage);
        return true;
    }

    /**
     * 원본 Key 형식: {originalPrefix}channels/{channelName}/videos/{videoId}/{fileName}
     * 트랜스코딩 결과도 같은 하위 경로를 {transcodingPrefix} 아래에 사용한다.
     * 형식이 맞지 않으면 다른 영상 파일을 지우지 않도록 빈 목록을 반환한다.
     */
    @Override
    public List<String> resolveStoragePrefixes(Long videoId, String originalObjectKey) {
        String originalPrefix = properties.normalizedOriginalPrefix();

        if (videoId == null
                || originalObjectKey == null
                || !originalObjectKey.startsWith(originalPrefix)) {
            return List.of();
        }

        String[] parts = originalObjectKey
                .substring(originalPrefix.length())
                .split("/", -1);

        if (parts.length != 5
                || !parts[0].equals("channels")
                || parts[1].isBlank()
                || !parts[2].equals("videos")
                || !parts[3].equals(String.valueOf(videoId))
                || parts[4].isBlank()) {
            return List.of();
        }

        String videoPath = "channels/" + parts[1] + "/videos/" + videoId + "/";

        return List.of(
                originalPrefix + videoPath,
                properties.normalizedTranscodingPrefix() + videoPath
        );
    }

    /**삭제되지 않은 영상을 조회하고 채널 소유자인지 확인한다.*/
    private VideoEntity findActiveVideoForOwner(Long videoId, String userLoginId) {
        if (videoId == null || videoId <= 0) {
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }

        VideoEntity video = videoRepository
                .findWithChannelById(videoId)
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));

        if (video.getProcessingStatus() == ProcessingStatus.DELETED) {
            throw new CustomException(ErrorCode.NOT_FOUND);
        }

        accessValidator.validateVideoOwner(video, userLoginId);
        return video;
    }

    /**진행 중인 업로드 세션을 ABORTED로 바꾸고 R2에서 취소할 Multipart 목록을 반환한다.*/
    private List<PendingMultipart> abortActiveSessions(Long videoId) {
        List<UploadSessionEntity> sessions =
                uploadSessionRepository.findByVideoIdAndStatusIn(videoId, ACTIVE_UPLOAD_STATUSES);

        LocalDateTime now = LocalDateTime.now();
        List<PendingMultipart> pending = new ArrayList<>();

        for (UploadSessionEntity session : sessions) {
            session.setStatus(UploadSessionStatus.ABORTED);
            session.setAbortedAt(now);
            if (session.getUploadId() != null && session.getObjectKey() != null) {
                pending.add(new PendingMultipart(session.getObjectKey(), session.getUploadId()));
            }
        }

        return pending;
    }

    /**레코드를 바로 삭제하는 경우(채널 삭제)에 R2에서 취소할 Multipart 목록만 조회한다.*/
    private List<PendingMultipart> findActiveMultiparts(Long videoId) {
        return uploadSessionRepository
                .findByVideoIdAndStatusIn(videoId, ACTIVE_UPLOAD_STATUSES)
                .stream()
                .filter(session -> session.getUploadId() != null && session.getObjectKey() != null)
                .map(session -> new PendingMultipart(session.getObjectKey(), session.getUploadId()))
                .toList();
    }

    /**R2 정리는 DB 커밋 이후 수행하며, 실패해도 요청 자체는 성공으로 처리하고 로그를 남긴다.*/
    private void cleanupStorage(StorageCleanupTarget target) {
        if (target == null) {
            return;
        }

        for (PendingMultipart multipart : target.pendingMultiparts()) {
            try {
                r2Service.abortMultipartUpload(multipart.objectKey(), multipart.uploadId());
            } catch (Exception exception) {
                log.warn("Multipart 업로드 취소 실패. videoId={}, uploadId={}, reason={}",
                        target.videoId(), multipart.uploadId(), exception.getMessage());
            }
        }

        List<String> prefixes = resolveStoragePrefixes(target.videoId(), target.originalObjectKey());
        if (prefixes.isEmpty()) {
            log.warn("R2 정리 대상 경로를 계산할 수 없습니다. videoId={}, originalObjectKey={}",
                    target.videoId(), target.originalObjectKey());
            return;
        }

        for (String prefix : prefixes) {
            try {
                int deleted = r2Service.deleteObjectsByPrefix(prefix);
                log.info("R2 동영상 파일 삭제. videoId={}, prefix={}, count={}",
                        target.videoId(), prefix, deleted);
            } catch (Exception exception) {
                log.warn("R2 동영상 파일 삭제 실패. videoId={}, prefix={}, reason={}",
                        target.videoId(), prefix, exception.getMessage());
            }
        }
    }
}
