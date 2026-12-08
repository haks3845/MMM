package kh.rechargetech.mmm.msg.model.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import kh.rechargetech.mmm.msg.model.mapper.MsgMapper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MsgService {

    private final MsgMapper msgMapper;

    // 받는 사람 검색
    public List<Map<String, Object>> searchMember(String keyword, int memberNo) {
        return msgMapper.searchMember(keyword, memberNo);
    }
}