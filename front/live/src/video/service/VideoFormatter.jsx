/**
 * 동영상 조회 화면에서 공통으로 쓰는 표시용 변환 함수
 */

/** 정렬 기준 (백엔드 VideoSortType enum과 동일) */
export const VIDEO_SORT_OPTIONS = [
    { value: "LATEST", label: "최신순" },
    { value: "OLDEST", label: "오래된순" },
    { value: "VIEW_COUNT", label: "조회수순" },
    { value: "LIKE_COUNT", label: "좋아요순" },
];

/** 처리 상태 (백엔드 ProcessingStatus enum) → 화면 표시용 라벨/색상 */
const PROCESSING_STATUS_LABEL = {
    CREATED: { label: "생성됨", variant: "secondary" },
    UPLOADING: { label: "업로드 중", variant: "info" },
    UPLOADED: { label: "업로드 완료", variant: "info" },
    VALIDATING: { label: "검증 중", variant: "info" },
    TRANSCODING: { label: "인코딩 중", variant: "warning" },
    READY: { label: "재생 가능", variant: "success" },
    FAILED: { label: "처리 실패", variant: "danger" },
    DELETED: { label: "삭제됨", variant: "dark" },
};

export function getProcessingStatusInfo(status) {
    return PROCESSING_STATUS_LABEL[status] || { label: status || "알 수 없음", variant: "secondary" };
}

/** 초 → "m:ss" 또는 "h:mm:ss" */
export function formatDuration(totalSeconds) {
    const seconds = Math.max(0, Math.floor(Number(totalSeconds) || 0));
    const h = Math.floor(seconds / 3600);
    const m = Math.floor((seconds % 3600) / 60);
    const s = seconds % 60;
    const pad = (n) => String(n).padStart(2, "0");
    return h > 0 ? `${h}:${pad(m)}:${pad(s)}` : `${m}:${pad(s)}`;
}

/** 조회수 표시 (1.2천회, 3.4만회) */
export function formatViewCount(count) {
    const n = Number(count) || 0;
    if (n >= 100000000) return `${trimDecimal(n / 100000000)}억회`;
    if (n >= 10000) return `${trimDecimal(n / 10000)}만회`;
    if (n >= 1000) return `${trimDecimal(n / 1000)}천회`;
    return `${n}회`;
}

function trimDecimal(value) {
    return value >= 10 ? Math.floor(value).toString() : (Math.floor(value * 10) / 10).toString();
}

/** LocalDateTime(문자열 또는 배열) → Date */
export function toDate(value) {
    if (!value) return null;
    if (Array.isArray(value)) {
        const [y, mo = 1, d = 1, h = 0, mi = 0, s = 0] = value;
        return new Date(y, mo - 1, d, h, mi, s);
    }
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? null : date;
}

/** 업로드 시각 → "3일 전" 형식 */
export function formatRelativeTime(value) {
    const date = toDate(value);
    if (!date) return "";
    const diff = Math.floor((Date.now() - date.getTime()) / 1000);
    if (diff < 60) return "방금 전";
    if (diff < 3600) return `${Math.floor(diff / 60)}분 전`;
    if (diff < 86400) return `${Math.floor(diff / 3600)}시간 전`;
    if (diff < 86400 * 30) return `${Math.floor(diff / 86400)}일 전`;
    if (diff < 86400 * 365) return `${Math.floor(diff / (86400 * 30))}개월 전`;
    return `${Math.floor(diff / (86400 * 365))}년 전`;
}

/** 업로드 시각 → "2026년 11월 29일" */
export function formatFullDate(value) {
    const date = toDate(value);
    if (!date) return "";
    return date.toLocaleDateString("ko-KR", { year: "numeric", month: "long", day: "numeric" });
}
