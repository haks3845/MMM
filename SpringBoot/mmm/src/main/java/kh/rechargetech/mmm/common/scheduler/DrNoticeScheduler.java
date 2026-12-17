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
    private final AtomicBoolean isRunning = new AtomicBoolean(true);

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
    @Scheduled(fixedDelay = 900000)
    public void testFetchDrSchedule() {
        // 1. 스위치가 꺼져 있으면 트래픽 쓰지 않고 바로 리턴
        if (!isRunning.get()) {
            return;
        }

        try {
        	// 공공데이터 포털 국민DR API 요청 URI 조립
            URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                    .queryParam("serviceKey", serviceKey)
                    .queryParam("pageNo", 1)
                    .queryParam("numOfRows", 5)
                    .queryParam("dataType", "json")
                    .build(true)
                    .toUri();
            // API 호출 및 JSON 문자열 수신
            RestTemplate restTemplate = new RestTemplate();
            String response = restTemplate.getForObject(uri, String.class);
            // 응답 JSON에서 결과 코드 확인("00"이 아니면 실패로 간주하고 중단)
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response);

            String resultCode = root.path("response").path("header").path("resultCode").asString("");
            if (!"00".equals(resultCode)) {
                System.out.println("[국민DR API 응답 오류] 코드: " + resultCode);
                return;
            }
            // 발령 목록(item 배열) 추출
            JsonNode items = root.path("response").path("body").path("items").path("item");
            System.out.println("====== [국민DR 최신 발령내역 조회 성공] ======");
            
            if (items.isArray()) {
            	// 배열의 맨 끝(가장 과거 데이터)부터 거꾸로 순회하며 INSERT
                for (int i = items.size() - 1; i >= 0; i--) {
                	JsonNode item = items.get(i);
                	
                    String date = item.path("date").asString("");
                    String startTm = item.path("startTm").asString("");
                    String endTm = item.path("endTm").asString("");
                    String duration = item.path("duration").asString("");
                    // 제목 및 본문 포맷 구성
                    String title = String.format("[국민DR 발령] %s (%s ~ %s)", date, startTm, endTm);
                    String content = String.format(
                        "국민DR(수요반응) 발령 안내입니다.\n\n- 발령일자: %s\n- 감축시간: %s ~ %s (총 %s)",
                        date, startTm, endTm, duration
                    );
                    // 동일 제목의 DR 공지가 이미 있으면 중복 등록 방지
                    if (boardMapper.countDrNoticeByTitle(title) == 0) {
                        Board board = new Board();
                        board.setBoardTitle(title);
                        board.setBoardCon(content);
                        board.setBoardType(2);											// DR 알람 게시판 타입
                        board.setMemberNo(154);											// 관리자 회원 번호

                        // 1. "20261124" 형태의 문자열을 날짜(Date)로 변환하여 세팅(yyyyMMdd 문자열을 발령일 기준 SQL Date로 변환해 등록일에 반영)
                        java.time.LocalDate localDate = java.time.LocalDate.parse(
                            date, java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")
                        );
                        board.setBoardDate(java.sql.Date.valueOf(localDate));

                        // 2. 기존 insertBoard 대신 새로 만든 insertDrBoard 호출(발령일 지정이 가능한 전용 INSERT 쿼리 호출)
                        boardMapper.insertDrBoard(board);
                        // 네트워크/파싱/DB 오류 발생 시 스케줄러 전체가 죽지 않도록 로그만 남김
                        System.out.println("[국민DR 자동 등록 완료] " + title);
                    }
            
                }
            }
            System.out.println("==============================================");
        } catch (Exception e) {
            System.err.println("[국민DR 스케줄러 예외 발생]: " + e.getMessage());
        }
    }
}