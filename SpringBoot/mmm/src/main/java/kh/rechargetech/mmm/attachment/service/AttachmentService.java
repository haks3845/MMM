package kh.rechargetech.mmm.attachment.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipFile;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import kh.rechargetech.mmm.attachment.mapper.AttachmentMapper;
import kh.rechargetech.mmm.attachment.model.vo.Attachment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttachmentService {

    private final AttachmentMapper attachmentMapper;

    @Value("${file.upload.attachment-dir:D:/mmmFileData/Attachment}")
    private String uploadDir;
    // 허용 첨부파일 확장자
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp", "mp4", "webm", "mp3", "wav", "pdf", "hwp", "hwpx", "docx", "xlsx", "pptx", "txt");

    // 게시글 첨부파일 등록
    @Transactional(propagation = Propagation.MANDATORY) // 게시글은 등록됐는데 첨부파일은 등록되지 않는 등의 문제 방지
    public void insertBoardAttachments(int boardNo, MultipartFile[] files) {
        if (files == null) {
            return;
        }

        List<MultipartFile> uploadFiles = new ArrayList<>();
        // 실제 선택한 파일만 목록에 추가
        for (MultipartFile file : files) {
            if (file != null && file.getOriginalFilename() != null && !file.getOriginalFilename().isEmpty()) {
                uploadFiles.add(file);
            }
        }
        if (uploadFiles.isEmpty()) {
            return;
        }
        // 기존 파일과 신규 파일의 개수 확인
        if (selectBoardAttachmentList(boardNo).size() + uploadFiles.size() > 5) {
        	throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "첨부파일은 최대 5개까지 등록할 수 있습니다.");
        }
        for (MultipartFile upload : uploadFiles) {
            Attachment attachment = new Attachment();
            attachment.setBoardNo(boardNo);
            saveAttachment(upload, attachment);
        }
    }

    // 게시글 첨부파일 목록 조회
    public List<Attachment> selectBoardAttachmentList(int boardNo) {
        return attachmentMapper.selectBoardAttachmentList(boardNo);
    }

    // 미리보기 및 다운로드 대상 조회
    public Attachment selectBoardAttachmentForDownload(int fileNo, String isAdmin) {
        return attachmentMapper.selectBoardAttachmentForDownload(fileNo, isAdmin);
    }

    // 게시글 첨부파일 삭제
    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteBoardAttachments(int boardNo, List<Integer> deleteFileNos) {
        if (deleteFileNos == null || deleteFileNos.isEmpty()) {
            return;
        }
        Set<Integer> targetNos = new HashSet<>(deleteFileNos);
        List<Attachment> attachments = selectBoardAttachmentList(boardNo);
        for (Attachment attachment : attachments) {
            if (targetNos.contains(attachment.getFileNo())) {
                File file = getFile(attachment);
                // DB 첨부파일 정보 삭제
                if (attachmentMapper.deleteBoardAttachment(boardNo, attachment.getFileNo()) != 1) {
                	throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "첨부파일 삭제에 실패했습니다.");
                }
                // DB 삭제 성공 시 실제 파일 삭제 예약
                registerFileCleanup(file, true);
                targetNos.remove(attachment.getFileNo());
            }
        }
        // 해당 게시글에 존재하지 않는 파일 삭제 요청 확인
        if (!targetNos.isEmpty()) {
        	throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "올바르지 않은 첨부파일 삭제 요청입니다.");
        }
    }

    // 실제 첨부파일 조회
    public Resource loadAttachment(Attachment attachment) {
        try {
            File file = getFile(attachment);
            if (file.isFile() && file.canRead()) {
                return new FileSystemResource(file);
            }
        } catch (ResponseStatusException e) {
            log.error("첨부파일 조회 실패", e);
        }
        return null;
    }

    // 미리보기 콘텐츠 유형 반환
    public MediaType getPreviewContentType(Attachment attachment) {
        switch (attachment.getExtension()) {
            case "jpg":
            case "jpeg":
                return MediaType.IMAGE_JPEG;
            case "png":
                return MediaType.IMAGE_PNG;
            case "gif":
                return MediaType.IMAGE_GIF;
            case "webp":
                return MediaType.parseMediaType("image/webp");
            case "mp4":
                return MediaType.parseMediaType("video/mp4");
            case "webm":
                return MediaType.parseMediaType("video/webm");
            case "mp3":
                return MediaType.parseMediaType("audio/mpeg");
            case "wav":
                return MediaType.parseMediaType("audio/wav");
            default:
                return null;
        }
    }

    // 게시글 및 쪽지 첨부파일 공통 저장
    private void saveAttachment(MultipartFile upload, Attachment attachment) {
        attachment.setOriginalName(upload.getOriginalFilename());
        attachment.setFileSize(upload.getSize());
        // 첨부파일 검증
        validateFile(upload, attachment);
        // UUID를 이용한 저장 파일명 생성
        String rename = UUID.randomUUID() + "." + attachment.getExtension();
        // 게시글과 쪽지 저장 경로 구분
        String folderName = attachment.getBoardNo() != null ? "board" : "msg";
        attachment.setFilePath(folderName + "/" + rename);
        File file = getFile(attachment);
        File folder = file.getParentFile();
        try {
            // 저장 폴더 생성
            if (!folder.exists() && !folder.mkdirs() && !folder.isDirectory()) {
            	throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "첨부파일 저장 폴더 생성에 실패했습니다.");
            }
            // 저장 파일 생성
            if (!file.createNewFile()) {
            	throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "첨부파일 저장에 실패했습니다.");
            }
            // 트랜잭션 실패 시 실제 파일 삭제
            registerFileCleanup(file, false);
            // 실제 파일 저장
            upload.transferTo(file);
            // 실제 파일 형식 검증
            validateFileContent(file, attachment.getExtension());
            // 첨부파일 DB 등록
            if (attachmentMapper.insertAttachment(attachment) != 1) {
            	throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "첨부파일 등록에 실패했습니다.");
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "첨부파일 저장에 실패했습니다.", e);
        }
    }
    
    // 실제 첨부파일 경로 조회
    private File getFile(Attachment attachment) {
        try {
            File root = new File(uploadDir).getCanonicalFile(); // .. 등의 상대 경로를 정리하고 실제 경로를 확인하는 기능
            String folderName = attachment.getBoardNo() != null ? "board" : "msg";
            File folder = new File(root, folderName);
            File file = new File(root, attachment.getFilePath());
            // 지정된 저장 경로 외부 접근 차단
            if (!folder.equals(file.getParentFile()) || !file.equals(file.getCanonicalFile())) {
            	throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "올바르지 않은 첨부파일 경로입니다.");
            }
            return file;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "첨부파일 경로 조회에 실패했습니다.", e);
        }
    }

    // 트랜잭션 결과에 따른 실제 파일 삭제
    private void registerFileCleanup(File file, boolean deleteOnCommit) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if ((deleteOnCommit && status == STATUS_COMMITTED) || (!deleteOnCommit && status == STATUS_ROLLED_BACK)) {
                    if (file.exists() && !file.delete()) {
                        log.error("첨부파일 삭제 실패: {}", file.getAbsolutePath());
                    }
                }
            }
        });
    }
    
    // 첨부파일 유효성 검사
    private void validateFile(MultipartFile upload, Attachment attachment) {
        String name = attachment.getOriginalName();
        // 파일명 확인
        if (name == null || name.isBlank() || name.codePointCount(0, name.length()) > 255 || name.contains("/") || name.contains("\\")) {
        	throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "올바르지 않은 파일명입니다.");
        }
        for (int i = 0; i < name.length(); i++) {
            if (Character.isISOControl(name.charAt(i))) {
            	throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "올바르지 않은 파일명입니다.");
            }
        }
        // 빈 파일 확인
        if (upload.isEmpty()) {
        	throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "내용이 없는 파일입니다.");
        }
        // 파일 용량 확인
        if (upload.getSize() > 10 * 1024 * 1024) {
        	throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "파일당 최대 용량은 10MB입니다.");
        }
        // 허용 확장자 확인
        if (!ALLOWED_EXTENSIONS.contains(attachment.getExtension())) {
        	throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "허용하지 않는 파일 형식입니다.");
        }
    }

    // 실제 첨부파일 형식 검사
    private void validateFileContent(File file, String extension) throws IOException {
        byte[] header;
        try (FileInputStream input = new FileInputStream(file)) {
            header = input.readNBytes(16);
        }
        String hex = HexFormat.of().formatHex(header);
        String text = new String(header, StandardCharsets.ISO_8859_1);
        boolean valid = switch (extension) {
            case "jpg", "jpeg" -> hex.startsWith("ffd8ff");
            case "png" -> hex.startsWith("89504e470d0a1a0a");
            case "gif" -> text.startsWith("GIF87a") || text.startsWith("GIF89a");
            case "webp" -> text.startsWith("RIFF") && text.startsWith("WEBP", 8);
            case "mp4" -> text.startsWith("ftyp", 4);
            case "webm" -> hex.startsWith("1a45dfa3");
            case "mp3" -> text.startsWith("ID3") || (header.length >= 2 && (header[0] & 0xFF) == 0xFF && (header[1] & 0xE0) == 0xE0);
            case "wav" -> text.startsWith("RIFF") && text.startsWith("WAVE", 8);
            case "pdf" -> text.startsWith("%PDF-");
            case "hwp" -> hex.startsWith("d0cf11e0a1b11ae1");
            case "hwpx" -> validateDocument(file, "Contents/header.xml");
            case "docx" -> validateDocument(file, "word/document.xml");
            case "xlsx" -> validateDocument(file, "xl/workbook.xml");
            case "pptx" -> validateDocument(file, "ppt/presentation.xml");
            case "txt" -> new String(Files.readAllBytes(file.toPath()), StandardCharsets.ISO_8859_1).indexOf('\0') == -1;
            default -> false;
        };
        if (!valid) {
        	throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "확장자와 실제 파일 형식이 일치하지 않습니다.");
        }
    }

    // 문서 내부 구조 검사
    private boolean validateDocument(File file, String entry) {
        try (ZipFile zip = new ZipFile(file)) {
            return zip.getEntry(entry) != null;
        } catch (IOException e) {
            return false;
        }
    }
    
    // 쪽지 첨부파일 등록
    @Transactional(propagation = Propagation.MANDATORY)
    public void insertMsgAttachment(int msgNo, MultipartFile file) {
        // 첨부파일이 없는 경우
        if (file == null || file.getOriginalFilename() == null || file.getOriginalFilename().isEmpty()) {
            return;
        }
        Attachment attachment = new Attachment();
        attachment.setMsgNo(msgNo);
        saveAttachment(file, attachment);
    }
    
    // 쪽지 첨부파일 미리보기 및 다운로드 대상 조회
    public Attachment selectMsgAttachmentForDownload(int fileNo, int memberNo) {
        return attachmentMapper.selectMsgAttachmentForDownload(fileNo, memberNo);
    }
    
    // 영구 삭제 대상 채팅방의 첨부파일 삭제
    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteMsgAttachmentsForChat(int chatNo) {
        List<Attachment> attachments = attachmentMapper.selectMsgAttachmentListForDelete(chatNo);
        for (Attachment attachment : attachments) {
            File file = getFile(attachment);
            if (attachmentMapper.deleteMsgAttachment(chatNo, attachment.getFileNo()) != 1) {
            	throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "쪽지 첨부파일 삭제에 실패했습니다.");
            }
            registerFileCleanup(file, true);
        }
    }
}