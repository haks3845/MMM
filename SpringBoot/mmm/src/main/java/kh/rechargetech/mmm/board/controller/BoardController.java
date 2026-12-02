package kh.rechargetech.mmm.board.controller;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.board.model.service.BoardService;
import kh.rechargetech.mmm.board.model.service.ReplyService;
import kh.rechargetech.mmm.board.model.vo.Board;
import kh.rechargetech.mmm.board.model.vo.Reply;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/board")
public class BoardController {
	private final BoardService boardService;
	private final ReplyService replyService;

		// 게시글
		// 게시글 목록 조회 / REQ-BRD-001
		@GetMapping("/list")
		public String selectBoardList() {
		    return "redirect:/board/page";
		}
		
		// 게시글 상세 조회 및 댓글 조회 / REQ-BRD-002, REQ-BRD-008 + 조회수 증가 
		@GetMapping("/detail")
		public String selectBoardDetail(@RequestParam("boardNo") int boardNo, Model model, HttpSession session) {
		    // 게시글 상세 조회
		    Board board = boardService.selectBoardDetail(boardNo);
		    if (board != null) {
		        // 로그인 회원 확인
		        Member loginUser = (Member) session.getAttribute("loginUser");
		        // 게시글 작성자 본인인지 확인
		        boolean owner = loginUser != null && loginUser.getMemberNo() == board.getMemberNo();
		        if (!owner) {
		        	// 조회한 게시글 번호 목록 가져오기
		            synchronized (session) {@SuppressWarnings("unchecked")
		                Set<Integer> viewedBoards = (Set<Integer>) session.getAttribute("viewedBoards");
		                if (viewedBoards == null) {
		                    viewedBoards = new HashSet<>();
		                    session.setAttribute("viewedBoards", viewedBoards);
		                }
		                // 처음 조회하는 게시글인지 확인
		                if (!viewedBoards.contains(boardNo)) {
		                    int result = boardService.increaseBoardCount(boardNo);
		                    if (result == 1) {
		                        viewedBoards.add(boardNo);
		                        System.out.println("조회수 증가 결과 : " + result);
		                    }
		                }
		            }
		            // 증가된 조회수가 반영된 게시글 재조회
		            board = boardService.selectBoardDetail(boardNo);
		        }
		        // 게시글이 존재하는 경우 댓글 조회
		        if (board != null) {
		            List<Reply> replyList = replyService.selectReplyList(boardNo);
		            model.addAttribute("replyList", replyList);
		            System.out.println("게시글 번호 : " + boardNo);
		            System.out.println("조회수 : " + board.getBoardCount());
		            System.out.println("댓글 개수 : " + replyList.size());
		            System.out.println(replyList);
		            // 추천 및 비추천 개수 조회
		            int upCount = boardService.selectUpCount(boardNo);
		            int downCount = boardService.selectDownCount(boardNo);
		            // 로그인 회원의 추천 상태 조회
		            String myVote = null;
		            if (loginUser != null) {
		                myVote = boardService.selectMyVote(boardNo, loginUser.getMemberNo());
		            }
		            // 추천 및 비추천 데이터 전달
		            model.addAttribute("upCount", upCount);
		            model.addAttribute("downCount", downCount);
		            model.addAttribute("myVote", myVote);
		            // 추천 및 비추천 조회 테스트
		            System.out.println("추천 수 : " + upCount);
		            System.out.println("비추천 수 : " + downCount);
		            System.out.println("나의 추천 상태 : " + myVote);
		        }
		    }
		    model.addAttribute("board", board);
		    System.out.println(board);
		    return "board/detail";
		}
		
		// 게시글 검색 / REQ-BRD-003
		@GetMapping("/search")
		public String searchBoard(@RequestParam("searchType") String searchType, @RequestParam("keyword") String keyword,
		        				  @RequestParam(value = "page", defaultValue = "1") int currentPage, Model model) {
		    keyword = keyword.trim();
		    // 검색어가 비어 있으면 게시판으로 이동
		    if (keyword.isEmpty()) {
		        return "redirect:/board/page";
		    }
		    // 한 페이지에 보여줄 게시글 개수
		    int boardLimit = 10;
		    // 검색 조건에 해당하는 전체 게시글 개수
		    int listCount = boardService.searchBoardCount(searchType, keyword);
		    // 전체 페이지 개수
		    int maxPage = Math.max(1, (int) Math.ceil((double) listCount / boardLimit));
		    // 현재 페이지 범위 제한
		    currentPage = Math.max(1, Math.min(currentPage, maxPage));
		    // 현재 페이지의 검색 결과 조회
		    List<Board> boardList = boardService.searchBoard(searchType, keyword, currentPage, boardLimit);
		    model.addAttribute("boardList", boardList);
		    model.addAttribute("searchType", searchType);
		    model.addAttribute("keyword", keyword);
		    model.addAttribute("listCount", listCount);
		    model.addAttribute("currentPage", currentPage);
		    model.addAttribute("maxPage", maxPage);
		    // 게시글 검색 테스트
		    System.out.println("검색 조건 : " + searchType);
		    System.out.println("검색어 : " + keyword);
		    System.out.println("전체 검색 결과 수 : " + listCount);
		    System.out.println("현재 페이지 : " + currentPage);
		    System.out.println("전체 페이지 : " + maxPage);
		    System.out.println("현재 조회 개수 : " + boardList.size());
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
			    return "redirect:/board/page";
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
		        return "redirect:/board/page";
		    }
		    // 제목 및 내용 입력 확인
		    if (board.getBoardTitle() == null
		            || board.getBoardTitle().trim().isEmpty()
		            || board.getBoardCon() == null
		            || board.getBoardCon().trim().isEmpty()) {
		        return "redirect:/board/write";
		    }
		    // 게시글 작성 회원 번호 설정
		    board.setMemberNo(loginUser.getMemberNo());
		    // 게시글 작성
		    int result = boardService.insertBoard(board);
		    // 게시글 작성 테스트
		    System.out.println("게시글 작성 결과 : " + result);
		    if (result > 0) {
		        return "redirect:/board/page";
		    } else {
		        return "redirect:/board/write";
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
		        return "redirect:/board/page";
		    }
		    // 기존 게시글 정보 조회
		    Board board = boardService.selectBoardDetail(boardNo);
		    // 게시글 존재 여부 확인
		    if (board == null) {
		        ra.addFlashAttribute("errorMsg", "존재하지 않는 게시글입니다.");
		        return "redirect:/board/page";
		    }
		    // 게시글 작성자 확인
		    if (loginUser.getMemberNo() != board.getMemberNo()) {
		        ra.addFlashAttribute("errorMsg", "본인이 작성한 게시글만 수정할 수 있습니다.");
		        return "redirect:/board/page";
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
		        return "redirect:/board/page";
		    }
		    // 제목 및 내용 입력 확인
		    if (board.getBoardTitle() == null
		            || board.getBoardTitle().trim().isEmpty()
		            || board.getBoardCon() == null
		            || board.getBoardCon().trim().isEmpty()) {
		        ra.addFlashAttribute("errorMsg", "제목과 내용을 입력해주세요.");
		        return "redirect:/board/edit?boardNo=" + board.getBoardNo();
		    }
		    // 로그인한 회원 번호 설정
		    board.setMemberNo(loginUser.getMemberNo());
		    // 게시글 수정
		    int result = boardService.updateBoard(board);
		    // 게시글 수정 테스트
		    System.out.println("수정할 게시글 번호 : " + board.getBoardNo());
		    System.out.println("게시글 수정 결과 : " + result);
		    if (result > 0) {
		        return "redirect:/board/detail?boardNo=" + board.getBoardNo();
		    } else {
		        ra.addFlashAttribute("errorMsg", "게시글이 존재하지 않거나 수정 권한이 없습니다.");
		        return "redirect:/board/page";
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
		        return "redirect:/board/page";
		    }
		    // 로그인 회원 번호 가져오기
		    int memberNo = loginUser.getMemberNo();
		    // 게시글 삭제
		    int result = boardService.deleteBoard(boardNo, memberNo);
		    // 게시글 삭제 테스트
		    System.out.println("삭제할 게시글 번호 : " + boardNo);
		    System.out.println("게시글 삭제 결과 : " + result);
		    if (result > 0) {
		        return "redirect:/board/page";
		    } else {
		        ra.addFlashAttribute("errorMsg", "게시글이 존재하지 않거나 삭제 권한이 없습니다.");
		        return "redirect:/board/page";
		    }
		}

		// 게시글 추천 및 비추천 / 요구사항X
		@PostMapping("/vote")
		public ResponseEntity<?> voteBoard(@RequestParam("boardNo") int boardNo, @RequestParam("voteType") String voteType, HttpSession session) {
		    // 로그인 회원 확인
		    Member loginUser = (Member) session.getAttribute("loginUser");
		    if (loginUser == null) {
		        return ResponseEntity.status(401).body(Map.of("message", "로그인 후 이용할 수 있습니다."));
		    }
		    // 잘못된 추천 유형 확인
		    if (!"LIKE".equals(voteType) && !"DISLIKE".equals(voteType)) {
		        return ResponseEntity.badRequest().body(Map.of("message", "잘못된 요청입니다."));
		    }
		    int memberNo = loginUser.getMemberNo();
		    // 추천 및 비추천 처리
		    int result = boardService.voteBoard(boardNo, memberNo, voteType);
		    if (result == 0) {
		        return ResponseEntity.status(403).body(Map.of("message", "추천할 수 없는 게시글입니다."));
		    }
		    // 변경된 추천 및 비추천 정보 조회
		    int upCount = boardService.selectUpCount(boardNo);
		    int downCount = boardService.selectDownCount(boardNo);
		    String myVote = boardService.selectMyVote(boardNo, memberNo);
		    // JSON으로 반환할 데이터
		    Map<String, Object> response = new HashMap<>();
		    response.put("upCount", upCount);
		    response.put("downCount", downCount);
		    response.put("myVote", myVote);
		    // 콘솔 테스트
		    System.out.println("게시글 번호 : " + boardNo);
		    System.out.println("회원 번호 : " + memberNo);
		    System.out.println("요청한 추천 상태 : " + voteType);
		    System.out.println("추천 및 비추천 처리 결과 : " + result);
		    System.out.println("추천 수 : " + upCount);
		    System.out.println("비추천 수 : " + downCount);
		    System.out.println("나의 추천 상태 : " + myVote);
		    return ResponseEntity.ok(response);
		}
}

