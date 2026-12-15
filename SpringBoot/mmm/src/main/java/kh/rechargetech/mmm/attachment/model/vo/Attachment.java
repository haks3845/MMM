package kh.rechargetech.mmm.attachment.model.vo;

import java.util.Locale;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Attachment {

	// boardNo, msgNo을 Integer로 지정한 이유 : 게시글 첨부파일이면 MSG_NO가 NULL이고, 쪽지 첨부파일이면 BOARD_NO가 NULL이기 때문
    private int fileNo;
    private Integer boardNo;
    private Integer msgNo;
    private String originalName;
    private String filePath;
    private long fileSize;

    // 첨부파일 확장자 조회
    public String getExtension() {
        if (originalName == null || !originalName.contains(".")) {
            return "";
        }
        return originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    // 첨부파일 화면 출력 유형 구분
    public String getDisplayType() {
        switch (getExtension()) {
            case "jpg":
            case "jpeg":
            case "png":
            case "gif":
            case "webp":
                return "image";

            case "mp4":
            case "webm":
                return "video";

            case "mp3":
            case "wav":
                return "audio";

            case "pdf":
                return "pdf";

            default:
                return "file";
        }
    }
}