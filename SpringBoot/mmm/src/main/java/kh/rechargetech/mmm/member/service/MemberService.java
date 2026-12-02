package kh.rechargetech.mmm.member.service;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import kh.rechargetech.mmm.member.mapper.MemberMapper;
import kh.rechargetech.mmm.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberMapper memberMapper;
    private final BCryptPasswordEncoder passwordEncoder; // 1. 암호화 객체 주입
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
	public List<?> findPostsByMemberId(String memberId) {
	    // 실제 BoardMapper / BoardRepository 메서드명으로 연결해 주세요.
	    // 예: return boardMapper.selectPostsByMemberId(memberId);
	    return memberMapper.findPostsByMemberId(memberId);
	}

	// 내 댓글 조회
	public List<?> findCommentsByMemberId(String memberId) {
	    // 실제 CommentMapper / CommentRepository 메서드명으로 연결해 주세요.
	    // 예: return commentMapper.selectCommentsByMemberId(memberId);
	    return memberMapper.findCommentsByMemberId(memberId);
	}
	
	// 프로필 사진 업로드 및 DB 경로 수정
    public String updateProfileImg(String memberId, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("업로드할 파일이 없습니다.");
        }

        File dir = new File(profileUploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        String originalFilename = file.getOriginalFilename();
        String ext = (originalFilename != null && originalFilename.contains("."))
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : ".png";
        String savedFilename = UUID.randomUUID().toString() + ext;

        File dest = new File(dir, savedFilename);
        file.transferTo(dest);

        String webPath = "/upload/profile/" + savedFilename;
        memberMapper.updateProfileImg(memberId, webPath);

        return webPath;
    }


	
}