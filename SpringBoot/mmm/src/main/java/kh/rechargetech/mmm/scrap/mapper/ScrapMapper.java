package kh.rechargetech.mmm.scrap.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ScrapMapper {
    List<Map<String, Object>> selectScrapFolders(String memberId);
    int countDefaultFolderScraps(String memberId);
    int countScrapsByMemberId(Map<String, Object> params);
    List<Map<String, Object>> findScrapsByMemberId(Map<String, Object> params);
    int insertScrapFolder(@Param("memberId") String memberId, @Param("folderName") String folderName);
    int moveScrapsFolder(Map<String, Object> params);
    int deleteSelectedScraps(Map<String, Object> params);
    int checkScrap(@Param("memberId") String memberId, @Param("boardNo") int boardNo);
    int insertScrap(@Param("memberId") String memberId, @Param("boardNo") int boardNo);
    int deleteScrap(@Param("memberId") String memberId, @Param("boardNo") int boardNo);
    int countScrapByBoard(int boardNo);
    int resetScrapFolder(@Param("memberId") String memberId, @Param("folderNo") int folderNo);
    int deleteFolder(@Param("memberId") String memberId, @Param("folderNo") int folderNo);
}