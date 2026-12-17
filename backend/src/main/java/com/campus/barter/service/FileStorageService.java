package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyyMM");

    private final Path rootDir;
    private final long maxSizeBytes;

    public FileStorageService(
            @Value("${app.upload.dir:./uploads}") String uploadDir,
            @Value("${app.upload.max-size-bytes:5242880}") long maxSizeBytes
    ) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeBytes;
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择需要上传的图片文件");
        }
        if (file.getSize() > maxSizeBytes) {
            throw new BusinessException("图片大小不能超过 " + (maxSizeBytes / 1024 / 1024) + "MB");
        }

        String originalName = file.getOriginalFilename();
        String ext = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException("仅支持 JPG、JPEG、PNG、GIF、WEBP 格式的图片");
        }

        byte[] header = new byte[12];
        try (InputStream is = file.getInputStream()) {
            int read = is.read(header);
            if (read < 4 || !isValidImageMagic(header, read, ext)) {
                throw new BusinessException("文件内容与图片格式不符，请上传真实图片文件");
            }
        } catch (IOException ex) {
            throw new BusinessException("读取上传文件失败");
        }

        String monthFolder = LocalDate.now().format(MONTH_FMT);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path targetDir = rootDir.resolve(monthFolder).normalize();
        if (!targetDir.startsWith(rootDir)) {
            throw new BusinessException("非法的存储路径");
        }

        try {
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(filename);
            file.transferTo(targetFile);
            return "/uploads/" + monthFolder + "/" + filename;
        } catch (IOException ex) {
            throw new BusinessException("保存图片文件失败");
        }
    }

    private String extractExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT).trim();
    }

    private boolean isValidImageMagic(byte[] b, int len, String ext) {
        // JPEG: FF D8 FF
        boolean isJpeg = len >= 3
                && (b[0] & 0xFF) == 0xFF
                && (b[1] & 0xFF) == 0xD8
                && (b[2] & 0xFF) == 0xFF;
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        boolean isPng = len >= 8
                && (b[0] & 0xFF) == 0x89
                && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
        // GIF: GIF87a or GIF89a
        boolean isGif = len >= 6
                && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8'
                && (b[4] == '7' || b[4] == '9') && b[5] == 'a';
        // WEBP: RIFF....WEBP
        boolean isWebp = len >= 12
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';

        return switch (ext) {
            case "jpg", "jpeg" -> isJpeg;
            case "png" -> isPng;
            case "gif" -> isGif;
            case "webp" -> isWebp;
            default -> false;
        };
    }
}
