package kh.rechargetech.mmm.board.model.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import kh.rechargetech.mmm.board.model.vo.Reply;

@Mapper
public interface ReplyMapper {
	
	// 댓글 조회
	List<Reply> selectReplyList(int boardNo);
	
    // 댓글 작성

    // 댓글 수정

    // 댓글 삭제
}
