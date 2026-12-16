package kh.rechargetech.mmm.msg.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.attachment.exception.AttachmentException;
import kh.rechargetech.mmm.member.model.vo.Member;
import kh.rechargetech.mmm.msg.exception.MsgException;
import kh.rechargetech.mmm.msg.service.MsgService;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/msg")
public class MsgController {

    private final MsgService msgService;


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


    // 채팅방 목록 조회 / REQ-MSG-003
    @GetMapping("/list")
    public String msgList(HttpSession session, Model model) {
        // 로그인 회원 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        // 로그인 여부 확인
        if (loginUser == null) {
            return "redirect:/member/login";
        }
        // 로그인 회원의 채팅방 목록 조회
        List<Map<String, Object>> chatList =
                msgService.selectChatList(loginUser.getMemberNo());
        // 채팅방 목록 전달
        model.addAttribute("chatList", chatList);
        return "msg/list";
    }

    
    // <?> : 제네릭의 자료형을 특정 타입으로 제한하지 않고, 어떤 타입이든 들어올 수 있다는 의미
    
    /* 비교				특정타입지정	와일드카드 ?
       반환타입제한			O			X
       타입안정성			높음			상대적으로 낮음
       코드유연성			낮음			높음
       반환타입파악			쉬움			내부 코드 확인 필요
       서로다른타입반환		제한적		가능 				*/
    
    
    // 채팅방 목록 자동 갱신 및 읽지 않은 쪽지 확인, 새 쪽지 알람 / REQ-MSG-003, REQ-MSG-011, REQ-MSG-012
    @GetMapping("/list/data")
    @ResponseBody
    public ResponseEntity<?> selectChatListData(HttpSession session) {
        // 로그인 여부 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "로그인이 필요합니다."));
        }
        // 채팅방 목록 조회
        return ResponseEntity.ok(msgService.selectChatList(loginUser.getMemberNo()));
    }
    

    // 채팅방 대화 조회 / REQ-MSG-004
    @GetMapping("/detail")
    @ResponseBody
    public ResponseEntity<?> selectChatDetail(@RequestParam(value = "chatNo", required = false) Integer chatNo, HttpSession session) {
        // 로그인 회원 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "로그인이 필요합니다."));
        }
        // 채팅방 번호 검증
        if (chatNo == null || chatNo <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "잘못된 채팅방 번호입니다."));
        }
        // 채팅방 접근 권한 확인 / checkChatAccess() 메서드의 반환값 반전
        if (!msgService.checkChatAccess(chatNo, loginUser.getMemberNo())) {
            return ResponseEntity.status(403).body(Map.of("message", "접근할 수 없는 채팅방입니다."));
        }
        // 채팅방 대화 조회
        List<Map<String, Object>> msgList = msgService.selectChatDetail(chatNo, loginUser.getMemberNo());
        return ResponseEntity.ok(msgList);
    }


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


    // 쪽지 보내기 및 채팅방 생성, 첨부파일 전송 / REQ-MSG-006, REQ-MSG-007
    @ResponseBody
    @PostMapping("/send")
    public ResponseEntity<?> sendMsg(@RequestParam(value = "receiveMemberNo", required = false) Integer receiveMemberNo, @RequestParam(value = "content", defaultValue = "") String content, @RequestParam(value = "file", required = false) MultipartFile file, HttpSession session) {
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
        // 첨부파일 존재 여부 확인
        boolean hasFile = file != null && file.getOriginalFilename() != null && !file.getOriginalFilename().isEmpty();
        // 쪽지 내용과 첨부파일 입력 여부 확인
        if (content.isBlank() && !hasFile) { // 첨부파일만 있어도 전송이 되게끔 변경
            return ResponseEntity.badRequest().body(Map.of("message", "쪽지 내용을 입력하거나 파일을 첨부해주세요."));
        }
        // 쪽지 내용 길이 확인
        if (content.codePointCount(0, content.length()) > 2000) {
            return ResponseEntity.badRequest().body(Map.of("message", "쪽지는 2000자 이하로 입력해주세요."));
        }
        // 쪽지 및 첨부파일 보내기
        try {
            msgService.sendMsg(loginUser.getMemberNo(), receiveMemberNo, content, file);
            return ResponseEntity.ok(Map.of("success", true, "message", "쪽지를 보냈습니다."));
        // 첨부파일 오류 처리
        } catch (AttachmentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        // 차단 대상 쪽지 전송 오류 처리
        } catch (MsgException e) {
            if ("쪽지를 보낼 수 없는 상대방입니다.".equals(e.getMessage())) {
                return ResponseEntity.ok(Map.of("success", false, "message", e.getMessage()));
            }
            throw e;
        }
    }
    
    // 쪽지 삭제 / REQ-MSG-008
    @PostMapping("/delete")
    @ResponseBody
    public ResponseEntity<?> deleteMsg(@RequestParam(value = "msgNo", required = false) Integer msgNo, HttpSession session) {
        // 로그인 여부 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "로그인이 필요합니다."));
        }
        // 쪽지 번호 유효성 확인
        if (msgNo == null || msgNo <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "잘못된 쪽지 번호입니다."));
        }
        // 쪽지 삭제
        int result = msgService.deleteMsg(msgNo, loginUser.getMemberNo());
        // 삭제 권한 및 처리 결과 확인
        if (result == 0) {
            return ResponseEntity.status(403).body(Map.of("message", "삭제할 수 없는 쪽지입니다."));
        }
        return ResponseEntity.ok(Map.of("message", "쪽지를 삭제했습니다."));
    }


    // 채팅방 나가기 / REQ-MSG-009
    @PostMapping("/exit")
    @ResponseBody
    public ResponseEntity<?> exitChat(@RequestParam(value = "chatNo", required = false) Integer chatNo, HttpSession session) {
        // 로그인 여부 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "로그인이 필요합니다."));
        }
        // 채팅방 번호 유효성 확인
        if (chatNo == null || chatNo <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "잘못된 채팅방 번호입니다."));
        }
        // 채팅방 나가기
        int result = msgService.exitChat(chatNo, loginUser.getMemberNo());
        // 채팅방 접근 권한 및 처리 결과 확인
        if (result == 0) {
            return ResponseEntity.status(403).body(Map.of("message", "나갈 수 없는 채팅방입니다."));
        }
        return ResponseEntity.ok(Map.of("message", "채팅방에서 나갔습니다."));
    }


    // 쪽지 읽음 처리 / REQ-MSG-010
    @PostMapping("/read")
    @ResponseBody
    public ResponseEntity<?> readMsg(@RequestParam(value = "chatNo", required = false) Integer chatNo, @RequestParam(value = "lastMsgNo", required = false) Integer lastMsgNo, HttpSession session) {
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "로그인이 필요합니다."));
        }
        if (chatNo == null || chatNo <= 0 || lastMsgNo == null || lastMsgNo <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "잘못된 요청입니다."));
        }
        if (!msgService.checkChatAccess(chatNo, loginUser.getMemberNo())) {
            return ResponseEntity.status(403).body(Map.of("message", "접근할 수 없는 채팅방입니다."));
        }
        int result = msgService.readMsg(chatNo, loginUser.getMemberNo(), lastMsgNo);
        return ResponseEntity.ok(Map.of("readCount", result));
    }


	// 읽지 않은 쪽지 확인 / REQ-MSG-011
	// 기존 채팅방 목록 및 대화 조회 기능과 함께 처리


    // 새 쪽지 알람 / REQ-MSG-012
	// 기존 채팅방 목록 자동 갱신 기능과 함께 처리


    // 쪽지 차단 / REQ-MSG-013
    @PostMapping("/block")
    @ResponseBody
    public ResponseEntity<?> blockChat(@RequestParam(value = "chatNo", required = false) Integer chatNo, HttpSession session) {
        // 로그인 여부 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "로그인이 필요합니다."));
        }
        // 채팅방 번호 유효성 확인
        if (chatNo == null || chatNo <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "잘못된 채팅방 번호입니다."));
        }
        // 상대방 차단
        int result = msgService.updateBlockStatus(chatNo, loginUser.getMemberNo(), "Y");
        if (result == 0) {
            return ResponseEntity.status(403).body(Map.of("message", "차단할 수 없는 회원입니다."));
        }
        return ResponseEntity.ok(Map.of("message", "상대방을 차단했습니다."));
    }


    // 쪽지 차단 해제 / REQ-MSG-014
    @PostMapping("/unblock")
    @ResponseBody
    public ResponseEntity<?> unblockChat(@RequestParam(value = "chatNo", required = false) Integer chatNo, HttpSession session) {
        // 로그인 여부 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "로그인이 필요합니다."));
        }
        // 채팅방 번호 유효성 확인
        if (chatNo == null || chatNo <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "잘못된 채팅방 번호입니다."));
        }
        // 상대방 차단 해제
        int result = msgService.updateBlockStatus(chatNo, loginUser.getMemberNo(), "N");
        if (result == 0) {
            return ResponseEntity.status(403).body(Map.of("message", "차단 해제할 수 없는 회원입니다."));
        }
        return ResponseEntity.ok(Map.of("message", "상대방의 차단을 해제했습니다."));
    }


    // 차단 회원 목록 조회 / REQ-MSG-015
    @GetMapping("/block")
    public String msgBlock(HttpSession session, Model model) {
        // 로그인 여부 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return "redirect:/member/login";
        }
        // 차단 회원 목록 조회
        List<Map<String, Object>> blockList = msgService.selectBlockedMemberList(loginUser.getMemberNo());
        model.addAttribute("blockList", blockList);
        return "msg/block";
    }

    
    // 마이페이지용 최근 받은 쪽지 5건 조회 및 안 읽은 쪽지 개수 조회
    @GetMapping("/recent")
    @ResponseBody
    public ResponseEntity<?> selectRecentReceivedMsgList(HttpSession session) {
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return ResponseEntity.status(401).body(Map.of("message", "로그인이 필요합니다."));
        }
        int memberNo = loginUser.getMemberNo();
        List<Map<String, Object>> list = msgService.selectRecentReceivedMsgList(memberNo);
        int unreadCount = msgService.selectUnreadMsgCount(memberNo);

        return ResponseEntity.ok(Map.of(
            "list", list,
            "unreadCount", unreadCount
        ));
        
    }
}