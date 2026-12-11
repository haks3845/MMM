package kh.rechargetech.mmm.map.model.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

// 충전기 상세정보 조회용 vo

@NoArgsConstructor @AllArgsConstructor
@Getter @Setter
@ToString
public class ChargerDetail {
    private String chgerId;     // 충전기ID
    private String chgerTypeNm; // 충전기 타입명
    private String stat;        // 상태 코드
    private String statNm;      // 상태 명칭
    private String output;      // 충전용량 kW
    private String stationNm;   // 충전소명
    private String addr;        // 주소
    private String addrDetail;  // 상세주소
    private String busiCall;    // 전화번호 (운영기관연락처)
    private String useTime;     // 이용가능시간
}