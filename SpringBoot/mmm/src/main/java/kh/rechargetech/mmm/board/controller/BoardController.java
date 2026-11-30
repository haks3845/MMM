package kh.rechargetech.mmm.board.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.board.model.service.BoardService;
import kh.rechargetech.mmm.board.model.vo.Board;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/mmm/board")
public class BoardController {
	private final BoardService boardService;

		// 게시글
		// 게시글 목록 조회 / REQ-BRD-001
		@GetMapping("/list")
		public String selectBoardList() {
		    return "redirect:/mmm/board/page";
		}
		// 게시글 상세 조회 / REQ-BRD-002
		@GetMapping("/detail")
		public String selectBoardDetail(@RequestParam("boardNo") int boardNo, Model model) {
			Board board = boardService.selectBoardDetail(boardNo);
			model.addAttribute("board", board);
			// 게시글 상세 조회 테스트
		    System.out.println(board);
			return "board/detail";
		}
		
		// 게시글 검색 / REQ-BRD-003
		@GetMapping("/search")
		public String searchBoard(@RequestParam("searchType") String searchType, @RequestParam("keyword") String keyword, Model model) {
			keyword = keyword.trim();
		    // 검색어가 비어 있으면 게시판으로 이동
		    if (keyword.isEmpty()) {
		        return "redirect:/mmm/board/page";
		    }
		    List<Board> boardList = boardService.searchBoard(searchType, keyword);
		    model.addAttribute("boardList", boardList);
		    model.addAttribute("searchType", searchType);
		    model.addAttribute("keyword", keyword);
		    // 게시글 검색 테스트
		    System.out.println("검색 조건 : " + searchType);
		    System.out.println("검색어 : " + keyword);
		    System.out.println("검색 결과 수 : " + boardList.size());
		    System.out.println(boardList);
		    return "board/list";
		}

		// 게시글 페이지 이동 / REQ-BRD-004
		@GetMapping("/page")
		public String selectBoardPage(@RequestParam(value = "page", defaultValue = "1") int currentPage, Model model) {
			// 한 페이지에 보여줄 게시글 개수
			int boardLimit = 10;
			// 게시글 개수 조회
			int listCount = boardService.selectBoardCount();
			// 페이지 개수
			int maxPage = Math.max(1, (int) Math.ceil((double) listCount / boardLimit));
			// 현재 페이지 범위 제한
			currentPage = Math.max(1, Math.min(currentPage, maxPage));
			// 현재 페이지 게시글 조회
			List<Board> boardList = boardService.selectBoardPage(currentPage, boardLimit);
			model.addAttribute("boardList", boardList);
			model.addAttribute("listCount", listCount);
			model.addAttribute("currentPage", currentPage);
			model.addAttribute("maxPage", maxPage);
			// 페이지 이동 테스트
			System.out.println("전체 게시글 수 : " + listCount);
			System.out.println("현재 페이지 : " + currentPage);
			System.out.println("전체 페이지 : " + maxPage);
			System.out.println(boardList);
			return "board/list";
		}
		
		// 게시글 작성 / REQ-BRD-005
		// 게시글 작성 화면 이동 / 요구사항 X , 필요해서 넣은 기능
		@GetMapping("/write")
		public String writeBoard(HttpSession session, RedirectAttributes ra) {
		    // 로그인 회원 정보 가져오기
		    Member loginUser = (Member) session.getAttribute("loginUser");
			 // 로그인 여부 테스트
			 System.out.println("게시글 작성 화면 접근");
			 System.out.println("로그인 여부 : " + (loginUser != null));
			 if (loginUser == null) {
				System.out.println("비로그인 사용자 접근 차단");
				ra.addFlashAttribute("errorMsg", "로그인 후 게시글을 작성할 수 있습니다.");
			    return "redirect:/mmm/board/page";
			    }
			    System.out.println("게시글 작성 화면 이동");
			    return "board/write";
			}
		
		// 게시글 작성
		@PostMapping("/insert")
		public String insertBoard(Board board, HttpSession session) {
		    // 로그인 회원 정보 가져오기
		    Member loginUser = (Member) session.getAttribute("loginUser");
		    // 로그인 여부 확인
		    if (loginUser == null) {
		        return "redirect:/mmm/board/page";
		    }
		    // 제목 및 내용 입력 확인
		    if (board.getBoardTitle() == null
		            || board.getBoardTitle().trim().isEmpty()
		            || board.getBoardCon() == null
		            || board.getBoardCon().trim().isEmpty()) {
		        return "redirect:/mmm/board/write";
		    }
		    // 게시글 작성 회원 번호 설정
		    board.setMemberNo(loginUser.getMemberNo());
		    // 게시글 작성
		    int result = boardService.insertBoard(board);
		    // 게시글 작성 테스트
		    System.out.println("게시글 작성 결과 : " + result);
		    if (result > 0) {
		        return "redirect:/mmm/board/page";
		    } else {
		        return "redirect:/mmm/board/write";
		    }
		}
		
		// 게시글 수정 REQ-BRD-006
		// 게시글 수정 화면 이동
		@GetMapping("/edit")
		public String editBoard(@RequestParam("boardNo") int boardNo, HttpSession session, Model model, RedirectAttributes ra) {
		    // 로그인 회원 정보 가져오기
		    Member loginUser = (Member) session.getAttribute("loginUser");
		    // 로그인 여부 확인
		    if (loginUser == null) {
		        ra.addFlashAttribute("errorMsg", "로그인 후 게시글을 수정할 수 있습니다.");
		        return "redirect:/mmm/board/page";
		    }
		    // 기존 게시글 정보 조회
		    Board board = boardService.selectBoardDetail(boardNo);
		    // 게시글 존재 여부 확인
		    if (board == null) {
		        ra.addFlashAttribute("errorMsg", "존재하지 않는 게시글입니다.");
		        return "redirect:/mmm/board/page";
		    }
		    // 게시글 작성자 확인
		    if (loginUser.getMemberNo() != board.getMemberNo()) {
		        ra.addFlashAttribute("errorMsg", "본인이 작성한 게시글만 수정할 수 있습니다.");
		        return "redirect:/mmm/board/page";
		    }
		    model.addAttribute("board", board);
		    // 게시글 수정 화면 테스트
		    System.out.println("게시글 수정 화면 접근");
		    System.out.println("수정할 게시글 번호 : " + boardNo);
		    System.out.println(board);
		    return "board/edit";
		}
		
		// 게시글 수정
		@PostMapping("/update")
		public String updateBoard(Board board, HttpSession session, RedirectAttributes ra) {
		    // 로그인 회원 정보 가져오기
		    Member loginUser = (Member) session.getAttribute("loginUser");
		    // 로그인 여부 확인
		    if (loginUser == null) {
		        ra.addFlashAttribute("errorMsg", "로그인 후 게시글을 수정할 수 있습니다.");
		        return "redirect:/mmm/board/page";
		    }
		    // 제목 및 내용 입력 확인
		    if (board.getBoardTitle() == null
		            || board.getBoardTitle().trim().isEmpty()
		            || board.getBoardCon() == null
		            || board.getBoardCon().trim().isEmpty()) {
		        ra.addFlashAttribute("errorMsg", "제목과 내용을 입력해주세요.");
		        return "redirect:/mmm/board/edit?boardNo=" + board.getBoardNo();
		    }
		    // 로그인한 회원 번호 설정
		    board.setMemberNo(loginUser.getMemberNo());
		    // 게시글 수정
		    int result = boardService.updateBoard(board);
		    // 게시글 수정 테스트
		    System.out.println("수정할 게시글 번호 : " + board.getBoardNo());
		    System.out.println("게시글 수정 결과 : " + result);
		    if (result > 0) {
		        return "redirect:/mmm/board/detail?boardNo=" + board.getBoardNo();
		    } else {
		        ra.addFlashAttribute("errorMsg", "게시글이 존재하지 않거나 수정 권한이 없습니다.");
		        return "redirect:/mmm/board/page";
		    }
		}
		
		// 게시글 삭제 / REQ-BRD-007
		@PostMapping("/delete")
		public String deleteBoard(@RequestParam("boardNo") int boardNo, HttpSession session, RedirectAttributes ra) {
		    // 로그인 회원 정보 가져오기
		    Member loginUser = (Member) session.getAttribute("loginUser");
		    // 로그인 여부 확인
		    if (loginUser == null) {
		        ra.addFlashAttribute("errorMsg", "로그인 후 게시글을 삭제할 수 있습니다.");
		        return "redirect:/mmm/board/page";
		    }
		    // 로그인 회원 번호 가져오기
		    int memberNo = loginUser.getMemberNo();
		    // 게시글 삭제
		    int result = boardService.deleteBoard(boardNo, memberNo);
		    // 게시글 삭제 테스트
		    System.out.println("삭제할 게시글 번호 : " + boardNo);
		    System.out.println("게시글 삭제 결과 : " + result);
		    if (result > 0) {
		        return "redirect:/mmm/board/page";
		    } else {
		        ra.addFlashAttribute("errorMsg", "게시글이 존재하지 않거나 삭제 권한이 없습니다.");
		        return "redirect:/mmm/board/page";
		    }
		}

		// 댓글
		// 댓글 조회
		
		// 댓글 작성
		
		// 댓글 수정
		
		// 댓글 삭제
}