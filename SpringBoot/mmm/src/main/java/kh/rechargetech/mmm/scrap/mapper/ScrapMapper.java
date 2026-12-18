package kh.rechargetech.mmm.scrap.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ScrapMapper {
    // 회원의 스크랩 폴더 목록 조회
    List<Map<String, Object>> selectScrapFolders(String memberId);

    // 기본 폴더(미분류)에 저장된 스크랩 개수 조회
    int countDefaultFolderScraps(String memberId);

    // 조건(폴더/검색어 등)에 맞는 회원의 전체 스크랩 수 조회 (페이징용)
    int countScrapsByMemberId(Map<String, Object> params);

    // 조건(폴더/검색어/페이지)에 맞는 회원의 스크랩 목록 조회
    List<Map<String, Object>> findScrapsByMemberId(Map<String, Object> params);

    // 새 스크랩 폴더 생성
    int insertScrapFolder(@Param("memberId") String memberId, @Param("folderName") String folderName);

    // 선택한 스크랩 항목들을 다른 폴더로 이동
    int moveScrapsFolder(Map<String, Object> params);

    // 선택한 스크랩 항목들 일괄 삭제
    int deleteSelectedScraps(Map<String, Object> params);

    // 특정 게시글에 대한 회원의 스크랩 여부 확인 (1: 스크랩됨, 0: 안됨)
    int checkScrap(@Param("memberId") String memberId, @Param("boardNo") int boardNo);

    // 게시글 스크랩 추가
    int insertScrap(@Param("memberId") String memberId, @Param("boardNo") int boardNo);

    // 게시글 스크랩 해제(삭제)
    int deleteScrap(@Param("memberId") String memberId, @Param("boardNo") int boardNo);

    // 특정 게시글의 총 스크랩 수 조회
    int countScrapByBoard(int boardNo);

    // 삭제할 폴더 내 스크랩 항목들을 기본 폴더로 초기화(이동)
    int resetScrapFolder(@Param("memberId") String memberId, @Param("folderNo") int folderNo);

    // 스크랩 폴더 삭제
    int deleteFolder(@Param("memberId") String memberId, @Param("folderNo") int folderNo);
    
    // 스크랩 폴더명 수정
    int updateFolderName(@Param("memberId") String memberId, @Param("folderNo") int folderNo, @Param("folderName") String folderName);
    
    // 스크랩 폴더 개수 카운트
    int countFoldersByMemberId(String memberId);
}