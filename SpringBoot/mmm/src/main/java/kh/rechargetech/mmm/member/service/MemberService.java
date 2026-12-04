package kh.rechargetech.mmm.member.service;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.RequestParam;
//import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.multipart.MultipartFile;

//import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.member.mapper.MemberMapper;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberMapper memberMapper;
    private final BCryptPasswordEncoder passwordEncoder; // 1. 암호화 객체 주입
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
	
	
	// 내 게시글 조회
//	public List<?> findPostsByMemberId(String memberId) {
//	    // 실제 BoardMapper / BoardRepository 메서드명으로 연결해 주세요.
//	    // 예: return boardMapper.selectPostsByMemberId(memberId);
//	    return memberMapper.findPostsByMemberId(memberId);
//	}

	// 내 댓글 조회
//	public List<?> findCommentsByMemberId(String memberId) {
//	    // 실제 CommentMapper / CommentRepository 메서드명으로 연결해 주세요.
//	    // 예: return commentMapper.selectCommentsByMemberId(memberId);
//	    return memberMapper.findCommentsByMemberId(memberId);
//	}
	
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
	        ext = originalFilename.substring(originalFilename.lastIndexOf("."));
	    }
	    String savedFileName = UUID.randomUUID().toString() + ext;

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

	// 페이지네이션
	public Map<String, Object> findPostsByMemberId(String memberId, int page, String keyword) {
	    int limit = 10;
	    int offset = (page - 1) * limit;

	    Map<String, Object> params = new HashMap<>();
	    params.put("memberId", memberId);
	    params.put("keyword", keyword != null ? keyword.trim() : "");
	    params.put("offset", offset);
	    params.put("limit", limit);

	    int totalCount = memberMapper.countPostsByMemberId(params);
	    List<Map<String, Object>> list = memberMapper.findPostsByMemberId(params);
	    int totalPages = (int) Math.ceil((double) totalCount / limit);

	    Map<String, Object> result = new HashMap<>();
	    result.put("list", list);
	    result.put("totalCount", totalCount);
	    result.put("totalPages", totalPages);
	    result.put("currentPage", page);
	    return result;
	}

	public Map<String, Object> findCommentsByMemberId(String memberId, int page, String keyword) {
	    int limit = 10;
	    int offset = (page - 1) * limit;

	    Map<String, Object> params = new HashMap<>();
	    params.put("memberId", memberId);
	    params.put("keyword", keyword != null ? keyword.trim() : "");
	    params.put("offset", offset);
	    params.put("limit", limit);

	    int totalCount = memberMapper.countCommentsByMemberId(params);
	    List<Map<String, Object>> list = memberMapper.findCommentsByMemberId(params);
	    int totalPages = (int) Math.ceil((double) totalCount / limit);

	    Map<String, Object> result = new HashMap<>();
	    result.put("list", list);
	    result.put("totalCount", totalCount);
	    result.put("totalPages", totalPages);
	    result.put("currentPage", page);
	    return result;
	}
	
	// 내정보조회에서 게시글 삭제
	@Transactional
	public int deleteMyPosts(String memberId, List<Integer> boardNos) {
	    if (boardNos == null || boardNos.isEmpty()) return 0;

	    Map<String, Object> params = new HashMap<>();
	    params.put("memberId", memberId);
	    params.put("boardNos", boardNos);

	    memberMapper.deleteRepliesByBoardNos(params);
	    return memberMapper.deleteMyPosts(params);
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
	


	
}