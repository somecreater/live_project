import { useEffect, useState } from "react";
import { Alert, Badge, Button, Col, Container, Modal, Row, Spinner } from "react-bootstrap";
import { FaEdit, FaLock, FaThumbsDown, FaThumbsUp, FaTrash } from "react-icons/fa";
import { Link, useNavigate, useParams } from "react-router-dom";
import ApiService from "../../common/api/ApiService";
import { userStateStore } from "../../common/context/userStateStore";
import VideoPlayer from "../component/VideoPlayer";
import RelateVideoList from "../component/RelateVideoList";
import CommentSection from "../component/CommentSection";
import VideoEditModal from "../form/VideoEditModal";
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
    const navigate = useNavigate();
    const user = userStateStore((state) => state.user);
    const loginId = user?.loginId || localStorage.getItem("loginId");

    const [video, setVideo] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);
    // 수정·삭제(채널 소유자 전용, 2026-12-05)
    const [showEdit, setShowEdit] = useState(false);
    const [showDelete, setShowDelete] = useState(false);
    const [deleting, setDeleting] = useState(false);
    const [deleteError, setDeleteError] = useState("");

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

    const handleDelete = async () => {
        setDeleting(true);
        setDeleteError("");
        try {
            await ApiService.video.deleteVideo(video.videoId, { userLoginId: loginId });
            setShowDelete(false);
            navigate(video.channelId ? `/channel/${video.channelId}` : "/video", { replace: true });
        } catch (err) {
            console.error("동영상 삭제 실패:", err);
            setDeleteError(err.message || "동영상을 삭제하지 못했습니다.");
        } finally {
            setDeleting(false);
        }
    };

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
                            {video.owner && (
                                <div className="d-flex gap-2">
                                    <Button size="sm" variant="outline-secondary" onClick={() => setShowEdit(true)}>
                                        <FaEdit className="me-1" />수정
                                    </Button>
                                    <Button size="sm" variant="outline-danger"
                                        onClick={() => { setDeleteError(""); setShowDelete(true); }}>
                                        <FaTrash className="me-1" />삭제
                                    </Button>
                                </div>
                            )}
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

            {video.owner && (
                <>
                    <VideoEditModal
                        show={showEdit}
                        video={video}
                        userLoginId={loginId}
                        onHide={() => setShowEdit(false)}
                        onUpdated={(updated) => setVideo(updated)}
                    />

                    <Modal show={showDelete} onHide={deleting ? undefined : () => setShowDelete(false)} centered>
                        <Modal.Header closeButton={!deleting}>
                            <Modal.Title>동영상 삭제</Modal.Title>
                        </Modal.Header>
                        <Modal.Body>
                            {deleteError && <div role="alert" className="text-danger mb-3">{deleteError}</div>}
                            <p className="mb-1"><strong>{video.title}</strong> 영상을 삭제할까요?</p>
                            <p className="text-muted small mb-0">
                                원본 파일과 인코딩된 재생 파일이 함께 삭제되며 되돌릴 수 없습니다.
                            </p>
                        </Modal.Body>
                        <Modal.Footer>
                            <Button variant="secondary" onClick={() => setShowDelete(false)} disabled={deleting}>
                                취소
                            </Button>
                            <Button variant="danger" onClick={handleDelete} disabled={deleting}>
                                {deleting && <Spinner animation="border" size="sm" className="me-2" />}
                                삭제
                            </Button>
                        </Modal.Footer>
                    </Modal>
                </>
            )}
        </Container>
    );
}

export default VideoDetailPage;
