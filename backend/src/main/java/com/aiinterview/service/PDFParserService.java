package com.aiinterview.service;

import com.aiinterview.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

@Service
@Slf4j
public class PDFParserService {

    public String parseFromFile(File file) {
        try (PDDocument document = Loader.loadPDF(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            log.info("PDF解析成功: {}, 字符数: {}", file.getName(), text.length());
            return text.trim();
        } catch (IOException e) {
            log.error("PDF解析失败: {}", file.getName(), e);
            throw new BusinessException(3003, "PDF解析失败: " + e.getMessage());
        }
    }

    public String parseFromMultipartFile(MultipartFile file) {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            log.info("PDF解析成功: {}, 字符数: {}", file.getOriginalFilename(), text.length());
            return text.trim();
        } catch (IOException e) {
            log.error("PDF文件处理失败", e);
            throw new BusinessException(3003, "PDF文件处理失败");
        }
    }
}
