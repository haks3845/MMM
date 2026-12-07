package kh.rechargetech.mmm.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import kh.rechargetech.mmm.common.interceptor.LogInterceptor;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
	
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
//		registry.addInterceptor(new TestInterceptor())	// 인터셉터 등록
//				.addPathPatterns("/**");				// 가로챌 URL패턴
		
		registry.addInterceptor(new LogInterceptor())
				.addPathPatterns("/api/member/login");
	}
}
