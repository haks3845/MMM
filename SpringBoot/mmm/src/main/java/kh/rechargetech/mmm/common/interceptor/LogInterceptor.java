package kh.rechargetech.mmm.common.interceptor;

import org.jspecify.annotations.Nullable;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.extern.slf4j.Slf4j;

//로그인 기록 남기는 인터셉터

@Slf4j
public class LogInterceptor implements HandlerInterceptor {
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, @Nullable Exception ex) throws Exception {
        HttpSession session = request.getSession(false);

        if (session != null) {
            Member loginUser = (Member) session.getAttribute("loginUser");
            if (loginUser != null && "N".equals(loginUser.getIsAdmin())) {
                log.debug(loginUser.getMemberId());
            }
        }
    }
}
