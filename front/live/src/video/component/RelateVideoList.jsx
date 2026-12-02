import { useEffect, useState } from "react";
import PropTypes from "prop-types";
import { Spinner } from "react-bootstrap";
import ApiService from "../../common/api/ApiService";
import VideoCard from "./VideoCard";
import "./Video.css";

const RELATE_SIZE = 10;

/**
 * 관련 동영상 목록 (같은 채널의 공개 동영상, 현재 영상 제외)
 * @param {string} channelName - 현재 영상의 채널 이름
 * @param {number} currentVideoId - 현재 재생 중인 영상 ID
 */
function RelateVideoList({ channelName, currentVideoId }) {
    const [videos, setVideos] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        if (!channelName) {
            setLoading(false);
            return undefined;
        }
        let cancelled = false;

        const fetchRelated = async () => {
            setLoading(true);
            try {
                // 현재 영상이 섞여 있을 수 있으므로 1개 더 요청
                const response = await ApiService.video.getVideoList({
                    channelName,
                    page: 0,
                    size: RELATE_SIZE + 1,
                    sort: "LATEST",
                });
                if (cancelled) return;
                const content = response.data?.content || [];
                setVideos(content.filter((v) => v.videoId !== currentVideoId).slice(0, RELATE_SIZE));
            } catch (err) {
                if (!cancelled) {
                    console.error("관련 동영상 로딩 실패:", err);
                    setVideos([]);
                }
            } finally {
                if (!cancelled) setLoading(false);
            }
        };

        fetchRelated();
        return () => {
            cancelled = true;
        };
    }, [channelName, currentVideoId]);

    return (
        <section aria-label="관련 동영상" className="relate-video-list">
            <h2 className="h6 mb-3">{channelName ? `${channelName}의 다른 동영상` : "관련 동영상"}</h2>
            {loading ? (
                <div className="d-flex justify-content-center py-3">
                    <Spinner animation="border" size="sm" />
                </div>
            ) : videos.length === 0 ? (
                <p className="text-muted small">다른 동영상이 없습니다.</p>
            ) : (
                <div className="d-flex flex-column gap-2">
                    {videos.map((video) => (
                        <VideoCard key={video.videoId} video={video} compact showChannel={false} />
                    ))}
                </div>
            )}
        </section>
    );
}

RelateVideoList.propTypes = {
    channelName: PropTypes.string,
    currentVideoId: PropTypes.number,
};

export default RelateVideoList;
