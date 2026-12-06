import { useEffect, useState } from "react";
import PropTypes from "prop-types";
import { Button, Form, Modal, Spinner } from "react-bootstrap";
import ApiService from "../../common/api/ApiService";

const TITLE_MAX_LENGTH = 200;
// video.description 컬럼 길이(VARCHAR 255)와 맞춘다.
const DESCRIPTION_MAX_LENGTH = 255;

function toFormState(video) {
    return {
        title: video?.title || "",
        description: video?.description || "",
        visibility: video?.visibility || "PRIVATE",
        allowComments: Boolean(video?.allowComments),
    };
}

/**
 * 동영상 정보 수정 모달(채널 소유자 전용)
 * PATCH /api/v2/video/{videoId} 로 제목, 설명, 공개 범위, 댓글 허용 여부를 수정한다.
 */
function VideoEditModal({ show, video, userLoginId, onHide, onUpdated }) {
    const [form, setForm] = useState(() => toFormState(video));
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");

    // 모달을 열 때마다 현재 영상 정보로 폼을 초기화한다.
    useEffect(() => {
        if (show) {
            setForm(toFormState(video));
            setError("");
        }
    }, [show, video]);

    const handleChange = (event) => {
        const { name, value, type, checked } = event.target;
        setForm((prev) => ({ ...prev, [name]: type === "checkbox" ? checked : value }));
    };

    const handleSubmit = async (event) => {
        event.preventDefault();
        const title = form.title.trim();
        if (!title) {
            setError("제목을 입력해주세요.");
            return;
        }

        setSaving(true);
        setError("");
        try {
            const response = await ApiService.video.updateVideo(
                video.videoId,
                {
                    title,
                    description: form.description.trim(),
                    visibility: form.visibility,
                    allowComments: form.allowComments,
                },
                { userLoginId }
            );
            onUpdated?.(response.data);
            onHide?.();
        } catch (err) {
            console.error("동영상 정보 수정 실패:", err);
            setError(err.message || "동영상 정보를 수정하지 못했습니다.");
        } finally {
            setSaving(false);
        }
    };

    return (
        <Modal show={show} onHide={saving ? undefined : onHide} centered>
            <Form onSubmit={handleSubmit}>
                <Modal.Header closeButton={!saving}>
                    <Modal.Title>동영상 정보 수정</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    {error && <div role="alert" className="text-danger mb-3">{error}</div>}

                    <Form.Group className="mb-3" controlId="editVideoTitle">
                        <Form.Label>제목</Form.Label>
                        <Form.Control name="title" maxLength={TITLE_MAX_LENGTH} required
                            value={form.title} onChange={handleChange} disabled={saving} />
                    </Form.Group>

                    <Form.Group className="mb-3" controlId="editVideoDescription">
                        <Form.Label>설명</Form.Label>
                        <Form.Control as="textarea" rows={4} name="description"
                            maxLength={DESCRIPTION_MAX_LENGTH} value={form.description}
                            onChange={handleChange} disabled={saving} placeholder="영상 설명 (선택)" />
                        <Form.Text className="text-muted">
                            {form.description.length}/{DESCRIPTION_MAX_LENGTH}
                        </Form.Text>
                    </Form.Group>

                    <Form.Group className="mb-3" controlId="editVideoVisibility">
                        <Form.Label>공개 범위</Form.Label>
                        <Form.Select name="visibility" value={form.visibility}
                            onChange={handleChange} disabled={saving}>
                            <option value="PRIVATE">비공개</option>
                            <option value="PUBLIC">전체 공개</option>
                        </Form.Select>
                    </Form.Group>

                    <Form.Group controlId="editVideoComments">
                        <Form.Check name="allowComments" type="switch" label="댓글 허용"
                            checked={form.allowComments} onChange={handleChange} disabled={saving} />
                    </Form.Group>
                </Modal.Body>
                <Modal.Footer>
                    <Button variant="secondary" onClick={onHide} disabled={saving}>취소</Button>
                    <Button type="submit" variant="primary" disabled={saving}>
                        {saving && <Spinner animation="border" size="sm" className="me-2" />}
                        저장
                    </Button>
                </Modal.Footer>
            </Form>
        </Modal>
    );
}

VideoEditModal.propTypes = {
    show: PropTypes.bool.isRequired,
    video: PropTypes.shape({
        videoId: PropTypes.number.isRequired,
        title: PropTypes.string,
        description: PropTypes.string,
        visibility: PropTypes.string,
        allowComments: PropTypes.bool,
    }).isRequired,
    userLoginId: PropTypes.string.isRequired,
    onHide: PropTypes.func.isRequired,
    onUpdated: PropTypes.func,
};

export default VideoEditModal;
