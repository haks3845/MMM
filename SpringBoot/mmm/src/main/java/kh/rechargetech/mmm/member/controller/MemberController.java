package kh.rechargetech.mmm.member.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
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
    public Map<String, Object> checkEmail(@RequestParam("email") String email) { // 1. 반환 타입을 Map<String, Object>로 변경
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

        // 2. JSON으로 반환할 Map 생성 및 데이터 담기
        Map<String, Object> result = new HashMap<>();
        result.put("authCode", random);   // 생성된 5자리 인증번호 문자열
        result.put("expireTime", 180);    // 유효시간 180초 (3분)

        return result; // 3. Map 반환 (Spring이 자동으로 JSON으로 변환)
    }
    
    // 이메일 중복 확인
    @GetMapping("checkEmail")
    @ResponseBody // (클래스가 @RestController라면 생략 가능)
    public int checkEmailDuplicate(@RequestParam("email") String email) {
        return memberService.checkEmail(email);
    }
    
    // 내 게시글 조회 API
    @GetMapping("/posts")
    public ResponseEntity<?> getMyPosts(
            @SessionAttribute(name = "loginUser", required = false) Member loginUser) {
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
        return ResponseEntity.ok(memberService.findPostsByMemberId(loginUser.getMemberId()));
    }

    // 내 댓글 조회 API
    @GetMapping("/comments")
    public ResponseEntity<?> getMyComments(
            @SessionAttribute(name = "loginUser", required = false) Member loginUser) {
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
        return ResponseEntity.ok(memberService.findCommentsByMemberId(loginUser.getMemberId()));
    }
    
	// 프로필 사진 업로드
    @PostMapping("/profile-img")
    public ResponseEntity<?> uploadProfileImg(@RequestParam("file") MultipartFile file,
    		@SessionAttribute(name = "loginUser", required = false) Member loginUser,
            HttpSession session) {
	
	        if (loginUser == null) {
	            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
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
    public ResponseEntity<Map<String, Object>> updateMember(
            @RequestParam(value = "memberName", required = false) String memberName,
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
    public ResponseEntity<Map<String, Object>> updatePassword(
            @RequestParam("currentPassword") String currentPassword,
            @RequestParam("newPassword") String newPassword,
            @SessionAttribute(name = "loginUser", required = false) Member loginUser,
            HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        if (loginUser == null) {
            response.put("success", false);
            response.put("message", "로그인이 필요합니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        // 1. 현재 비밀번호 일치 여부 확인 (bcrypt는 MemberController에 이미 선언되어 있음)
        if (!bcrypt.matches(currentPassword, loginUser.getMemberPw())) {
            response.put("success", false);
            response.put("message", "현재 비밀번호가 일치하지 않습니다.");
            return ResponseEntity.badRequest().body(response);
        }

        // 2. 새 비밀번호 암호화 후 DB 업데이트
        String encodedNewPwd = bcrypt.encode(newPassword);
        Member member = new Member();
        member.setMemberId(loginUser.getMemberId());
        member.setMemberPw(encodedNewPwd);

        int result = memberService.updatePassword(member);

        if (result > 0) {
            session.setAttribute("loginUser", loginUser);

            response.put("success", true);
            response.put("message", "비밀번호가 변경되었습니다.");
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "비밀번호 변경에 실패했습니다.");
            return ResponseEntity.badRequest().body(response);
        }
    }
    
}