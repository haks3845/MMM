package kh.rechargetech.mmm.common.scheduler;

import java.net.URI;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import kh.rechargetech.mmm.board.mapper.BoardMapper;
import kh.rechargetech.mmm.board.model.vo.Board;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class DrNoticeScheduler {
	
	private final BoardMapper boardMapper;

    @Value("${dr.api.base-url}")
    private String baseUrl;

    @Value("${ev.api.service-key}")
    private String serviceKey;

    // 스케줄러 ON/OFF 상태 스위치 (기본값: false = OFF 상태로 시작, 원하면 true로 변경)
    private final AtomicBoolean isRunning = new AtomicBoolean(false);

    // 외부(Controller)에서 현재 상태 조회용
    public boolean isRunning() {
        return isRunning.get();
    }

    // 외부(Controller)에서 상태 변경용 (ON <-> OFF)
    public void setRunning(boolean status) {
        this.isRunning.set(status);
        System.out.println("[국민DR 스케줄러 상태 변경] -> " + (status ? "ON (활성화)" : "OFF (중지)"));
    }

    // 테스트용 10초 주기 (테스트 끝나면 15분으로 고치도록 15분인 이유도 생각해보도록)
    @Scheduled(fixedDelay = 10000)
    public void testFetchDrSchedule() {
        // 1. 스위치가 꺼져 있으면 트래픽 쓰지 않고 바로 리턴
        if (!isRunning.get()) {
            return;
        }

        try {
            URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                    .queryParam("serviceKey", serviceKey)
                    .queryParam("pageNo", 1)
                    .queryParam("numOfRows", 5)
                    .queryParam("dataType", "json")
                    .build(true)
                    .toUri();

            RestTemplate restTemplate = new RestTemplate();
            String response = restTemplate.getForObject(uri, String.class);

            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response);

            String resultCode = root.path("response").path("header").path("resultCode").asString("");
            if (!"00".equals(resultCode)) {
                System.out.println("[국민DR API 응답 오류] 코드: " + resultCode);
                return;
            }

            JsonNode items = root.path("response").path("body").path("items").path("item");
            System.out.println("====== [국민DR 최신 발령내역 조회 성공] ======");
            
            if (items.isArray()) {
//                for (JsonNode item : items) {
            	 // 배열의 맨 끝(가장 과거 데이터)부터 거꾸로 순회하며 INSERT
                for (int i = items.size() - 1; i >= 0; i--) {
                	JsonNode item = items.get(i);
                	
                    String date = item.path("date").asString("");
                    String startTm = item.path("startTm").asString("");
                    String endTm = item.path("endTm").asString("");
                    String duration = item.path("duration").asString("");

                    String title = String.format("[국민DR 발령] %s (%s ~ %s)", date, startTm, endTm);
                    String content = String.format(
                        "국민DR(수요반응) 발령 안내입니다.\n\n- 발령일자: %s\n- 감축시간: %s ~ %s (총 %s)",
                        date, startTm, endTm, duration
                    );

                    if (boardMapper.countDrNoticeByTitle(title) == 0) {
                        Board board = new Board();
                        board.setBoardTitle(title);
                        board.setBoardCon(content);
                        board.setBoardType(2); 											// 공지/DR알람 게시판 번호 확인 필요
                        board.setMemberNo(154);  										// 관리자 회원 번호 확인 필요
                                         
                        boardMapper.insertBoard(board);
                        System.out.println("[국민DR 자동 등록 완료] " + title);
                    }
                }
            }
//            if (items.isArray()) {
//                for (JsonNode item : items) {
//                    System.out.printf("발령일자: %s | 시간: %s ~ %s (감축시간: %s)%n",
//                            item.path("date").asString(""),
//                            item.path("startTm").asString(""),
//                            item.path("endTm").asString(""),
//                            item.path("duration").asString(""));
//                }
//            }
            System.out.println("==============================================");

        } catch (Exception e) {
            System.err.println("[국민DR 스케줄러 예외 발생]: " + e.getMessage());
        }
    }
}