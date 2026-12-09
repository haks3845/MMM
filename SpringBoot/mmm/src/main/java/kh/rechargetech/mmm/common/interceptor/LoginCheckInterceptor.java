package kh.rechargetech.mmm.common.interceptor;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

// 로그인 기능 필요한곳에 함부로 접근하면 로그인하라고 알려주는 인터셉터

@Component
public class LoginCheckInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("loginUser") == null) {
            request.setAttribute("status", "LOGIN REQUIRED");
            request.setAttribute("error", "로그인 후 이용해 주세요");
            request.setAttribute("desc", "회원 전용 서비스입니다.<br> 로그인 페이지로 이동하여 로그인 후 다시 이용해 주세요.");
            request.setAttribute("btnText", "로그인 페이지로 이동");
            request.setAttribute("btnUrl", "/member/login");

            // 안내 화면을 띄워주는 컨트롤러로 포워딩
            request.getRequestDispatcher("/admin/error/need-login").forward(request, response);
            return false; // 원래 가려던 페이지 실행 차단
        }
        return true;
    }
}