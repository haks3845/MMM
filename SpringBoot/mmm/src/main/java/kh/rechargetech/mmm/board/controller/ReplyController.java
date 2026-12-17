package kh.rechargetech.mmm.board.controller;

import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.board.model.vo.Board;
import kh.rechargetech.mmm.board.model.vo.Reply;
import kh.rechargetech.mmm.board.service.BoardService;
import kh.rechargetech.mmm.board.service.ReplyService;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/board/reply")
@RequiredArgsConstructor
public class ReplyController {
	private final ReplyService replyService;
	private final BoardService boardService;

	// 댓글 작성 / REQ-BRD-009
	@PostMapping("/insert")
	public String insertReply(Reply reply, @RequestParam(value = "replyPage", defaultValue = "1") int replyPage, @RequestParam Map<String, String> listParams, HttpSession session, RedirectAttributes ra) {
		Member loginUser = (Member) session.getAttribute("loginUser");
		// 기존 게시글 목록 조건 유지
		addBoardListContext(ra, listParams);
		// 로그인 여부 확인
	    if (loginUser == null) {
	        ra.addFlashAttribute("errorMsg", "로그인 후 댓글을 작성할 수 있습니다.");
	        return "redirect:/board/detail?boardNo=" + reply.getBoardNo() + "&replyPage=" + replyPage + "#comments";
	    }
	    
	    // DR알림(boardType == 2) 댓글 작성 차단 로직 추가
        Board board = boardService.selectBoardDetail(reply.getBoardNo());			// 작성하려는 댓글이 달릴 원본 게시글의 정보를 DB에서 조회
        if (board != null && board.getBoardType() == 2) {							// 게시글이 실제 존재하고, 해당 게시글 타입이 2번(DR알림)인지 확인 
            ra.addFlashAttribute("errorMsg", "DR알림 게시글에는 댓글을 작성할 수 없습니다.");	// 조건이 참일 경우, 사용자에게 띄워줄 안내 메시지를 RedirectAttributes(ra)에 일회성으로 담음
            return "redirect:/board/detail?boardNo=" + reply.getBoardNo();			// 댓글을 DB에 저장하는 아래쪽 코드를 실행하지 않고, 원래 보던 게시글 상세 페이지로 강제 이동(리다이렉트)
        }
        //화면(HTML/JS)에서 댓글 입력창을 숨겨두었더라도, 사용자가 개발자 도구나 API 요청으로 강제로 댓글 등록 URL을 호출할 수 있음. 이를 방지하기 위해 서버 단에서 한 번 더 안전장치로 막아주는 역할
        
	    // 댓글 내용 확인
	    if (reply.getComCon() == null || reply.getComCon().trim().isEmpty()) {
	        ra.addFlashAttribute("errorMsg", "댓글 내용을 입력해주세요.");
	        return "redirect:/board/detail?boardNo=" + reply.getBoardNo() + "&replyPage=" + replyPage + "#comments";
	    }
	    // 로그인한 회원의 번호 설정
	    reply.setMemberNo(loginUser.getMemberNo());
	    // 댓글 및 대댓글 등록
	    int result = replyService.insertReply(reply);
	    if (result > 0) {
	        return "redirect:/board/detail?boardNo=" + reply.getBoardNo() + "&replyPage=" + replyPage + "#comments";
	    } else {
	        // 대댓글 등록 실패
	        if (reply.getParentComNo() != null) {
	            ra.addFlashAttribute("errorMsg", "답글을 등록할 수 없는 댓글입니다.");
	            return "redirect:/board/detail?boardNo=" + reply.getBoardNo() + "&replyPage=" + replyPage + "#comments";
	        }
	        // 일반 댓글 등록 실패
	        ra.addFlashAttribute("errorMsg", "댓글을 등록할 수 없는 게시글입니다.");
	        return "redirect:/board/page";
	    }
	}

	// 댓글 수정 / REQ-BRD-010
	@PostMapping("/update")
	public String updateReply(Reply reply, @RequestParam(value = "replyPage", defaultValue = "1") int replyPage, @RequestParam Map<String, String> listParams, HttpSession session, RedirectAttributes ra) {
	    Member loginUser = (Member) session.getAttribute("loginUser");
	    // 기존 게시글 목록 조건 유지
	    addBoardListContext(ra, listParams);
	    // 로그인 여부 확인
	    if (loginUser == null) {
	        ra.addFlashAttribute("errorMsg", "로그인 후 댓글을 수정할 수 있습니다.");
	        return "redirect:/board/detail?boardNo=" + reply.getBoardNo() + "&replyPage=" + replyPage + "#comments";
	    }
	    // 댓글 내용 확인
	    if (reply.getComCon() == null || reply.getComCon().trim().isEmpty()) {
	        ra.addFlashAttribute("errorMsg", "댓글 내용을 입력해주세요.");
	        return "redirect:/board/detail?boardNo=" + reply.getBoardNo() + "&replyPage=" + replyPage + "#comments";
	    }
	    // 로그인한 회원 번호 설정
	    reply.setMemberNo(loginUser.getMemberNo());
	    // 댓글 수정
	    int result = replyService.updateReply(reply);
	    if (result == 0) {
	        ra.addFlashAttribute("errorMsg", "댓글이 존재하지 않거나 수정 권한이 없습니다.");
	    }
	    return "redirect:/board/detail?boardNo=" + reply.getBoardNo() + "&replyPage=" + replyPage + "#comments";
	}

	// 댓글 삭제 / REQ-BRD-011
	@PostMapping("/delete")
	public String deleteReply(Reply reply, @RequestParam(value = "replyPage", defaultValue = "1") int replyPage, @RequestParam Map<String, String> listParams, HttpSession session, RedirectAttributes ra) {
	    Member loginUser = (Member) session.getAttribute("loginUser");
	    // 기존 게시글 목록 조건 유지
	    addBoardListContext(ra, listParams);
	    // 로그인 여부 확인
	    if (loginUser == null) {
	        ra.addFlashAttribute("errorMsg", "로그인 후 댓글을 삭제할 수 있습니다.");
	        return "redirect:/board/detail?boardNo=" + reply.getBoardNo() + "&replyPage=" + replyPage + "#comments";
	    }
	    // 로그인 회원 번호 설정
	    reply.setMemberNo(loginUser.getMemberNo());
	    // 댓글 삭제
	    int result = replyService.deleteReply(reply);
	    if (result == 0) {
	        ra.addFlashAttribute("errorMsg", "댓글이 존재하지 않거나 삭제 권한이 없습니다.");
	    }
	    return "redirect:/board/detail?boardNo=" + reply.getBoardNo() + "&replyPage=" + replyPage + "#comments";
	}

	// 기존 게시글 목록 조건 유지
	private void addBoardListContext(RedirectAttributes ra, Map<String, String> listParams) {
	    for (String key : new String[] {"category", "page", "searchType", "keyword"}) {
	        if (listParams.containsKey(key)) {
	            ra.addAttribute(key, listParams.get(key));
	        }
	    }
	}
	
	// 부적절한 댓글 숨김 처리 (관리자) /
	@PostMapping("/admin/delete")
	public String adminDeleteReply(@RequestParam("boardNo") int boardNo, @RequestParam("comNo") int comNo, HttpSession session, RedirectAttributes ra) {
		Member loginUser = (Member) session.getAttribute("loginUser");
		// 관리자 권한 확인
		if (loginUser == null || !"Y".equals(loginUser.getIsAdmin())) {
			ra.addFlashAttribute("errorMsg", "관리자만 이용할 수 있습니다.");
			return "redirect:/board/detail?boardNo=" + boardNo;
		}
		// 댓글 숨김 처리
		int result = replyService.adminDeleteReply(boardNo, comNo);
		if (result == 0) {
			ra.addFlashAttribute("errorMsg", "댓글 숨김 처리에 실패했습니다.");
		}
		return "redirect:/board/detail?boardNo=" + boardNo;
	}
}