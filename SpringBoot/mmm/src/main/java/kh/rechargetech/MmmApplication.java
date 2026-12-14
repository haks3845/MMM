package kh.rechargetech;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
// 실시간 DR 발령 정보를 전달받기 위한 스케줄러 활성화
@EnableScheduling
public class MmmApplication {

	public static void main(String[] args) {
		SpringApplication.run(MmmApplication.class, args);
	}

}
