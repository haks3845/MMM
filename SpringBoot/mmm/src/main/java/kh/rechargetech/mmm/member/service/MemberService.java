package kh.rechargetech.mmm.member.service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import kh.rechargetech.mmm.attachment.model.vo.Attachment;
import kh.rechargetech.mmm.attachment.service.AttachmentService;
import kh.rechargetech.mmm.member.mapper.MemberMapper;
import kh.rechargetech.mmm.member.model.vo.Member;
import kh.rechargetech.mmm.member.model.vo.MemberProfileVO;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberMapper memberMapper;
    private final BCryptPasswordEncoder passwordEncoder; // 1. 암호화 객체 주입
    private final AttachmentService attachmentService; // 첨부파일 게시글 삭제로 의존성 주입 추가
    
    @Value("${file.upload.profile-dir}")
    private String profileUploadDir;

    public Member login(Member loginReq) {
        return memberMapper.loginMember(loginReq);
    }
    // 아이디 중복 확인
	public int checkId(String id) {
		return memberMapper.checkId(id);
	}
	// 닉네임 중복 확인
	public int checkNickName(String nickName) {
		return memberMapper.checkNickName(nickName);
	}
	// 회원가입
	public int enrollMember(Member member) {
		return memberMapper.enrollMember(member);
	}
	// 이메일 중복 확인
	public int checkEmail(String email) {
		return memberMapper.checkEmail(email);
	}
	
	// 프로필 사진 업데이트
	public String updateProfileImg(String memberId, MultipartFile file) throws IOException {
	    if (file == null || file.isEmpty()) {
	        throw new IllegalArgumentException("업로드할 파일이 없습니다.");
	    }

	    // 1. 실제 파일이 저장될 로컬 폴더 경로 (프로젝트 환경에 맞게 수정 가능)
	    String uploadDir = "D:/mmmFileData/profile/";
	    File dir = new File(uploadDir);
	    if (!dir.exists()) {
	        dir.mkdirs(); // 폴더가 없으면 자동 생성
	    }

	    // 2. 파일명 중복 방지를 위한 UUID 생성 및 확장자 추출
	    String originalFilename = file.getOriginalFilename();
	    String ext = "";
	    if (originalFilename != null && originalFilename.contains(".")) {
	        ext = originalFilename.substring(originalFilename.lastIndexOf("."));		// 확장자 추출
	    }
	    String savedFileName = UUID.randomUUID().toString() + ext;			// UUID(Universally Unique Identifier, 범용 고유 식별자)와 확장자 합쳐 새 파일명 만들기
	    

	    // 3. 로컬 폴더에 실제 파일 저장
	    file.transferTo(new File(uploadDir + savedFileName));

	    // 4. 브라우저에서 접근할 웹 경로 생성 및 DB 업데이트
	    String webPath = "/profile/" + savedFileName;
	    memberMapper.updateProfileImg(memberId, webPath);

	    return webPath;
	}
	
	// 회원정보 수정
	public int updateMember(Member member) {
		return memberMapper.updateMember(member);
	}
	
	//비밀번호 변경
	public int updatePassword(Member member) {
		return memberMapper.updatePassword(member);
	}
	
	// 이메일 인증을 통한 계정찾기
	public String findIdByEmail(String email) {
		return memberMapper.findIdByEmail(email);
	}
	
	// 회원 탈퇴
	public int deleteMember(String memberId) {
		return memberMapper.deleteMember(memberId);
	}

	
	// 1. 페이지네이션(게시글) - 외부(Controller)에서 호출
	public Map<String, Object> findPostsByMemberId(String memberId, int page, String keyword) {
	    return paginateByMemberId(
	            memberId, page, keyword,
	            memberMapper::countPostsByMemberId, // 게시글 개수 조회 쿼리 전달
	            memberMapper::findPostsByMemberId   // 게시글 목록 조회 쿼리 전달
	    );
	}

	// 2. 페이지네이션(댓글) - 외부(Controller)에서 호출
	public Map<String, Object> findCommentsByMemberId(String memberId, int page, String keyword) {
	    return paginateByMemberId(
	            memberId, page, keyword,
	            memberMapper::countCommentsByMemberId, // 댓글 개수 조회 쿼리 전달
	            memberMapper::findCommentsByMemberId   // 댓글 목록 조회 쿼리 전달
	    );
	}

	// 3. 공통 페이지네이션 처리 (내부 전용)
	private Map<String, Object> paginateByMemberId(
	        String memberId,
	        int page,
	        String keyword,
	        ToIntFunction<Map<String, Object>> countQuery,
	        Function<Map<String, Object>, List<Map<String, Object>>> listQuery) {

	    int limit = 5;                              // 한 페이지 당 보여질 개수(5개씩 보이게)
	    // 1. 페이지 번호 방어 로직 (1 미만일 경우 1페이지로 고정)
	    int currentPage = Math.max(page, 1);        // ?page=0이나 ?page=-5처럼 잘못된 숫자를 입력하더라도 최소 1페이지로 안전하게 보정해 DB 에러를 막아줌
	    int offset = (currentPage - 1) * limit;     // 건너뛸 개수 

	    // 2. 데이터 전달을 위한 파라미터 세팅
	    Map<String, Object> params = new HashMap<>();
	    params.put("memberId", memberId);
	    params.put("keyword", keyword != null ? keyword.trim() : ""); // 검색어, 검색어가 없을 때 발생할 수 있는 NullPointerException 예방
	    params.put("offset", offset);
	    params.put("limit", limit);

	    // 3. 전체 개수 및 총 페이지 수 계산
	    int totalCount = countQuery.applyAsInt(params);             // 조건(회원 ID + 검색어)에 맞는 데이터가 DB에 총 몇 개 있는지 COUNT(*) 쿼리로 먼저 세어옵니다.
	    int totalPages = (int) Math.ceil((double) totalCount / limit); // 전체 페이지 버튼을 몇 개까지 만들어야 할지 계산합니다. Math.ceil() : 소수점 아래 숫자 올림처리

	    // 4. 데이터가 0건이면 DB 목록 조회를 생략하여 성능 최적화
	    List<Map<String, Object>> list = (totalCount > 0)? listQuery.apply(params) : Collections.emptyList(); // 검색 결과가 아예 없다면 빈 리스트([])를 즉시 넣어 DB 부하와 메모리 낭비를 줄입니다.

	    // 5. 결과 반환
	    Map<String, Object> result = new HashMap<>();
	    result.put("list", list);                   // 실제 목록 5개
	    result.put("totalCount", totalCount);       // 전체 개수(예: "총 12건" 표시용)
	    result.put("totalPages", totalPages);       // 총 페이지 수(예: [1][2][3] 버튼 생성용) 
	    result.put("currentPage", currentPage);     // 현재 보고 있는 페이지(예: 현재 페이지 버튼 강조용)
	    return result;
	}
	
	// 내정보조회에서 게시글 삭제
	@Transactional
	public int deleteMyPosts(String memberId, List<Integer> boardNos) {
	    if (boardNos == null || boardNos.isEmpty()) {
	        return 0;
	    }
	    Map<String, Object> params = new HashMap<>();
	    params.put("memberId", memberId);
	    params.put("boardNos", boardNos);
	    // 본인이 작성한 삭제 대상 게시글 확인
	    List<Integer> targetBoardNos = memberMapper.selectMyBoardNosForDelete(params);
	    if (targetBoardNos.isEmpty()) {
	        return 0;
	    }
	    params.put("boardNos", targetBoardNos);
	    // 추천 및 댓글 일괄 삭제
	    memberMapper.deleteVotesByBoardNos(params);
	    memberMapper.deleteRepliesByBoardNos(params);
	    // 게시글별 첨부파일 일괄 삭제
	    for (int boardNo : targetBoardNos) {
	        List<Attachment> attachments = attachmentService.selectBoardAttachmentList(boardNo);
	        List<Integer> deleteFileNos = new ArrayList<>();
	        for (Attachment attachment : attachments) {
	            deleteFileNos.add(attachment.getFileNo());
	        }
	        attachmentService.deleteBoardAttachments(boardNo, deleteFileNos);
	    }
	    // 게시글 일괄 삭제
	    int result = memberMapper.deleteMyPosts(params);
	    // 게시글 삭제 실패 시 롤백
	    if (result != targetBoardNos.size()) {
	        throw new IllegalStateException("게시글 삭제 실패");
	    }
	    return result;
	}
	
	// 내정보조회에서 댓글 삭제
	@Transactional
	public int deleteMyComments(String memberId, List<Integer> comNos) {
	    if (comNos == null || comNos.isEmpty()) return 0;

	    Map<String, Object> params = new HashMap<>();
	    params.put("memberId", memberId);
	    params.put("comNos", comNos);

	    return memberMapper.deleteMyComments(params);
	}
	
	// 자기소개 수정
	public int updateProfileBio(String memberId, String profile) {
	    Map<String, Object> params = new HashMap<>();
	    params.put("memberId", memberId);
	    params.put("profile", profile);
	    return memberMapper.updateProfileBio(params);
	}
    public MemberProfileVO getMemberProfile(int memberNo, int loginMemberNo) {
        return memberMapper.getMemberProfile(memberNo, loginMemberNo);
    }
}