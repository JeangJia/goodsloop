package com.jeang.glserver.controller.user;

import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.exception.FileUploadException;
import com.jeang.glcommon.properties.UploadProperties;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.vo.UploadVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

/**
 * 本地图片上传
 */
@RestController
@RequestMapping("/user/upload")
@Slf4j
@Tag(name = "文件上传")
public class FileController {

    private static final long MAX_SIZE = 5 * 1024 * 1024L;

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp");

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    @Autowired
    private UploadProperties uploadProperties;

    @PostMapping
    @Operation(summary = "上传图片")
    public Result<UploadVO> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileUploadException(MessageConstant.UPLOAD_FILE_EMPTY);
        }
        if (file.getSize() > MAX_SIZE) {
            throw new FileUploadException(MessageConstant.UPLOAD_FILE_TOO_LARGE);
        }

        String originalName = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "image";
        String extension = StringUtils.getFilenameExtension(originalName);
        extension = extension == null ? "" : extension.toLowerCase();
        if (!ALLOWED_CONTENT_TYPES.contains(file.getContentType()) || !ALLOWED_EXTENSIONS.contains(extension)) {
            throw new FileUploadException(MessageConstant.UPLOAD_FILE_TYPE_INVALID);
        }

        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try {
            Path directory = Paths.get(uploadProperties.getPath()).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            Path target = directory.resolve(storedName);
            file.transferTo(target.toFile());
            log.info("文件上传成功：{}", target);
            String prefix = uploadProperties.getUrlPrefix().endsWith("/")
                    ? uploadProperties.getUrlPrefix()
                    : uploadProperties.getUrlPrefix() + "/";
            return Result.success(UploadVO.builder()
                    .url(prefix + storedName)
                    .fileName(originalName)
                    .build());
        } catch (IOException e) {
            log.error("文件上传失败", e);
            throw new FileUploadException(MessageConstant.UPLOAD_FAILED);
        }
    }
}
