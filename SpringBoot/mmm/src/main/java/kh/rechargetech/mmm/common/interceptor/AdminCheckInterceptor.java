package kh.rechargetech.mmm.common.interceptor;

import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.member.model.vo.Member;

public class AdminCheckInterceptor implements HandlerInterceptor{
	 @Override
	    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
	        HttpSession session = request.getSession(false);
	        Member loginUser = (session != null) ? (Member) session.getAttribute("loginUser") : null;

	        // 1. 비로그인이거나 관리자가 아닌 경우 차단
	        // (※ Member.java의 관리자 구분 필드/메서드에 맞게 조건 수정: 예: getAdminYn(), getMemberGrade(), getRole() 등)
	        if (loginUser == null || !"Y".equals(loginUser.getIsAdmin())) { 
	            
	            // API(fetch) 비동기 요청인 경우 403 JSON/에러 응답
	            String uri = request.getRequestURI();
	            if (uri.startsWith("/api/admin") || "XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
	                response.sendError(HttpServletResponse.SC_FORBIDDEN, "관리자 권한이 없습니다.");
	                return false;
	            }

	            // 화면 접근인 경우 기존 에러 페이지로 포워딩
	            request.setAttribute("status", "403 FORBIDDEN");
	            request.setAttribute("error", "접근 권한이 없습니다.");
	            request.setAttribute("desc", "관리자만 접근할 수 있는 페이지입니다.");
	            request.setAttribute("btnText", "홈으로 이동");
	            request.setAttribute("btnUrl", "/");

	            request.getRequestDispatcher("/admin/error/need-login").forward(request, response);
	            return false;
	        }

	        return true; // 관리자면 통과
	    }
}
