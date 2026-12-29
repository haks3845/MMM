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
    	// 비로그인 상태일 경우 로그인 페이지로 리다이렉트
    	if (loginUser == null) return "redirect:/member/login";
    	// 회원의 전체 스크랩 수, 기본 폴더 개수, 사용자 정의 폴더별 개수 요약 조회
        Map<String, Object> summary = scrapService.getFolderSummary(loginUser.getMemberId());
        // 뷰(Thymeleaf)에서 사용할 수 있도록 Model에 담아 스크랩 페이지로 이동
        model.addAttribute("summary", summary);
        return "member/scrap";
    }

    // 2. 스크랩 목록 비동기 조회 API (폴더 필터링, 검색, 정렬, DB 페이징)
    @GetMapping("/api/member/scrap/list")
    @ResponseBody
    public ResponseEntity<?> getScrapList(@SessionAttribute(value = "loginUser", required = false) Member loginUser,		
            							  @RequestParam(name = "folderNo", required = false) Integer folderNo,				// 선택된 폴더 번호 (미선택 시 전체/기본)
            							  @RequestParam(name = "keyword", required = false) String keyword,					// 검색 키워드
            							  @RequestParam(name = "sort", defaultValue = "latest") String sort,				// 정렬 기준 (기본값: 최신순)
            							  @RequestParam(name = "page", defaultValue = "1") int page) {						// 현재 페이지 번호 (기본값: 1페이지)
    	// 비로그인 요청 시 401 Unauthorized 반환
        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        // 한 페이지당 10개씩 조건에 맞는 스크랩 목록 및 페이징 정보를 조회하여 JSON(200 OK) 반환
        return ResponseEntity.ok(scrapService.getScrapList(loginUser.getMemberId(), folderNo, keyword, sort, page, 10));
    }

    // 3. 새 스크랩 폴더 생성 API
    @PostMapping("/api/member/scrap/folders")
    @ResponseBody
    public ResponseEntity<?> createFolder(@SessionAttribute(value = "loginUser", required = false) Member loginUser,
            							  @RequestBody Map<String, String> body) {

        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        // 폴더명 공백 검증 (비어있을 경우 400 Bad Request 반환)
        String folderName = body.get("folderName");
        if (folderName == null || folderName.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "폴더명을 입력해 주세요."));
        }
        // 앞뒤 공백을 제거한 폴더명으로 새 폴더 생성 후 완료 메시지 반환
        try {
        scrapService.createFolder(loginUser.getMemberId(), folderName.trim());
        return ResponseEntity.ok(Map.of("message", "폴더가 생성되었습니다."));
        } catch (IllegalStateException e) {
        	// 개수 초과 시 400 Bad Request와 함께 서비스의 예외 메시지 반환
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // 4. 선택한 스크랩 게시글들의 소속 폴더 일괄 이동 API
    @PatchMapping("/api/member/scrap/move")
    @ResponseBody
    public ResponseEntity<?> moveScraps(@SessionAttribute(value = "loginUser", required = false) Member loginUser,
            							@RequestBody Map<String, Object> body) {

        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        // 요청 본문에서 선택된 게시글 번호 목록과 이동할 대상 폴더 번호 추출 및 형변환
        @SuppressWarnings("unchecked")
        List<Integer> boardNos = (List<Integer>) body.get("boardNos");
        int targetFolderNo = Integer.parseInt(String.valueOf(body.get("targetFolderNo")));
        // 선택한 게시글들의 폴더 번호 일괄 업데이트 후 완료 메시지 반환
        scrapService.moveScraps(loginUser.getMemberId(), boardNos, targetFolderNo);
        return ResponseEntity.ok(Map.of("message", "폴더가 이동되었습니다."));
    }

    // 5. 선택한 스크랩 게시글 일괄 삭제(스크랩 해제) API
    @DeleteMapping("/api/member/scrap")
    @ResponseBody
    public ResponseEntity<?> deleteScraps(@SessionAttribute(value = "loginUser", required = false) Member loginUser,
            							  @RequestBody List<Integer> boardNos) {													// 요청 본문에서 삭제할 게시글 번호 배열 직접 수신

        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        // 선택한 게시글들의 스크랩 데이터 일괄 삭제 후 완료 메시지 반환
        scrapService.deleteScraps(loginUser.getMemberId(), boardNos);
        return ResponseEntity.ok(Map.of("message", "선택한 스크랩이 삭제되었습니다."));
    }
    
    // 6. 게시글 상세 페이지 스크랩 토글 API (저장 ↔ 해제)
    @PostMapping("/api/board/{boardNo}/scrap")
    @ResponseBody
    public ResponseEntity<?> toggleScrap(@PathVariable("boardNo") int boardNo,														// URL 경로에서 게시글 번호 추출
            							 @SessionAttribute(value = "loginUser", required = false) Member loginUser) {
    	// 비로그인 상태일 경우 401 상태 코드와 함께 안내 메시지 JSON 반환
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                 .body(Map.of("message", "로그인이 필요한 서비스입니다."));
        }
        // 스크랩 등록 또는 해제 처리 후 최신 스크랩 여부 및 총 스크랩 수 반환
        return ResponseEntity.ok(scrapService.toggleScrap(loginUser.getMemberId(), boardNo));
    }
    
    // 스크랩 폴더 삭제 API (삭제 시 내부 스크랩은 기본 보관함으로 이동)
    @DeleteMapping("/api/member/scrap/folders/{folderNo}")
    @ResponseBody
    public ResponseEntity<?> deleteFolder(@PathVariable("folderNo") int folderNo,													// URL 경로에서 삭제할 폴더 번호 추출
            							  @SessionAttribute(value = "loginUser", required = false) Member loginUser) {				// 세션에서 로그인 회원 정보 조회
    	// 비로그인 상태일 경우 401 Unauthorized 응답 반환
        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        // 해당 폴더의 스크랩을 기본 폴더로 이동시킨 후 폴더 삭제 처리
        scrapService.deleteFolder(loginUser.getMemberId(), folderNo);
        // 삭제 완료 안내 메시지를 JSON 형태로 반환 (200 OK)
        return ResponseEntity.ok(Map.of("message", "폴더가 삭제되었습니다. 내부 게시글은 기본 보관함으로 이동됩니다."));
    }
    
    // 스크랩 폴더 이름 수정 API (PATCH /api/member/scrap/folders/{folderNo})
    @PatchMapping("/api/member/scrap/folders/{folderNo}")
    @ResponseBody
    public ResponseEntity<?> updateFolderName(@PathVariable("folderNo") int folderNo,												// URL 경로에서 수정할 폴더 번호 추출
            								  @RequestBody Map<String, String> body,												// 요청 JSON 본문에서 새 폴더명 수신
            								  @SessionAttribute(value = "loginUser", required = false) Member loginUser) {			// 세션에서 현재 로그인한 회원 정보 조회
    	
    	// 비로그인 상태일 경우 401(Unauthorized) 응답 반환
        if (loginUser == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        // 입력받은 폴더명이 null이거나 공백만 있는 경우 400(Bad Request) 응답 반환
        String folderName = body.get("folderName");
        if (folderName == null || folderName.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "변경할 폴더명을 입력해 주세요."));
        }
        // 앞뒤 공백을 제거한 새 폴더명으로 DB 업데이트 실행
        scrapService.updateFolderName(loginUser.getMemberId(), folderNo, folderName.trim());
        // 수정 완료 메시지 및 200(OK) 응답 반환
        return ResponseEntity.ok(Map.of("message", "폴더 이름이 수정되었습니다."));
    }
    
    // 폴더 개수 제한
    @PostMapping("/folder")
    @ResponseBody
    public ResponseEntity<?> createFolder(@RequestParam String folderName,
                                          @SessionAttribute(name = "loginUser", required = false) Member loginUser) {
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }

        try {
            scrapService.createFolder(loginUser.getMemberId(), folderName);
            return ResponseEntity.ok().body(Map.of("message", "폴더가 생성되었습니다."));
        } catch (IllegalStateException e) {
            // 개수 초과 시 400 Bad Request와 메시지 반환
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}