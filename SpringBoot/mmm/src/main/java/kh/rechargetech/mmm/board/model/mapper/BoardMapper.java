package kh.rechargetech.mmm.board.model.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import kh.rechargetech.mmm.board.model.vo.Board;

@Mapper
public interface BoardMapper {

	// 게시글 목록 조회
	List<Board> selectBoardList();

	// 게시글 상세 조회
	Board selectBoardDetail(int boardNo);

	// 게시글 조회수 증가
	int increaseBoardCount(int boardNo);

	// 게시글 검색
	List<Board> searchBoard(String searchType, String keyword, int startRow, int endRow);

	// 검색 조건에 해당하는 게시글 개수 조회
	int searchBoardCount(String searchType, String keyword);

	// 게시글 페이지 이동
	List<Board> selectBoardPage(int startRow, int endRow);

	// 게시글 개수 조회
	int selectBoardCount();

	// 게시글 작성
	int insertBoard(Board board);

	// 게시글 수정
	int updateBoard(Board board);

	// 게시글 삭제
	int deleteBoard(int boardNo, int memberNo);
	
	// 게시글 삭제 권한 확인
	Integer selectBoardForDelete(int boardNo, int memberNo);

}
