package kh.rechargetech.mmm.common.config;

import kh.rechargetech.mmm.common.interceptor.MemberStatusInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import kh.rechargetech.mmm.common.interceptor.DirectAccessInterceptor;
import kh.rechargetech.mmm.common.interceptor.LogInterceptor;
import kh.rechargetech.mmm.common.interceptor.LoginCheckInterceptor;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
	
    // 내부에 매퍼 주입을 위해 얘도 준비해야댐
	private final MemberStatusInterceptor memberStatusInterceptor;

    WebMvcConfig(MemberStatusInterceptor memberStatusInterceptor) {
        this.memberStatusInterceptor = memberStatusInterceptor;
    }

    @Override
	public void addInterceptors(InterceptorRegistry registry) {
//		registry.addInterceptor(new TestInterceptor())	// 인터셉터 등록
//				.addPathPatterns("/**");				// 가로챌 URL패턴
		
		registry.addInterceptor(new LogInterceptor())
				.addPathPatterns("/api/member/login");

		// 로그인 하고 해야 하는 기능들 에러페이지로 포워딩 인터셉터
        registry.addInterceptor(new LoginCheckInterceptor())
            .addPathPatterns("/admin/**", "/member/mypage/**", "/board/write")
            .excludePathPatterns("/admin/error/need-login", "/member/login", "/css/**", "/js/**");
        
        // 사용자가 주소창 편집을 통해 사이트 탐색을 막는 인터셉터
        registry.addInterceptor(new DirectAccessInterceptor())
            .addPathPatterns("/board/edit/**", "/board/delete/**");
        
        // 사용자 로그인 정보가 유효하지 않을때가 있음 -> 접근 차단
        registry.addInterceptor(memberStatusInterceptor)
            .addPathPatterns("/**")
            .excludePathPatterns("/css/**", "/js/**", "/images/**", "/error/**", "/member/login", "/member/logout");
	}
}
