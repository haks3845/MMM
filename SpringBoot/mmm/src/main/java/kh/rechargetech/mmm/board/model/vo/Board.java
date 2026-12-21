package kh.rechargetech.mmm.board.model.vo;

import java.sql.Date;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Board {
	private int boardNo;
	private int memberNo;
	private int boardType;
	private Integer boardCategory; // DB는 NULL 허용
	private String boardTitle;
	private String boardCon;
	private String boardConHtml; // 에디터 HTML 내용
	private Date boardModDate;
	private Date boardDate;
	private String boardDateText; // 목록 등록일 표시
	private String nickname;
    private int replyCount;
    private int boardCount;
    private int upCount;
    private int attachmentCount; // 첨부파일 개수
    private int attachmentType; // 첨부파일 유형
}
