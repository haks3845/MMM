package kh.rechargetech.mmm;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
public class WebConfig implements WebMvcConfigurer {
	
	@Value("${file.upload.profile-dir}")
	private String profileDir;
	
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:3000", "http://localhost:5173") // 리액트 개발 서버 주소
                .allowedMethods("GET", "POST", "PUT", "DELETE");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 웹에서 /profile/파일명 으로 요청하면 D:/mmmFileData/profile/ 에서 파일을 찾아서 보내줌
        registry.addResourceHandler("/profile/**")
                .addResourceLocations("file:///D:/mmmFileData/profile/");
    }
}