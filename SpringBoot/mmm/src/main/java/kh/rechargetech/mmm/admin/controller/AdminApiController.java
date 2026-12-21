package kh.rechargetech.mmm.admin.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.admin.model.vo.AdminBoardVo;
import kh.rechargetech.mmm.admin.model.vo.AdminMemberVo;
import kh.rechargetech.mmm.admin.model.vo.AdminReplyVo;
import kh.rechargetech.mmm.admin.model.vo.PageResponseDto;
import kh.rechargetech.mmm.admin.service.AdminService;
import kh.rechargetech.mmm.common.scheduler.DrNoticeScheduler;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin")
public class AdminApiController {
    private final AdminService adminService;
    private final DrNoticeScheduler drNoticeScheduler;

    /////////////////////////////// 관리자 메인 대쉬보드/////////////////////////////////////////////////////////////////////////////////////////////

    @GetMapping("/stats/visitors")
    public ResponseEntity<Map<String, Object>> getVisitorStats(@RequestParam(name = "days", defaultValue = "7") int days) {
        return ResponseEntity.ok(adminService.getVisitorStats(days));
    }

    @GetMapping("/stats/summary")
    public ResponseEntity<Map<String, Object>> getSummaryStats() {
        return ResponseEntity.ok(adminService.getSummaryStats());
    }

    @GetMapping("/allmembers")
    public PageResponseDto<AdminMemberVo> getMemberList(@RequestParam(name = "page", defaultValue = "1") int page, @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "filter", defaultValue = "all") String filter) {
        return adminService.getPagedMembers(page, size, filter);
    }

    /////////////////////////////// 회원 정보 변경/////////////////////////////////////////////////////////////////////////////////////////////

    // 1. 권한 변경 API
    @PostMapping("/members/{memberNo}/role")
    public Map<String, Object> updateRole(@PathVariable("memberNo") int memberNo, @RequestBody Map<String, String> body) {
        boolean success = adminService.changeMemberRole(memberNo, body.get("isAdmin"));
        return Map.of("success", success);
    }

    // 2. 회원 정지 / 해제 API (UPDATE)
    @PostMapping("/members/{memberNo}/status")
    public Map<String, Object> updateStatus(@PathVariable("memberNo") int memberNo, @RequestBody Map<String, String> body) {
        boolean success = adminService.changeMemberStatus(memberNo, body.get("status"));
        return Map.of("success", success);
    }

    // 3. 회원 강퇴 API (DELETE)
    @DeleteMapping("/members/{memberNo}")
    public Map<String, Object> deleteMember(@PathVariable("memberNo") int memberNo) {
        boolean success = adminService.kickMember(memberNo);
        return Map.of("success", success);
    }

    /////////////////////////////// 게시판 정보 변경/////////////////////////////////////////////////////////////////////////////////////////////

    // 1. 비활성(STATUS='N') 게시글 목록 조회
    @GetMapping("/boards")
    public PageResponseDto<AdminBoardVo> getInactiveBoardList(@RequestParam(name = "page", defaultValue = "1") int page, @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "boardType", defaultValue = "0") int boardType) {
        return adminService.getInactiveBoards(page, size, boardType);
    }

    // 2. 게시글 복구 (STATUS -> 'Y')
    @PostMapping("/boards/{boardNo}/restore")
    public Map<String, Object> restoreBoard(@PathVariable("boardNo") int boardNo) {
        boolean success = adminService.restoreBoard(boardNo);
        return Map.of("success", success);
    }

    // 3. 게시글 영구 삭제 / 첨부파일 등록된 게시글 삭제로 인한 코드 추가
    @DeleteMapping("/boards")
    public Map<String, Object> deleteBoards(@RequestBody List<Integer> boardNos, HttpSession session) {
        // 관리자 권한 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null || !"Y".equals(loginUser.getIsAdmin())) {
            return Map.of("success", false, "message", "관리자 권한이 필요합니다.");
        }
        boolean success = adminService.deleteBoards(boardNos);
        return Map.of("success", success);
    }

    /////////////////////////////// 댓글 정보 변경/////////////////////////////////////////////////////////////////////////////////////////////

    // 1. 비활성(COM_STATUS='N') 댓글 목록 조회
    @GetMapping("/replies")
    public PageResponseDto<AdminReplyVo> getInactiveReplyList(@RequestParam(name = "page", defaultValue = "1") int page, @RequestParam(name = "size", defaultValue = "10") int size) {
        return adminService.getInactiveReplies(page, size);
    }

    // 2. 댓글 복구 (COM_STATUS -> 'Y')
    @PostMapping("/replies/{comNo}/restore")
    public Map<String, Object> restoreReply(@PathVariable("comNo") int comNo) {
        boolean success = adminService.restoreReply(comNo);
        return Map.of("success", success);
    }

    // 3. 댓글 영구 삭제 (단건/다중 공용)
    @DeleteMapping("/replies")
    public Map<String, Object> deleteReplies(@RequestBody List<Integer> comNos) {
        boolean success = adminService.deleteReplies(comNos);
        return Map.of("success", success);
    }

    /////////////////////////////// 공지사항 작성 /////////////////////////////////////////////////////////////////////////////////////////////

    // 공지사항 목록 조회 API
    @GetMapping("/notices")
    public PageResponseDto<AdminBoardVo> getNoticeList(@RequestParam(name = "page", defaultValue = "1") int page, @RequestParam(name = "size", defaultValue = "10") int size) {
        return adminService.getNotices(page, size);
    }

    // 공지사항 등록 API
    @PostMapping("/notices")
    public Map<String, Object> createNotice(@RequestBody Map<String, String> body, HttpSession session) {
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null || !"Y".equals(loginUser.getIsAdmin())) {
            return Map.of("success", false, "message", "관리자 권한이 필요합니다.");
        }

        boolean success = adminService.createNotice(loginUser.getMemberNo(), body.get("boardTitle"), body.get("boardCon"));
        return Map.of("success", success);
    }

    /////////////////////// 국민DR 자동 공지 스케줄러 제어///////////////////////

    // 1. 현재 스케줄러 상태 확인
    @GetMapping("/drnotice/status")
    public Map<String, Boolean> getDrSchedulerStatus() {
        return Map.of("isRunning", drNoticeScheduler.isRunning());
    }

    // 2. 스케줄러 ON/OFF 토글
    @PostMapping("/drnotice/onoff")
    public Map<String, Object> toggleDrScheduler() {
        boolean nextState = !drNoticeScheduler.isRunning();
        drNoticeScheduler.setRunning(nextState);

        Map<String, Object> result = new HashMap<>();
        result.put("isRunning", nextState);
        result.put("message", nextState ? "국민DR 발령 공지를 수신합니다." : "국민DR 발령 공지 수신을 중단합니다.");
        return result;
    }
    
    // 공지 게시글 숨김 처리
    @PutMapping("/notices/hide")
    public Map<String, Object> hideNoticeBoards(@RequestBody List<Integer> boardNos) {
        Map<String, Object> result = new HashMap<>();
        int count = adminService.hideNoticeBoards(boardNos);
        result.put("success", count > 0);
        return result;
    }
}
