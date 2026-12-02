import { useEffect, useRef, useState } from "react";
import PropTypes from "prop-types";
import Hls from "hls.js";
import { Spinner } from "react-bootstrap";
import ApiService from "../../common/api/ApiService";
import "./Video.css";

/**
 * HLS 동영상 플레이어
 * /api/v2/video/{videoId}/playback 에서 CDN 재생 주소를 발급받아 hls.js로 재생한다.
 * (Safari 등 HLS를 기본 지원하는 브라우저는 video 태그로 직접 재생)
 * @param {number} videoId - 동영상 ID
 * @param {string} userLoginId - 로그인 사용자 ID (비공개 영상 권한 확인용)
 * @param {string} poster - 재생 전 표시할 썸네일
 */
function VideoPlayer({ videoId, userLoginId, poster }) {
    const videoRef = useRef(null);
    const [playbackUrl, setPlaybackUrl] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    // 재생 주소 발급
    useEffect(() => {
        let cancelled = false;

        const fetchPlayback = async () => {
            setLoading(true);
            setError(null);
            setPlaybackUrl(null);
            try {
                const response = await ApiService.video.getPlayback(videoId, { userLoginId });
                if (cancelled) return;
                const url = response.data?.playbackUrl;
                if (!url) {
                    setError("재생 주소를 받지 못했습니다.");
                } else {
                    setPlaybackUrl(url);
                }
            } catch (err) {
                if (cancelled) return;
                console.error("재생 주소 발급 실패:", err);
                setError(err.message || "동영상을 재생할 수 없습니다.");
            } finally {
                if (!cancelled) setLoading(false);
            }
        };

        fetchPlayback();
        return () => {
            cancelled = true;
        };
    }, [videoId, userLoginId]);

    // HLS 연결
    useEffect(() => {
        const video = videoRef.current;
        if (!video || !playbackUrl) return undefined;

        if (Hls.isSupported()) {
            const hls = new Hls();
            hls.loadSource(playbackUrl);
            hls.attachMedia(video);
            hls.on(Hls.Events.ERROR, (_event, data) => {
                // 원인 파악용: 실패한 요청 URL과 HTTP 상태를 함께 기록
                const failedUrl = data.url || data.context?.url || data.frag?.url || "";
                const httpStatus = data.response?.code;
                console.error("HLS 재생 오류:", {
                    fatal: data.fatal,
                    type: data.type,
                    details: data.details,
                    httpStatus,
                    failedUrl,
                    reason: data.reason || data.error?.message,
                    data,
                });
                if (data.fatal) {
                    const statusText = httpStatus !== undefined ? `, HTTP ${httpStatus}` : "";
                    setError(`동영상 스트림을 불러오지 못했습니다. (${data.details}${statusText})`);
                    hls.destroy();
                }
            });
            return () => hls.destroy();
        }

        if (video.canPlayType("application/vnd.apple.mpegurl")) {
            video.src = playbackUrl;
            return () => {
                video.removeAttribute("src");
                video.load();
            };
        }

        setError("이 브라우저는 HLS 재생을 지원하지 않습니다.");
        return undefined;
    }, [playbackUrl]);

    return (
        <div className="video-player">
            {loading && (
                <div className="video-player-overlay">
                    <Spinner animation="border" variant="light" />
                </div>
            )}
            {error && (
                <div className="video-player-overlay">
                    <span>{error}</span>
                </div>
            )}
            <video
                ref={videoRef}
                controls
                playsInline
                poster={poster || undefined}
                className="video-player-media"
            />
        </div>
    );
}

VideoPlayer.propTypes = {
    videoId: PropTypes.oneOfType([PropTypes.number, PropTypes.string]).isRequired,
    userLoginId: PropTypes.string,
    poster: PropTypes.string,
};

export default VideoPlayer;
