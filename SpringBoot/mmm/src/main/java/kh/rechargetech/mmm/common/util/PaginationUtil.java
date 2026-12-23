package kh.rechargetech.mmm.common.util;

import java.util.Collections;
import java.util.List;

import org.springframework.ui.Model;

public class PaginationUtil {

	public static <T> void applyPagination(List<T> fullList, int currentPage, int boardLimit, Model model) {
		// 1. 전체 게시글 수 및 총 페이지 수 계산 (데이터가 0개여도 최소 1페이지 보장)
        int listCount = fullList.size();
        int maxPage = Math.max(1, (int) Math.ceil((double) listCount / boardLimit));
        
        // 2. 현재 페이지 번호 보정 (1 ~ maxPage 범위를 벗어나지 않도록 제한)
        currentPage = Math.max(1, Math.min(currentPage, maxPage));
        
        // 3. 현재 페이지에 해당하는 리스트 추출 범위(시작~끝 인덱스) 계산
        int startIdx = (currentPage - 1) * boardLimit;
        int endIdx = Math.min(startIdx + boardLimit, listCount);
        
        // 4. 범위만큼 리스트 자르기 (데이터가 없으면 빈 리스트 반환)
        List<T> pagedList = (startIdx < listCount) ? fullList.subList(startIdx, endIdx) : Collections.emptyList();
        
        // 5. 잘라낸 목록과 페이징 정보를 View로 전달
        model.addAttribute("boardList", pagedList);
        model.addAttribute("listCount", listCount);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("maxPage", maxPage);
    }
}
