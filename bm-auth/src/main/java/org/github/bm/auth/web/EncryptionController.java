package org.github.bm.auth.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.github.bm.auth.service.EncryptionSessionService;
import org.github.bm.auth.vo.EncryptionPublicKeyVO;
import org.github.bm.base.base.response.ApiResponse;
import org.github.bm.base.base.web.BaseController;
import org.github.bm.base.constant.RedisConstant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * Time 2025-09-23 16:01
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
@Tag(name = "加密接口")
@RestController
@RequestMapping("/encryption")
@RequiredArgsConstructor
public class EncryptionController extends BaseController {

    private final EncryptionSessionService encryptionSessionService;

    @Operation(summary = "获取公钥")
    @GetMapping("/getEncryptionPublicKey")
    public ApiResponse<EncryptionPublicKeyVO> getEncryptionPublicKey() {
        // 生成 RSA 密钥对，私钥仅暂存内存（不落 Redis），随会话一次性使用
        EncryptionSessionService.Session session = encryptionSessionService.generateSession();
        // 封装返回数据
        return ok(EncryptionPublicKeyVO
                .builder()
                .algorithm(session.algorithm())
                .publicKey(session.publicKey())
                .sessionId(session.sessionId())
                .expirationTime(LocalDateTime.now().plusSeconds(RedisConstant.Encryption.ENCRYPTION_SESSION_EXPIRATION_TIME))
                .build());
    }
}
