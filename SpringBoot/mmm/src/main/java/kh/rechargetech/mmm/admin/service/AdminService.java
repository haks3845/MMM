package kh.rechargetech.mmm.admin.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import kh.rechargetech.mmm.admin.mapper.AdminMapper;
import kh.rechargetech.mmm.admin.model.vo.AdminBoardVo;
import kh.rechargetech.mmm.admin.model.vo.AdminMemberVo;
import kh.rechargetech.mmm.admin.model.vo.AdminReplyVo;
import kh.rechargetech.mmm.admin.model.vo.PageResponseDto;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final AdminMapper adminMapper;

    private static final String LOG_DIR = "D:/mmmFileData/logs";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter LABEL_FMT = DateTimeFormatter.ofPattern("MM/dd");

    public Map<String, Object> getVisitorStats(int days) {
        Map<String, Integer> dailyCountMap = new HashMap<>();
        File dir = new File(LOG_DIR);

        if (dir.exists() && dir.isDirectory()) {
            File[] logFiles = dir.listFiles((d, name) -> name.equals("login.log") || name.startsWith("login.log."));

            if (logFiles != null) {
                for (File file : logFiles) {
                    parseLogFile(file, dailyCountMap);
                }
            }
        }

        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);

        int todayCount = dailyCountMap.getOrDefault(today.format(DATE_FMT), 0);
        int yesterdayCount = dailyCountMap.getOrDefault(yesterday.format(DATE_FMT), 0);

        double diffRate = 0.0;
        if (yesterdayCount > 0) {
            diffRate = ((double) (todayCount - yesterdayCount) / yesterdayCount) * 100.0;
        } else if (todayCount > 0) {
            diffRate = 100.0;
        }

        List<String> labels = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();

        for (int i = days - 1; i >= 0; i--) {
            LocalDate targetDate = today.minusDays(i);
            String dateKey = targetDate.format(DATE_FMT);
            labels.add(targetDate.format(LABEL_FMT));
            counts.add(dailyCountMap.getOrDefault(dateKey, 0));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("todayVisitors", todayCount);
        result.put("yesterdayVisitors", yesterdayCount);
        result.put("diffRate", Math.round(diffRate * 10.0) / 10.0);
        result.put("labels", labels);
        result.put("counts", counts);

        return result;
    }

    public Map<String, Object> getSummaryStats() {
        Map<String, Object> summary = new HashMap<>();

        int totalUsers = safeQuery(adminMapper::selectTotalUsers);
        int todayNewUsers = safeQuery(adminMapper::selectTodayNewUsers);

        int todayPosts = safeQuery(adminMapper::selectTodayPosts);
        int yesterdayPosts = safeQuery(adminMapper::selectYesterdayPosts);

        int todayComments = safeQuery(adminMapper::selectTodayComments);
        int yesterdayComments = safeQuery(adminMapper::selectYesterdayComments);

        summary.put("totalUsers", totalUsers);
        summary.put("todayNewUsers", todayNewUsers);

        summary.put("todayPosts", todayPosts);
        summary.put("postDiff", todayPosts - yesterdayPosts);

        summary.put("todayComments", todayComments);
        summary.put("commentDiff", todayComments - yesterdayComments);

        return summary;
    }

    @FunctionalInterface
    private interface IntSupplierWithException {
        int get() throws Exception;
    }

    private int safeQuery(IntSupplierWithException supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    private void parseLogFile(File file, Map<String, Integer> dailyCountMap) {
        try (BufferedReader br = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.length() < 10) {
                    continue;
                }
                String datePart = line.substring(0, 10);
                if (datePart.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    dailyCountMap.put(datePart, dailyCountMap.getOrDefault(datePart, 0) + 1);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<AdminMemberVo> selectAllMembers() {
        return adminMapper.selectAllMembers();
    }
    
    public PageResponseDto<AdminMemberVo> getPagedMembers(int page, int size, String filter) {
        int totalCount = adminMapper.countAllMembers(filter);
        int totalPages = (int) Math.ceil((double) totalCount / size);
        
        int startRow = (page - 1) * size + 1;
        int endRow = page * size;
        
        List<AdminMemberVo> list = adminMapper.selectPagedMembers(startRow, endRow, filter);
        
        return new PageResponseDto<>(list, page, totalPages, totalCount);
    }
    
    public boolean changeMemberRole(int memberNo, String isAdmin) {
        return adminMapper.updateMemberRole(memberNo, isAdmin) > 0;
    }
    
    public boolean changeMemberStatus(int memberNo, String status) {
        return adminMapper.updateMemberStatus(memberNo, status) > 0;
    }

    public boolean kickMember(int memberNo) {
        return adminMapper.deleteMember(memberNo) > 0;
    }
    
    public PageResponseDto<AdminBoardVo> getInactiveBoards(int page, int size, Integer boardType) {
        int totalCount = adminMapper.countInactiveBoards(boardType);
        int totalPages = (int) Math.ceil((double) totalCount / size);

        int startRow = (page - 1) * size + 1;
        int endRow = page * size;

        List<AdminBoardVo> list = adminMapper.selectInactiveBoards(startRow, endRow, boardType);

        return new PageResponseDto<>(list, page, totalPages, totalCount);
    }

    public boolean restoreBoard(int boardNo) {
        return adminMapper.restoreBoard(boardNo) > 0;
    }

    @Transactional
    public boolean deleteBoards(List<Integer> boardNos) {
        if (boardNos == null || boardNos.isEmpty()) {
            return false;
        }

        adminMapper.deleteVotesByBoardNos(boardNos);
        adminMapper.deleteRepliesByBoardNos(boardNos);
        return adminMapper.deleteBoards(boardNos) > 0;
    }
    
    public PageResponseDto<AdminReplyVo> getInactiveReplies(int page, int size) {
        int totalCount = adminMapper.countInactiveReplies();
        int totalPages = (int) Math.ceil((double) totalCount / size);

        int startRow = (page - 1) * size + 1;
        int endRow = page * size;

        List<AdminReplyVo> list = adminMapper.selectInactiveReplies(startRow, endRow);

        return new PageResponseDto<>(list, page, totalPages, totalCount);
    }

    public boolean restoreReply(int comNo) {
        return adminMapper.restoreReply(comNo) > 0;
    }

    public boolean deleteReplies(List<Integer> comNos) {
        if (comNos == null || comNos.isEmpty()) return false;
        return adminMapper.deleteReplies(comNos) > 0;
    }
}
