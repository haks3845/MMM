package kh.rechargetech.mmm.common.interceptor;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.member.mapper.MemberMapper;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class MemberStatusInterceptor implements HandlerInterceptor {

    private final MemberMapper memberMapper; // 또는 MemberService

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);

        if (session != null && session.getAttribute("loginMember") != null) {
            Member loginMember = (Member) session.getAttribute("loginMember");

            // DB에서 해당 회원의 최신 상태(STATUS) 조회 (예: "Y", "N", 또는 삭제되어 null)
            String currentStatus = memberMapper.loginMember(loginMember).getStatus();

            if (currentStatus == null || !"Y".equals(currentStatus)) {
                // 강제 로그아웃 처리
                session.invalidate();
                
                request.setAttribute("status", "ACCOUNT UNAVAILABLE");
                request.setAttribute("error", "이용이 제한되거나 탈퇴된 계정입니다");
                request.setAttribute("desc", "탈퇴 처리되었거나 관리자에 의해 이용이 정지된 계정입니다.<br>로그인 페이지로 이동하거나 고객센터로 문의해 주세요.");
                request.setAttribute("btnText", "로그인 페이지로 이동");
                request.setAttribute("btnUrl", "/member/login");

                request.getRequestDispatcher("/admin/error/need-login").forward(request, response);
                return false;
            }
        }
        return true;
    }
}