package kh.rechargetech.mmm.msg.model.vo;

import java.sql.Date;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class MsgChat {

    private int chatNo;
    private int memberNo1;
    private int memberNo2;
    private Date createdAt;
    private String member1Status;
    private String member2Status;
    private int member1ExitMsgNo;
    private int member2ExitMsgNo;
    private String member1BlockYn;
    private String member2BlockYn;
}