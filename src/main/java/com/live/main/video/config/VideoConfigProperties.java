package com.live.main.video.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.r2")
@Validated
public record VideoConfigProperties(
  @NotBlank String videoBucketName,
  @NotBlank String originalVideoBucketName,
  @NotBlank String transcodingVideoBucketName,
  @NotBlank String cdnBaseUrl,
  @Positive long videoLimitSize,
  @Positive long multiPartSize,
  @Positive long videoUploadUrlDuration,
  @Positive long partUrlDuration
) {

    /**
     * cdnBaseUrl이 비어 있거나 http(s)://로 시작하지 않으면 재생 주소가 상대 경로가 되어
     * 브라우저가 프론트엔드 서버로 요청하게 된다(index.html이 200으로 내려와 HLS 파싱 실패).
     * 잘못된 설정으로 서버가 뜨지 않도록 기동 시점에 바로 실패시킨다.
     */
    public VideoConfigProperties {
        if (cdnBaseUrl == null
                || !(cdnBaseUrl.startsWith("https://") || cdnBaseUrl.startsWith("http://"))
                || cdnBaseUrl.replaceFirst("^https?://", "").replace("/", "").isBlank()) {
            throw new IllegalStateException(
                    "app.r2.cdn-base-url(APP_R2_CDN_BASE_URL)은 http(s)://로 시작하는 CDN 주소여야 합니다."
            );
        }
    }

    public String normalizedOriginalPrefix() {
        return normalizePrefix(originalVideoBucketName);
    }

    public String normalizedTranscodingPrefix() {
        return normalizePrefix(transcodingVideoBucketName);
    }

    public String normalizedCdnBaseUrl() {
        return cdnBaseUrl.endsWith("/")
                ? cdnBaseUrl.substring(0, cdnBaseUrl.length() - 1)
                : cdnBaseUrl;
    }

    private static String normalizePrefix(String value) {
        String normalized = value.startsWith("/") ? value.substring(1) : value;
        return normalized.endsWith("/") ? normalized : normalized + "/";
    }
}
