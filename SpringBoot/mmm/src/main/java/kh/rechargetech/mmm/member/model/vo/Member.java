package kh.rechargetech.mmm.member.model.vo;

import java.sql.Date;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@ToString
public class Member {
    private Integer memberNo;
    private String memberId;
    private String memberPwd;
    private String memberName;
    private String nickName;
    private String email;
    private String gender;
    private Integer age;
    private String phone;
    private String address;
    private Date enrollDate;
    private Date updateDate;
    private String status;
    private String isAdmin;
    private String profile;
    private String profileImg;
    
    public String getProfileImg() { return profileImg; }
    public void setProfileImg(String profileImg) { this.profileImg = profileImg; }

}

