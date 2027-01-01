package org.github.bm.resource.feign.fallback;

import lombok.extern.slf4j.Slf4j;
import org.github.bm.resource.feign.IFileClient;
import org.github.bm.resource.model.BMFile;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Time 2025-09-01 16:58
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
@Slf4j
@Component
public class FileClientFallback implements IFileClient {
    /**
     * 上传文件
     *
     * @param file MultipartFile对象
     * @return BMFile
     */
    @Override
    public BMFile uploadFile(MultipartFile file) {
        log.warn("[Feign降级] uploadFile(MultipartFile) 调用失败");
        return null;
    }

    /**
     * 上传文件
     *
     * @param fileBytes 文件字节数组
     * @param fileName  文件名
     * @return BMFile
     */
    @Override
    public BMFile uploadFile(byte[] fileBytes, String fileName) {
        log.warn("[Feign降级] uploadFile(byte[], fileName) 调用失败, fileName={}", fileName);
        return null;
    }
}
