import PropTypes from "prop-types";
import { Badge } from "react-bootstrap";
import { FaLock, FaVideo } from "react-icons/fa";
import { Link } from "react-router-dom";
import {
    formatDuration,
    formatRelativeTime,
    formatViewCount,
    getProcessingStatusInfo,
} from "../service/VideoFormatter";
import "./Video.css";

/**
 * 동영상 목록의 한 건 (VideoSummaryResponse)
 * @param {object} video - 동영상 요약 정보
 * @param {boolean} showChannel - 채널명 표시 여부 (채널 페이지 안에서는 숨김)
 * @param {boolean} showStatus - 비공개·처리 상태 뱃지 표시 여부 (채널 소유자용)
 * @param {boolean} compact - 관련 동영상처럼 가로형 작은 카드로 표시
 */
function VideoCard({ video, showChannel = true, showStatus = false, compact = false }) {
    const statusInfo = getProcessingStatusInfo(video.processingStatus);
    const isReady = video.processingStatus === "READY";

    return (
        <Link
            to={`/video/${video.videoId}`}
            className={`video-card ${compact ? "video-card-compact" : ""}`}
        >
            <div className="video-thumbnail">
                {video.thumbnailUrl ? (
                    <img src={video.thumbnailUrl} alt={video.title} loading="lazy" />
                ) : (
                    <div className="video-thumbnail-empty">
                        <FaVideo />
                    </div>
                )}
                {isReady && video.durationSeconds > 0 && (
                    <span className="video-duration">{formatDuration(video.durationSeconds)}</span>
                )}
            </div>

            <div className="video-card-body">
                <h3 className="video-card-title" title={video.title}>{video.title}</h3>
                {showChannel && video.channelName && (
                    <div className="video-card-channel">{video.channelName}</div>
                )}
                <div className="video-card-meta">
                    조회수 {formatViewCount(video.viewCount)} · {formatRelativeTime(video.createdAt)}
                </div>
                {showStatus && (
                    <div className="video-card-badges">
                        {video.visibility === "PRIVATE" && (
                            <Badge bg="secondary"><FaLock className="me-1" />비공개</Badge>
                        )}
                        {!isReady && <Badge bg={statusInfo.variant}>{statusInfo.label}</Badge>}
                    </div>
                )}
            </div>
        </Link>
    );
}

VideoCard.propTypes = {
    video: PropTypes.shape({
        videoId: PropTypes.number.isRequired,
        title: PropTypes.string,
        thumbnailUrl: PropTypes.string,
        durationSeconds: PropTypes.number,
        viewCount: PropTypes.number,
        likeCount: PropTypes.number,
        visibility: PropTypes.string,
        processingStatus: PropTypes.string,
        channelId: PropTypes.number,
        channelName: PropTypes.string,
        createdAt: PropTypes.oneOfType([PropTypes.string, PropTypes.array]),
    }).isRequired,
    showChannel: PropTypes.bool,
    showStatus: PropTypes.bool,
    compact: PropTypes.bool,
};

export default VideoCard;
