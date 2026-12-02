package kh.rechargetech.mmm.member.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MemberPageController {

    @GetMapping("/mypage")
    public String myPage() {
        return "member/myPage";
    }

    @GetMapping("/mypage/edit")
    public String myInfoEdit() {
        return "member/myInfoEdit";
    }
}