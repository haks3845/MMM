package kh.rechargetech.mmm.member.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.member.model.service.MemberService;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/member")
@RequiredArgsConstructor
public class MemberViewController {

    private final MemberService memberService;

    // 회원가입 화면
    @GetMapping("/signup")
    public String signupPage() {
        return "member/signup";
    }

    // 회원가입 처리
    @PostMapping("/signup")
    public String signup(@RequestParam("memberId") String memberId,
                         @RequestParam("memberPw") String memberPw,
                         @RequestParam("memberPwCheck") String memberPwCheck,
                         @RequestParam("memberName") String memberName,
                         @RequestParam("nickname") String nickname,
                         Model model) {

        if (!memberPw.equals(memberPwCheck)) {
            model.addAttribute("error", "비밀번호가 일치하지 않습니다.");
            return "member/signup";
        }

        // TODO: memberService에 회원가입 메서드 추가 후 연결
        // memberService.signup(memberId, memberPw, memberName, nickname);

        return "redirect:/";   // 가입 후 메인으로 이동 (경로는 환경에 맞게 조정)
    }
    
    // 로그인 화면
    @GetMapping("/login")
    public String loginPage() {
        return "member/login";   // templates/member/login.html
    }
    
    // 내 정보 페이지 이동
    @GetMapping("/mypage")
 	public String myInfo(HttpSession session, Model model) {
     	Member loginUser = (Member)session.getAttribute("loginUser");
 
     	if(loginUser == null) {
            model.addAttribute("status", "LOGIN REQUIRED"); // 또는 "401"
            model.addAttribute("error", "로그인 후 이용해 주세요");
            model.addAttribute("desc", "회원 전용 서비스입니다.<br> 로그인 페이지로 이동하여 로그인 후 다시 이용해 주세요.");
            model.addAttribute("btnText", "로그인 페이지로 이동");
            model.addAttribute("btnUrl", "/member/login");
            return "error/error";
        }
        return "member/myPage";
 	}
    
    // 아이디/ 비밀번호 찾기(계정 찾기)
    @GetMapping("/find")
    public String findAccountPage() {
        return "member/findAccount";
    }
    
    //내 정보 수정
    @GetMapping("/mypage/edit")
    public String myInfoEdit(HttpSession session, Model model) {
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            model.addAttribute("status", "LOGIN REQUIRED");
            model.addAttribute("error", "로그인 후 이용해 주세요");
            model.addAttribute("desc", "회원 전용 서비스입니다.<br> 로그인 페이지로 이동하여 로그인 후 다시 이용해 주세요.");
            model.addAttribute("btnText", "로그인 페이지로 이동");
            model.addAttribute("btnUrl", "/member/login");
            return "error/error";
        }
        return "member/myInfoEdit";
    }
}