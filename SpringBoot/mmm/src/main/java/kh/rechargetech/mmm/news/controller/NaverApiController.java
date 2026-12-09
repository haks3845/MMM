package kh.rechargetech.mmm.news.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import kh.rechargetech.mmm.map.service.EvDataSyncService;
import kh.rechargetech.mmm.map.service.StationService;
import kh.rechargetech.mmm.news.model.vo.NaverNewsData;
import kh.rechargetech.mmm.news.service.NaverApiService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/news")
@RequiredArgsConstructor
public class NaverApiController {

    private final NaverApiService naverApiService;

    @GetMapping("/main")
    public List<NaverNewsData> mainNews() {
        return naverApiService.mainNews();
    }
}