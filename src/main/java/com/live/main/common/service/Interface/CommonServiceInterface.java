package com.live.main.common.service.Interface;

import org.springframework.web.multipart.MultipartFile;

/**공통 기능을 포함한 서비스*/
public interface CommonServiceInterface {
  /**빈 값 검사*/
  public void validateData(String data);
  /**데이터 마스킹*/
  public String maskData(String data);
  /**파일 검사*/
  public boolean isSafeFile(MultipartFile file);
  /**이미지 파일 검사(비어 있음, 형식, 용량 초과를 구분된 에러로 알려줌)*/
  public void validateImageFile(MultipartFile file, long limitSize);
}
