package kh.rechargetech.mmm.admin.model.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@NoArgsConstructor @AllArgsConstructor
@Getter @Setter
@ToString
public class AdminBoardVo {
    private int boardNo;
    private int memberNo;
    private int boardType;
    private String boardTitle;
    private String nickname;
    private String boardDate;
    private int boardCount;
    private String boardStatus;
    private int replyCount;
}