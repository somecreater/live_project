
function CommentSection({ comments = [] }) {
    return (
        <section aria-label="댓글">
            <h2 className="h5 mb-3">댓글</h2>
            {comments.length === 0 ? (
                <p className="text-muted small">댓글 조회/작성 API 연결 전입니다.</p>
            ) : (
                <ul className="list-unstyled">
                    {comments.map((comment) => (
                        <li key={comment.id} className="mb-3">
                            <strong>{comment.authorName ?? "사용자"}</strong>
                            <p>{comment.content}</p>
                        </li>
                    ))}
                </ul>
            )}
        </section>
    );
}

export default CommentSection;