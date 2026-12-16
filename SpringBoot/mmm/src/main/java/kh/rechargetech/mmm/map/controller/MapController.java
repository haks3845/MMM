package kh.rechargetech.mmm.map.controller;

import kh.rechargetech.mmm.map.model.vo.ChargerDetail;
import kh.rechargetech.mmm.map.model.vo.StationMapPin;
import kh.rechargetech.mmm.map.service.EvDataSyncService;
import kh.rechargetech.mmm.map.service.StationService;
import kh.rechargetech.mmm.map.service.WeatherService;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/map")
@RequiredArgsConstructor
public class MapController {

    // 스프링 부트에서 서비스를 주입받기 위한 필드 선언 (소문자 시작)
    private final EvDataSyncService evDataSyncService;
    private final StationService stationService;
    private final WeatherService weatherService;

    // 충전소 수동 동기화 API
    @PostMapping("/sync")
    public ResponseEntity<String> startStationSync(HttpSession session) {
        Member user = (Member) session.getAttribute("loginUser");
        if (user == null || !"Y".equals(user.getIsAdmin())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("관리자만 사용할 수 있습니다.");
        }

        if (evDataSyncService.prepareSync()) {
            // 외부(Controller)에서 호출하므로 Spring @Async 프록시가 정상 작동!
            evDataSyncService.executeSyncAsync();
            return ResponseEntity.ok("충전소 데이터 백그라운드 동기화가 시작되었습니다.");
        } else {
            return ResponseEntity.status(409).body("이미 데이터 동기화가 진행 중입니다.");
        }
    }

    // 충전소 동기화 중단 API
    @PostMapping("/sync/stop")
    public ResponseEntity<String> stopStationSync(HttpSession session) {
        Member user = (Member) session.getAttribute("loginUser");
        if (user == null || !"Y".equals(user.getIsAdmin())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("관리자만 사용할 수 있습니다.");
        }

        boolean stopped = evDataSyncService.stopSync();
        if (stopped) {
            return ResponseEntity.ok("동기화 중단 요청을 보냈습니다. (1초 내 종료)");
        } else {
            return ResponseEntity.badRequest().body("현재 실행 중인 동기화 작업이 없습니다.");
        }
    }

    // 리액트 지도 영역 조회 API
    @GetMapping("/bounds")
    public Map<String, Object> getMapBounds(@RequestParam("minLat") double minLat, @RequestParam("minLng") double minLng, @RequestParam("maxLat") double maxLat, @RequestParam("maxLng") double maxLng,
            @RequestParam("zoom") int zoom, @RequestParam(value = "plusDrOnly", defaultValue = "N") String plusDrOnly) {

        System.out.printf("지도 범위 수신 -> 위도: %f ~ %f, 경도: %f ~ %f, plusDrOnly: %s%n", minLat, maxLat, minLng, maxLng, plusDrOnly);

        List<StationMapPin> pins = stationService.getPins(minLat, minLng, maxLat, maxLng, zoom, plusDrOnly);
        double centerLat = (minLat + maxLat) / 2.0;
        double centerLng = (minLng + maxLng) / 2.0;
        String weather = weatherService.getWeatherOverlayType(centerLat, centerLng);
        return Map.of("pins", pins, "weather", weather);
    }

    @GetMapping("/stations/chargers")
    public List<ChargerDetail> getChargers(@RequestParam("statId") String statId) {
        return stationService.getChargers(statId);
    }
}
