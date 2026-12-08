package kh.rechargetech.mmm.msg.model.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MsgMapper {

    // 받는 사람 검색
    List<Map<String, Object>> searchMember(String keyword, int memberNo);
}