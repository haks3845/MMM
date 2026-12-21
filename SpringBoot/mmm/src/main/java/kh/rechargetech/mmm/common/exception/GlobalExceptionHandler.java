package kh.rechargetech.mmm.common.exception;

import java.util.Map;

import org.springframework.ui.Model;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;

import kh.rechargetech.mmm.msg.controller.MsgController;
import lombok.extern.slf4j.Slf4j;

// url에 문제가 생기면 예외처리

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // 1. 필수 파라미터 누락 (예: /board/detail 처럼 ?boardNo= 를 빼먹고 들어온 경우)
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public String handleMissingParam(MissingServletRequestParameterException e, Model model) {
        model.addAttribute("status", "400 BAD REQUEST");
        model.addAttribute("error", "잘못된 요청입니다");
        model.addAttribute("desc", "필수 정보(" + e.getParameterName() + ")가 누락되었습니다.<br> 정상적인 경로로 다시 이용해 주세요.");
        model.addAttribute("btnText", "홈으로 가기");
        model.addAttribute("btnUrl", "/");
        return "error/error";
    }

    // 2. 파라미터 타입 불일치 (예: ?boardNo=abc 처럼 숫자 자리에 문자를 넣고 들어온 경우)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleTypeMismatch(MethodArgumentTypeMismatchException e, Model model) {
        model.addAttribute("status", "400 BAD REQUEST");
        model.addAttribute("error", "잘못된 주소 형식입니다");
        model.addAttribute("desc", "입력하신 주소 형식이 올바르지 않습니다.<br> 다시 확인 후 이용해 주세요.");
        model.addAttribute("btnText", "홈으로 가기");
        model.addAttribute("btnUrl", "/");
        return "error/error";
    }
    
    // 쪽지 및 첨부파일 예외 처리 // 해당 클래스 추가로 기존 개별 예외처리 클래스 삭제
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatusException(ResponseStatusException e, HandlerMethod handlerMethod) {
        // 쪽지 Controller에서 발생한 예외인지 확인
        if (handlerMethod == null || !MsgController.class.isAssignableFrom(handlerMethod.getBeanType())) {
            throw e;
        }
        String methodName = handlerMethod.getMethod().getName();
        // 적용할 쪽지 기능 확인
        if (!"sendMsg".equals(methodName) && !"exitChat".equals(methodName) && !"unblockChat".equals(methodName)) {
            throw e;
        }
        // 예외 메시지 확인
        String message = e.getReason() != null ? e.getReason() : "요청 처리 중 오류가 발생했습니다.";
        // 서버 내부 오류 기록
        if (e.getStatusCode().is5xxServerError()) {
            log.error("쪽지 처리 실패", e);
        }
        // 기존 차단 대상 쪽지 발송 응답 유지
        if ("sendMsg".equals(methodName) && e.getStatusCode().value() == HttpStatus.FORBIDDEN.value()) {
            return ResponseEntity.ok(Map.of("success", false, "message", message));
        }
        // 예외 응답 반환
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("success", false, "message", message));
    }
}