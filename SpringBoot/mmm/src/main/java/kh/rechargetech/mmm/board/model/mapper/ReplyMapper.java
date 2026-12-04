package kh.rechargetech.mmm.board.model.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import kh.rechargetech.mmm.board.model.vo.Reply;

@Mapper
public interface ReplyMapper {
	
	// 댓글 조회
	List<Reply> selectReplyList(int boardNo);

	// 댓글 작성
	int insertReply(Reply reply);

	// 댓글 수정
	int updateReply(Reply reply);

	// 댓글 삭제
	int deleteReply(Reply reply);
	
	// 게시글 삭제 시 댓글 일괄 삭제
	int deleteReplyList(int boardNo);

	// 부적절한 댓글 숨김 처리 (관리자)
	int adminDeleteReply(int boardNo, int comNo);
	
	// 답변 대상 댓글 조회
	Reply selectReplyTarget(int boardNo, int comNo);

	// 대댓글 작성
	int insertChildReply(Reply reply, int targetComNo);
	
	 // 전체 부모 댓글 그룹 개수 조회 
    int selectReplyGroupCount(int boardNo);

    // 댓글 페이지 이동 
    List<Reply> selectReplyPage(int boardNo, int startRow, int endRow);
}
