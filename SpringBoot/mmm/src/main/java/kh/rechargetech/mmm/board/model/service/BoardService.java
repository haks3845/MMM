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

	// 게시글 삭제 및 댓글 일괄 삭제
	@Transactional // 여러 DB 작업을 하나의 작업 단위로 묶어서 처리하는 어노테이션
	public int deleteBoard(int boardNo, int memberNo) {
	    // 게시글 존재 여부 및 작성자 권한 확인
	    Integer targetBoardNo = boardMapper.selectBoardForDelete(boardNo, memberNo);
	    if (targetBoardNo == null) {
	        return 0;
	    }
	    // 해당 게시글의 댓글 일괄 삭제
	    int replyResult = replyMapper.deleteReplyList(boardNo);
	    // 게시글 삭제
	    int result = boardMapper.deleteBoard(boardNo, memberNo);
	    // 게시글 삭제 실패 시 롤백
	    if (result != 1) {
	        throw new IllegalStateException("게시글 삭제 실패");
	    }
	    // 삭제 결과 테스트
	    System.out.println("삭제할 게시글 번호 : " + boardNo);
	    System.out.println("삭제된 댓글 개수 : " + replyResult);
	    System.out.println("게시글 삭제 결과 : " + result);
	    return result;
	}
}
