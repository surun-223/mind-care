package com.mindcare.controller;

import com.mindcare.common.Result;
import com.mindcare.service.FileService;
import com.mindcare.vo.FileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "文件管理")
@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @Operation(summary = "上传文件（图片/附件）")
    @PostMapping("/upload")
    public Result<FileVO> upload(@RequestParam("file") MultipartFile file,
                                 @RequestParam(value = "businessType", defaultValue = "COMMON") String businessType) {
        return Result.ok(fileService.upload(file, businessType));
    }

    @Operation(summary = "按业务类型查询文件列表")
    @GetMapping("/list")
    public Result<List<FileVO>> list(@RequestParam String businessType) {
        return Result.ok(fileService.listByBusiness(businessType));
    }

    @Operation(summary = "删除文件")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@org.springframework.web.bind.annotation.PathVariable Long id) {
        fileService.delete(id);
        return Result.ok();
    }
}
