import { useEffect, useState } from "react";
import { Alert, Badge, Col, Container, Row, Spinner } from "react-bootstrap";
import { FaLock, FaThumbsDown, FaThumbsUp } from "react-icons/fa";
import { Link, useParams } from "react-router-dom";
import ApiService from "../../common/api/ApiService";
import { userStateStore } from "../../common/context/userStateStore";
import VideoPlayer from "../component/VideoPlayer";
import RelateVideoList from "../component/RelateVideoList";
import CommentSection from "../component/CommentSection";
import {
    formatFullDate,
    formatViewCount,
    getProcessingStatusInfo,
} from "../service/VideoFormatter";
import "../component/Video.css";

/**
 * 동영상 상세 페이지
 * 상세 정보는 /api/v2/video/{videoId}, 재생 주소는 /api/v2/video/{videoId}/playback 에서 따로 받는다.
 * 비공개·처리 중 영상은 채널 소유자만 조회할 수 있다(그 외에는 백엔드가 NOT_FOUND 응답).
 */
function VideoDetailPage() {
    const { videoId } = useParams();
    const user = userStateStore((state) => state.user);
    const loginId = user?.loginId || localStorage.getItem("loginId");

    const [video, setVideo] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    useEffect(() => {
        let cancelled = false;

        const fetchDetail = async () => {
            if (!loginId) {
                setError("로그인 후 동영상을 볼 수 있습니다.");
                setLoading(false);
                return;
            }
            if (!/^\d+$/.test(videoId || "")) {
                setError("잘못된 동영상 주소입니다.");
                setLoading(false);
                return;
            }

            setLoading(true);
            setError(null);
            try {
                const response = await ApiService.video.getVideoDetail(videoId, { userLoginId: loginId });
                if (!cancelled) setVideo(response.data);
            } catch (err) {
                if (cancelled) return;
                console.error("동영상 상세 정보 로딩 실패:", err);
                setVideo(null);
                setError(err.message || "동영상 정보를 불러오는데 실패했습니다.");
            } finally {
                if (!cancelled) setLoading(false);
            }
        };

        fetchDetail();
        return () => {
            cancelled = true;
        };
    }, [videoId, loginId]);

    if (loading) {
        return (
            <Container className="d-flex justify-content-center align-items-center" style={{ minHeight: "50vh" }}>
                <Spinner animation="border" role="status">
                    <span className="visually-hidden">Loading...</span>
                </Spinner>
            </Container>
        );
    }

    if (error || !video) {
        return (
            <Container className="mt-4">
                <Alert variant="danger">{error || "동영상 정보를 찾을 수 없습니다."}</Alert>
            </Container>
        );
    }

    const isReady = video.processingStatus === "READY";
    const statusInfo = getProcessingStatusInfo(video.processingStatus);

    return (
        <Container fluid className="video-detail-page py-3">
            <Row className="g-4">
                <Col lg={8}>
                    {isReady ? (
                        <VideoPlayer
                            videoId={video.videoId}
                            userLoginId={loginId}
                            poster={video.thumbnailUrl}
                        />
                    ) : (
                        <div className="video-player">
                            <div className="video-player-overlay">
                                <span>
                                    아직 재생할 수 없는 동영상입니다. (현재 상태: {statusInfo.label})
                                </span>
                            </div>
                        </div>
                    )}

                    <h1 className="video-detail-title mt-3">{video.title}</h1>

                    <div className="video-detail-meta">
                        <div className="d-flex align-items-center gap-2 flex-wrap">
                            {video.channelId ? (
                                <Link to={`/channel/${video.channelId}`} className="video-detail-channel">
                                    {video.channelName}
                                </Link>
                            ) : (
                                <span className="video-detail-channel">{video.channelName}</span>
                            )}
                            {video.owner && video.visibility === "PRIVATE" && (
                                <Badge bg="secondary"><FaLock className="me-1" />비공개</Badge>
                            )}
                            {video.owner && !isReady && (
                                <Badge bg={statusInfo.variant}>{statusInfo.label}</Badge>
                            )}
                        </div>
                        <div className="d-flex align-items-center gap-3 text-secondary">
                            <span><FaThumbsUp className="me-1" />{video.likeCount.toLocaleString()}</span>
                            <span><FaThumbsDown className="me-1" />{video.unlikeCount.toLocaleString()}</span>
                        </div>
                    </div>

                    <div className="video-detail-description">
                        <div className="fw-semibold mb-2">
                            조회수 {formatViewCount(video.viewCount)} · {formatFullDate(video.createdAt)}
                        </div>
                        <p className="mb-0">{video.description || "설명이 없습니다."}</p>
                    </div>

                    <div className="mt-4">
                        {video.allowComments ? (
                            <CommentSection />
                        ) : (
                            <p className="text-muted small">댓글이 사용 중지된 동영상입니다.</p>
                        )}
                    </div>
                </Col>

                <Col lg={4}>
                    <RelateVideoList channelName={video.channelName} currentVideoId={video.videoId} />
                </Col>
            </Row>
        </Container>
    );
}

export default VideoDetailPage;
