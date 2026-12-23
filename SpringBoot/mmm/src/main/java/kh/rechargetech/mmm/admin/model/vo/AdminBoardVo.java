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
    // 12.16 추가
    private String boardCon; 
    // 12.23 추가
    private Integer boardCategory;
}