package kh.rechargetech.mmm.board.model.service;

import java.util.List;

import org.springframework.stereotype.Service;

import kh.rechargetech.mmm.board.model.mapper.ReplyMapper;
import kh.rechargetech.mmm.board.model.vo.Reply;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReplyService {

	private final ReplyMapper replyMapper;

	// 댓글 조회
	public List<Reply> selectReplyList(int boardNo) {
		return replyMapper.selectReplyList(boardNo);
	}
	
	// 전체 부모 댓글 그룹 개수 조회
	public int selectReplyGroupCount(int boardNo) {
	    return replyMapper.selectReplyGroupCount(boardNo);
	}
	// 댓글 페이지 이동 
	public List<Reply> selectReplyPage(int boardNo, int replyPage, int replyLimit) {
	    // 조회 시작 행
	    int startRow = (replyPage - 1) * replyLimit + 1;
	    // 조회 마지막 행
	    int endRow = replyPage * replyLimit;
	    return replyMapper.selectReplyPage(boardNo, startRow, endRow);
	}

	// 댓글 및 대댓글 작성
	public int insertReply(Reply reply) {
		// 일반 댓글 작성
		if (reply.getParentComNo() == null) {
			return replyMapper.insertReply(reply);
		}
		// 답변 대상 댓글 번호
		int targetComNo = reply.getParentComNo();
		// 답변 대상 댓글 조회
		Reply targetReply = replyMapper.selectReplyTarget(reply.getBoardNo(), targetComNo);
		// 답변 대상 댓글 존재 여부 확인
		if (targetReply == null) {
			return 0;
		}
		// 일반 댓글에 답글을 작성하는 경우
		if (targetReply.getParentComNo() == null) {
			reply.setParentComNo(targetReply.getComNo());
		} else {
			// 대댓글에 답글을 작성하는 경우 최초 부모 댓글 번호 설정
			reply.setParentComNo(targetReply.getParentComNo());
		}
		// 답변 대상 회원의 닉네임 표시
		reply.setComCon("@" + targetReply.getNickname() + " " + reply.getComCon());
		// 대댓글 등록
		return replyMapper.insertChildReply(reply, targetComNo);
	}

	// 댓글 수정
	public int updateReply(Reply reply) {
		return replyMapper.updateReply(reply);
	}

	// 댓글 삭제
	public int deleteReply(Reply reply) {
		return replyMapper.deleteReply(reply);
	}

	// 부적절한 댓글 숨김 처리 (관리자)
	public int adminDeleteReply(int boardNo, int comNo) {
		return replyMapper.adminDeleteReply(boardNo, comNo);
	}
}