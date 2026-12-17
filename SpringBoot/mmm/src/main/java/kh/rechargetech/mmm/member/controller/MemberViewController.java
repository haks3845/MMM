package kh.rechargetech.mmm.member.controller;

import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.member.model.vo.Member;
import kh.rechargetech.mmm.member.service.MemberService;
import kh.rechargetech.mmm.scrap.service.ScrapService;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/member")
@RequiredArgsConstructor
public class MemberViewController {

	private final MemberService memberService;
	private final ScrapService scrapService;
	
	// 회원가입 화면
	@GetMapping("/signup")
	public String signupPage() {
		return "member/signup";
	}

	// 로그인 화면
	@GetMapping("/login")
	public String loginPage() {
		return "member/login"; // templates/member/login.html
	}

	// 내 정보 페이지 이동
	@GetMapping("/mypage")
	public String myInfo(HttpSession session, Model model) {
		Member loginUser = (Member) session.getAttribute("loginUser");

		if (loginUser == null) {
			model.addAttribute("status", "LOGIN REQUIRED"); // 또는 "401"
			model.addAttribute("error", "로그인 후 이용해 주세요");
			model.addAttribute("desc", "회원 전용 서비스입니다.<br> 로그인 페이지로 이동하여 로그인 후 다시 이용해 주세요.");
			model.addAttribute("btnText", "로그인 페이지로 이동");
			model.addAttribute("btnUrl", "/member/login");
			return "error/error";
		}
		
		// 마이페이지 메서드 내부에 추가
		Map<String, Object> scrapSummary = scrapService.getFolderSummary(loginUser.getMemberId());
		model.addAttribute("scrapCount", scrapSummary.get("totalCount"));
		
		return "member/myPage";
	}

	// 아이디/ 비밀번호 찾기(계정 찾기)
	@GetMapping("/find")
	public String findAccountPage() {
		return "member/findAccount";
	}

	// 내 정보 수정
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