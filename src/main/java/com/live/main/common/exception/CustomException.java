package com.live.main.common.exception;

import com.live.main.common.database.dto.ErrorCode;
import org.springframework.http.HttpStatus;

public class CustomException extends RuntimeException{
  private final ErrorCode errorCode;

  public CustomException(ErrorCode errorCode) {
    super(errorCode.getMessage());
    this.errorCode = errorCode;
  }

  /**에러 코드는 유지하고 사용자에게 보여줄 메시지만 상황에 맞게 바꿀 때 사용(예: 허용 용량 안내)*/
  public CustomException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  public HttpStatus getStatus() {
    return errorCode.getStatus();
  }

  public String getErrorCode() {
    return errorCode.name();
  }
}
