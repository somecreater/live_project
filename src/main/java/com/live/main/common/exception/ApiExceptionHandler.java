package com.live.main.common.exception;

import com.live.main.common.database.dto.ErrorCode;
import com.live.main.common.database.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(CustomException.class)
  public ResponseEntity<ErrorResponse> handleCustomException(CustomException e) {
    return ResponseEntity
        .status(e.getStatus())
        .body(new ErrorResponse(e.getErrorCode(), e.getMessage()));
  }

  /**
   * 요청 파라미터 오류는 서버 오류(500)가 아닌 잘못된 요청(400)으로 응답한다.
   * - BindException: @Valid @ModelAttribute 검증 실패(MethodArgumentNotValidException 포함)
   * - HandlerMethodValidationException: 메서드 파라미터 제약 조건 위반
   * - MethodArgumentTypeMismatchException: enum·숫자 변환 실패(예: sort=WRONG)
   * - MissingServletRequestParameterException: 필수 파라미터 누락
   */
  @ExceptionHandler({
      BindException.class,
      HandlerMethodValidationException.class,
      MethodArgumentTypeMismatchException.class,
      MissingServletRequestParameterException.class
  })
  public ResponseEntity<ErrorResponse> handleBadRequest(Exception e) {
    log.warn("잘못된 요청 파라미터: {}", e.getMessage());
    return ResponseEntity
        .status(ErrorCode.BAD_REQUEST.getStatus())
        .body(new ErrorResponse(ErrorCode.BAD_REQUEST.name(), ErrorCode.BAD_REQUEST.getMessage()));
  }

  /**
   * 서블릿 단계의 업로드 용량 제한(spring.servlet.multipart.*)에 걸린 경우 500이 아닌 413으로 응답한다.
   */
  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<ErrorResponse> handleMaxUploadSize(MaxUploadSizeExceededException e) {
    log.warn("업로드 용량 초과: {}", e.getMessage());
    return ResponseEntity
        .status(ErrorCode.FILE_TOO_LARGE.getStatus())
        .body(new ErrorResponse(ErrorCode.FILE_TOO_LARGE.name(), ErrorCode.FILE_TOO_LARGE.getMessage()));
  }

  /**
   * 존재하지 않는 API 경로는 500이 아닌 404로 응답한다.
   */
  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException e) {
    log.warn("존재하지 않는 경로 요청: {}", e.getResourcePath());
    return ResponseEntity
        .status(ErrorCode.NOT_FOUND.getStatus())
        .body(new ErrorResponse(ErrorCode.NOT_FOUND.name(), ErrorCode.NOT_FOUND.getMessage()));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleException(Exception e) {
    // 예기치 못한 오류는 로그만 자세히, 사용자에겐 일반화된 메시지
    log.error("Unexpected error: ", e);
    return ResponseEntity
        .status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(new ErrorResponse("INTERNAL_ERROR", "서버 오류가 발생했습니다."));
  }
}
