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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.attachment.service.AttachmentService;
import kh.rechargetech.mmm.board.model.vo.Board;
import kh.rechargetech.mmm.board.model.vo.Reply;
import kh.rechargetech.mmm.board.service.BoardService;
import kh.rechargetech.mmm.board.service.ReplyService;
import kh.rechargetech.mmm.member.model.vo.Member;
import kh.rechargetech.mmm.scrap.service.ScrapService;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/board")
public class BoardController {
	private final BoardService boardService;
	private final ReplyService replyService;
	private final AttachmentService attachmentService;
	private final ScrapService scrapService;
	
	// 게시글
	// 게시글 목록 조회 / REQ-BRD-001
	@GetMapping("/list")
	public String selectBoardList() {
		return "redirect:/board/page";
	}

	// 게시글 상세 조회 및 댓글 조회 / REQ-BRD-002, REQ-BRD-008 + 조회수 증가, 추천 및 비추천 정보 조회
	@GetMapping("/detail")
	public String selectBoardDetail(@RequestParam("boardNo") int boardNo, @RequestParam(value = "replyPage", defaultValue = "1") int replyPage, @RequestParam(value = "isPopup", defaultValue = "false") boolean isPopup, @RequestParam Map<String, String> listParams, Model model, HttpSession session, RedirectAttributes ra) {
		// 로그인 회원 확인
		Member loginUser = (Member) session.getAttribute("loginUser");
		// 현재 회원이 관리자인지 확인
		boolean isAdminPopup = isPopup && loginUser != null && "Y".equals(loginUser.getIsAdmin());
        // 게시글 상세 조회( 관리자 / 일반회원 분기 )
		Board board = isAdminPopup ? boardService.selectBoardDetailForAdmin(boardNo) : boardService.selectBoardDetail(boardNo);
		
		// 55번 줄 위치에 아래 방어 코드 추가!
	    if (board == null) {
	        ra.addFlashAttribute("errorMsg", "존재하지 않거나 숨김 처리된 게시글입니다.");
	        return "redirect:/board/page";
	    }
		
		if (board != null) {
			// 게시글 작성자 본인인지 확인
			boolean owner = loginUser != null && loginUser.getMemberNo() == board.getMemberNo();
			if (!owner && !isAdminPopup) {
				// 조회한 게시글 번호 목록 가져오기
				synchronized (session) {
					@SuppressWarnings("unchecked")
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
							// 증가된 조회수가 반영된 게시글 재조회
							board = boardService.selectBoardDetail(boardNo);
						}
					}
				}
			}
			// 게시글이 존재하는 경우 댓글 조회
			// 댓글 페이징
			// 한 페이지에 보여줄 부모 댓글 그룹 개수
			int replyLimit = 10;
			// 전체 부모 댓글 그룹 개수 조회
			int replyGroupCount = replyService.selectReplyGroupCount(boardNo);
			// 전체 댓글 페이지 개수
			int replyMaxPage = Math.max(1, (int) Math.ceil((double) replyGroupCount / replyLimit));
			// 현재 댓글 페이지 범위 제한
			replyPage = Math.max(1, Math.min(replyPage, replyMaxPage));
			// 현재 페이지 댓글 및 대댓글 조회
			List<Reply> replyList = replyService.selectReplyPage(boardNo, replyPage, replyLimit);
			// 댓글 페이징 정보 전달
			model.addAttribute("replyList", replyList);
			model.addAttribute("replyPage", replyPage);
			model.addAttribute("replyMaxPage", replyMaxPage);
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
		}
		// 게시글 첨부파일 목록 조회
		if (board != null) {
		    model.addAttribute("attachments", attachmentService.selectBoardAttachmentList(boardNo));
		}
		model.addAttribute("board", board);
		// 기존 게시글 목록 조건 전달
		addBoardListContext(model, listParams);
		//게시글 타입이 1(공지) 또는 2(DR알람)인지 확인하여 모델에 전달
		boolean isNotice = (board != null && (board.getBoardType() == 1 || board.getBoardType() == 2));
		model.addAttribute("isNotice", isNotice);
		// 인기 게시글 조회
		addPopularBoardList(model);
				
		boolean isScrapped = false;
		if (loginUser != null) {
		    isScrapped = scrapService.isScrapped(loginUser.getMemberId(), boardNo);
		}
		int scrapCount = scrapService.getBoardScrapCount(boardNo);

		model.addAttribute("isScrapped", isScrapped);
		model.addAttribute("scrapCount", scrapCount);
		
		return "board/detail";
	}

	// 게시글 검색 / REQ-BRD-003
	@GetMapping("/search")
	public String searchBoard(@RequestParam("searchType") String searchType, @RequestParam("keyword") String keyword, @RequestParam(value = "page", defaultValue = "1") int currentPage, @RequestParam(value = "category", defaultValue = "0") String category, Model model) {
	    int selectedCategory = normalizeCategory(category);
	    keyword = keyword.trim();
	    // 검색어가 비어 있으면 해당 카테고리 목록으로 이동
	    if (keyword.isEmpty()) {
	        return "redirect:/board/page?category=" + selectedCategory;
	    }
	    // 한 페이지에 보여줄 게시글 개수
	    int boardLimit = 10;
	    // 검색 조건 및 카테고리에 해당하는 전체 게시글 개수
	    int listCount = boardService.searchBoardCount(searchType, keyword, selectedCategory);
	    // 전체 페이지 개수
	    int maxPage = Math.max(1, (int) Math.ceil((double) listCount / boardLimit));
	    // 현재 페이지 범위 제한
	    currentPage = Math.max(1, Math.min(currentPage, maxPage));
	    // 현재 페이지의 검색 결과 조회
	    List<Board> boardList = boardService.searchBoard(searchType, keyword, currentPage, boardLimit, selectedCategory);
	    addBoardPageAttributes(model, boardList, listCount, currentPage, maxPage, selectedCategory);
	    model.addAttribute("searchType", searchType);
	    model.addAttribute("keyword", keyword);
	    // 인기 게시글 조회
	    addPopularBoardList(model);
	    return "board/list";
	}

	// 게시글 페이지 이동 / REQ-BRD-004
	@GetMapping("/page")
	public String selectBoardPage(@RequestParam(value = "page", defaultValue = "1") int currentPage, @RequestParam(value = "category", defaultValue = "0") String category, Model model) {
	    int selectedCategory = normalizeCategory(category);
	    // 한 페이지에 보여줄 게시글 개수
	    int boardLimit = 10;
	    // 카테고리별 게시글 개수 조회
	    int listCount = boardService.selectBoardCount(selectedCategory);
	    // 페이지 개수
	    int maxPage = Math.max(1, (int) Math.ceil((double) listCount / boardLimit));
	    // 현재 페이지 범위 제한
	    currentPage = Math.max(1, Math.min(currentPage, maxPage));
	    // 현재 페이지 게시글 조회
	    List<Board> boardList = boardService.selectBoardPage(currentPage, boardLimit, selectedCategory);
	    addBoardPageAttributes(model, boardList, listCount, currentPage, maxPage, selectedCategory);
	    // 인기 게시글 조회
	    addPopularBoardList(model);
	    return "board/list";
	}
	// 게시글 작성 / REQ-BRD-005
	// 게시글 작성 화면 이동 / 요구사항 X 
	@GetMapping("/write")
	public String writeBoard(@RequestParam(value = "category", defaultValue = "0") String category, HttpSession session, Model model, RedirectAttributes ra) {
	    // 로그인 회원 정보 가져오기
	    Member loginUser = (Member) session.getAttribute("loginUser");
	    if (loginUser == null) {
	        ra.addFlashAttribute("errorMsg", "로그인 후 게시글을 작성할 수 있습니다.");
	        return "redirect:/board/page";
	    }
	    // 기본 카테고리 설정
	    int selectedCategory = normalizeCategory(category);
	    model.addAttribute("category", selectedCategory);
	    model.addAttribute("selectedCategory", selectedCategory == 0 ? 1 : selectedCategory);
	    return "board/write";
	}

	// 게시글 작성 및 첨부파일 등록 / REQ-BRD-005
	@PostMapping("/insert")
	public String insertBoard(Board board, @RequestParam(value = "files", required = false) MultipartFile[] files, HttpSession session, RedirectAttributes ra) {
	    // 로그인 회원 정보 가져오기
	    Member loginUser = (Member) session.getAttribute("loginUser");
	    // 로그인 여부 확인
	    if (loginUser == null) {
	        return "redirect:/board/page";
	    }
	    // 카테고리 유효성 확인
	    if (!isValidBoardCategory(board.getBoardCategory())) {
	        ra.addFlashAttribute("errorMsg", "올바른 게시글 카테고리를 선택해주세요.");
	        return "redirect:/board/write";
	    }
	    ra.addAttribute("category", board.getBoardCategory());
	    // 제목 및 내용 입력 확인
	    if (!isValidBoardContent(board)) {
	        ra.addFlashAttribute("errorMsg", "제목과 내용을 입력해주세요.");
	        return "redirect:/board/write";
	    }
	    // 게시글 작성 회원 번호 설정
	    board.setMemberNo(loginUser.getMemberNo());
	    board.setBoardType(3);
	    // 게시글 및 첨부파일 등록
	    try {
	        int result = boardService.insertBoard(board, files);
	        if (result > 0) {
	            return "redirect:/board/page";
	        }
	    } catch (ResponseStatusException e) {
	        ra.addFlashAttribute("errorMsg", e.getReason());
	    }
	    return "redirect:/board/write";
	}

	// 게시글 수정 / REQ-BRD-006
	// 게시글 수정 화면 이동
	@GetMapping("/edit")
	public String editBoard(@RequestParam("boardNo") int boardNo, @RequestParam Map<String, String> listParams, HttpSession session, Model model, RedirectAttributes ra) {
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
		// 일반 게시글 수정 여부 확인
		if (board.getBoardType() != 3) {
		    return "redirect:/board/page";
		}
		model.addAttribute("attachments", attachmentService.selectBoardAttachmentList(boardNo));
		model.addAttribute("board", board);
		// 기존 게시글 목록 조건 전달
		addBoardListContext(model, listParams);
		return "board/edit";
	}

	// 게시글 및 첨부파일 수정 / REQ-BRD-006
	@PostMapping("/update")
	public String updateBoard(Board board, @RequestParam(value = "files", required = false) MultipartFile[] files, @RequestParam(value = "deleteFileNos", required = false) List<Integer> deleteFileNos, @RequestParam Map<String, String> listParams, HttpSession session, RedirectAttributes ra) {
	    // 로그인 회원 정보 가져오기
	    Member loginUser = (Member) session.getAttribute("loginUser");
	    // 로그인 여부 확인
	    if (loginUser == null) {
	        ra.addFlashAttribute("errorMsg", "로그인 후 게시글을 수정할 수 있습니다.");
	        return "redirect:/board/page";
	    }
	    // 기존 게시글 목록 조건 유지
	    addBoardListContext(ra, listParams);
	    // 카테고리 유효성 확인
	    if (!isValidBoardCategory(board.getBoardCategory())) {
	        ra.addFlashAttribute("errorMsg", "올바른 게시글 카테고리를 선택해주세요.");
	        return "redirect:/board/edit?boardNo=" + board.getBoardNo();
	    }
	    // 제목 및 내용 입력 확인
	    if (!isValidBoardContent(board)) {
	        ra.addFlashAttribute("errorMsg", "제목과 내용을 입력해주세요.");
	        return "redirect:/board/edit?boardNo=" + board.getBoardNo();
	    }
	    // 로그인 회원 번호 및 게시글 유형 설정
	    board.setMemberNo(loginUser.getMemberNo());
	    board.setBoardType(3);
	    // 게시글 및 첨부파일 수정
	    try {
	        int result = boardService.updateBoard(board, files, deleteFileNos);
	        if (result > 0) {
	            return "redirect:/board/detail?boardNo=" + board.getBoardNo();
	        }
	    } catch (ResponseStatusException e) {
	        ra.addFlashAttribute("errorMsg", e.getReason());
	        return "redirect:/board/edit?boardNo=" + board.getBoardNo();
	    }
	    ra.addFlashAttribute("errorMsg", "게시글이 존재하지 않거나 수정 권한이 없습니다.");
	    return "redirect:/board/page";
	}

	// 게시글 및 첨부파일 삭제 / REQ-BRD-007
	@PostMapping("/delete")
	public String deleteBoard(@RequestParam("boardNo") int boardNo, @RequestParam Map<String, String> listParams, HttpSession session, RedirectAttributes ra) {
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
	    if (result <= 0) {
	        ra.addFlashAttribute("errorMsg", "게시글이 존재하지 않거나 삭제 권한이 없습니다.");
	    }
	    // 기존 게시글 목록 조건 유지
	    addBoardListContext(ra, listParams);
	    return listParams.getOrDefault("keyword", "").trim().isEmpty() ? "redirect:/board/page" : "redirect:/board/search";
	}

	// 게시글 추천 및 비추천 등록, 변경, 취소 / 요구사항X
	@PostMapping("/vote")
	public ResponseEntity<Map<String, Object>> voteBoard(@RequestParam("boardNo") int boardNo, @RequestParam("voteType") String voteType, HttpSession session) {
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
		return ResponseEntity.ok(response);
	}
	
	// 조회 카테고리 확인
	private int normalizeCategory(String category) {
	    if ("1".equals(category) || "2".equals(category) || "3".equals(category)) {
	        return Integer.parseInt(category);
	    }
	    return 0;
	}

	// 게시글 카테고리 유효성 확인
	private boolean isValidBoardCategory(Integer boardCategory) {
	    return boardCategory != null && boardCategory >= 1 && boardCategory <= 3;
	}

	// 게시글 제목 및 에디터 입력값 확인
	private boolean isValidBoardContent(Board board) {
	    return board.getBoardTitle() != null && !board.getBoardTitle().trim().isEmpty() && board.getBoardConHtml() != null && !board.getBoardConHtml().trim().isEmpty();
	}
	
	// 기존 게시글 목록 조건 유지
	private void addBoardListContext(Model model, Map<String, String> listParams) {
	    model.addAttribute("category", normalizeCategory(listParams.get("category")));
	    model.addAttribute("page", listParams.getOrDefault("page", "1"));
	    model.addAttribute("searchType", listParams.getOrDefault("searchType", ""));
	    model.addAttribute("keyword", listParams.getOrDefault("keyword", ""));
	}
	
	// 게시글 목록 및 페이징 정보 전달
	private void addBoardPageAttributes(Model model, List<Board> boardList, int listCount, int currentPage, int maxPage, int category) {
	    model.addAttribute("boardList", boardList);
	    model.addAttribute("listCount", listCount);
	    model.addAttribute("currentPage", currentPage);
	    model.addAttribute("maxPage", maxPage);
	    model.addAttribute("category", category);
	}

	// 인기 게시글 조회 / 요구사항X
	private void addPopularBoardList(Model model) {
		// 추천 인기 게시글 조회
		model.addAttribute("popularUpList", boardService.selectPopularUpList());
		// 댓글 인기 게시글 조회
		model.addAttribute("popularReplyList", boardService.selectPopularReplyList());
		// 조회 인기 게시글 조회
		model.addAttribute("popularViewList", boardService.selectPopularViewList());
	}
	
	// 부적절한 게시글 숨김 처리 (관리자) / REQ-BRD-012 
	@PostMapping("/admin/delete")
	public String adminDeleteBoard(@RequestParam("boardNo") int boardNo, HttpSession session, RedirectAttributes ra) {
		Member loginUser = (Member) session.getAttribute("loginUser");
		// 관리자 권한 확인
		if (loginUser == null || !"Y".equals(loginUser.getIsAdmin())) {
			ra.addFlashAttribute("errorMsg", "관리자만 이용할 수 있습니다.");
			return "redirect:/board/page";
		}
		// 게시글 숨김 처리
		int result = boardService.adminDeleteBoard(boardNo);
		if (result == 0) {
			ra.addFlashAttribute("errorMsg", "게시글 숨김 처리에 실패했습니다.");
		}
		return "redirect:/admin/main";
	}
	
	// 게시글 수정 (관리자)
	@PostMapping("/admin/update")
	public String adminUpdateBoard(Board board, 
	                               @RequestParam(value = "files", required = false) MultipartFile[] files, 
	                               @RequestParam(value = "deleteFileNos", required = false) List<Integer> deleteFileNos, 
	                               HttpSession session, 
	                               RedirectAttributes ra) {
	    // 로그인 회원 정보 가져오기
	    Member loginUser = (Member) session.getAttribute("loginUser");
	    // 관리자 권한 확인
	    if (loginUser == null || !"Y".equals(loginUser.getIsAdmin())) {
	        ra.addFlashAttribute("errorMsg", "관리자만 이용할 수 있습니다.");
	        return "redirect:/board/page";
	    }
	    // 제목 및 내용 입력 확인 (웹에디터 내용 검증 포함)
	    if (!isValidBoardContent(board)) {
	        ra.addFlashAttribute("errorMsg", "제목과 내용을 입력해주세요.");
	        return "redirect:/board/admin/edit?boardNo=" + board.getBoardNo();
	    }
	    
	    // 게시글 및 첨부파일 수정
	    try {
	        int result = boardService.updateBoard(board, files, deleteFileNos);
	        if (result > 0) {
	            ra.addFlashAttribute("successMsg", "공지사항이 수정되었습니다.");
	            return "redirect:/admin/main?tab=notice"; // 관리자 페이지로 복귀 (상세조회로 가려면 기존 코드 유지)
	        }
	    } catch (ResponseStatusException e) {
	        ra.addFlashAttribute("errorMsg", e.getReason());
	        return "redirect:/board/admin/edit?boardNo=" + board.getBoardNo();
	    }
	    
	    ra.addFlashAttribute("errorMsg", "게시글이 존재하지 않거나 수정 권한이 없습니다.");
	    return "redirect:/board/page";
	}
	
	// 게시글 수정 화면 이동 (관리자)
	@GetMapping("/admin/edit")
	public String adminEditBoard(@RequestParam("boardNo") int boardNo, HttpSession session, Model model, RedirectAttributes ra) {
		// 로그인 회원 정보 가져오기
		Member loginUser = (Member) session.getAttribute("loginUser");
		// 관리자 권한 확인
		if (loginUser == null || !"Y".equals(loginUser.getIsAdmin())) {
			ra.addFlashAttribute("errorMsg", "관리자만 이용할 수 있습니다.");
			return "redirect:/board/page";
		}
		// 기존 게시글 정보 조회
		Board board = boardService.selectBoardDetail(boardNo);
		// 게시글 존재 여부 확인
		if (board == null) {
			ra.addFlashAttribute("errorMsg", "존재하지 않는 게시글입니다.");
			return "redirect:/board/page";
		}
		model.addAttribute("attachments", attachmentService.selectBoardAttachmentList(boardNo));
		model.addAttribute("board", board);
		return "board/edit";
	}
			
	// 게시글 작성 (관리자)
	@PostMapping("/admin/insert")
	public String adminInsertBoard(Board board, 
	                               @RequestParam(value = "files", required = false) MultipartFile[] files, 
	                               HttpSession session, 
	                               RedirectAttributes ra) {
	    // 로그인 회원 정보 가져오기
	    Member loginUser = (Member) session.getAttribute("loginUser");
	    // 관리자 권한 확인
	    if (loginUser == null || !"Y".equals(loginUser.getIsAdmin())) {
	        ra.addFlashAttribute("errorMsg", "관리자만 이용할 수 있습니다.");
	        return "redirect:/board/page";
	    }
	    // 제목 및 내용 입력 확인 (웹에디터 내용 검증 포함)
	    if (!isValidBoardContent(board)) {
	        ra.addFlashAttribute("errorMsg", "제목과 내용을 입력해주세요.");
	        return "redirect:/board/admin/write"; // 실패 시 관리자 작성 폼으로 복귀
	    }
	    // 게시글 작성 회원 번호 설정
	    board.setMemberNo(loginUser.getMemberNo());
	    // 화면에서 선택한 값이 1(공지)이나 2(DR알림)가 아닐 경우에만 기본값 1로 설정
	    if (board.getBoardType() != 1 && board.getBoardType() != 2) {
	        board.setBoardType(1);
	    }
	    
	    // 게시글 및 첨부파일 등록 (일반 게시글과 동일한 서비스 메서드 호출)
	    try {
	        int result = boardService.insertBoard(board, files);
	        if (result > 0) {
	            return "redirect:/notice/page"; // 등록 성공 시 공지 및 DR알림 페이지로 이동
	        }
	    } catch (ResponseStatusException e) {
	        ra.addFlashAttribute("errorMsg", e.getReason());
	    }
	    
	    return "redirect:/board/admin/write";
	}
	
	// 게시글 작성 화면 이동 (관리자)
	@GetMapping("/admin/write")
	public String adminWriteBoard(HttpSession session, RedirectAttributes ra, Model model) {
		// 로그인 회원 정보 가져오기
		Member loginUser = (Member) session.getAttribute("loginUser");
		// 관리자 권한 확인
		if (loginUser == null || !"Y".equals(loginUser.getIsAdmin())) {
			ra.addFlashAttribute("errorMsg", "관리자만 이용할 수 있습니다.");
			return "redirect:/board/page";
		}
		model.addAttribute("isAdminNotice", true); // write.html에서 공지 작성임을 구분하기 위한 플래그
		return "board/write";
	}
}
