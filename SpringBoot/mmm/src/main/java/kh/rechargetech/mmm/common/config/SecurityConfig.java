package kh.rechargetech.mmm.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

// Security 관련 설정

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())  // CSRF 보호 일시 비활성화 (개발 단계 편의용)
            
            // 시큐리티 필터는 통과하되, 모든 URL을 로그인 없이 접근 허용
            .authorizeHttpRequests(
            		auth -> auth.anyRequest()
            					.permitAll()
            );

        return http.build(); // -> 이 빌드를 @Bean으로 올려서 스프링부트가 관리한다.
    }

    @Bean
    public BCryptPasswordEncoder getPasswordEncoder() {
    	return new BCryptPasswordEncoder();
    }
}