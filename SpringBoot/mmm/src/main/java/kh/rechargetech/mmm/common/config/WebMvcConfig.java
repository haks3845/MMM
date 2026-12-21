package kh.rechargetech.mmm.common.config;

import kh.rechargetech.mmm.common.interceptor.MemberStatusInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import kh.rechargetech.mmm.common.interceptor.AdminCheckInterceptor;
import kh.rechargetech.mmm.common.interceptor.DirectAccessInterceptor;
import kh.rechargetech.mmm.common.interceptor.LogInterceptor;
import kh.rechargetech.mmm.common.interceptor.LoginCheckInterceptor;

// 타 호스트 주소 매핑, 정적 파일 경로 매핑, 인터셉터 등록 

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
	
    // 내부에 매퍼 주입을 위해 얘도 준비해야댐
	private final MemberStatusInterceptor memberStatusInterceptor;

    WebMvcConfig(MemberStatusInterceptor memberStatusInterceptor) {
        this.memberStatusInterceptor = memberStatusInterceptor;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                //.allowedOrigins("http://localhost:3000", "http://localhost:5173") // 리액트 개발 서버 주소
                .allowedOriginPatterns("*") // 어디서든 접속 가능하게
                .allowedMethods("GET", "POST", "PUT", "DELETE");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 웹에서 /profile/파일명 으로 요청하면 D:/mmmFileData/profile/ 에서 파일을 찾아서 보내줌
        registry.addResourceHandler("/profile/**")
                .addResourceLocations("file:///D:/mmmFileData/profile/");
    }
    
    @Override
	public void addInterceptors(InterceptorRegistry registry) {
//		registry.addInterceptor(new TestInterceptor())	// 인터셉터 등록
//				.addPathPatterns(String URL);			// 가로챌 URL패턴
//              .excludePathPatterns(String URL);       // 예외인 URL패턴
		
		registry.addInterceptor(new LogInterceptor())
				.addPathPatterns("/api/member/login");
        
        // 사용자 로그인 정보가 유효하지 않을때가 있음 -> 접근 차단
        registry.addInterceptor(memberStatusInterceptor)
            .addPathPatterns("/**")
            .excludePathPatterns("/css/**", "/js/**", "/images/**", "/error/**", "/member/login", "/member/logout");

		// 로그인 하고 해야 하는 기능들 에러페이지로 포워딩 인터셉터
        registry.addInterceptor(new LoginCheckInterceptor())
            .addPathPatterns("/admin/**", "/member/mypage/**", "/board/write")
            .excludePathPatterns("/admin/error/need-login", "/member/login", "/css/**", "/js/**");
        
        // url 경로를 통해 관리자 페이지로 접속 방지
        registry.addInterceptor(new AdminCheckInterceptor())
        		.addPathPatterns("/admin/**", "/api/admin/**")
        		.excludePathPatterns("/admin/error/need-login", "/css/**", "/js/**", "/images/**");
        
        // 사용자가 주소창 편집을 통해 사이트 탐색을 막는 인터셉터
        registry.addInterceptor(new DirectAccessInterceptor())
            .addPathPatterns("/board/edit/**", "/board/delete/**");
	}
    
    
}
