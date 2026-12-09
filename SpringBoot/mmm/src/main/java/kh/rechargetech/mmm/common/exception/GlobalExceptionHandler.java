package kh.rechargetech.mmm.common.exception;

import org.springframework.ui.Model;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

// url에 문제가 생기면 예외처리

@ControllerAdvice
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
}