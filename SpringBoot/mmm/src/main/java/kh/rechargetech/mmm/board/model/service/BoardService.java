package kh.rechargetech.mmm.board.model.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kh.rechargetech.mmm.board.model.mapper.BoardMapper;
import kh.rechargetech.mmm.board.model.mapper.ReplyMapper;
import kh.rechargetech.mmm.board.model.vo.Board;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BoardService {
	private final BoardMapper boardMapper;
	private final ReplyMapper replyMapper;

	// 게시글 목록 조회
	public List<Board> selectBoardList() {
		 return boardMapper.selectBoardList();
    }
	
	// 게시글 상세 조회
	public Board selectBoardDetail(int boardNo) {
		return boardMapper.selectBoardDetail(boardNo);
	}
	
	// 게시글 조회수 증가
	public int increaseBoardCount(int boardNo) {
	    return boardMapper.increaseBoardCount(boardNo);
	}
	
	// 게시글 검색
	public List<Board> searchBoard(String searchType, String keyword, int currentPage, int boardLimit) {
	    int startRow = (currentPage - 1) * boardLimit + 1;
	    int endRow = currentPage * boardLimit;
	    return boardMapper.searchBoard(
	            searchType, keyword, startRow, endRow);
	}
	
	// 검색 조건에 해당하는 게시글 개수 조회
	public int searchBoardCount(String searchType, String keyword) {
	    return boardMapper.searchBoardCount(searchType, keyword);
	}
	
	// 게시글 페이지 이동
	public List<Board> selectBoardPage(int currentPage, int boardLimit) {
		int startRow = (currentPage - 1) * boardLimit + 1;
		int endRow = currentPage * boardLimit;
		return boardMapper.selectBoardPage(startRow, endRow);
	}
	
	// 게시글 개수 조회
	public int selectBoardCount() {
		return boardMapper.selectBoardCount();
	}
	
	// 게시글 작성
	public int insertBoard(Board board) {
		return boardMapper.insertBoard(board);
	}

	// 게시글 수정
	public int updateBoard(Board board) {
	    return boardMapper.updateBoard(board);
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
	
	public int selectNoticeCount(Integer boardType) {
		return boardMapper.selectNoticeCount(boardType);
	}

	public List<Board> selectNoticePage(int currentPage, int boardLimit, Integer boardType) {
	    int startRow = (currentPage - 1) * boardLimit + 1;
	    int endRow = currentPage * boardLimit;
	    return boardMapper.selectNoticePage(startRow, endRow, boardType);
	}

	
}
