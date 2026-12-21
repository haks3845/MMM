package kh.rechargetech.mmm.board.service;

import java.util.ArrayList;
import java.util.List;

import org.jsoup.Jsoup;
import org.owasp.html.CssSchema;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import kh.rechargetech.mmm.attachment.model.vo.Attachment;
import kh.rechargetech.mmm.attachment.service.AttachmentService;
import kh.rechargetech.mmm.board.mapper.BoardMapper;
import kh.rechargetech.mmm.board.mapper.ReplyMapper;
import kh.rechargetech.mmm.board.model.vo.Board;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BoardService {
	private final BoardMapper boardMapper;
	private final ReplyMapper replyMapper;
	private final AttachmentService attachmentService;
	
	// 게시글 에디터에서 허용할 HTML 및 CSS
	private static final PolicyFactory BOARD_HTML_POLICY = new HtmlPolicyBuilder()
	    .allowElements("p", "br", "span", "strong", "b", "em", "i", "u", "s", "strike", "h1", "h2", "h3", "ol", "ul", "li")
	    .allowAttributes("class").matching(false, "ql-size-small", "ql-size-large", "ql-size-huge", "ql-align-left", "ql-align-center", "ql-align-right", "ql-align-justify")
	    .onElements("span", "p", "h1", "h2", "h3", "li")
	    .allowStyling(CssSchema.withProperties(List.of("color", "background-color", "text-align", "rgb()")))
	    .toFactory();
	
	// 게시글 상세 조회
	public Board selectBoardDetail(int boardNo) {
		return boardMapper.selectBoardDetail(boardNo);
	}
	
	// 게시글 조회수 증가
	public int increaseBoardCount(int boardNo) {
	    return boardMapper.increaseBoardCount(boardNo);
	}
	
	// 게시글 검색
	public List<Board> searchBoard(String searchType, String keyword, int currentPage, int boardLimit, int category) {
	    int startRow = (currentPage - 1) * boardLimit + 1;
	    int endRow = currentPage * boardLimit;
	    return boardMapper.searchBoard(searchType, keyword, startRow, endRow, category);
	}
	
	// 검색 조건에 해당하는 게시글 개수 조회
	public int searchBoardCount(String searchType, String keyword, int category) {
	    return boardMapper.searchBoardCount(searchType, keyword, category);
	}
	
	// 게시글 페이지 이동
	public List<Board> selectBoardPage(int currentPage, int boardLimit, int category) {
	    int startRow = (currentPage - 1) * boardLimit + 1;
	    int endRow = currentPage * boardLimit;
	    return boardMapper.selectBoardPage(startRow, endRow, category);
	}
	
	// 게시글 개수 조회
	public int selectBoardCount(int category) {
	    return boardMapper.selectBoardCount(category);
	}
	
	// 게시글 작성
	public int insertBoard(Board board) {
	    board.setBoardConHtml(null);
	    return boardMapper.insertBoard(board);
	}

	// 게시글 및 첨부파일 등록
	@Transactional
	public int insertBoard(Board board, MultipartFile[] files) {
	    prepareBoardContent(board);
	    int result = boardMapper.insertBoard(board);
	    if (result == 1) {
	        attachmentService.insertBoardAttachments(board.getBoardNo(), files);
	    }
	    return result;
	}

	// 게시글 수정
	public int updateBoard(Board board) {
	    board.setBoardConHtml(null);
	    return boardMapper.updateBoard(board);
	}

	// 게시글 및 첨부파일 수정
	@Transactional
	public int updateBoard(Board board, MultipartFile[] files, List<Integer> deleteFileNos) {
	    prepareBoardContent(board);
	    int result = boardMapper.updateBoard(board);
	    if (result == 1) {
	        // 기존 첨부파일 삭제
	        attachmentService.deleteBoardAttachments(board.getBoardNo(), deleteFileNos);
	        // 신규 첨부파일 등록
	        attachmentService.insertBoardAttachments(board.getBoardNo(), files);
	    }
	    return result;
	}
	
	// 게시글 에디터 내용 검증 및 일반 텍스트 추출
	private void prepareBoardContent(Board board) {
	    String html = board.getBoardConHtml();
	    // 에디터 입력값 확인
	    if (html == null || html.isBlank()) {
	        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "내용을 입력해주세요.");
	    }
	    // HTML 입력 크기 제한
	    if (html.length() > 100000) {
	        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "게시글 내용이 너무 깁니다.");
	    }
	    // 허용된 HTML 및 서식만 유지
	    html = BOARD_HTML_POLICY.sanitize(html);
	    // 일반 텍스트 추출
	    String text = Jsoup.parseBodyFragment(html).text();
	    // 실제 입력 내용 확인
	    if (text.isBlank()) {
	        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "내용을 입력해주세요.");
	    }
	    board.setBoardConHtml(html);
	    board.setBoardCon(text);
	}

	// 게시글 삭제 및 연결된 데이터 일괄 삭제
	@Transactional
	public int deleteBoard(int boardNo, int memberNo) {
	    // 게시글 삭제 권한 확인
	    Integer targetBoardNo = boardMapper.selectBoardForDelete(boardNo, memberNo);
	    if (targetBoardNo == null) {
	        return 0;
	    }
	    // 댓글 일괄 삭제
	    replyMapper.deleteReplyList(boardNo);
	    // 추천 및 비추천 일괄 삭제
	    boardMapper.deleteVoteList(boardNo);
	    // 첨부파일 목록 조회
	    List<Attachment> attachments = attachmentService.selectBoardAttachmentList(boardNo);
	    List<Integer> deleteFileNos = new ArrayList<>();
	    // 삭제할 첨부파일 번호 추출
	    for (Attachment attachment : attachments) {
	        deleteFileNos.add(attachment.getFileNo());
	    }
	    // 첨부파일 일괄 삭제
	    attachmentService.deleteBoardAttachments(boardNo, deleteFileNos);
	    // 게시글 삭제
	    int result = boardMapper.deleteBoard(boardNo, memberNo);
	    // 게시글 삭제 실패 시 롤백
	    if (result != 1) {
	        throw new IllegalStateException("게시글 삭제 실패");
	    }
	    return result;
	}

	// 추천 개수 조회
	public int selectUpCount(int boardNo) {
	    return boardMapper.selectUpCount(boardNo);
	}

	// 비추천 개수 조회
	public int selectDownCount(int boardNo) {
	    return boardMapper.selectDownCount(boardNo);
	}

	// 로그인 회원의 추천 상태 조회
	public String selectMyVote(int boardNo, int memberNo) {
	    return boardMapper.selectMyVote(boardNo, memberNo);
	}
	
	// 게시글 추천 및 비추천
	@Transactional
	public int voteBoard(int boardNo, int memberNo, String voteType) {
	    // 게시글 존재 여부 및 추천 권한 확인
	    Integer targetBoardNo = boardMapper.selectBoardForVote(boardNo, memberNo);
	    if (targetBoardNo == null) {
	        return 0;
	    }
	    // 기존 추천 상태 조회
	    String myVote = boardMapper.selectMyVote(boardNo, memberNo);
	    // 최초 추천 또는 비추천
	    if (myVote == null) {
	        return boardMapper.insertVote(boardNo, memberNo, voteType);
	    // 동일한 버튼을 다시 누른 경우
	    } else if (myVote.equals(voteType)) {
	        return boardMapper.deleteVote(boardNo, memberNo);
	    // 추천과 비추천을 변경하는 경우
	    } else {
	        return boardMapper.updateVote(boardNo, memberNo, voteType);
	    }
	}
	
	// 부적절한 게시글 숨김 처리 (관리자)
	public int adminDeleteBoard(int boardNo) {
	    return boardMapper.adminDeleteBoard(boardNo);
	}
	
	// 추천 인기 게시글 조회
	public List<Board> selectPopularUpList() {
	    return boardMapper.selectPopularUpList();
	}

	// 댓글 인기 게시글 조회
	public List<Board> selectPopularReplyList() {
	    return boardMapper.selectPopularReplyList();
	}

	// 조회 인기 게시글 조회
	public List<Board> selectPopularViewList() {
	    return boardMapper.selectPopularViewList();
	}
	
	// 관리자 전용 게시글 상세보기
	public Board selectBoardDetailForAdmin(int boardNo) {
	    return boardMapper.selectBoardDetailForAdmin(boardNo);
	}
	
	// 게시판 유형별 게시글 전체 목록 조회 (공지/이벤트/자유게시판) 
	public List<Board> selectBoardListByType(Integer boardType) {
		return boardMapper.selectBoardListByType(boardType);
	}
	
	
}
