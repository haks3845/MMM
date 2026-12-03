package kh.rechargetech.mmm.raspberry.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicBoolean;

@RestController
public class RaspberryController {

    private static final int MAX_HISTORY = 20;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Map<String, Deque<Map<String, Object>>> historyByUser = new ConcurrentHashMap<>();

    // 기기 하나 기준의 전역 감축 요청 상태 (버튼으로 변경, 파이가 /raspData 응답으로 읽음)
    private final AtomicBoolean reductionRequested = new AtomicBoolean(false);

    @PostMapping("/raspData")
    public ResponseEntity<Map<String, Object>> receiveRaspData(@RequestBody Map<String, Object> rawPayload) {
        String userId = extractString(rawPayload, "default", "userId", "user_id", "memberId", "id");
        String deviceId = extractString(rawPayload, "RPI-01", "deviceId", "device_id", "raspId");

        double currentWatt = extractDouble(rawPayload, 0.0, "electricPower", "current_power", "currentWatt", "watt", "power", "value");
        double currentAmp = extractDouble(rawPayload, 0.0, "electricCurrent", "current_amp", "currentAmp", "amp");
        double cumulativeEnergy = extractDouble(rawPayload, 0.0, "energy", "cumulative_energy", "cumulativeEnergy", "accumulatedKwh");
        boolean drActive = extractBoolean(rawPayload, false, "drActive", "dr_active", "drOn", "dr", "reduction");
        String timestamp = extractString(rawPayload, LocalTime.now().format(TIME_FORMATTER), "timestamp", "time", "measuredAt");

        Map<String, Object> point = new LinkedHashMap<>();
        point.put("userId", userId);
        point.put("deviceId", deviceId);
        point.put("currentWatt", currentWatt);
        point.put("currentAmp", currentAmp);
        point.put("cumulativeEnergy", cumulativeEnergy);
        point.put("drActive", drActive);
        point.put("timestamp", timestamp);

        Deque<Map<String, Object>> queue = historyByUser.computeIfAbsent(userId, k -> new ConcurrentLinkedDeque<>());

        synchronized (queue) {
            queue.addLast(point);
            while (queue.size() > MAX_HISTORY) {
                queue.pollFirst();
            }
        }

        // System.out.println("[/raspData 수신] " + point);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "OK");
        // 파이가 이 값을 읽어서 감축 모드를 전환함 (반드시 boolean)
        response.put("reduction", reductionRequested.get());
        response.put("received", point);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/raspberry/realtime")
    public ResponseEntity<List<Map<String, Object>>> getRealtimeData(@RequestParam(name = "userId", defaultValue = "default") String userId) {
        Deque<Map<String, Object>> queue = historyByUser.get(userId);

        if ((queue == null || queue.isEmpty()) && !"default".equals(userId)) {
            queue = historyByUser.get("default");
        }

        if (queue == null) {
            return ResponseEntity.ok(Collections.emptyList());
        }

        synchronized (queue) {
            return ResponseEntity.ok(new ArrayList<>(queue));
        }
    }

    // 현재 감축 요청 상태 조회 (마이페이지 버튼 초기화용)
    @GetMapping("/api/raspberry/reduction")
    public ResponseEntity<Map<String, Object>> getReduction() {
        return ResponseEntity.ok(Map.of("reduction", reductionRequested.get()));
    }

    // 감축 ON/OFF 설정 (마이페이지 버튼 클릭 시)
    @PostMapping("/api/raspberry/reduction")
    public ResponseEntity<Map<String, Object>> setReduction(@RequestBody Map<String, Object> body) {
        boolean on = extractBoolean(body, false, "reduction", "on");
        reductionRequested.set(on);
        return ResponseEntity.ok(Map.of("reduction", on));
    }

    private String extractString(Map<String, Object> map, String defaultValue, String... keys) {
        if (map == null) {
            return defaultValue;
        }
        for (String key : keys) {
            Object val = map.get(key);
            if (val != null && !String.valueOf(val).isBlank()) {
                return String.valueOf(val).trim();
            }
        }
        return defaultValue;
    }

    private double extractDouble(Map<String, Object> map, double defaultValue, String... keys) {
        if (map == null) {
            return defaultValue;
        }
        for (String key : keys) {
            Object val = map.get(key);
            if (val instanceof Number) {
                return ((Number) val).doubleValue();
            }
            if (val != null) {
                try {
                    return Double.parseDouble(String.valueOf(val).trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return defaultValue;
    }

    private boolean extractBoolean(Map<String, Object> map, boolean defaultValue, String... keys) {
        if (map == null) {
            return defaultValue;
        }
        for (String key : keys) {
            Object val = map.get(key);
            if (val instanceof Boolean) {
                return (Boolean) val;
            }
            if (val instanceof Number) {
                return ((Number) val).intValue() != 0;
            }
            if (val != null) {
                String str = Objects.toString(val, "").trim().toLowerCase(Locale.ROOT);
                if ("true".equals(str) || "on".equals(str) || "1".equals(str) || "y".equals(str)) {
                    return true;
                }
                if ("false".equals(str) || "off".equals(str) || "0".equals(str) || "n".equals(str)) {
                    return false;
                }
            }
        }
        return defaultValue;
    }
}
