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
    private int comNo;
    private int boardNo;
    private int memberNo;
    private String comCon;
    private String boardTitle;
    private String nickname;
    private String comDate;
    private String comStatus;
}