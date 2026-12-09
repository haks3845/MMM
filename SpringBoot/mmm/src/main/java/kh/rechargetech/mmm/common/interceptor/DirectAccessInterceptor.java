package kh.rechargetech.mmm.common.interceptor;

import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 주소창 접근하는 반동분자 잡아내는 인터셉터

public class DirectAccessInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 이전 페이지 주소(Referer) 가져오기
        String referer = request.getHeader("Referer");

        // Referer가 없거나(주소창 직접 입력), 우리 사이트에서 넘어온 요청이 아닌 경우 차단
        if (referer == null || !referer.contains(request.getServerName())) {
            request.setAttribute("status", "403 FORBIDDEN");
            request.setAttribute("error", "비정상적인 접근입니다");
            request.setAttribute("desc", "주소창 직접 입력으로는 접근할 수 없습니다.<br> 정상적인 경로(버튼 클릭 등)를 통해 이용해 주세요.");
            request.setAttribute("btnText", "홈으로 이동");
            request.setAttribute("btnUrl", "/");

            request.getRequestDispatcher("/admin/error/need-login").forward(request, response);
            return false; // 컨트롤러 실행 차단
        }

        return true; // 정상적인 내부 링크 클릭이면 통과
    }
}