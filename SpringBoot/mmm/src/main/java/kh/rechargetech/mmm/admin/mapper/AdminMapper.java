package kh.rechargetech.mmm.admin.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import kh.rechargetech.mmm.admin.model.vo.AdminBoardVo;
import kh.rechargetech.mmm.admin.model.vo.AdminMemberVo;
import kh.rechargetech.mmm.admin.model.vo.AdminReplyVo;

@Mapper
public interface AdminMapper {

    int selectTotalUsers();

    int selectTodayNewUsers();

    int selectTodayPosts();

    int selectYesterdayPosts();

    int selectTodayComments();

    int selectYesterdayComments();

    List<AdminMemberVo> selectAllMembers();

    int countAllMembers(@Param("filter") String filter);

    List<AdminMemberVo> selectPagedMembers(@Param("startRow") int startRow, @Param("endRow") int endRow, @Param("filter") String filter);
    
    int updateMemberRole(@Param("memberNo") int memberNo, @Param("isAdmin") String isAdmin);

    int updateMemberStatus(@Param("memberNo") int memberNo, @Param("status") String status);

    String selectProfileImgPath(int memberNo);
    
    void deleteAttachmentsByMemberNo(int memberNo);

    void deleteMsgByMemberNo(int memberNo);

    void deleteBoardVoteByMemberNo(int memberNo);

    void deleteReplyByMemberNo(int memberNo);

    void deleteMsgChatByMemberNo(int memberNo);

    void deleteBoardByMemberNo(int memberNo);
    
    int deleteMember(@Param("memberNo") int memberNo);
    
    int countInactiveBoards(@Param("boardCategory") Integer boardCategory);

    List<AdminBoardVo> selectInactiveBoards(@Param("startRow") int startRow, @Param("endRow") int endRow, @Param("boardCategory") Integer boardCategory);
    
    int restoreBoard(@Param("boardNo") int boardNo);
    
    int deleteBoards(@Param("boardNos") List<Integer> boardNos);
    
    int countInactiveReplies();
    
    List<AdminReplyVo> selectInactiveReplies(@Param("startRow") int startRow, @Param("endRow") int endRow);
    
    int restoreReply(@Param("comNo") int comNo);
    
    int deleteReplies(@Param("comNos") List<Integer> comNos);

    void deleteVotesByBoardNos(@Param("boardNos") List<Integer> boardNos);

    void deleteRepliesByBoardNos(@Param("boardNos") List<Integer> boardNos);
    
    // 공지사항 목록 조회 및 등록
    int countNotices();
    List<AdminBoardVo> selectNotices(@Param("startRow") int startRow, @Param("endRow") int endRow);
    int insertNotice(@Param("memberNo") int memberNo, @Param("boardTitle") String boardTitle, @Param("boardCon") String boardCon);

    // 영구 삭제 대상 게시글 확인 / 첨부파일 게시글 삭제
    List<Integer> selectInactiveBoardNosForDelete(List<Integer> boardNos);
    
    // 공지/DR 게시글 숨김 (논리 삭제)
    int hideNoticeBoards(List<Integer> boardNos);
}
