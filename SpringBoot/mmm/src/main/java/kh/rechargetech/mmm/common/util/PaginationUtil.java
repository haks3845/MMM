package kh.rechargetech.mmm.common.util;

import java.util.Collections;
import java.util.List;

import org.springframework.ui.Model;

public class PaginationUtil {

	public static <T> void applyPagination(List<T> fullList, int currentPage, int boardLimit, Model model) {
        int listCount = fullList.size();
        int maxPage = Math.max(1, (int) Math.ceil((double) listCount / boardLimit));
        currentPage = Math.max(1, Math.min(currentPage, maxPage));

        int startIdx = (currentPage - 1) * boardLimit;
        int endIdx = Math.min(startIdx + boardLimit, listCount);
        List<T> pagedList = (startIdx < listCount)
                          ? fullList.subList(startIdx, endIdx)
                          : Collections.emptyList();

        model.addAttribute("boardList", pagedList);
        model.addAttribute("listCount", listCount);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("maxPage", maxPage);
    }
}
