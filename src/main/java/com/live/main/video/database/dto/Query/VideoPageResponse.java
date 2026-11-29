package com.live.main.video.database.dto.Query;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 페이지 조회 응답
 * Spring Data의 PageImpl을 그대로 JSON 직렬화하면 구조가 버전마다 달라질 수 있어(경고 로그 발생)
 * 프론트엔드에 필요한 값만 고정된 형태로 내려준다.
 */
public record VideoPageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
    public static <T> VideoPageResponse<T> from(Page<T> page) {
        return new VideoPageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
