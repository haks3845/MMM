package kh.rechargetech.mmm.msg.model.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MsgMapper {

    // 받는 사람 검색
    List<Map<String, Object>> searchMember(String keyword, int memberNo);
    
    // 채팅방 목록 조회
    List<Map<String, Object>> selectChatList(int memberNo);
    
    // 채팅방 접근 권한 확인
    int checkChatAccess(int chatNo, int memberNo);

    // 채팅방 대화 조회
    List<Map<String, Object>> selectChatDetail(int chatNo, int memberNo);
    
    // 받는 회원 존재 및 활성 상태 확인
	int selectActiveMemberCount(int receiveMemberNo);

	// 기존 채팅방 조회
	Integer selectChatNo(int memberNo1, int memberNo2);

	// 채팅방 생성
	int insertChat(int memberNo1, int memberNo2);

	// 쪽지 등록
	int insertMsg(Integer chatNo, int sendMemberNo, String content);

	// 쪽지 삭제
	int deleteMsg(int msgNo, int memberNo);
	
	// 채팅방 참여 상태 변경
    int updateChatStatus(int chatNo, int memberNo, String status);

    // 채팅방 내 쪽지 삭제
    int deleteChatMessages(int chatNo);

    // 채팅방 삭제
    int deleteChat(int chatNo);
    
    // 마이페이지용 최근 받은 쪽지 5건 조회
    List<Map<String, Object>> selectRecentReceivedMsgList(int memberNo);

    // 안 읽은 쪽지 개수 조회
    int selectUnreadMsgCount(int memberNo);

    // 쪽지 읽음 처리
    int readMsg(int chatNo, int memberNo, int lastMsgNo);
    
    // 차단 및 차단 해제
    int updateBlockStatus(int chatNo, int memberNo, String blockYn);

    // 차단 회원 목록 조회
    List<Map<String, Object>> selectBlockedMemberList(int memberNo);

    // 차단 상태 확인
    int checkBlockStatus(int chatNo);
}