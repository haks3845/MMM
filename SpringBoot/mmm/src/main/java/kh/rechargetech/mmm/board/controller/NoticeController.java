package kh.rechargetech.mmm.board.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import kh.rechargetech.mmm.board.model.service.BoardService;
import kh.rechargetech.mmm.board.model.vo.Board;
import kh.rechargetech.mmm.common.util.PaginationUtil;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/notice")
public class NoticeController {
	
	private final BoardService boardService;
	
	@GetMapping("/list")
    public String selectBoardList() {
        return "redirect:/notice/page";
    }
	
	@GetMapping("/page")
	   public String selectNoticePage(@RequestParam(value = "page", defaultValue = "1") int currentPage,
	                                  @RequestParam(value = "boardType", required = false) Integer boardType, 
	                                  Model model) {
	       
	       // 1. 페이징 쿼리 없이 조건에 맞는 전체 목록 조회
	       List<Board> allNoticeList = boardService.selectBoardListByType(boardType);

	       // 2. 공통 유틸로 페이징 처리 (boardList, listCount, currentPage, maxPage 자동 등록)
	       PaginationUtil.applyPagination(allNoticeList, currentPage, 10, model);

	       // 3. 공지사항 화면 전용 속성 유지
	       model.addAttribute("boardType", boardType); // 탭 활성화를 위해 추가
	       model.addAttribute("isNotice", true); // 화면에서 공지 게시판임을 구분하기 위한 플래그

	       return "board/list";
	   }
	
}
