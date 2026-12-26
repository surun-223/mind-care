package com.mindcare.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mindcare.common.BusinessException;
import com.mindcare.common.ResultCode;
import com.mindcare.entity.SysFile;
import com.mindcare.mapper.SysFileMapper;
import com.mindcare.security.SecurityUser;
import com.mindcare.service.FileService;
import com.mindcare.vo.FileVO;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private static final List<String> ALLOWED_EXT = Arrays.asList(
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "pdf", "doc", "docx", "xls", "xlsx", "txt", "zip");
    private static final long MAX_SIZE = 10L * 1024 * 1024;
    /** MinIO 不可用时的本地存储访问前缀（context-path 为 /api） */
    private static final String LOCAL_PREFIX = "/api/files/";

    private final MinioClient minioClient;
    private final SysFileMapper fileMapper;

    @Value("${minio.bucket}")
    private String bucket;
    @Value("${minio.endpoint}")
    private String endpoint;

    @Override
    public FileVO upload(MultipartFile file, String businessType) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "文件不能为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException(ResultCode.FILE_TOO_LARGE);
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException(ResultCode.FILE_TYPE_NOT_ALLOWED);
        }
        String type = businessType == null || businessType.isBlank() ? "COMMON" : businessType.toUpperCase(Locale.ROOT);
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String objectName = type + "/" + datePath + "/" + UUID.randomUUID().toString().replace("-", "") + "." + ext;

        String url;
        boolean local = false;
        try {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket).object(objectName)
                    .contentType(file.getContentType() == null ? "application/octet-stream" : file.getContentType())
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .build());
            url = buildUrl(objectName);
        } catch (Exception e) {
            // MinIO 不可用时降级为本地磁盘存储，保证头像/图片上传功能仍可用
            log.warn("MinIO 上传失败，改用本地存储: {}", e.getMessage());
            try {
                Path target = Paths.get(localDir(), objectName);
                Files.createDirectories(target.getParent());
                Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
                url = LOCAL_PREFIX + objectName;
                local = true;
            } catch (Exception localError) {
                log.error("本地文件上传失败: {}", localError.getMessage(), localError);
                throw new BusinessException(ResultCode.SERVER_ERROR, "文件上传失败，请稍后重试");
            }
        }

        SysFile record = new SysFile();
        record.setOriginalName(original);
        record.setObjectName(objectName);
        record.setFilePath((local ? "LOCAL/" : "") + type + "/" + datePath);
        record.setUrl(url);
        record.setFileSize(file.getSize());
        record.setMimeType(file.getContentType());
        record.setBusinessType(type);
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof SecurityUser user) {
            record.setUploaderId(user.getUserId());
        }
        fileMapper.insert(record);
        return new FileVO(record.getId(), record.getUrl(), record.getOriginalName(),
                record.getFileSize(), record.getMimeType());
    }

    @Override
    public void delete(Long id) {
        SysFile file = fileMapper.selectById(id);
        if (file == null) {
            return;
        }
        if (file.getUrl() != null && file.getUrl().startsWith(LOCAL_PREFIX)) {
            try {
                Files.deleteIfExists(Paths.get(localDir(), file.getObjectName()));
            } catch (Exception e) {
                log.warn("本地文件删除失败: {}", e.getMessage());
            }
        } else {
            try {
                minioClient.removeObject(RemoveObjectArgs.builder()
                        .bucket(bucket).object(file.getObjectName()).build());
            } catch (Exception e) {
                log.warn("MinIO 删除失败: {}", e.getMessage());
            }
        }
        fileMapper.deleteById(id);
    }

    @Override
    public List<FileVO> listByBusiness(String businessType) {
        return fileMapper.selectList(Wrappers.<SysFile>lambdaQuery()
                        .eq(SysFile::getBusinessType, businessType)
                        .orderByDesc(SysFile::getCreateTime))
                .stream()
                .map(f -> new FileVO(f.getId(), f.getUrl(), f.getOriginalName(), f.getFileSize(), f.getMimeType()))
                .toList();
    }

    private String buildUrl(String objectName) {
        return endpoint.replaceAll("/$", "") + "/" + bucket + "/" + objectName;
    }

    private String localDir() {
        return System.getProperty("user.dir") + "/uploads";
    }
}
