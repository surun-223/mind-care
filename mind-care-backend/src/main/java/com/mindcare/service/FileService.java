package com.mindcare.service;

import com.mindcare.vo.FileVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface FileService {
    FileVO upload(MultipartFile file, String businessType);

    void delete(Long id);

    List<FileVO> listByBusiness(String businessType);
}
