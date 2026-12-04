package kh.rechargetech.mmm.member.controller;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import kh.rechargetech.mmm.board.controller.BoardController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.multipart.MultipartFile;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.HttpSession;
import kh.rechargetech.mmm.member.model.vo.Member;
import kh.rechargetech.mmm.member.service.MemberService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/member")
@RequiredArgsConstructor
public class MemberController {

   	private final MemberService memberService;
	private final BCryptPasswordEncoder bcrypt;
	private final JavaMailSender mailSender;



    
    // 로그인 API
//    @PostMapping("/login")
//    public ResponseEntity<?> login(@RequestBody Member loginReq, HttpSession session) {
//        Member loginUser = memberService.login(loginReq);
//        System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@");
//        System.out.println(loginUser);
//        if (loginUser != null) {
//            session.setAttribute("loginUser", loginUser);
//            return ResponseEntity.ok(loginUser); // 로그인 성공 시 회원 정보 반환
//        } else {
//            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("아이디 또는 비밀번호가 일치하지 않습니다.");
//        }
//    }
    
	//로그인
    @PostMapping("/login")
//	public String login(@ModelAttribute Member member, HttpSession session, @RequestParam("beforeURL") String beforeURL) {	
    public ResponseEntity<?> login(@RequestBody Member member, HttpSession session) {
		Member loginUser = memberService.login(member);
		//System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@");
		if(loginUser != null && bcrypt.matches(member.getMemberPw(), loginUser.getMemberPw())) {	//matches : 평문암호와 암호화된 암호를 비교해줌.
			//System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@");
			session.setAttribute("loginUser", loginUser);	
            return ResponseEntity.ok(loginUser); // 로그인 성공 시 회원 정보 반환
		} else {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("아이디 또는 비밀번호가 일치하지 않습니다.");
		}
	}

    // 로그아웃 API
    @PostMapping("/logout")
    public ResponseEntity<String> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok("로그아웃 되었습니다.");
    }
    
    @GetMapping("/me")
    public ResponseEntity<?> me(HttpSession session) {
        Member loginUser = (Member) session.getAttribute("loginUser");
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(loginUser);
    }
    
    
    // 아이디 중복 확인 API
    @GetMapping("/checkId")
    public String checkId(@RequestParam("id") String id) {
        int count = memberService.checkId(id);
        return String.valueOf(count);
    }

    // 닉네임 중복 확인 API
    @GetMapping("/checkNickName")
    public String checkNickName(@RequestParam("nickName") String nickName) {
        int count = memberService.checkNickName(nickName);
        return String.valueOf(count);
    }
    
    // 회원가입 API (HTML <form action="/mmm/api/member/enroll" method="POST"> 처리)
    @PostMapping("/enroll")
    public ResponseEntity<String> enrollMember(Member member) {
		String encPwd = bcrypt.encode(member.getMemberPw());
		member.setMemberPw(encPwd);
		int result = memberService.enrollMember(member);
		if(result > 0) {
			return ResponseEntity.ok("회원가입이 완료되었습니다.");			
		} else {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
								 .body("회원가입에 실패했습니다.");
		}
//		else {
//			throw new MemberException("회원가입을 실패했습니다.");
//		}
	}

    
    // 이메일 인증번호
    @PostMapping("email")
    public Map<String, Object> checkEmail(@RequestParam("email") String email, HttpSession session) { // 1. 반환 타입을 Map<String, Object>로 변경
        MimeMessage mimeMessage = mailSender.createMimeMessage();

        String subject = "[SpringBoot] 이메일 확인";
        String body = "<h1 align='center'>SpringBoot 이메일 확인</h1><br/>";
        body += "<div style='border: 3px solid skyblue; text-align: center; font-size: 15px;'>";
        body += "본 메일은 사용자의 이메일을 확인하기 위해 발송되었습니다. <br/>";
        body += "아래 숫자를 인증번호 확인란에 작성하여 확인해주시기 바랍니다.<br/><br/>";

        String random = "";
        for(int i = 0; i < 5; i++) {
            random += (int)(Math.random() * 10);
        }

        body += "<span style='font-size: 30px; text-decoration: underline;'><b>" + random;
        body += "</b></span><br/></div>";

        MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(mimeMessage);
        try {
            mimeMessageHelper.setFrom("tachyon1991@gmail.com"); // 보내는 사람의 이메일
            mimeMessageHelper.setTo(email);                      // 받는 사람의 이메일
            mimeMessageHelper.setSubject(subject);
            mimeMessageHelper.setText(body, true);
        } catch (MessagingException e) {
            e.printStackTrace();
        }

        mailSender.send(mimeMessage); // 실제로 메일을 전송하는 부분
        session.removeAttribute("signupAuthCode");
        session.setAttribute("signupAuthCode", random);  // 1. 인증번호는 서버 세션에만 저장 (F12 개발자 도구 노출 차단!)
        System.out.println(session.getAttribute("signupAuthCode"));
        // 2. JSON으로 반환할 Map 생성 및 데이터 담기
        Map<String, Object> result = new HashMap<>();
        //result.put("authCode", random);   // 생성된 5자리 인증번호 문자열
        result.put("expireTime", 180);    // 유효시간 180초 (3분)

        return result; // 3. Map 반환 (Spring이 자동으로 JSON으로 변환)
    }
        
    // 인증번호 검증
    @PostMapping("/verify-email")
    public Map<String, Object> verifyEmail(@RequestParam("code") String inputCode, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        String savedCode = (String) session.getAttribute("signupAuthCode");

        if (savedCode != null && savedCode.equals(inputCode.trim())) {
            session.removeAttribute("signupAuthCode"); // 인증 성공 시 재사용 방지를 위해 세션에서 삭제
            result.put("verified", true);
        } else {
            result.put("verified", false);
        }
        return result;
    }
    
    // 이메일 중복 확인
    @GetMapping("checkEmail")
    public int checkEmailDuplicate(@RequestParam("email") String email) {
        return memberService.checkEmail(email);
    }
    
//    // 내 게시글 조회 API
//    @GetMapping("/posts")
//    public ResponseEntity<?> getMyPosts(
//            @SessionAttribute(name = "loginUser", required = false) Member loginUser) {
//        if (loginUser == null) {
//            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
//        }
//        return ResponseEntity.ok(memberService.findPostsByMemberId(loginUser.getMemberId()));
//    }
//
//    // 내 댓글 조회 API
//    @GetMapping("/comments")
//    public ResponseEntity<?> getMyComments(
//            @SessionAttribute(name = "loginUser", required = false) Member loginUser) {
//        if (loginUser == null) {
//            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
//        }
//        return ResponseEntity.ok(memberService.findCommentsByMemberId(loginUser.getMemberId()));
//    }
    
 // 내 게시글 조회 API (페이징 + 검색)
    @GetMapping("/posts")
    public ResponseEntity<?> getMyPosts(@SessionAttribute(name = "loginUser", required = false) Member loginUser,
            							@RequestParam(name = "page", defaultValue = "1") int page,
            							@RequestParam(name = "keyword", defaultValue = "") String keyword) {
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
        return ResponseEntity.ok(memberService.findPostsByMemberId(loginUser.getMemberId(), page, keyword));
    }

    // 내 댓글 조회 API (페이징)
    @GetMapping("/comments")
    public ResponseEntity<?> getMyComments(@SessionAttribute(name = "loginUser", required = false) Member loginUser,
            							   @RequestParam(name = "page", defaultValue = "1") int page,
            							   @RequestParam(name = "keyword", defaultValue = "") String keyword) {
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
        return ResponseEntity.ok(memberService.findCommentsByMemberId(loginUser.getMemberId(), page, keyword));
    }
    
	// 프로필 사진 업로드
    @PostMapping("/profile-img")
    public ResponseEntity<?> uploadProfileImg(@RequestParam("file") MultipartFile file,
    		@SessionAttribute(name = "loginUser", required = false) Member loginUser,
            HttpSession session) {
	
	        if (loginUser == null) {
	            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
	        }
	        else {
                String savePath = "D:/mmmFileData";
                File prevProfile = new File(savePath + loginUser.getProfileImg());
                prevProfile.delete();
            }
	
	        try {
	            String webPath = memberService.updateProfileImg(loginUser.getMemberId(), file);
	            loginUser.setProfileImg(webPath);
	            session.setAttribute("loginUser", loginUser);
	
	            Map<String, Object> result = new HashMap<>();
	            result.put("profileImg", webPath);
	            return ResponseEntity.ok(result);
	        } catch (IllegalArgumentException e) {
	            return ResponseEntity.badRequest().body(e.getMessage());
	        } catch (Exception e) {
	        	e.printStackTrace();
	            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                    .body("프로필 사진 업로드 중 오류가 발생했습니다.");
	        }
    }
    
    // 회원 정보 수정
    @PostMapping("/update")
    public ResponseEntity<Map<String, Object>> updateMember(@RequestParam(value = "memberName", required = false) String memberName,
            												@RequestParam(value = "nickName", required = false) String nickName,
												            @RequestParam(value = "email", required = false) String email,
												            @RequestParam(value = "phone", required = false) String phone,
												            @RequestParam(value = "address", required = false) String address,
												            @SessionAttribute(name = "loginUser", required = false) Member loginUser,
												            HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        if (loginUser == null) {
            response.put("success", false);
            response.put("message", "로그인이 필요합니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        Member member = new Member();
        member.setMemberId(loginUser.getMemberId()); // 세션 아이디 고정 (변경 불가)
        member.setMemberName(memberName);
        member.setNickName(nickName);
        member.setEmail(email);
        member.setPhone(phone);
        member.setAddress(address);

        try {
            int result = memberService.updateMember(member);

            if (result > 0) {
                if (memberName != null && !memberName.isEmpty()) loginUser.setMemberName(memberName);
                if (nickName != null && !nickName.isEmpty()) loginUser.setNickName(nickName);
                if (email != null && !email.isEmpty()) loginUser.setEmail(email);
                if (phone != null) loginUser.setPhone(phone);
                if (address != null) loginUser.setAddress(address);
                session.setAttribute("loginUser", loginUser);

                response.put("success", true);
                response.put("message", "회원정보가 수정되었습니다.");
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "회원정보 수정에 실패했습니다.");
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "서버 오류가 발생했습니다.");
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    // 비밀번호 변경
    @PostMapping("/password")
    public ResponseEntity<String> updatePassword(@RequestParam("currentPwd") String currentPwd,
            									@RequestParam("newPwd") String newPwd,
            									@SessionAttribute(name = "loginUser", required = false) Member loginUser,
            									HttpSession session) {

        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }

        // 1. 현재 비밀번호 일치 여부 확인
        if (!bcrypt.matches(currentPwd, loginUser.getMemberPw())) {
            return ResponseEntity.badRequest().body("현재 비밀번호가 일치하지 않습니다.");
        }

        // 2. 새 비밀번호 암호화 후 DB 업데이트
        String encodedNewPwd = bcrypt.encode(newPwd);
        Member member = new Member();
        member.setMemberId(loginUser.getMemberId());
        member.setMemberPw(encodedNewPwd);

        int result = memberService.updatePassword(member);

        if (result > 0) {
            loginUser.setMemberPw(encodedNewPwd); 		// 세션 내부 비밀번호 갱신
            session.setAttribute("loginUser", loginUser);
            return ResponseEntity.ok("비밀번호가 변경되었습니다.");
        } else {
            return ResponseEntity.badRequest().body("비밀번호 변경에 실패했습니다.");
        }
    }
    
    // 이메일 인증을 통해 아이디 받고 비밀번호 변경하여 계정 찾기
    // 1. 이메일 확인 후 인증번호 발송
    @PostMapping("/find/send-code")
    public ResponseEntity<Map<String, Object>> sendFindAuthCode(
            @RequestParam("email") String email,
            HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        // DB에서 이메일로 아이디 조회
        String foundId = memberService.findIdByEmail(email);
        if (foundId == null) {
            response.put("success", false);
            response.put("message", "해당 이메일로 가입된 회원 정보가 없습니다.");
            return ResponseEntity.badRequest().body(response);
        }

        // 6자리 인증번호 생성 및 세션 저장
        //String authCode = String.valueOf((int)(Math.random() * 899999) + 100000);
        // 5자리 인증번호 생성 및 세션 저장
        String authCode = String.valueOf((int)(Math.random() * 90000) + 10000);
        session.setAttribute("findTargetId", foundId);
        session.setAttribute("findAuthCode", authCode);
        
        try {
            jakarta.mail.internet.MimeMessage mimeMessage = mailSender.createMimeMessage();
            org.springframework.mail.javamail.MimeMessageHelper helper =
                    new org.springframework.mail.javamail.MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setFrom("tachyon1991@gmail.com");
            helper.setTo(email);
            helper.setSubject("[MMM] 아이디/비밀번호 찾기 이메일 확인");

            // 회원가입 인증 메일과 동일한 HTML 박스 디자인
            String htmlContent =
                    "<div style='font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto; text-align: center; padding: 20px;'>" +
                    "    <h2 style='font-size: 22px; font-weight: bold; color: #000; margin-bottom: 20px;'>MMM 이메일 확인</h2>" +
                    "    <div style='border: 1px solid #38bdf8; padding: 25px 20px; background-color: #ffffff;'>" +
                    "        <p style='font-size: 13px; color: #333; line-height: 1.6; margin: 0 0 20px 0;'>" +
                    "            본 메일은 사용자의 이메일을 확인하기 위해 발송되었습니다.<br>" +
                    "            아래 숫자를 인증번호 확인란에 작성하여 확인해주시기 바랍니다." +
                    "        </p>" +
                    "        <div style='font-size: 28px; font-weight: bold; color: #000; text-decoration: underline; letter-spacing: 2px;'>" +
                    "            " + authCode +
                    "        </div>" +
                    "    </div>" +
                    "</div>";

            helper.setText(htmlContent, true); // 두 번째 인자를 true로 설정해야 HTML로 렌더링됨
            mailSender.send(mimeMessage);

            response.put("success", true);
            response.put("message", "인증번호가 이메일로 발송되었습니다.");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "메일 발송 중 오류가 발생했습니다.");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // 2. 인증번호 확인 -> 아이디 반환 + 비밀번호 변경 권한 부여
    @PostMapping("/find/verify-code")
    public ResponseEntity<Map<String, Object>> verifyFindAuthCode(
            @RequestParam("code") String code,
            HttpSession session) {

        Map<String, Object> response = new HashMap<>();
        String savedCode = (String) session.getAttribute("findAuthCode");
        String targetId = (String) session.getAttribute("findTargetId");

        if (savedCode == null || !savedCode.equals(code.trim())) {
            response.put("success", false);
            response.put("message", "인증번호가 일치하지 않습니다.");
            return ResponseEntity.badRequest().body(response);
        }

        // 인증번호 일회용 처리 및 비밀번호 변경 권한 세션 저장
        session.removeAttribute("findAuthCode");
        session.removeAttribute("findTargetId");
        session.setAttribute("verifiedMemberId", targetId);

        response.put("success", true);
        response.put("memberId", targetId);
        response.put("message", "이메일 인증이 완료되었습니다.");
        return ResponseEntity.ok(response);
    }

    // 3. 새 비밀번호 변경 실행
    @PostMapping("/find/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @RequestParam("newPw") String newPw,
            HttpSession session) {

        Map<String, Object> response = new HashMap<>();
        String verifiedMemberId = (String) session.getAttribute("verifiedMemberId");

        if (verifiedMemberId == null) {
            response.put("success", false);
            response.put("message", "이메일 인증이 만료되었거나 완료되지 않았습니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        Member member = new Member();
        member.setMemberId(verifiedMemberId);
        member.setMemberPw(bcrypt.encode(newPw));

        int result = memberService.updatePassword(member);

        if (result > 0) {
            session.removeAttribute("verifiedMemberId"); // 재사용 방지
            response.put("success", true);
            response.put("message", "비밀번호가 변경되었습니다. 새 비밀번호로 로그인해 주세요.");
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "비밀번호 변경에 실패했습니다.");
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    // 회원 탈퇴
    @PostMapping("/withdraw")
    public ResponseEntity<Map<String, Object>> withdrawMember(
            @RequestParam("password") String password,
            @SessionAttribute(name = "loginUser", required = false) Member loginUser,
            HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        // 1. 로그인 상태 확인
        if (loginUser == null) {
            response.put("success", false);
            response.put("message", "로그인이 필요합니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        // 2. 비밀번호 본인 확인 (Member.java 필드명이 memberPw 기준)
        if (password == null || !bcrypt.matches(password, loginUser.getMemberPw())) {
            response.put("success", false);
            response.put("message", "비밀번호가 일치하지 않습니다.");
            return ResponseEntity.badRequest().body(response);
        }

        // 3. DB 상태 변경 (STATUS = 'N')
        int result = memberService.deleteMember(loginUser.getMemberId());

        if (result > 0) {
            session.invalidate(); // 세션 만료 (즉시 로그아웃)
            response.put("success", true);
            response.put("message", "회원 탈퇴가 완료되었습니다. 그동안 이용해 주셔서 감사합니다.");
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "회원 탈퇴 처리 중 오류가 발생했습니다.");
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    // 내정보조회에서 게시글 삭제
    @PostMapping("/posts/delete")
    public ResponseEntity<?> deleteMyPosts(@RequestBody List<Integer> boardNos, @SessionAttribute(name = "loginUser", required = false) Member loginUser) {
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
        if (boardNos == null || boardNos.isEmpty()) {
            return ResponseEntity.badRequest().body("삭제할 게시글을 선택해주세요.");
        }

        int deletedCount = memberService.deleteMyPosts(loginUser.getMemberId(), boardNos);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("deletedCount", deletedCount);
        return ResponseEntity.ok(result);
    }
    
    // 내정보조회에서 댓글 삭제
    @PostMapping("/comments/delete")
    public ResponseEntity<?> deleteMyComments(@RequestBody List<Integer> comNos, @SessionAttribute(name = "loginUser", required = false) Member loginUser) {
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
        if (comNos == null || comNos.isEmpty()) {
            return ResponseEntity.badRequest().body("삭제할 댓글을 선택해주세요.");
        }

        int deletedCount = memberService.deleteMyComments(loginUser.getMemberId(), comNos);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("deletedCount", deletedCount);
        return ResponseEntity.ok(result);
    }
   
}