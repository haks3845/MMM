package kh.rechargetech.mmm.map.service;

import kh.rechargetech.mmm.map.mapper.StationMapper;
import kh.rechargetech.mmm.map.model.vo.ChargeStation;
import kh.rechargetech.mmm.map.model.vo.ChargerDetail;
import kh.rechargetech.mmm.map.model.vo.StationMapPin;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class StationService {

    private final StationMapper stationMapper;
    private final ObjectMapper objectMapper;
    private final RestClient restClient = RestClient.create();

    @Value("${ev.api.base-url}")
    private String baseUrl;

    @Value("${ev.api.service-key}")
    private String serviceKey;

    // 스레드가 정상적으로 데이터를 받아오면 DB에 적재함
    @Transactional
    public int insertStationList(String jsonString) {
        int result = 0;

        try {
            JsonNode rootNode = objectMapper.readTree(jsonString);
            JsonNode itemArrayNode = rootNode.path("items").path("item");

            if (itemArrayNode.isArray() && !itemArrayNode.isEmpty()) {
                List<ChargeStation> stationList = objectMapper.readValue(
                        itemArrayNode.toString(),
                        new TypeReference<ArrayList<ChargeStation>>() {}
                );

                result = stationMapper.insertStationList(stationList);

                if (result >= 0) {
                    log.info("🚀 [DB 성공] 전기차 충전소 데이터 {}건 저장/업데이트 완료.", stationList.size());
                }
            } else {
                log.warn("⚠️ 파싱할 충전기 데이터(item)가 존재하지 않습니다.");
            }

        } catch (Exception e) {
            log.error("❌ [에러] 서비스 내 JSON 파싱 및 DB 저장 중 예외 발생", e);
            throw new RuntimeException("충전소 데이터 저장 중 오류 발생", e);
        }

        return result;
    }

    // 리액트 네이버 지도 API에 충전소 위치 핀을 찍기 위한 위치를 전달받음
    public List<StationMapPin> getPins(double minLat, double minLng, double maxLat, double maxLng, int zoom, String plusDrOnly) {
        if (zoom >= 15) return stationMapper.selectStations(minLat, minLng, maxLat, maxLng, plusDrOnly);
        if (zoom >= 13) return stationMapper.selectGridClusters(minLat, minLng, maxLat, maxLng, plusDrOnly);
        if (zoom >= 11) return stationMapper.selectSigunguClusters(minLat, minLng, maxLat, maxLng, plusDrOnly);
        return stationMapper.selectSidoClusters(minLat, minLng, maxLat, maxLng, plusDrOnly);
    }

    // 충전소 클릭 시 DB의 충전기 기본 정보 + 공공데이터 실시간 상태 병합 반환
    public List<ChargerDetail> getChargers(String statId) {
        // DB에서 충전기 기본 목록 조회
        List<ChargerDetail> chargers = stationMapper.selectChargersByStation(statId);
        if (chargers == null || chargers.isEmpty()) {
            return chargers;
        }

        // 공공데이터포털 getChargerStatus 호출해서 실시간 상태 조회
        Map<String, String> realtimeStatusMap = fetchRealtimeStatusMap(statId);

        // 실시간 상태가 있으면 DB CHARGER_STAT테이블 명칭으로 덮어쓰기
        if (!realtimeStatusMap.isEmpty()) {
            // DB의 CHARGER_STAT 테이블을 <stat, statNm> 맵으로 변환
            Map<String, String> statNameMap = new HashMap<>();
            for (Map<String, String> row : stationMapper.selectAllChargerStats()) {
                statNameMap.put(String.valueOf(row.get("stat")), row.get("statNm"));
            }

            for (ChargerDetail charger : chargers) {
                String latestStat = realtimeStatusMap.get(charger.getChgerId());
                if (latestStat != null && !latestStat.isBlank()) {
                    charger.setStat(latestStat);
                    charger.setStatNm(statNameMap.getOrDefault(latestStat, statNameMap.getOrDefault("0", "알수없음")));
                }
            }
        }

        return chargers;
    }

    // 특정 statId의 실시간 충전기 상태만 공공데이터 API에서 조회
    private Map<String, String> fetchRealtimeStatusMap(String statId) {
        Map<String, String> statMap = new HashMap<>();
        try {
            // 기존 getChargerInfo URL을 getChargerStatus로 치환하여 사용
            String statusUrl = baseUrl.replace("getChargerInfo", "getChargerStatus");

            URI uri = UriComponentsBuilder.fromUriString(statusUrl)
                    .queryParam("serviceKey", serviceKey)
                    .queryParam("pageNo", 1)
                    .queryParam("numOfRows", 100)
                    .queryParam("statId", statId)
                    .queryParam("dataType", "JSON")
                    .build(true)
                    .toUri();

            String jsonResult = restClient.get()
                    .uri(uri)
                    .header("Accept", "application/json")
                    .retrieve()
                    .body(String.class);

            JsonNode rootNode = objectMapper.readTree(jsonResult);
            JsonNode itemArrayNode = rootNode.path("items").path("item");

            if (itemArrayNode.isArray()) {
                for (JsonNode item : itemArrayNode) {
                    String chgerId = item.path("chgerId").asText();
                    String stat = item.path("stat").asText();
                    statMap.put(chgerId, stat);
                }
            }
        } catch (Exception e) {
            log.warn("⚠️ 실시간 충전기 상태 조회 실패 (statId: {}) - DB 기존 값으로 대체합니다. 사유: {}", statId, e.getMessage());
        }
        return statMap;
    }

    
}