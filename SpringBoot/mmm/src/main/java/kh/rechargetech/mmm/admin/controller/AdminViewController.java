package kh.rechargetech.mmm.admin.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminViewController {
    @RequestMapping("/error/need-login")
    public String needLogin() {
        return "error/error";
    }

    @GetMapping("/main")
    public String adminMain() {
        return "admin/main";
    }
}
