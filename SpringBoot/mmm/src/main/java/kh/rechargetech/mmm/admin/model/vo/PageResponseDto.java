package kh.rechargetech.mmm.admin.model.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import java.util.List;

@NoArgsConstructor @AllArgsConstructor
@Getter @Setter
@ToString
public class PageResponseDto<T> {
    private List<T> list;       // 현재 페이지 회원 목록
    private int currentPage;    // 현재 페이지 번호
    private int totalPages;     // 전체 페이지 수
    private long totalCount;    // 전체 회원 수
}