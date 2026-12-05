package com.live.main.common.service;

import com.live.main.common.database.dto.ErrorCode;
import com.live.main.common.exception.CustomException;
import com.live.main.common.service.Interface.CommonServiceInterface;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;

@Slf4j
@RequiredArgsConstructor
@Service
public class CommonService implements CommonServiceInterface {

  private final Tika tika;
  private static final Set<String> SAFE_TYPES = Set.of(
    "image/png", "image/jpg", "image/jpeg", "image/gif"
  );

  @Override
  public void validateData(String data){
    if (data == null || data.isBlank()) {
      throw new CustomException(ErrorCode.BAD_REQUEST);
    }
  }

  @Override
  public String maskData(String data) {
    if (data.length() <= 2) return data.charAt(0) + "*";
    return data.substring(0, data.length() - 2) + "**";
  }

  @Override
  public boolean isSafeFile(MultipartFile file){
    if (file == null || file.isEmpty()) {
      log.warn("파일이 없거나 비어있음");
      return false;
    }

    try (InputStream in = file.getInputStream()) {
      String type=tika.detect(in);
      log.info("{} 파일 확장자: {}",file.getOriginalFilename(), type);
      return SAFE_TYPES.contains(type);
    } catch (IOException e) {
      e.printStackTrace();
      return false;
    }
  }

  /**
   * 이미지 업로드 공통 검사.
   * 실패 원인(빈 파일, 형식, 용량)을 구분해서 사용자에게 알려주고, 용량 초과 시 허용 용량을 함께 안내한다.
   */
  @Override
  public void validateImageFile(MultipartFile file, long limitSize) {
    if (file == null || file.isEmpty()) {
      throw new CustomException(ErrorCode.FILE_EMPTY);
    }
    if (file.getSize() > limitSize) {
      throw new CustomException(
        ErrorCode.FILE_TOO_LARGE,
        "이미지는 최대 " + formatSize(limitSize) + "까지 업로드할 수 있습니다. (선택한 파일: "
          + formatSize(file.getSize()) + ")"
      );
    }
    if (!isSafeFile(file)) {
      throw new CustomException(ErrorCode.INVALID_FILE_TYPE);
    }
  }

  /**바이트 단위를 KB/MB로 읽기 쉽게 변환*/
  private String formatSize(long bytes) {
    if (bytes >= 1024L * 1024L) {
      return String.format("%.1fMB", bytes / (1024.0 * 1024.0));
    }
    return String.format("%.0fKB", Math.ceil(bytes / 1024.0));
  }
}
