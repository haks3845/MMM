package kh.rechargetech.mmm.admin.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import kh.rechargetech.mmm.admin.model.vo.AdminMemberVo;

@Mapper
public interface AdminMapper {

    int selectTotalUsers();

    int selectTodayNewUsers();

    int selectTodayPosts();

    int selectYesterdayPosts();

    int selectTodayComments();

    int selectYesterdayComments();

    List<AdminMemberVo> selectAllMembers();
}
