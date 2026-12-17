package kh.rechargetech.mmm.board.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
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
	List<Board> searchBoard(String searchType, String keyword, int startRow, int endRow, int category);

	// 검색 조건에 해당하는 게시글 개수 조회
	int searchBoardCount(String searchType, String keyword, int category);
	
	// 게시글 페이지 이동
	List<Board> selectBoardPage(int startRow, int endRow, int category);
	
	// 게시글 개수 조회
	int selectBoardCount(int category);
	
	// 게시글 작성
	int insertBoard(Board board);

	// 게시글 수정
	int updateBoard(Board board);

	// 게시글 삭제
	int deleteBoard(int boardNo, int memberNo);
	
	// 게시글 삭제 권한 확인
	Integer selectBoardForDelete(int boardNo, int memberNo);
	
	// 추천 개수 조회
	int selectUpCount(int boardNo);

	// 비추천 개수 조회
	int selectDownCount(int boardNo);

	// 로그인 회원의 추천 상태 조회
	String selectMyVote(int boardNo, int memberNo);

	// 추천 가능 여부 확인
	Integer selectBoardForVote(int boardNo, int memberNo);

	// 추천 및 비추천 등록
	int insertVote(int boardNo, int memberNo, String voteType);

	// 추천 및 비추천 변경
	int updateVote(int boardNo, int memberNo, String voteType);

	// 추천 및 비추천 취소
	int deleteVote(int boardNo, int memberNo);

	// 게시글 삭제 시 추천 데이터 일괄 삭제
	int deleteVoteList(int boardNo);

	// 부적절한 게시글 숨김 처리 (관리자)
	int adminDeleteBoard(int boardNo);
	
	// 추천 인기 게시글 조회 
	List<Board> selectPopularUpList();

	// 댓글 인기 게시글 조회 
	List<Board> selectPopularReplyList();

	// 조회 인기 게시글 조회 
	List<Board> selectPopularViewList();

	// 관리자 전용 게시글 상세조회
	Board selectBoardDetailForAdmin(int boardNo);
	
	// 게시판 유형별 게시글 전체 목록 조회 (공지/이벤트/자유게시판)
	List<Board> selectBoardListByType(Integer boardType);
	
	// 국민DR 알람 중복 등록 여부 확인 (제목 기준, 0: 미등록, 1이상: 이미 등록됨)
	int countDrNoticeByTitle(String title);
	
	// DR공지 게시
	int insertDrBoard(Board board);
}
