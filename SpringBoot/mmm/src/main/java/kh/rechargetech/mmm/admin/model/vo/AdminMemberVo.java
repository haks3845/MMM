package kh.rechargetech.mmm.admin.model.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@NoArgsConstructor @AllArgsConstructor
@Getter @Setter
@ToString
public class AdminMemberVo {
    private int memberNo;
    private String memberId;
    private String email;
    private String nickname;
    private String isAdmin;
    private String enrollDate;
    private String status;
    private int boardCount;
    private int replyCount;
}