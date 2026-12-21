package kh.rechargetech.mmm.common.config;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import jakarta.servlet.http.HttpServletRequest;

// 모든 뷰에 현재 접속한 URL 경로(requestURI)를 자동으로 넘겨주도록 설정

@ControllerAdvice
public class GlobalControllerAdvice {
	@ModelAttribute("requestURI")
    public String requestURI(HttpServletRequest request) {
        return request.getRequestURI();
    }
}	
