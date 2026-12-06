package com.live.main.video.database.dto;

import com.live.main.video.database.entity.Visibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 동영상 정보 수정 요청(2026-12-05)
 * 채널 소유자만 제목, 설명, 공개 범위, 댓글 허용 여부를 수정할 수 있다.
 */
@Data
public class VideoUpdateRequest {

  /**업로드 폼의 제목 최대 길이(200자)와 동일하게 제한*/
  @NotBlank
  @Size(max = 200)
  private String title;

  /**video.description 컬럼 길이(VARCHAR 255)에 맞춰 제한*/
  @Size(max = 255)
  private String description;

  @NotNull
  private Visibility visibility;

  @NotNull
  private Boolean allowComments;
}
