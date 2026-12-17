package kh.rechargetech.mmm.scrap.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kh.rechargetech.mmm.scrap.mapper.ScrapMapper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ScrapService {

    private final ScrapMapper scrapMapper;

    // 상단 폴더 목록 및 개수 요약 조회
    public Map<String, Object> getFolderSummary(String memberId) {
        Map<String, Object> summary = new HashMap<>();
        // 사용자 생성 폴더 목록 및 각 폴더별 스크랩 수 조회
        List<Map<String, Object>> folders = scrapMapper.selectScrapFolders(memberId);
        int defaultCount = scrapMapper.countDefaultFolderScraps(memberId);
        // 회원의 전체 스크랩 수 조회
        Map<String, Object> countParams = new HashMap<>();
        countParams.put("memberId", memberId);
        int totalCount = scrapMapper.countScrapsByMemberId(countParams);

        summary.put("folders", folders);
        summary.put("defaultCount", defaultCount);
        summary.put("totalCount", totalCount);
        return summary;
    }

    // 하단 스크랩 목록 DB 페이징 조회 (폴더 필터, 검색, 정렬 포함)
    public Map<String, Object> getScrapList(String memberId, Integer folderNo, String keyword, String sort, int page, int limit) {
    	// 페이지 번호 보정(최소 1페이지) 및 DB 조회 시작 위치(offset) 계산
    	int currentPage = Math.max(1, page);
        int offset = (currentPage - 1) * limit;
        
        // 검색 및 페이징 조건 파라미터 세팅
        Map<String, Object> params = new HashMap<>();
        params.put("memberId", memberId);
        params.put("folderNo", folderNo);
        params.put("keyword", keyword);
        params.put("sort", sort);
        params.put("offset", offset);
        params.put("limit", limit);
        
        // 조건에 맞는 전체 개수 및 총 페이지 수 계산
        int totalCount = scrapMapper.countScrapsByMemberId(params);
        int totalPages = Math.max(1, (int) Math.ceil((double) totalCount / limit));
        // 현재 페이지에 해당하는 스크랩 목록 조회
        List<Map<String, Object>> list = scrapMapper.findScrapsByMemberId(params);

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("currentPage", currentPage);
        result.put("totalPages", totalPages);
        result.put("totalCount", totalCount);
        return result;
    }
    
    // 새 스크랩 폴더 생성
    @Transactional
    public void createFolder(String memberId, String folderName) {
        scrapMapper.insertScrapFolder(memberId, folderName);
    }
    
    // 선택한 스크랩 게시글들의 소속 폴더 일괄 변경
    @Transactional
    public void moveScraps(String memberId, List<Integer> boardNos, int targetFolderNo) {
        Map<String, Object> params = new HashMap<>();
        params.put("memberId", memberId);
        params.put("boardNos", boardNos);
        params.put("targetFolderNo", targetFolderNo);
        scrapMapper.moveScrapsFolder(params);
    }
    
    // 선택한 스크랩 게시글 일괄 삭제(스크랩 해제)
    @Transactional
    public void deleteScraps(String memberId, List<Integer> boardNos) {
        Map<String, Object> params = new HashMap<>();
        params.put("memberId", memberId);
        params.put("boardNos", boardNos);
        scrapMapper.deleteSelectedScraps(params);
    }
    
    // 게시글 상세 진입 시 스크랩 여부 확인
    public boolean isScrapped(String memberId, int boardNo) {
        return scrapMapper.checkScrap(memberId, boardNo) > 0;
    }

    // 게시글 총 스크랩 수 조회
    public int getBoardScrapCount(int boardNo) {
        return scrapMapper.countScrapByBoard(boardNo);
    }

    // 스크랩 토글 처리 (저장 ↔ 해제)
    @Transactional
    public Map<String, Object> toggleScrap(String memberId, int boardNo) {
        Map<String, Object> result = new HashMap<>();
        boolean scrapped;

        if (scrapMapper.checkScrap(memberId, boardNo) > 0) {
            scrapMapper.deleteScrap(memberId, boardNo);
            scrapped = false;
        } else {
            scrapMapper.insertScrap(memberId, boardNo);
            scrapped = true;
        }

        result.put("scrapped", scrapped);
        result.put("scrapCount", scrapMapper.countScrapByBoard(boardNo));
        return result;
    }
    
    @Transactional
    public void deleteFolder(String memberId, int folderNo) {
        scrapMapper.resetScrapFolder(memberId, folderNo);
        scrapMapper.deleteFolder(memberId, folderNo);
    }
}