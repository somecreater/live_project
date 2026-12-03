import { useCallback, useEffect, useRef, useState } from "react";
import PropTypes from "prop-types";
import { Alert, Button, Form, InputGroup, Spinner } from "react-bootstrap";
import { FaChevronDown, FaSearch, FaVideo } from "react-icons/fa";
import ApiService from "../../common/api/ApiService";
import { userStateStore } from "../../common/context/userStateStore";
import VideoCard from "./VideoCard";
import { VIDEO_SORT_OPTIONS } from "../service/VideoFormatter";
import "./Video.css";

const PAGE_SIZE = 20;

/**
 * 동영상 목록 (검색·정렬·더보기)
 * channelName이 없으면 전체 공개 동영상(/api/v2/video/list),
 * 있으면 채널 동영상(/api/v2/video/channel)을 조회한다.
 * 채널 소유자는 백엔드에서 비공개·처리 중 영상까지 함께 내려준다.
 * @param {string} channelName - 채널 이름 (없으면 전체 목록)
 * @param {boolean} isOwner - 채널 소유자 여부 (상태 뱃지 표시)
 * @param {string} title - 목록 제목
 */
function VideoList({ channelName, isOwner = false, title = "동영상" }) {
    const user = userStateStore((state) => state.user);
    const loginId = user?.loginId || localStorage.getItem("loginId");

    const [videos, setVideos] = useState([]);
    const [page, setPage] = useState(0);
    const [hasMore, setHasMore] = useState(false);
    const [totalCount, setTotalCount] = useState(0);
    const [loading, setLoading] = useState(true);
    const [loadingMore, setLoadingMore] = useState(false);
    const [error, setError] = useState(null);

    const [keywordInput, setKeywordInput] = useState("");
    const [keyword, setKeyword] = useState("");
    const [sort, setSort] = useState("LATEST");

    // 검색 조건이 바뀐 뒤 늦게 도착한 이전 응답을 무시하기 위한 요청 번호
    const requestSeq = useRef(0);

    const fetchVideos = useCallback(async (pageNum, isLoadMore) => {
        if (!loginId) {
            setLoading(false);
            return;
        }

        const seq = ++requestSeq.current;
        if (isLoadMore) {
            setLoadingMore(true);
        } else {
            setLoading(true);
        }
        setError(null);

        try {
            const query = {
                keyword: keyword || undefined,
                page: pageNum,
                size: PAGE_SIZE,
                sort,
            };

            const response = channelName
                ? await ApiService.video.getChannelVideoList(query, { channelName, userLoginId: loginId })
                : await ApiService.video.getVideoList(query);

            if (seq !== requestSeq.current) return;

            const pageData = response.data || {};
            const content = pageData.content || [];

            setVideos((prev) => (isLoadMore ? [...prev, ...content] : content));
            setPage(pageNum);
            setTotalCount(pageData.totalElements ?? content.length);
            setHasMore(!pageData.last && content.length > 0);
        } catch (err) {
            if (seq !== requestSeq.current) return;
            console.error("동영상 목록 로딩 실패:", err);
            setError(err.message || "동영상 목록을 불러오는데 실패했습니다.");
        } finally {
            if (seq === requestSeq.current) {
                setLoading(false);
                setLoadingMore(false);
            }
        }
    }, [channelName, keyword, sort, loginId]);

    useEffect(() => {
        fetchVideos(0, false);
    }, [fetchVideos]);

    const handleSearch = (event) => {
        event.preventDefault();
        setKeyword(keywordInput.trim());
    };

    const handleLoadMore = () => {
        fetchVideos(page + 1, true);
    };

    if (!loginId) {
        return (
            <Alert variant="secondary" className="my-4">
                로그인 후 동영상을 볼 수 있습니다.
            </Alert>
        );
    }

    return (
        <div className="video-list-container">
            <div className="video-list-header">
                <h2 className="video-list-title">
                    <FaVideo />
                    {title}
                    <span className="video-count-badge">{totalCount}</span>
                </h2>

                <div className="video-list-controls">
                    <Form onSubmit={handleSearch}>
                        <InputGroup size="sm">
                            <Form.Control
                                type="search"
                                placeholder="제목 검색"
                                value={keywordInput}
                                maxLength={100}
                                onChange={(e) => setKeywordInput(e.target.value)}
                                aria-label="동영상 제목 검색"
                            />
                            <Button type="submit" variant="outline-secondary" aria-label="검색">
                                <FaSearch />
                            </Button>
                        </InputGroup>
                    </Form>
                    <Form.Select
                        size="sm"
                        value={sort}
                        onChange={(e) => setSort(e.target.value)}
                        aria-label="정렬 기준"
                        className="video-sort-select"
                    >
                        {VIDEO_SORT_OPTIONS.map((option) => (
                            <option key={option.value} value={option.value}>{option.label}</option>
                        ))}
                    </Form.Select>
                </div>
            </div>

            {error && <Alert variant="danger">{error}</Alert>}

            {loading ? (
                <div className="d-flex justify-content-center py-5">
                    <Spinner animation="border" role="status">
                        <span className="visually-hidden">Loading...</span>
                    </Spinner>
                </div>
            ) : videos.length === 0 ? (
                <div className="tab-placeholder">
                    <FaVideo size={48} className="text-muted mb-3" />
                    <p className="text-muted mb-0">
                        {keyword ? `"${keyword}"에 해당하는 동영상이 없습니다.` : "아직 업로드된 동영상이 없습니다."}
                    </p>
                </div>
            ) : (
                <>
                    <div className="video-grid">
                        {videos.map((video) => (
                            <VideoCard
                                key={video.videoId}
                                video={video}
                                showChannel={!channelName}
                                showStatus={isOwner}
                            />
                        ))}
                    </div>

                    {hasMore && (
                        <div className="text-center mt-4 pb-4">
                            <Button variant="outline-secondary" onClick={handleLoadMore} disabled={loadingMore}>
                                {loadingMore ? <Spinner animation="border" size="sm" /> : <FaChevronDown className="me-1" />}
                                더보기
                            </Button>
                        </div>
                    )}
                </>
            )}
        </div>
    );
}

VideoList.propTypes = {
    channelName: PropTypes.string,
    isOwner: PropTypes.bool,
    title: PropTypes.string,
};

export default VideoList;
