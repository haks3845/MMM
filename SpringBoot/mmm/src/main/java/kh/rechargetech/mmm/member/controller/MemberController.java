package kh.rechargetech.mmm.member.controller;

import java.io.File;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.List;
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
import kh.rechargetech.mmm.member.model.vo.MemberProfileVO;
import kh.rechargetech.mmm.member.service.MemberService;
import kh.rechargetech.mmm.scrap.service.ScrapService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/member")
@RequiredArgsConstructor
public class MemberController {

   	private final MemberService memberService;
	private final BCryptPasswordEncoder bcrypt;
	private final JavaMailSender mailSender;
    
	//로그인
    @PostMapping("/login")	
    public ResponseEntity<?> login(@RequestBody Member member, HttpSession session) {
    	// 1. 입력받은 아이디로 DB에서 회원 정보 조회
		Member loginUser = memberService.login(member);
		// 2. 회원 정보가 존재하고, 입력한 평문 비밀번호와 DB의 암호화된 비밀번호가 일치하는지 검증
		if(loginUser != null && bcrypt.matches(member.getMemberPw(), loginUser.getMemberPw())) {		// 로그인이고 비밀번호가 일치할 때, matches : 평문암호와 암호화된 암호를 비교
			session.setAttribute("loginUser", loginUser);												// 3. 세션에 로그인 회원 정보 저장 (로그인 유지)
            return ResponseEntity.ok(loginUser);														// 4. 로그인 성공 응답(200 OK) 및 회원 정보 반환
		} else {
			// 5. 아이디가 없거나 비밀번호 불일치 시 401(Unauthorized) 실패 응답 반환
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("아이디 또는 비밀번호가 일치하지 않습니다.");
		}
	}

    // 로그아웃 API
    @PostMapping("/logout")
    public ResponseEntity<String> logout(HttpSession session) {
        session.invalidate();																			// 현재 사용자의 세션을 완전히 무효화(삭제)하여 로그아웃 처리
        return ResponseEntity.ok("로그아웃 되었습니다.");
    }
    
    // 현재 로그인한 내 정보 조회 API (로그인 상태 확인용)
    @GetMapping("/me")
    public ResponseEntity<?> me(HttpSession session) {
    	// 1. 세션에서 로그인 회원 정보 꺼내기
        Member loginUser = (Member) session.getAttribute("loginUser");
        // 2. 비로그인 상태면 401(Unauthorized) 응답 반환
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        // 3. 로그인 상태면 회원 정보(JSON) 반환
        return ResponseEntity.ok(loginUser);
    }
    
    // 아이디 중복 확인 API
    @GetMapping("/checkId")
    public String checkId(@RequestParam("id") String id) {
        int count = memberService.checkId(id);															// DB에서 동일한 아이디 개수 조회 (0: 사용 가능, 1 이상: 중복)
        return String.valueOf(count);																	// 조회된 개수를 문자열로 변환해 반환
    }

    // 닉네임 중복 확인 API
    @GetMapping("/checkNickName")
    public String checkNickName(@RequestParam("nickName") String nickName) {
        int count = memberService.checkNickName(nickName);												// DB에서 동일한 닉네임 개수 조회 (0: 사용 가능, 1 이상: 중복)
        return String.valueOf(count);																	// 조회된 개수를 문자열로 변환해 반환
    }
    
    // 회원가입 API 
    @PostMapping("/enroll")
    public ResponseEntity<String> enrollMember(Member member) {
    	// 1. 사용자가 입력한 평문 비밀번호를 BCrypt로 단방향 암호화
		String encPwd = bcrypt.encode(member.getMemberPw());
		member.setMemberPw(encPwd);
		// 2. 암호화된 비밀번호가 담긴 회원 정보를 DB에 저장(INSERT)
		int result = memberService.enrollMember(member);
		// 3. DB 반영 결과에 따라 성공(200) 또는 실패(500) 응답 반환
		if(result > 0) {
			return ResponseEntity.ok("회원가입이 완료되었습니다.");			
		} else {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
								 .body("회원가입에 실패했습니다.");
		}
	}
  
    // 이메일 인증번호
    @PostMapping("email")
    public Map<String, Object> checkEmail(@RequestParam("email") String email, HttpSession session) { 	// 1. 반환 타입을 Map<String, Object>로 변경
    	// 1. HTML 형식의 메일 작성을 위한 객체 생성
    	MimeMessage mimeMessage = mailSender.createMimeMessage();
    	// 2. 5자리 랜덤 인증번호 생성 (0~9 사이 숫자 5개 조합)
        SecureRandom secureRandom = new SecureRandom();
        String random = String.valueOf(10000 + secureRandom.nextInt(90000));							// 10000 ~ 99999 안전한 5자리 난수
        
        // 3. 메일 제목 및 HTML 본문 구성
        String subject = "[SpringBoot] 이메일 확인";
        String body = "<h1 align='center'>SpringBoot 이메일 확인</h1><br/>";
        body += "<div style='border: 3px solid skyblue; text-align: center; font-size: 15px;'>";
        body += "본 메일은 사용자의 이메일을 확인하기 위해 발송되었습니다. <br/>";
        body += "아래 숫자를 인증번호 확인란에 작성하여 확인해주시기 바랍니다.<br/><br/>";
        body += "<span style='font-size: 30px; text-decoration: underline;'><b>" + random;
        body += "</b></span><br/></div>";
        
        // 4. 발신자, 수신자, 제목, 본문 세팅 (true: HTML 렌더링 허용)
        MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(mimeMessage);
        try {
            mimeMessageHelper.setFrom("tachyon1991@gmail.com"); 										// 보내는 사람의 이메일
            mimeMessageHelper.setTo(email);                      										// 받는 사람의 이메일
            mimeMessageHelper.setSubject(subject);
            mimeMessageHelper.setText(body, true);
        } catch (MessagingException e) {
            e.printStackTrace();
        }
        
        // 5. 실제 이메일 발송
        mailSender.send(mimeMessage); // 실제로 메일을 전송하는 부분
        
        // 6. 기존 인증번호 초기화 후 새 인증번호를 서버 세션에 저장 (클라이언트 노출 방지)
        session.removeAttribute("signupAuthCode");
        session.setAttribute("signupAuthCode", random);  												// 1. 인증번호는 서버 세션에만 저장 (F12 개발자 도구 노출 차단!)
        
        // 7. 프론트엔드 타이머 표시용 유효시간(180초)을 JSON으로 반환										
        Map<String, Object> result = new HashMap<>();													// 2. JSON으로 반환할 Map 생성 및 데이터 담기
        result.put("expireTime", 180);    																// 유효시간 180초 (3분)

        return result; 																					// 3. Map 반환 (Spring이 자동으로 JSON으로 변환)
    }
        
    // 인증번호 검증
    @PostMapping("/verify-email")
    public Map<String, Object> verifyEmail(@RequestParam("code") String inputCode, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        // 1. 세션에 저장해 둔 발급 인증번호 꺼내기
        String savedCode = (String) session.getAttribute("signupAuthCode");
        // 2. 발급된 인증번호가 존재하고, 사용자 입력값(공백 제거)과 일치하는지 검증
        if (savedCode != null && savedCode.equals(inputCode.trim())) {
            session.removeAttribute("signupAuthCode"); 													// 인증 성공 시 재사용 방지를 위해 세션에서 삭제
            result.put("verified", true);																// 인증 성공 여부 반환
        } else {
            result.put("verified", false);																// 인증 실패 여부 반환
        }
        // 3. 검증 결과(JSON) 반환
        return result;
    }
    
    // 이메일 중복 확인
    @GetMapping("checkEmail")
    public int checkEmailDuplicate(@RequestParam("email") String email) {
        return memberService.checkEmail(email);
    }
    
    // 내 게시글 조회 API (페이징 + 검색)
    @GetMapping("/posts")
    public ResponseEntity<?> getMyPosts(@SessionAttribute(name = "loginUser", required = false) Member loginUser,
            							@RequestParam(name = "page", defaultValue = "1") int page,
            							@RequestParam(name = "keyword", defaultValue = "") String keyword) {
    	// 1. 로그인 여부 검증 (비로그인 시 401 반환)
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
        // 2. 세션의 회원 ID로 게시글 목록(페이징/검색) 조회 후 200 OK 응답
        return ResponseEntity.ok(memberService.findPostsByMemberId(loginUser.getMemberId(), page, keyword));
    }

    // 내 댓글 조회 API (페이징)
    @GetMapping("/comments")
    public ResponseEntity<?> getMyComments(@SessionAttribute(name = "loginUser", required = false) Member loginUser,
            							   @RequestParam(name = "page", defaultValue = "1") int page,
            							   @RequestParam(name = "keyword", defaultValue = "") String keyword) {
    	// 1. 로그인 여부 검증 (비로그인 시 401 반환)
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
        // 2. 세션의 회원 ID로 댓글 목록(페이징/검색) 조회 후 200 OK 응답
        return ResponseEntity.ok(memberService.findCommentsByMemberId(loginUser.getMemberId(), page, keyword));
    }
    
    // 프로필 사진 업로드
    @PostMapping("/profile-img")
    public ResponseEntity<?> uploadProfileImg(@RequestParam("file") MultipartFile file,
    										  @SessionAttribute(name = "loginUser", required = false) Member loginUser,
    										  HttpSession session) {

        // 1. 로그인 여부 검증 (비로그인 시 401 반환)
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }

        // 삭제할 기존 프로필 이미지 경로를 미리 백업 (아직 지우지 않음!)
        String oldProfileImg = loginUser.getProfileImg();

        try {
            // 2. 새 파일 저장 및 DB 회원 테이블의 프로필 경로 업데이트
            String webPath = memberService.updateProfileImg(loginUser.getMemberId(), file);

            // 3. 새 파일 저장이 성공했을 때만 기존 프로필 이미지 삭제
            if (oldProfileImg != null && !oldProfileImg.isBlank()) {
                String savePath = "D:/mmmFileData";
                // ※ 주의: oldProfileImg에 "/upload/" 같은 가상 경로가 포함되어 있다면 .replace("/upload", "") 등으로 실제 파일명만 추출 필요
                File prevProfile = new File(savePath, oldProfileImg);
                if (prevProfile.exists() && prevProfile.isFile()) {
                    prevProfile.delete();
                }
            }

            // 4. 세션(loginUser)의 프로필 이미지 경로 최신화
            loginUser.setProfileImg(webPath);
            session.setAttribute("loginUser", loginUser);

            // 5. 프론트엔드 즉시 반영을 위해 새 이미지 경로를 JSON으로 반환 (200 OK)
            Map<String, Object> result = new HashMap<>();
            result.put("profileImg", webPath);
            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException e) {
            // 6. 잘못된 파일 업로드 시 400 에러 응답 (기존 사진은 안전하게 유지됨)
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            // 7. 서버 내부 오류 발생 시 로그 출력 및 500 에러 응답
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("프로필 사진 업로드 중 오류가 발생했습니다.");
        }
    }
    
    // 자기소개 수정 API
    @PostMapping("/profile-bio")
    public ResponseEntity<?> updateProfileBio(@RequestBody Map<String, String> payload,
            								  @SessionAttribute(name = "loginUser", required = false) Member loginUser,
            								  HttpSession session) {
    	// 1. 로그인 여부 검증 (비로그인 시 401 반환)
        if (loginUser == null) {																				// 비로그인 경우
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
        // 2. 요청 데이터에서 자기소개 추출(null 방어 및 앞뒤 공백 제거) 후 60자 길이 제한 검증
        String rawProfile = payload.get("profile");
        String profile = (rawProfile != null) ? rawProfile.trim() : "";
        if (profile.length() > 60) {																			// 자기소개가 60자 넘어가는 경우
            return ResponseEntity.badRequest().body("자기소개는 60자 이내로 입력해주세요.");
        }
        // 3. DB 자기소개 업데이트 실행
        int result = memberService.updateProfileBio(loginUser.getMemberId(), profile);
        if (result > 0) {
        	// 4. 세션(loginUser) 정보 최신화 후 성공 응답(200 OK) 반환
            loginUser.setProfile(profile);		// 세션의 loginUser 객체도 최신화
            session.setAttribute("loginUser", loginUser);
            return ResponseEntity.ok(Map.of("success", true, "profile", profile));
        }
        // 5. DB 반영 실패 시 500 에러 응답
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("자기소개 저장에 실패했습니다.");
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
        // 1. 로그인 여부 검증 (비로그인 시 401 반환)
        if (loginUser == null) {
            response.put("success", false);
            response.put("message", "로그인이 필요합니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        // 2. 수정할 회원 정보 세팅 (보안을 위해 아이디는 세션 값으로 고정)
        Member member = new Member();
        member.setMemberId(loginUser.getMemberId()); 															// 세션 아이디 고정 (변경 불가)
        member.setMemberName(memberName);	
        member.setNickName(nickName);
        member.setEmail(email);
        member.setPhone(phone);
        member.setAddress(address);
        try {
        	// 3. DB 회원 정보 업데이트 실행
            int result = memberService.updateMember(member);
            if (result > 0) {
            	// 4. 수정된 최신 회원 정보를 다시 조회해 세션(loginUser) 갱신(DB에서 방금 수정된 최신 회원 정보(UPDATE_DATE 포함)를 다시 조회해 세션 갱신)
                Member updatedUser = memberService.login(loginUser); 											// 실제 서비스의 단일 조회 메서드명으로 변경
                session.setAttribute("loginUser", updatedUser);

                response.put("success", true);
                response.put("message", "회원정보가 수정되었습니다.");
                return ResponseEntity.ok(response);
 
            } else {
            	// 5. DB 반영 행이 없는 경우 (400 실패 응답)
                response.put("success", false);
                response.put("message", "회원정보 수정에 실패했습니다.");
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
        	// 6. 예외 발생 시 로그 출력 및 500 서버 에러 응답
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
    	// 1. 로그인 여부 검증 (비로그인 시 401 반환)
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }

        // 2. 입력받은 현재 비밀번호가 세션의 암호화된 비밀번호와 일치하는지 검증
        if (!bcrypt.matches(currentPwd, loginUser.getMemberPw())) {
            return ResponseEntity.badRequest().body("현재 비밀번호가 일치하지 않습니다.");
        }

        // 3. 새 비밀번호를 BCrypt로 암호화한 뒤 DB 업데이트용 객체 세팅
        String encodedNewPwd = bcrypt.encode(newPwd);
        Member member = new Member();
        member.setMemberId(loginUser.getMemberId());
        member.setMemberPw(encodedNewPwd);
        // 4. DB 비밀번호 업데이트 실행
        int result = memberService.updatePassword(member);

        if (result > 0) {
        	// 5. 세션(loginUser)의 비밀번호 정보 최신화 후 성공 응답(200 OK) 반환
            loginUser.setMemberPw(encodedNewPwd); 		// 세션 내부 비밀번호 갱신
            session.setAttribute("loginUser", loginUser);
            return ResponseEntity.ok("비밀번호가 변경되었습니다.");
        } else {
        	// 6. DB 반영 실패 시 400 에러 응답
        	return ResponseEntity.badRequest().body("비밀번호 변경에 실패했습니다.");
        }
    }
    
////////////////////////////// 이메일 인증을 통해 아이디 받고 비밀번호 변경하여 계정 찾기 //////////////////////////////
    // 1. 이메일 확인 후 인증번호 발송
    @PostMapping("/find/send-code")
    public ResponseEntity<Map<String, Object>> sendFindAuthCode(
            @RequestParam("email") String email,
            HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        // 1-1. DB에서 해당 이메일로 가입된 회원 아이디 조회 (없으면 400 반환)
        String foundId = memberService.findIdByEmail(email);
        if (foundId == null) {
            response.put("success", false);
            response.put("message", "해당 이메일로 가입된 회원 정보가 없습니다.");
            return ResponseEntity.badRequest().body(response);
        }
        
        // 1-2. 5자리 랜덤 인증번호(10000~99999) 생성 후 대상 아이디와 함께 세션에 임시 저장
        SecureRandom secureRandom = new SecureRandom();
        String authCode = String.valueOf(10000 + secureRandom.nextInt(90000));
        session.setAttribute("findTargetId", foundId);
        session.setAttribute("findAuthCode", authCode);
        
        try {
        	// 1-3. HTML 형식의 인증 메일 작성 및 발신자/수신자 설정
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
            
            // 1-4. 메일 발송 후 성공 응답(200 OK) 반환
            helper.setText(htmlContent, true); 																		// 두 번째 인자를 true로 설정해야 HTML로 렌더링됨
            mailSender.send(mimeMessage);

            response.put("success", true);
            response.put("message", "인증번호가 이메일로 발송되었습니다.");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
        	// 1-5. 메일 발송 실패 시 로그 출력 및 500 서버 에러 응답
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "메일 발송 중 오류가 발생했습니다.");
            return ResponseEntity.internalServerError().body(response);
        }
    }

    // 2. 인증번호 확인 -> 아이디 반환 + 비밀번호 변경 권한 부여
    @PostMapping("/find/verify-code")
    public ResponseEntity<Map<String, Object>> verifyFindAuthCode(@RequestParam("code") String code, HttpSession session) {

        Map<String, Object> response = new HashMap<>();
        String savedCode = (String) session.getAttribute("findAuthCode");
        String targetId = (String) session.getAttribute("findTargetId");
        // 2-1. 세션 인증번호 존재 여부 및 사용자 입력값 일치 여부 검증
        if (savedCode == null || !savedCode.equals(code.trim())) {
            response.put("success", false);
            response.put("message", "인증번호가 일치하지 않습니다.");
            return ResponseEntity.badRequest().body(response);
        }

        // 2-2. 기존 임시 세션값 삭제(일회용 처리) 후 비밀번호 변경 권한 세션(verifiedMemberId) 발급
        session.removeAttribute("findAuthCode");
        session.removeAttribute("findTargetId");
        session.setAttribute("verifiedMemberId", targetId);
        // 2-3. 찾은 회원 아이디와 함께 인증 성공 응답 반환
        response.put("success", true);
        response.put("memberId", targetId);
        response.put("message", "이메일 인증이 완료되었습니다.");
        return ResponseEntity.ok(response);
    }

    // 3. 새 비밀번호 변경 실행
    @PostMapping("/find/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(@RequestParam("newPw") String newPw, HttpSession session) {

        Map<String, Object> response = new HashMap<>();
        
        // 3-1. 이메일 인증을 통과한 권한 세션이 있는지 확인 (없으면 401 반환)
        String verifiedMemberId = (String) session.getAttribute("verifiedMemberId");
        if (verifiedMemberId == null) {
            response.put("success", false);
            response.put("message", "이메일 인증이 만료되었거나 완료되지 않았습니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        
        // 3-2. 새 비밀번호를 BCrypt로 암호화하여 DB 업데이트 실행
        Member member = new Member();
        member.setMemberId(verifiedMemberId);
        member.setMemberPw(bcrypt.encode(newPw));

        int result = memberService.updatePassword(member);

        if (result > 0) {
        	// 3-3. 재사용 방지를 위해 권한 세션 삭제 후 성공 응답(200 OK) 반환
            session.removeAttribute("verifiedMemberId"); // 재사용 방지
            response.put("success", true);
            response.put("message", "비밀번호가 변경되었습니다. 새 비밀번호로 로그인해 주세요.");
            return ResponseEntity.ok(response);
        } else {
        	// 3-4. DB 반영 실패 시 400 에러 응답
            response.put("success", false);
            response.put("message", "비밀번호 변경에 실패했습니다.");
            return ResponseEntity.badRequest().body(response);
        }
    }
    
////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // 회원 탈퇴
    @PostMapping("/withdraw")
    public ResponseEntity<Map<String, Object>> withdrawMember(@RequestParam("password") String password,
            												  @SessionAttribute(name = "loginUser", required = false) Member loginUser,
            												  HttpSession session) {

        Map<String, Object> response = new HashMap<>();

        // 1. 로그인 여부 검증 (비로그인 시 401 반환)
        if (loginUser == null) {
            response.put("success", false);
            response.put("message", "로그인이 필요합니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        // 2. 입력받은 비밀번호가 세션의 암호화된 비밀번호와 일치하는지 본인 확인
        if (password == null || !bcrypt.matches(password, loginUser.getMemberPw())) {
            response.put("success", false);
            response.put("message", "비밀번호가 일치하지 않습니다.");
            return ResponseEntity.badRequest().body(response);
        }

        // 3. DB 회원 상태 비활성화(STATUS = 'N') 처리
        int result = memberService.deleteMember(loginUser.getMemberId());

        if (result > 0) {
        	// 4. 세션 만료(즉시 로그아웃) 후 탈퇴 완료 응답(200 OK) 반환
        	session.invalidate(); // 세션 만료 (즉시 로그아웃)
            response.put("success", true);
            response.put("message", "회원 탈퇴가 완료되었습니다. 그동안 이용해 주셔서 감사합니다.");
            return ResponseEntity.ok(response);
        } else {
        	// 5. DB 반영 실패 시 500 서버 에러 응답
            response.put("success", false);
            response.put("message", "회원 탈퇴 처리 중 오류가 발생했습니다.");
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    // 내정보조회에서 게시글 삭제
    @PostMapping("/posts/delete")
    public ResponseEntity<?> deleteMyPosts(@RequestBody List<Integer> boardNos, @SessionAttribute(name = "loginUser", required = false) Member loginUser) {
    	
    	// 1. 로그인 여부 검증 (비로그인 시 401 반환)
    	if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
    	
    	// 2. 삭제할 게시글 번호 목록이 비어있는지 검증 (미선택 시 400 반환)
        if (boardNos == null || boardNos.isEmpty()) {
            return ResponseEntity.badRequest().body("삭제할 게시글을 선택해주세요.");
        }
        
        // 3. 본인 작성 글에 한해 DB 일괄 삭제 실행 후 삭제된 건수(JSON) 반환
        int deletedCount = memberService.deleteMyPosts(loginUser.getMemberId(), boardNos);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("deletedCount", deletedCount);
        return ResponseEntity.ok(result);
    }
    
    // 내정보조회에서 댓글 삭제
    @PostMapping("/comments/delete")
    public ResponseEntity<?> deleteMyComments(@RequestBody List<Integer> comNos, @SessionAttribute(name = "loginUser", required = false) Member loginUser) {
    	// 1. 로그인 여부 검증 (비로그인 시 401 반환)
    	if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }
    	// 2. 삭제할 댓글 번호 목록이 비어있는지 검증 (미선택 시 400 반환)
        if (comNos == null || comNos.isEmpty()) {
            return ResponseEntity.badRequest().body("삭제할 댓글을 선택해주세요.");
        }
        // 3. 본인 작성 댓글에 한해 DB 일괄 삭제 실행 후 삭제된 건수(JSON) 반환
        int deletedCount = memberService.deleteMyComments(loginUser.getMemberId(), comNos);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("deletedCount", deletedCount);
        return ResponseEntity.ok(result);
    }
   
    // 회원 프로필 단건 조회 API (비동기 JSON 응답)
    @GetMapping("/profile")
    @ResponseBody
    public ResponseEntity<MemberProfileVO> getMemberProfile(@RequestParam("memberNo") int memberNo, HttpSession session) {
        Member loginUser = (Member) session.getAttribute("loginUser");
        int loginMemberNo = (loginUser != null) ? loginUser.getMemberNo() : 0;											// 세션에서 현재 로그인한 회원 정보 추출 (비로그인 시 0)
        
        MemberProfileVO profile = memberService.getMemberProfile(memberNo, loginMemberNo);								// 대상 회원 번호와 조회자(로그인 회원) 번호로 프로필 정보 조회
        if (profile == null) {
            return ResponseEntity.notFound().build();																	// 프로필이 존재하지 않으면 404 Not Found 반환
        }
        return ResponseEntity.ok(profile);																				// 조회 성공 시 200 OK와 함께 프로필 데이터(JSON) 반환
    }
}