package kh.rechargetech.mmm.msg.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.member.model.vo.Member;
import kh.rechargetech.mmm.msg.model.exception.MsgException;
import kh.rechargetech.mmm.msg.model.service.MsgService;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/msg")
public class MsgController {

    private final MsgService msgService;

    // 쪽지함 화면 이동
    @GetMapping("/list")
    public String msgList(HttpSession session) {
        // 로그인 여부 확인
        if (session.getAttribute("loginUser") == null) {
            return "redirect:/member/login";
        }
        return "msg/list";
    }
    // 차단 회원 관리 화면 이동
    @GetMapping("/block")
    public String msgBlock(HttpSession session) {
        // 로그인 여부 확인
        if (session.getAttribute("loginUser") == null) {
            return "redirect:/member/login";
        }
        return "msg/block";
    }
    
    // 쪽지 작성 화면 이동
    @GetMapping("/write")
    public String writeMsg(HttpSession session) {
        // 로그인 회원 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        // 로그인 여부 확인
        if (loginUser == null) {
            throw new MsgException("로그인이 필요한 서비스입니다.");
        }
        return "msg/write";
    }

    // 받는 사람 검색 / REQ-MSG-001
    @ResponseBody
    @GetMapping("/search")
    public ResponseEntity<?> searchMember(@RequestParam(value = "keyword", defaultValue = "") String keyword, HttpSession session) {
        // 로그인 회원 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        // 로그인 여부 확인
        if (loginUser == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "로그인이 필요한 서비스입니다."));
        }
        // 검색어 공백 제거
        keyword = keyword.trim();
        // 검색어 입력 확인
        if (keyword.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }
        // 회원 검색
        List<Map<String, Object>> memberList =
                msgService.searchMember(keyword, loginUser.getMemberNo());
        return ResponseEntity.ok(memberList);
    }
}