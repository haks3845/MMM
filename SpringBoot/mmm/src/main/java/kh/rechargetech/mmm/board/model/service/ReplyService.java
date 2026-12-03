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

	    // 댓글 작성
		public int insertReply(Reply reply) {
			return replyMapper.insertReply(reply);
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