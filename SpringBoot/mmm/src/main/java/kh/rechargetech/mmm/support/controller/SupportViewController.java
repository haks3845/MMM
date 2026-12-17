package kh.rechargetech.mmm.support.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/support")
public class SupportViewController {

    // 고객센터 메인 (FAQ + 1:1 문의 안내)
    @GetMapping("/main")
    public String supportMain() {
        return "support/support";
    }
}