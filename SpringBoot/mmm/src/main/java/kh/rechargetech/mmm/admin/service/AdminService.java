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
import kh.rechargetech.mmm.attachment.model.vo.Attachment;
import kh.rechargetech.mmm.attachment.service.AttachmentService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final AdminMapper adminMapper;
    private final AttachmentService attachmentService; // 첨부파일 게시글 삭제로 인한 의존성 주입 추가

    // 로컬 경로 및 날짜 표시 포맷 상수화
    private static final String FILE_DIR = "D:/mmmFileData";
    private static final String LOG_DIR = "D:/mmmFileData/logs";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter LABEL_FMT = DateTimeFormatter.ofPattern("MM/dd");

    // 어제자 접속 카운트, 오늘자 접속 카운트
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

    // 전체회원/신규회원, 오늘 작성된 게시글 수/어제 작성된 게시글 수, 오늘 작성된 댓글수/어제 작성된 댓글 수
    public Map<String, Object> getSummaryStats() {
        Map<String, Object> summary = new HashMap<>();

        int totalUsers = safeQuery(() -> adminMapper.selectTotalUsers());
        int todayNewUsers = safeQuery(() -> adminMapper.selectTodayNewUsers());

        int todayPosts = safeQuery(() -> adminMapper.selectTodayPosts());
        int yesterdayPosts = safeQuery(() -> adminMapper.selectYesterdayPosts());

        int todayComments = safeQuery(() -> adminMapper.selectTodayComments());
        int yesterdayComments = safeQuery(() -> adminMapper.selectYesterdayComments());

        summary.put("totalUsers", totalUsers);
        summary.put("todayNewUsers", todayNewUsers);

        summary.put("todayPosts", todayPosts);
        summary.put("postDiff", todayPosts - yesterdayPosts);

        summary.put("todayComments", todayComments);
        summary.put("commentDiff", todayComments - yesterdayComments);

        return summary;
    }

    // 서버 상태에 따라 값이 없을때 0으로 처리하기 위한 예외처리 함수화
    @FunctionalInterface
    private interface IntSupplierWithException {
        int get() throws Exception;
    }

    private int safeQuery(IntSupplierWithException mapperQuery) {
        try {
            return mapperQuery.get();
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }   
    }

    // 로그 파일 열어다가 날짜마다 로그인 한 사람 수 집계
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

    // 전체 회원 조회
    public List<AdminMemberVo> selectAllMembers() {
        return adminMapper.selectAllMembers();
    }
    
    // 전체 회원 조회 페이징 처리
    public PageResponseDto<AdminMemberVo> getPagedMembers(int page, int size, String filter) {
        int totalCount = adminMapper.countAllMembers(filter);
        int totalPages = (int) Math.ceil((double) totalCount / size);
        
        int startRow = (page - 1) * size + 1;
        int endRow = page * size;
        
        List<AdminMemberVo> list = adminMapper.selectPagedMembers(startRow, endRow, filter);
        
        return new PageResponseDto<>(list, page, totalPages, totalCount);
    }
    
    // 멤버 역할 변경
    public boolean changeMemberRole(int memberNo, String isAdmin) {
        return adminMapper.updateMemberRole(memberNo, isAdmin) > 0;
    }
    
    // 멤버 활동 상태 변경
    public boolean changeMemberStatus(int memberNo, String status) {
        return adminMapper.updateMemberStatus(memberNo, status) > 0;
    }

    // 멤버 db에서 삭제
    public boolean kickMember(int memberNo) {
     // 0단계: 삭제 전 프로필 이미지 경로 미리 확보
        String profileImgPath = adminMapper.selectProfileImgPath(memberNo);

        // 1단계: 최하위 자식 데이터 삭제
        adminMapper.deleteAttachmentsByMemberNo(memberNo);
        adminMapper.deleteMsgByMemberNo(memberNo);
        adminMapper.deleteBoardVoteByMemberNo(memberNo);
        adminMapper.deleteReplyByMemberNo(memberNo);

        // 2단계: 중간 부모 데이터 삭제
        adminMapper.deleteMsgChatByMemberNo(memberNo);
        adminMapper.deleteBoardByMemberNo(memberNo);

        // 3단계: 최상위 탈퇴 회원 DB 삭제
        boolean isDeleted = adminMapper.deleteMember(memberNo) > 0;

        // 4단계: DB 삭제 성공 시 서버의 실제 프로필 파일 삭제
        if (isDeleted) {
            deletePhysicalProfileImage(profileImgPath);
        }

        return isDeleted;
    }
    
    private void deletePhysicalProfileImage(String dbPath) {
        // 경로가 없거나, 공용 기본 프로필 이미지인 경우 절대 삭제하지 않음
        if (dbPath == null || dbPath.isBlank() || dbPath.contains("default")) {
            return;
        }

        try {
            File prevProfile = new File(FILE_DIR, dbPath);
            if (prevProfile.exists() && prevProfile.isFile()) {
                prevProfile.delete();
                System.out.println("프로필 이미지 삭제 완료");
            }
        } catch (Exception e) {
            // 파일 삭제 실패가 DB 롤백으로 이어지지 않도록 로그만 남김
            System.err.println("프로필 이미지 물리 파일 삭제 실패 ");
            System.err.println("경로 : " + dbPath + e.getMessage());
        }
    }
    
    // 숨김처리된 게시글 조회 페이징 처리
    public PageResponseDto<AdminBoardVo> getInactiveBoards(int page, int size, Integer boardCategory) {
        int totalCount = adminMapper.countInactiveBoards(boardCategory);
        int totalPages = (int) Math.ceil((double) totalCount / size);
        int startRow = (page - 1) * size + 1;
        int endRow = page * size;
        List<AdminBoardVo> list = adminMapper.selectInactiveBoards(startRow, endRow, boardCategory);
        return new PageResponseDto<>(list, page, totalPages, totalCount);
    }

    // 게시글 상태 N -> Y
    public boolean restoreBoard(int boardNo) {
        return adminMapper.restoreBoard(boardNo) > 0;
    }

    // 게시글 완전 삭제 / 첨부파일 등록 게시글 삭제로 인한 코드 추가
    @Transactional
    public boolean deleteBoards(List<Integer> boardNos) {
        if (boardNos == null || boardNos.isEmpty()) {
            return false;
        }
        // 숨김 처리된 삭제 대상 게시글 확인
        List<Integer> targetBoardNos = adminMapper.selectInactiveBoardNosForDelete(boardNos);
        if (targetBoardNos.isEmpty()) {
            return false;
        }
        // 추천 및 댓글 일괄 삭제
        adminMapper.deleteVotesByBoardNos(targetBoardNos);
        adminMapper.deleteRepliesByBoardNos(targetBoardNos);
        // 게시글별 첨부파일 일괄 삭제
        for (int boardNo : targetBoardNos) {
            List<Attachment> attachments = attachmentService.selectBoardAttachmentList(boardNo);
            List<Integer> deleteFileNos = new ArrayList<>();
            for (Attachment attachment : attachments) {
                deleteFileNos.add(attachment.getFileNo());
            }
            attachmentService.deleteBoardAttachments(boardNo, deleteFileNos);
        }
        // 게시글 일괄 삭제
        int result = adminMapper.deleteBoards(targetBoardNos);
        // 게시글 삭제 실패 시 롤백
        if (result != targetBoardNos.size()) {
            throw new IllegalStateException("게시글 영구 삭제 실패");
        }
        return true;
    }
    
    // 숨김처리된 댓글 조회 페이징 처리
    public PageResponseDto<AdminReplyVo> getInactiveReplies(int page, int size) {
        int totalCount = adminMapper.countInactiveReplies();
        int totalPages = (int) Math.ceil((double) totalCount / size);

        int startRow = (page - 1) * size + 1;
        int endRow = page * size;

        List<AdminReplyVo> list = adminMapper.selectInactiveReplies(startRow, endRow);

        return new PageResponseDto<>(list, page, totalPages, totalCount);
    }

    // 댓글 상태 N -> Y
    public boolean restoreReply(int comNo) {
        return adminMapper.restoreReply(comNo) > 0;
    }

    // 댓글 완전 삭제
    public boolean deleteReplies(List<Integer> comNos) {
        if (comNos == null || comNos.isEmpty()) return false;
        return adminMapper.deleteReplies(comNos) > 0;
    }
    
    // 공지사항 목록 페이징 조회
    public PageResponseDto<AdminBoardVo> getNotices(int page, int size) {
        int totalCount = adminMapper.countNotices();
        int totalPages = (int) Math.ceil((double) totalCount / size);

        int startRow = (page - 1) * size + 1;
        int endRow = page * size;

        List<AdminBoardVo> list = adminMapper.selectNotices(startRow, endRow);

        return new PageResponseDto<>(list, page, totalPages, totalCount);
    }

    // 공지사항 등록
    public boolean createNotice(int memberNo, String boardTitle, String boardCon) {
        return adminMapper.insertNotice(memberNo, boardTitle, boardCon) > 0;
    }
    
    // 공지/DR 게시글 숨김 (논리 삭제)
    @Transactional
    public int hideNoticeBoards(List<Integer> boardNos) {
        if (boardNos == null || boardNos.isEmpty()) {
            return 0;
        }
        return adminMapper.hideNoticeBoards(boardNos);
    }
}
