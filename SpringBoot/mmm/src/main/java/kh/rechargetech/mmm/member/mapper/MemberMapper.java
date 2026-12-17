package kh.rechargetech.mmm.member.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import kh.rechargetech.mmm.member.model.vo.Member;
import kh.rechargetech.mmm.member.model.vo.MemberProfileVO;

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
	//List<Board> findPostsByMemberId(String memberId);
	
	// 댓글 조회
	//List<?> findCommentsByMemberId(String memberId);
	
	// 프로필 사진 업로드
	int updateProfileImg(@Param("memberId") String memberId, @Param("profileImg") String profileImg);
	
	// 회원 정보 수정
	int updateMember(Member member);
	
	// 비밀번호 변경
	int updatePassword(Member member);
	
	// 이메일 인증을 통한 계정찾기
	String findIdByEmail(String email);
	
	// 회원탈퇴
	int deleteMember(String memberId);
	
	// 내정보조회 게시글 페이지네이션
	int countPostsByMemberId(Map<String, Object> params);
	List<Map<String, Object>> findPostsByMemberId(Map<String, Object> params);
	
	// 내정보조회 댓글 페이지네이션
	int countCommentsByMemberId(Map<String, Object> memberId);
	List<Map<String, Object>> findCommentsByMemberId(Map<String, Object> params);
	
	// 내정보조회 댓글 선삭제
	void deleteRepliesByBoardNos(Map<String, Object> params);
	
	// 내정보조회 게시글 삭제
	int deleteMyPosts(Map<String, Object> params);
	
	// 내정보조회 댓글 삭제
	int deleteMyComments(Map<String, Object> params);
	
	// 투표 자식 레코드 먼저 삭제
	void deleteVotesByBoardNos(Map<String, Object> params);
	
	// 자기소개
	int updateProfileBio(Map<String, Object> params);
	
	// 내정보조회 삭제 대상 게시글 확인 / 첨부파일 삭제로 추가
	List<Integer> selectMyBoardNosForDelete(Map<String, Object> params);
	
	// 프로필 조회
	MemberProfileVO getMemberProfile(@Param("memberNo") int memberNo, @Param("loginMemberNo") int loginMemberNo);
}