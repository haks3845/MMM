package kh.rechargetech.mmm.admin.model.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@NoArgsConstructor @AllArgsConstructor
@Getter @Setter
@ToString
public class AdminReplyVo {
    private int comNo;           // COM_NO (댓글번호)
    private int boardNo;         // BOARD_NO (원문 게시글 번호 - 팝업 호출용)
    private int memberNo;        // MEMBER_NO
    private String comCon;       // COM_CON (댓글 내용)
    private String boardTitle;   // 원문 게시글 제목 (BOARD 조인)
    private String nickname;     // 작성자 닉네임 (MEMBER 조인)
    private String comDate;      // COM_DATE (YYYY-MM-DD HH24:MI)
    private String comStatus;    // COM_STATUS ('N')
}