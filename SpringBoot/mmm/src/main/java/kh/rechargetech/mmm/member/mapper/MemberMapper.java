package kh.rechargetech.mmm.member.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import kh.rechargetech.mmm.board.model.vo.Board;
import kh.rechargetech.mmm.member.model.vo.Member;

@Mapper
public interface MemberMapper {
    Member loginMember(Member loginReq);
    // 아이디 중복 확인
	int checkId(String id);
	// 닉네임 중복 확인
	int checkNickName(String nickName);
	// 회원가입
	int enrollMember(Member member);
	// 이메일 중복 확인
	int checkEmail(String email);
	// 게시글 조회
	List<Board> findPostsByMemberId(String memberId);
	// 댓글 조횐
	List<?> findCommentsByMemberId(String memberId);
	
	int updateProfileImg(@Param("memberId") String memberId, @Param("profileImg") String profileImg);

}