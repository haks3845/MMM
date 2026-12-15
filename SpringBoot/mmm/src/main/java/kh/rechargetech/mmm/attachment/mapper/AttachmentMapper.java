package kh.rechargetech.mmm.attachment.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import kh.rechargetech.mmm.attachment.model.vo.Attachment;

@Mapper
public interface AttachmentMapper {

    // 첨부파일 등록
    int insertAttachment(Attachment attachment);

    // 게시글 첨부파일 목록 조회
    List<Attachment> selectBoardAttachmentList(int boardNo);

    // 게시글 첨부파일 미리보기 및 다운로드 대상 조회
    Attachment selectBoardAttachmentForDownload(int fileNo, String isAdmin);

    // 게시글 첨부파일 삭제
    int deleteBoardAttachment(int boardNo, int fileNo);
}