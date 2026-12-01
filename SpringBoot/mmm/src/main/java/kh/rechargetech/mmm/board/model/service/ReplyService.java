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
}
