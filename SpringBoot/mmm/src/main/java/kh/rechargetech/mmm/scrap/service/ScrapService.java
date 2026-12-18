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
    private static final int MAX_FOLDER_COUNT = 10; // 최대 생성 개수 상수

    // 상단 폴더 목록 및 개수 요약 조회
    public Map<String, Object> getFolderSummary(String memberId) {
        Map<String, Object> summary = new HashMap<>();
        // 사용자 생성 폴더 목록 및 각 폴더별 스크랩 수 조회
        List<Map<String, Object>> folders = scrapMapper.selectScrapFolders(memberId);
        // 기본 보관함(미분류)에 저장된 스크랩 개수 조회
        int defaultCount = scrapMapper.countDefaultFolderScraps(memberId);
    	// 필터 조건 없이 회원의 전체 스크랩 수 조회
        Map<String, Object> countParams = new HashMap<>();
        countParams.put("memberId", memberId);
        int totalCount = scrapMapper.countScrapsByMemberId(countParams);
        // 조회된 요약 데이터를 Map에 담아 반환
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
        
        // 조건에 맞는 전체 개수 및 총 페이지 수 계산 (최소 1페이지 보장)
        int totalCount = scrapMapper.countScrapsByMemberId(params);
        int totalPages = Math.max(1, (int) Math.ceil((double) totalCount / limit));
        // 현재 페이지에 해당하는 스크랩 목록 조회
        List<Map<String, Object>> list = scrapMapper.findScrapsByMemberId(params);
        // 목록과 페이징 메타 정보를 Map에 담아 반환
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
        
    	int currentCount = scrapMapper.countFoldersByMemberId(memberId);
        if (currentCount >= 10) { // 상단에 MAX_FOLDER_COUNT 상수를 선언했다면 상수명 사용
            throw new IllegalStateException("폴더는 최대 10개까지만 생성할 수 있습니다.");
        }
    	
    	scrapMapper.insertScrapFolder(memberId, folderName);
    }
    

    
    // 선택한 스크랩 게시글들의 소속 폴더 일괄 변경
    @Transactional
    public void moveScraps(String memberId, List<Integer> boardNos, int targetFolderNo) {
    	// 회원 아이디, 대상 게시글 번호 목록, 이동할 폴더 번호를 묶어 일괄 업데이트
    	Map<String, Object> params = new HashMap<>();
        params.put("memberId", memberId);
        params.put("boardNos", boardNos);
        params.put("targetFolderNo", targetFolderNo);
        scrapMapper.moveScrapsFolder(params);
    }
    
    // 선택한 스크랩 게시글 일괄 삭제(스크랩 해제)
    @Transactional
    public void deleteScraps(String memberId, List<Integer> boardNos) {
    	// 회원 아이디와 삭제할 게시글 번호 목록을 전달해 일괄 삭제
    	Map<String, Object> params = new HashMap<>();
        params.put("memberId", memberId);
        params.put("boardNos", boardNos);
        scrapMapper.deleteSelectedScraps(params);
    }
    
    // 게시글 상세 진입 시 스크랩 여부 확인 (1 이상이면 true, 0이면 false)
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
        
        // 이미 스크랩된 상태면 삭제(해제), 아니면 새로 등록
        if (scrapMapper.checkScrap(memberId, boardNo) > 0) {
            scrapMapper.deleteScrap(memberId, boardNo);
            scrapped = false;
        } else {
            scrapMapper.insertScrap(memberId, boardNo);
            scrapped = true;
        }
        // 최신 스크랩 상태와 갱신된 해당 게시글의 총 스크랩 수를 담아 반환
        result.put("scrapped", scrapped);
        result.put("scrapCount", scrapMapper.countScrapByBoard(boardNo));
        return result;
    }
    
    // 폴더 삭제 (트랜잭션으로 묶어 초기화와 삭제를 원자적으로 처리)
    @Transactional
    public void deleteFolder(String memberId, int folderNo) {
    	// 1단계: 삭제할 폴더 내 스크랩들을 기본 보관함으로 이동(폴더 번호 초기화)
    	scrapMapper.resetScrapFolder(memberId, folderNo);
    	// 2단계: 빈 스크랩 폴더 삭제
    	scrapMapper.deleteFolder(memberId, folderNo);
    }
    
    // 폴더 이름 수정
    @Transactional
    public void updateFolderName(String memberId, int folderNo, String folderName) {
        scrapMapper.updateFolderName(memberId, folderNo, folderName);
    }
}