package kh.rechargetech.mmm.board.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.board.model.service.ReplyService;
import kh.rechargetech.mmm.board.model.vo.Reply;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/board/reply")
@RequiredArgsConstructor
public class ReplyController {
    private final ReplyService replyService;

    // 댓글 작성 / REQ-BRD-009
    @PostMapping("/insert")
    public String insertReply(Reply reply, HttpSession session, RedirectAttributes ra) {
        Member loginUser = (Member) session.getAttribute("loginUser");
        // 로그인 여부 확인
        if (loginUser == null) {
            ra.addFlashAttribute("errorMsg", "로그인 후 댓글을 작성할 수 있습니다.");
            return "redirect:/board/detail?boardNo=" + reply.getBoardNo();
        }
        // 댓글 내용 확인
        if (reply.getComCon() == null || reply.getComCon().trim().isEmpty()) {
            ra.addFlashAttribute("errorMsg", "댓글 내용을 입력해주세요.");
            return "redirect:/board/detail?boardNo=" + reply.getBoardNo();
        }
        // 로그인한 회원의 번호 설정
        reply.setMemberNo(loginUser.getMemberNo());
        // 댓글 등록
        int result = replyService.insertReply(reply);
        // 댓글 등록 테스트
        System.out.println("게시글 번호 : " + reply.getBoardNo());
        System.out.println("댓글 작성자 번호 : " + reply.getMemberNo());
        System.out.println("댓글 내용 : " + reply.getComCon());
        System.out.println("댓글 등록 결과 : " + result);
        if (result > 0) {
            return "redirect:/board/detail?boardNo=" + reply.getBoardNo();
        } else {
            ra.addFlashAttribute("errorMsg", "댓글을 등록할 수 없는 게시글입니다.");
            return "redirect:/board/page";
        }
    }
    
    // 댓글 수정 / REQ-BRD-010
    @PostMapping("/update")
    public String updateReply(Reply reply, HttpSession session, RedirectAttributes ra) {
        Member loginUser = (Member) session.getAttribute("loginUser");
        // 로그인 여부 확인
        if (loginUser == null) {
            ra.addFlashAttribute("errorMsg", "로그인 후 댓글을 수정할 수 있습니다.");
            return "redirect:/board/detail?boardNo=" + reply.getBoardNo();
        }
        // 댓글 내용 확인
        if (reply.getComCon() == null || reply.getComCon().trim().isEmpty()) {
            ra.addFlashAttribute("errorMsg", "댓글 내용을 입력해주세요.");
            return "redirect:/board/detail?boardNo=" + reply.getBoardNo();
        }
        // 로그인한 회원 번호 설정
        reply.setMemberNo(loginUser.getMemberNo());
        // 댓글 수정
        int result = replyService.updateReply(reply);
        // 댓글 수정 테스트
        System.out.println("게시글 번호 : " + reply.getBoardNo());
        System.out.println("수정할 댓글 번호 : " + reply.getComNo());
        System.out.println("댓글 작성자 번호 : " + reply.getMemberNo());
        System.out.println("수정할 댓글 내용 : " + reply.getComCon());
        System.out.println("댓글 수정 결과 : " + result);
        if (result == 0) {
            ra.addFlashAttribute("errorMsg", "댓글이 존재하지 않거나 수정 권한이 없습니다.");
        }
        return "redirect:/board/detail?boardNo=" + reply.getBoardNo();
    }
    
    // 댓글 삭제 / REQ-BRD-011
    @PostMapping("/delete")
    public String deleteReply(Reply reply, HttpSession session, RedirectAttributes ra) {
        Member loginUser = (Member) session.getAttribute("loginUser");
        // 로그인 여부 확인
        if (loginUser == null) {
            ra.addFlashAttribute("errorMsg", "로그인 후 댓글을 삭제할 수 있습니다.");
            return "redirect:/board/detail?boardNo=" + reply.getBoardNo();
        }
        // 로그인 회원 번호 설정
        reply.setMemberNo(loginUser.getMemberNo());
        // 댓글 삭제
        int result = replyService.deleteReply(reply);
        // 댓글 삭제 테스트
        System.out.println("게시글 번호 : " + reply.getBoardNo());
        System.out.println("삭제할 댓글 번호 : " + reply.getComNo());
        System.out.println("로그인 회원 번호 : " + reply.getMemberNo());
        System.out.println("댓글 삭제 결과 : " + result);
        if (result == 0) {
            ra.addFlashAttribute("errorMsg", "댓글이 존재하지 않거나 삭제 권한이 없습니다.");
        }
        return "redirect:/board/detail?boardNo=" + reply.getBoardNo();
    }
}