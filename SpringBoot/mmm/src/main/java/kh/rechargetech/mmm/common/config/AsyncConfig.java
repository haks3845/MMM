package kh.rechargetech.mmm.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

// 부트가 기본으로 제공하는 스레드 사용을 위해 빈 클래스만 둠

@Configuration
@EnableAsync
public class AsyncConfig {
	
}