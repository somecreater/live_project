import { Container } from "react-bootstrap";
import VideoList from "../component/VideoList";

/**
 * 전체 공개 동영상 목록 페이지
 */
function VideoListPage() {
    return (
        <Container fluid className="py-3">
            <VideoList title="전체 동영상" />
        </Container>
    );
}

export default VideoListPage;
