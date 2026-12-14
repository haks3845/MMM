package kh.rechargetech.mmm.map.model.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

//충전기 지도 위치핀용 vo

@NoArgsConstructor @AllArgsConstructor
@Getter @Setter
@ToString
public class StationMapPin {
	private String type;
    private String id;
    private String name;
    private String plusDrYn;
    private String bnm;
    private double lat;
    private double lng;
    private int count;
}
