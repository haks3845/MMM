package kh.rechargetech.mmm.msg.service;

import java.util.List;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.resource.ResourceUrlProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import kh.rechargetech.mmm.attachment.service.AttachmentService;
import kh.rechargetech.mmm.msg.mapper.MsgMapper;
import kh.rechargetech.mmm.msg.model.vo.Msg;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MsgService {

    private final MsgMapper msgMapper;
    private final ResourceUrlProvider resourceUrlProvider; // 프로필 이미지 확인
    private final AttachmentService attachmentService;

    // 받는 사람 검색
    public List<Map<String, Object>> searchMember(String keyword, int memberNo) {
        return msgMapper.searchMember(keyword, memberNo);
    }

    // 채팅방 목록 조회 및 프로필 이미지 확인
    public List<Map<String, Object>> selectChatList(int memberNo) {
    	// Map 객체를 List에 담기
        List<Map<String, Object>> chatList = msgMapper.selectChatList(memberNo);
        // 향상된 for문(for-each)
        for (Map<String, Object> chat : chatList) {
            String profileImg = (String) chat.get("profileImg");
            if (profileImg == null || resourceUrlProvider.getForLookupPath(profileImg) == null) {
                chat.put("profileImg", "/images/profile_default.png");
            }
        }
        return chatList;
    }
    
    // 채팅방 접근 권한 확인
    public boolean checkChatAccess(int chatNo, int memberNo) {
        return msgMapper.checkChatAccess(chatNo, memberNo) > 0;
    }

 // 채팅방 대화 조회
    public List<Map<String, Object>> selectChatDetail(int chatNo, int memberNo) {
        return msgMapper.selectChatDetail(chatNo, memberNo);
    }
    
    // 쪽지 보내기 
    @Transactional
    public void sendMsg(int sendMemberNo, int receiveMemberNo, String content, MultipartFile file) {
        // 받는 회원 존재 및 활성 상태 확인
        if (msgMapper.selectActiveMemberCount(receiveMemberNo) == 0) {
        	throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "쪽지를 받을 수 없는 회원입니다.");
        }
        // 채팅방 회원 번호 크기순 정렬
        int memberNo1 = Math.min(sendMemberNo, receiveMemberNo);
        int memberNo2 = Math.max(sendMemberNo, receiveMemberNo);
        // 기존 채팅방 조회
        Integer chatNo = msgMapper.selectChatNo(memberNo1, memberNo2);
        // 기존 채팅방이 없으면 새 채팅방 생성
        if (chatNo == null) {
            try {
                int result = msgMapper.insertChat(memberNo1, memberNo2);
                if (result != 1) {
                	throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "채팅방 생성에 실패했습니다.");
                }
            } catch (DuplicateKeyException e) {
                // 동시에 채팅방이 생성된 경우 기존 채팅방 재조회
                chatNo = msgMapper.selectChatNo(memberNo1, memberNo2);
                if (chatNo == null) {
                    throw e;
                }
            }
            // 생성된 채팅방 번호 조회
            if (chatNo == null) {
                chatNo = msgMapper.selectChatNo(memberNo1, memberNo2);
            }
            if (chatNo == null) {
            	throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "채팅방 조회에 실패했습니다.");
            }
        }
        // 차단 상태 확인
        if (msgMapper.checkBlockStatus(chatNo) > 0) {
        	throw new ResponseStatusException(HttpStatus.FORBIDDEN, "쪽지를 보낼 수 없는 상대방입니다.");
        }
        // 채팅방 참여 상태 복구
        if (msgMapper.updateChatStatus(chatNo, sendMemberNo, "Y") != 1) {
        	throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "채팅방 복구에 실패했습니다.");
        }
        // 첨부파일 존재 여부 확인
        boolean hasFile = file != null && file.getOriginalFilename() != null && !file.getOriginalFilename().isEmpty();
        // 첨부파일만 전송하는 경우 쪽지 내용 설정
        if (content.isBlank() && hasFile) {
            content = "[첨부파일]";
        }
        // 쪽지 등록 정보 설정
        Msg msg = new Msg();
        msg.setChatNo(chatNo);
        msg.setSendMemberNo(sendMemberNo);
        msg.setContent(content);
        // 쪽지 등록
        int result = msgMapper.insertMsg(msg); 
        // 쪽지 등록 결과 확인
        if (result != 1) {
        	throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "쪽지 보내기에 실패했습니다.");
        }
        // 쪽지 첨부파일 등록
        if (hasFile) {
            attachmentService.insertMsgAttachment(msg.getMsgNo(), file);
        }
    }

    // 쪽지 삭제
	public int deleteMsg(int msgNo, int memberNo) {
		return msgMapper.deleteMsg(msgNo, memberNo);
	}
	
	// 채팅방 나가기
    @Transactional
    public int exitChat(int chatNo, int memberNo) {
        // 채팅방 참여 상태 변경
        int result = msgMapper.updateChatStatus(chatNo, memberNo, "N");
        if (result == 0) {
            return 0;
        }
        // 두 회원 모두 나갔을 경우 물리적 삭제
        attachmentService.deleteMsgAttachmentsForChat(chatNo);
        msgMapper.deleteChatMessages(chatNo);
        msgMapper.deleteChat(chatNo);
        return result;
    }
    // 마이페이지용 최근 받은 쪽지 5건 조회
    public List<Map<String, Object>> selectRecentReceivedMsgList(int memberNo) {
        return msgMapper.selectRecentReceivedMsgList(memberNo);
    }

    // 안 읽은 쪽지 개수 조회
    public int selectUnreadMsgCount(int memberNo) {
        return msgMapper.selectUnreadMsgCount(memberNo);
    }

    // 쪽지 읽음 처리
    public int readMsg(int chatNo, int memberNo, int lastMsgNo) {
        return msgMapper.readMsg(chatNo, memberNo, lastMsgNo);
    }
    
    // 차단 및 차단 해제
    @Transactional
    public int updateBlockStatus(int chatNo, int memberNo, String blockYn) {
        int result = msgMapper.updateBlockStatus(chatNo, memberNo, blockYn);

        // 차단 해제 후 두 회원 모두 나간 채팅방 정리
        if (result > 0 && "N".equals(blockYn)) {
        	attachmentService.deleteMsgAttachmentsForChat(chatNo);
            msgMapper.deleteChatMessages(chatNo);
            msgMapper.deleteChat(chatNo);
        }

        return result;
    }
    
    // 차단 회원 목록 조회
    public List<Map<String, Object>> selectBlockedMemberList(int memberNo) {
        return msgMapper.selectBlockedMemberList(memberNo);
    }
}
