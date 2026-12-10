package kh.rechargetech.mmm.board.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import kh.rechargetech.mmm.board.model.service.BoardService;
import kh.rechargetech.mmm.board.model.vo.Board;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class NoticeController {
	
	private final BoardService boardService;
	
	 @GetMapping("/notice")
	    public String selectNoticePage(@RequestParam(value = "page", defaultValue = "1") int currentPage, 
	    							   @RequestParam(value = "boardType", required = false) Integer boardType, Model model) {
		 	System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@");
	        int boardLimit = 10;
	        int listCount = boardService.selectNoticeCount(boardType);
	        int maxPage = Math.max(1, (int) Math.ceil((double) listCount / boardLimit));
	        currentPage = Math.max(1, Math.min(currentPage, maxPage));
	       
	        List<Board> boardList = boardService.selectNoticePage(currentPage, boardLimit, boardType);
	        
	        model.addAttribute("boardList", boardList);
	        model.addAttribute("listCount", listCount);
	        model.addAttribute("currentPage", currentPage);
	        model.addAttribute("maxPage", maxPage);
	        model.addAttribute("boardType", boardType); // 탭 활성화를 위해 추가
	        model.addAttribute("isNotice", true); // 화면에서 공지 게시판임을 구분하기 위한 플래그

	        return "board/list";
	    }
	
}
