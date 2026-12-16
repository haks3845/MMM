package kh.rechargetech.mmm.map.service;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Service
public class WeatherService {

    @Value("${ev.api.service-key}")
    private String serviceKey;

    @Value("${wt.api.base-url}")
    private String baseUrl;

    private final RestClient restClient = RestClient.create();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public String getWeatherOverlayType(double lat, double lon) {
        try {
            // 위경도 -> 기상청 격자 X, Y 변환
            int[] grid = convertToGrid(lat, lon);
            int nx = grid[0];
            int ny = grid[1];

            // 발표일자(base_date), 발표시각(base_time) 계산 (매시 45분 이후부터 해당 시각 30분 데이터 조회 가능)
            LocalDateTime now = LocalDateTime.now();
            if (now.getMinute() < 45) {
                now = now.minusHours(1);
            }
            String baseDate = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            String baseTime = now.format(DateTimeFormatter.ofPattern("HH")) + "30";

            URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                    .queryParam("serviceKey", serviceKey)
                    .queryParam("pageNo", "1")
                    .queryParam("numOfRows", "60")
                    .queryParam("dataType", "JSON")
                    .queryParam("base_date", baseDate)
                    .queryParam("base_time", baseTime)
                    .queryParam("nx", nx)
                    .queryParam("ny", ny)
                    .build(true) // 이미 인코딩된 serviceKey가 이중 인코딩되지 않도록 true 설정
                    .toUri();

            //log.info("기상청 API 호출 URI: {}", uri);

            // API 호출 및 JSON 파싱
            String responseBody = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(String.class);

            return parseWeatherFromJson(responseBody);

        } catch (Exception e) {
            log.error("기상청 날씨 조회 중 오류 발생: ", e);
            return "clear";
        }
    }

    private String parseWeatherFromJson(String jsonResponse) throws Exception {
        JsonNode root = objectMapper.readTree(jsonResponse);
        JsonNode items = root.path("response").path("body").path("items").path("item");

        if (!items.isArray() || items.isEmpty()) {
            log.warn("기상청 응답 데이터가 비어있습니다. 응답 전문: {}", jsonResponse);
            return "clear";
        }

        // 가장 빠른 예보 시각(fcstTime) 기준 추출
        String targetFcstTime = items.get(0).path("fcstTime").asString();
        String pty = "0"; // 강수형태 (0: 없음, 1: 비, 2: 비/눈, 3: 눈, 5: 빗방울, 6: 빗방울눈날림, 7: 눈날림)
        String sky = "1"; // 하늘상태 (1: 맑음, 3: 구름많음, 4: 흐림)

        for (JsonNode item : items) {
            if (targetFcstTime.equals(item.path("fcstTime").asString())) {
                String category = item.path("category").asString();
                String fcstValue = item.path("fcstValue").asString();

                if ("PTY".equals(category)) {
                    pty = fcstValue;
                } else if ("SKY".equals(category)) {
                    sky = fcstValue;
                }
            }
        }

        log.info("파싱 결과 [예보시각: {}] -> PTY(강수): {}, SKY(하늘): {}", targetFcstTime, pty, sky);

        // 1순위: 강수형태(PTY) 체크
        switch (pty) {
            case "1":
            case "2":
            case "5":
            case "6":
                return "rain";
            case "3":
            case "7":
                return "snow";
        }

        // 2순위: 비/눈이 안 올 때 하늘상태(SKY) 체크
        if ("1".equals(sky)) {
            return "clear";
            //return "sunny";
        } else if ("3".equals(sky) || "4".equals(sky)) {
            return "cloudy";
        }

        return "clear";
    }

    /**
     * 위경도 -> 기상청 격자 좌표(nx, ny) 변환 (기상청 표준 LCC 투영법)
     */
    private int[] convertToGrid(double lat, double lon) {
        double RE = 6371.00877; // 지구 반경(km)
        double GRID = 5.0;      // 격자 간격(km)
        double SLAT1 = 30.0;    // 투영 위도1(degree)
        double SLAT2 = 60.0;    // 투영 위도2(degree)
        double OLON = 126.0;    // 기준점 경도(degree)
        double OLAT = 38.0;     // 기준점 위도(degree)
        double XO = 43;         // 기준점 X좌표(GRID)
        double YO = 136;        // 기준점 Y좌표(GRID)

        double DEGRAD = Math.PI / 180.0;

        double re = RE / GRID;
        double slat1 = SLAT1 * DEGRAD;
        double slat2 = SLAT2 * DEGRAD;
        double olon = OLON * DEGRAD;
        double olat = OLAT * DEGRAD;

        double sn = Math.tan(Math.PI * 0.25 + slat2 * 0.5) / Math.tan(Math.PI * 0.25 + slat1 * 0.5);
        sn = Math.log(Math.cos(slat1) / Math.cos(slat2)) / Math.log(sn);
        double sf = Math.tan(Math.PI * 0.25 + slat1 * 0.5);
        sf = Math.pow(sf, sn) * Math.cos(slat1) / sn;
        double ro = Math.tan(Math.PI * 0.25 + olat * 0.5);
        ro = re * sf / Math.pow(ro, sn);

        double ra = Math.tan(Math.PI * 0.25 + lat * DEGRAD * 0.5);
        ra = re * sf / Math.pow(ra, sn);
        double theta = lon * DEGRAD - olon;
        if (theta > Math.PI) theta -= 2.0 * Math.PI;
        if (theta < -Math.PI) theta += 2.0 * Math.PI;
        theta *= sn;

        int nx = (int) Math.floor(ra * Math.sin(theta) + XO + 0.5);
        int ny = (int) Math.floor(ro - ra * Math.cos(theta) + YO + 0.5);

        return new int[]{nx, ny};
    }
}