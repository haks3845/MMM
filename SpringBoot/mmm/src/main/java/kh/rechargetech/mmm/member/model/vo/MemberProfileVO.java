package kh.rechargetech.mmm.member.model.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@NoArgsConstructor @AllArgsConstructor
@Getter @Setter
@ToString
public class MemberProfileVO {
    private int memberNo;
    private String nickname;
    private String isAdmin;
    private String introMsg;
    private String enrollDate;
    private String profile;
    private String profileImg;
    private int postCount;
    private int replyCount;
    private int existingChatNo;
}
