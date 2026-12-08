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
public class Msg {

    private int msgNo;
    private int chatNo;
    private int sendMemberNo;
    private String content;
    private Date sendDate;
    private Date readDate;
    private String sendDeleteYn;
    private String receiveDeleteYn;
}