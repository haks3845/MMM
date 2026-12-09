package kh.rechargetech.mmm.msg.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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

    // 쪽지함 화면 이동 (임시 View)
    @GetMapping("/list")
    public String msgList(HttpSession session) {
        // 로그인 여부 확인
        if (session.getAttribute("loginUser") == null) {
            return "redirect:/member/login";
        }
        return "msg/list";
    }

    // 차단 회원 관리 화면 이동 (임시 View)
    @GetMapping("/block")
    public String msgBlock(HttpSession session) {
        // 로그인 여부 확인
        if (session.getAttribute("loginUser") == null) {
            return "redirect:/member/login";
        }
        return "msg/block";
    }


    // 받는 사람 검색 / REQ-MSG-001
    @ResponseBody
    @GetMapping("/search")
    public ResponseEntity<?> searchMember(@RequestParam(value = "keyword", defaultValue = "") String keyword, HttpSession session) {
        // 로그인 회원 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        // 로그인 여부 확인
        if (loginUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "로그인이 필요한 서비스입니다."));
        }
        // 검색어 공백 제거
        keyword = keyword.trim();
        // 검색어 입력 확인
        if (keyword.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }
        // 회원 검색
        List<Map<String, Object>> memberList = msgService.searchMember(keyword, loginUser.getMemberNo());
        return ResponseEntity.ok(memberList);
    }


    // 받는 사람 지정 / REQ-MSG-002 (msg.js에서 처리)


    // 채팅방 목록 조회 / REQ-MSG-003 (구현 예정)


    // 채팅방 대화 조회 / REQ-MSG-004 (구현 예정)


    // 쪽지 작성 화면 이동 / REQ-MSG-005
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


    // 쪽지 보내기 및 채팅방 생성 / REQ-MSG-006, REQ-MSG-007
    @ResponseBody
    @PostMapping("/send")
    public ResponseEntity<?> sendMsg(@RequestParam(value = "receiveMemberNo", required = false) Integer receiveMemberNo, @RequestParam(value = "content", defaultValue = "") String content, HttpSession session) {
        // 로그인 회원 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        // 로그인 여부 확인
        if (loginUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "로그인이 필요한 서비스입니다."));
        }
        // 받는 사람 지정 여부 확인
        if (receiveMemberNo == null || receiveMemberNo <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "받는 사람을 지정해주세요."));
        }
        // 본인에게 쪽지 보내기 제한
        if (loginUser.getMemberNo() == receiveMemberNo) {
            return ResponseEntity.badRequest().body(Map.of("message", "본인에게는 쪽지를 보낼 수 없습니다."));
        }
        // 쪽지 내용 입력 및 길이 확인
        if (content.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "쪽지 내용을 입력해주세요."));
        }
        if (content.codePointCount(0, content.length()) > 2000) {
            return ResponseEntity.badRequest().body(Map.of("message", "쪽지는 2000자 이하로 입력해주세요."));
        }
        // 쪽지 보내기
        msgService.sendMsg(loginUser.getMemberNo(), receiveMemberNo, content);
        return ResponseEntity.ok(Map.of("message", "쪽지를 보냈습니다."));
    }


    // 쪽지 삭제 / REQ-MSG-008 (구현 예정)


    // 채팅방 나가기 / REQ-MSG-009 (구현 예정)


    // 쪽지 읽음 처리 / REQ-MSG-010 (구현 예정)


    // 읽지 않은 쪽지 확인 / REQ-MSG-011 (구현 예정)


    // 새 쪽지 알람 / REQ-MSG-012 (구현 예정)


    // 쪽지 차단 / REQ-MSG-013 (구현 예정)


    // 쪽지 차단 해제 / REQ-MSG-014 (구현 예정)


    // 차단 회원 목록 조회 / REQ-MSG-015 (구현 예정)

}