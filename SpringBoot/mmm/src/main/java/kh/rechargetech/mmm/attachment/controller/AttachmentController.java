package kh.rechargetech.mmm.attachment.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.attachment.model.vo.Attachment;
import kh.rechargetech.mmm.attachment.service.AttachmentService;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/attachment")
public class AttachmentController {

    private final AttachmentService attachmentService;

    // 게시글 첨부파일 미리보기 
    @GetMapping("/board/preview")
    public ResponseEntity<Resource> previewBoardAttachment(@RequestParam("fileNo") int fileNo, HttpSession session) {
        return respondBoardAttachment(fileNo, session, true);
    }

    // 게시글 첨부파일 다운로드
    @GetMapping("/board/download")
    public ResponseEntity<Resource> downloadBoardAttachment(@RequestParam("fileNo") int fileNo, HttpSession session) {
        return respondBoardAttachment(fileNo, session, false);
    }

    // 게시글 첨부파일 공통 응답 처리
    private ResponseEntity<Resource> respondBoardAttachment(int fileNo, HttpSession session, boolean preview) {
        // 로그인 회원 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        // 비회원 첨부파일 다운로드 제한
        if (!preview && loginUser == null) {
            return ResponseEntity.status(401).build();
        }
        // 첨부파일 번호 확인
        if (fileNo <= 0) {
            return ResponseEntity.badRequest().build();
        }
        // 첨부파일 정보 조회 및 접근 권한 확인
        Attachment attachment = attachmentService.selectBoardAttachmentForDownload(fileNo, loginUser != null ? loginUser.getIsAdmin() : "N");
        if (attachment == null) {
            return ResponseEntity.notFound().build();
        }
        // 실제 첨부파일 조회
        Resource resource = attachmentService.loadAttachment(attachment);
        if (resource == null) {
            return ResponseEntity.notFound().build();
        }
        MediaType mediaType;
        String disposition;
        // 미리보기 및 다운로드 방식 구분
        if (preview) {
            mediaType = attachmentService.getPreviewContentType(attachment);
            if (mediaType == null) {
                return ResponseEntity.status(415).build();
            }
            disposition = "inline";
        } else {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
            disposition = ContentDisposition.attachment().filename(attachment.getOriginalName(), StandardCharsets.UTF_8).build().toString();
        }    			//파일 출력 방식 및 다운로드 파일명 지정										   //한글 파일명 인코딩
        // 첨부파일 응답
        return ResponseEntity.ok().contentType(mediaType).cacheControl(CacheControl.noStore()).header("X-Content-Type-Options", "nosniff").header(HttpHeaders.CONTENT_DISPOSITION, disposition).body(resource);
    }													  //브라우저의 응답 캐시 저장 방지											   //브라우저가 지정된 콘텐츠 유형을 임의로 해석하지 않도록 제한
    
    // 쪽지 첨부파일 미리보기
    @GetMapping("/msg/preview")
    public ResponseEntity<Resource> previewMsgAttachment(@RequestParam("fileNo") int fileNo, HttpSession session) {
        return respondMsgAttachment(fileNo, session, true);
    }

    // 쪽지 첨부파일 다운로드 
    @GetMapping("/msg/download")
    public ResponseEntity<Resource> downloadMsgAttachment(@RequestParam("fileNo") int fileNo, HttpSession session) {
        return respondMsgAttachment(fileNo, session, false);
    }

    // 쪽지 첨부파일 공통 응답 처리
    private ResponseEntity<Resource> respondMsgAttachment(int fileNo, HttpSession session, boolean preview) {
        // 로그인 회원 확인
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return ResponseEntity.status(401).build();
        }
        if (fileNo <= 0) {
            return ResponseEntity.badRequest().build();
        }
        // 첨부파일 조회 및 접근 권한 확인																					// 게시글 첨부파일과 쪽지 첨부파일의 차이
        Attachment attachment = attachmentService.selectMsgAttachmentForDownload(fileNo, loginUser.getMemberNo());	// 해당 채팅방의 참여 회원인지
        if (attachment == null) {																					// 채팅방에서 나간 상태가 아닌지
            return ResponseEntity.notFound().build();																// 본인이 삭제한 쪽지가 아닌지
        }																											// 채팅방에서 나갔다가 재입장하기 이전의 쪽지가 아닌지
        // 실제 저장된 파일 조회
        Resource resource = attachmentService.loadAttachment(attachment);
        if (resource == null) {
            return ResponseEntity.notFound().build();
        }
        MediaType mediaType;
        String disposition;
        // 미리보기 및 다운로드 응답 구분
        if (preview) {
            mediaType = attachmentService.getPreviewContentType(attachment);
            if (mediaType == null) {
                return ResponseEntity.status(415).build();
            }
            disposition = "inline";
        } else {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
            disposition = ContentDisposition.attachment().filename(attachment.getOriginalName(), StandardCharsets.UTF_8).build().toString();
        }
        return ResponseEntity.ok().contentType(mediaType).cacheControl(CacheControl.noStore()).header("X-Content-Type-Options", "nosniff").header(HttpHeaders.CONTENT_DISPOSITION, disposition).body(resource);
    }
    
    
}