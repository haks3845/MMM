package kh.rechargetech.mmm.scrap.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import kh.rechargetech.mmm.member.model.vo.Member;
import kh.rechargetech.mmm.scrap.service.ScrapService;
import lombok.RequiredArgsConstructor;

@Controller				// 마이페이지 스크랩 보관함 화면 이동 및 비동기 API 처리 컨트롤러
@RequiredArgsConstructor
public class ScrapController {

    private final ScrapService scrapService;

    //	1. 스크랩 보관함 페이지 이동 (상단 폴더 목록 및 보관함별 개수 요약 전달)
    @GetMapping("/member/scrap")
    public String scrapPage(@SessionAttribute(value = "loginUser", required = false) Member loginUser, Model model) {
        if (loginUser == null) return "redirect:/member/login";

        Map<String, Object> summary = scrapService.getFolderSummary(loginUser.getMemberId());
        model.addAttribute("summary", summary);
        return "member/scrap";
    }

    // 2. 스크랩 목록 비동기 조회 API (폴더 필터링, 검색, 정렬, DB 페이징)
    @GetMapping("/api/member/scrap/list")
    @ResponseBody
    public ResponseEntity<?> getScrapList(
            @SessionAttribute(value = "loginUser", required = false) Member loginUser,
            @RequestParam(name = "folderNo", required = false) Integer folderNo,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "sort", defaultValue = "latest") String sort,
            @RequestParam(name = "page", defaultValue = "1") int page) {

        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        return ResponseEntity.ok(scrapService.getScrapList(loginUser.getMemberId(), folderNo, keyword, sort, page, 10));
    }

    // 3. 새 스크랩 폴더 생성 API
    @PostMapping("/api/member/scrap/folders")
    @ResponseBody
    public ResponseEntity<?> createFolder(
            @SessionAttribute(value = "loginUser", required = false) Member loginUser,
            @RequestBody Map<String, String> body) {

        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        // 폴더명 공백 검증
        String folderName = body.get("folderName");
        if (folderName == null || folderName.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "폴더명을 입력해 주세요."));
        }
        scrapService.createFolder(loginUser.getMemberId(), folderName.trim());
        return ResponseEntity.ok(Map.of("message", "폴더가 생성되었습니다."));
    }

    // 4. 선택한 스크랩 게시글들의 소속 폴더 일괄 이동 API
    @PatchMapping("/api/member/scrap/move")
    @ResponseBody
    public ResponseEntity<?> moveScraps(
            @SessionAttribute(value = "loginUser", required = false) Member loginUser,
            @RequestBody Map<String, Object> body) {

        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        // 선택된 게시글 번호 목록과 이동할 대상 폴더 번호 추출
        @SuppressWarnings("unchecked")
        List<Integer> boardNos = (List<Integer>) body.get("boardNos");
        int targetFolderNo = Integer.parseInt(String.valueOf(body.get("targetFolderNo")));

        scrapService.moveScraps(loginUser.getMemberId(), boardNos, targetFolderNo);
        return ResponseEntity.ok(Map.of("message", "폴더가 이동되었습니다."));
    }

    // 5. 선택한 스크랩 게시글 일괄 삭제(스크랩 해제) API
    @DeleteMapping("/api/member/scrap")
    @ResponseBody
    public ResponseEntity<?> deleteScraps(
            @SessionAttribute(value = "loginUser", required = false) Member loginUser,
            @RequestBody List<Integer> boardNos) {

        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        scrapService.deleteScraps(loginUser.getMemberId(), boardNos);
        return ResponseEntity.ok(Map.of("message", "선택한 스크랩이 삭제되었습니다."));
    }
    
    // 6. 게시글 상세 페이지 스크랩 토글 API (저장 ↔ 해제)
    @PostMapping("/api/board/{boardNo}/scrap")
    @ResponseBody
    public ResponseEntity<?> toggleScrap(
            @PathVariable("boardNo") int boardNo,
            @SessionAttribute(value = "loginUser", required = false) Member loginUser) {

        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                 .body(Map.of("message", "로그인이 필요한 서비스입니다."));
        }
        return ResponseEntity.ok(scrapService.toggleScrap(loginUser.getMemberId(), boardNo));
    }
    
    @DeleteMapping("/api/member/scrap/folders/{folderNo}")
    @ResponseBody
    public ResponseEntity<?> deleteFolder(
            @PathVariable("folderNo") int folderNo,
            @SessionAttribute(value = "loginUser", required = false) Member loginUser) {

        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        scrapService.deleteFolder(loginUser.getMemberId(), folderNo);
        return ResponseEntity.ok(Map.of("message", "폴더가 삭제되었습니다. 내부 게시글은 기본 보관함으로 이동됩니다."));
    }
}