package com.aiinterview.service;

import com.aiinterview.dto.ResumeDTO;
import com.aiinterview.entity.Resume;
import com.aiinterview.entity.User;
import com.aiinterview.exception.BusinessException;
import com.aiinterview.repository.ResumeRepository;
import com.aiinterview.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final PDFParserService pdfParserService;

    @Value("${file.upload-dir:./uploads}")
    private String uploadDir;

    @Transactional
    public ResumeDTO uploadResume(MultipartFile file, Boolean isDefault, String username) {
        validateFile(file);

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        // 先解析PDF内容（必须在 saveFile 之前，因为 transferTo 会消耗 MultipartFile 的临时文件）
        String parsedContent = pdfParserService.parseFromMultipartFile(file);

        // 保存文件到磁盘
        String filePath = saveFile(file, user.getId());

        // 如果设为默认，取消其他默认简历
        if (Boolean.TRUE.equals(isDefault)) {
            resumeRepository.clearDefaultByUserId(user.getId());
        }

        // 如果是用户的第一份简历，自动设为默认
        if (resumeRepository.countByUserId(user.getId()) == 0) {
            isDefault = true;
        }

        Resume resume = Resume.builder()
                .user(user)
                .fileName(file.getOriginalFilename())
                .filePath(filePath)
                .fileSize(file.getSize())
                .parsedContent(parsedContent)
                .isDefault(isDefault != null ? isDefault : false)
                .build();

        resume = resumeRepository.save(resume);
        log.info("简历上传成功: id={}, userId={}, file={}", resume.getId(), user.getId(), file.getOriginalFilename());

        return ResumeDTO.fromEntity(resume);
    }

    public List<ResumeDTO> getUserResumes(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        return resumeRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(ResumeDTO::fromEntityWithoutContent)
                .collect(Collectors.toList());
    }

    public ResumeDTO getResumeDetail(Long id, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        Resume resume = resumeRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new BusinessException(1004, "简历不存在"));

        return ResumeDTO.fromEntity(resume);
    }

    @Transactional
    public void setDefault(Long id, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        Resume resume = resumeRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new BusinessException(1004, "简历不存在"));

        resumeRepository.clearDefaultByUserId(user.getId());
        resume.setIsDefault(true);
        resumeRepository.save(resume);
        log.info("设置默认简历: id={}, userId={}", id, user.getId());
    }

    @Transactional
    public void deleteResume(Long id, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));

        Resume resume = resumeRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new BusinessException(1004, "简历不存在"));

        // 删除磁盘文件
        try {
            Files.deleteIfExists(Paths.get(resume.getFilePath()));
        } catch (IOException e) {
            log.warn("简历文件删除失败: {}", resume.getFilePath(), e);
        }

        resumeRepository.delete(resume);
        log.info("简历删除成功: id={}, userId={}", id, user.getId());
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(1001, "文件不能为空");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.equals("application/pdf")) {
            throw new BusinessException(3001, "仅支持PDF格式文件");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new BusinessException(3002, "文件大小不能超过10MB");
        }
    }

    private String saveFile(MultipartFile file, Long userId) {
        try {
            // 将相对路径转为绝对路径，避免 transferTo 解析到 Tomcat 临时目录
            Path dirPath = Paths.get(uploadDir, "resumes", userId.toString()).toAbsolutePath().normalize();
            Files.createDirectories(dirPath);

            String originalName = file.getOriginalFilename();
            String extension = "";
            if (originalName != null && originalName.contains(".")) {
                extension = originalName.substring(originalName.lastIndexOf("."));
            }
            String savedName = UUID.randomUUID() + extension;
            Path filePath = dirPath.resolve(savedName);

            file.transferTo(filePath.toFile());
            return filePath.toString();
        } catch (IOException e) {
            log.error("文件保存失败", e);
            throw new BusinessException(5001, "文件保存失败");
        }
    }
}
