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
    private final BCryptPasswordEncoder passwordEncoder;						 	// 암호화 객체 주입
    private final AttachmentService attachmentService; 								// 첨부파일 게시글 삭제로 의존성 주입 추가
    private static final int MYPAGE_LIST_LIMIT = 5;									// 한 페이지당 보여줄 게시글/댓글 개수 상수
    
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
	        ext = originalFilename.substring(originalFilename.lastIndexOf("."));			// 확장자 추출
	    }
	    String savedFileName = UUID.randomUUID().toString() + ext;							// UUID(Universally Unique Identifier, 범용 고유 식별자)와 확장자 합쳐 새 파일명 만들기
	    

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

	// 1. 페이지네이션(게시글)
    public Map<String, Object> findPostsByMemberId(String memberId, int page, String keyword) {
    	
    	Map<String, Object> params = createPageParams(memberId, page, keyword);													// DB 조회용 파라미터(offset, limit, 검색어 등) 생성
    	int totalCount = memberMapper.countPostsByMemberId(params);																// 조건에 맞는 전체 게시글 수 조회
        Map<String, Object> result = buildPageResult(totalCount, (int) params.get("currentPage"));								// 페이지 정보(총 개수, 총 페이지, 현재 페이지)를 담은 응답 Map 생성
        result.put("list", (totalCount > 0) ? memberMapper.findPostsByMemberId(params) : Collections.emptyList());				// 게시글이 1건 이상일 때만 목록 조회, 없으면 불필요한 DB 조회 없이 빈 리스트 반환
        return result;
    }

    // 2. 페이지네이션(댓글)
    public Map<String, Object> findCommentsByMemberId(String memberId, int page, String keyword) {

    	Map<String, Object> params = createPageParams(memberId, page, keyword);												    	// DB 조회용 파라미터 생성
    	int totalCount = memberMapper.countCommentsByMemberId(params);																// 조건에 맞는 전체 댓글 수 조회
        Map<String, Object> result = buildPageResult(totalCount, (int) params.get("currentPage"));									// 페이지 정보 응답 Map 생성
        result.put("list", (totalCount > 0) ? memberMapper.findCommentsByMemberId(params) : Collections.emptyList());				// 댓글이 1건 이상일 때만 목록 조회, 없으면 빈 리스트 반환
        return result;
    }

    // [공통 헬퍼 1] 파라미터 세팅
    private Map<String, Object> createPageParams(String memberId, int page, String keyword) {
        int currentPage = Math.max(page, 1);															// 1 미만 페이지 요청 방어
        int offset = (currentPage - 1) * MYPAGE_LIST_LIMIT;												// 건너뛸 데이터 개수 계산
        
        Map<String, Object> params = new HashMap<>();
        params.put("memberId", memberId);
        params.put("keyword", keyword != null ? keyword.trim() : "");									// null 방어 및 앞뒤 공백 제거
        params.put("offset", offset);
        params.put("limit", MYPAGE_LIST_LIMIT);
        params.put("currentPage", currentPage);
        return params;
    }

    // [공통 헬퍼 2] 숫자 정보만 담은 기본 결과 Map 생성 (list 매개변수가 아예 없음!)
    private Map<String, Object> buildPageResult(int totalCount, int currentPage) {
    
    	int totalPages = (int) Math.ceil((double) totalCount / MYPAGE_LIST_LIMIT);						// 전체 페이지 수 계산 (나머지가 있으면 올림 처리)
        
    	Map<String, Object> result = new HashMap<>();
        result.put("totalCount", totalCount);
        result.put("totalPages", totalPages);
        result.put("currentPage", currentPage);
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