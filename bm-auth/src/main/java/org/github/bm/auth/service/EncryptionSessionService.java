package org.github.bm.auth.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.crypto.asymmetric.AsymmetricAlgorithm;
import cn.hutool.crypto.asymmetric.RSA;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录加密会话服务：管理「sessionId → RSA 私钥」的内存级映射。
 *
 * <p>设计目的：RSA 私钥属于高度敏感信息，不应落任何持久化存储（Redis / 数据库 / 文件）。
 * 本服务将私钥仅保存在 JVM 内存中，并支持「一次性取出」，登录解密成功后私钥即被移除，
 * 从根本上避免私钥泄露与重放风险。</p>
 *
 * <p>局限说明：本实现为单机内存缓存。若 auth 服务多实例部署且无会话粘滞（sticky session），
 * 「获取公钥」与「登录」两个请求可能落到不同实例，导致取不到私钥。此时应改为共享存储，
 * 并配合 TTL 与请求绑定（如绑定客户端 IP + 一次性使用）来降低风险。</p>
 *
 * <p>Time 2025-09-23 · CreatedBy HuangZhongYao</p>
 */
@Component
public class EncryptionSessionService {

    /**
     * sessionId → 私钥（Base64）
     */
    private final Map<String, String> privateKeyCache = new ConcurrentHashMap<>();

    /**
     * 生成一对 RSA 密钥，将私钥按 sessionId 暂存到内存，返回 sessionId 与公钥。
     *
     * @return 会话信息（sessionId + 公钥 + 算法）
     */
    public Session generateSession() {
        RSA rsa = new RSA(AsymmetricAlgorithm.RSA.getValue());
        String sessionId = IdUtil.nanoId(25);
        privateKeyCache.put(sessionId, rsa.getPrivateKeyBase64());
        return new Session(sessionId, rsa.getPublicKeyBase64(), AsymmetricAlgorithm.RSA.getValue());
    }

    /**
     * 一次性取出并删除私钥。取不到返回 null（sessionId 不存在或已被使用）。
     *
     * @param sessionId 会话 ID
     * @return 私钥（Base64），一次性使用后即删除
     */
    public String consumePrivateKey(String sessionId) {
        if (sessionId == null) {
            return null;
        }
        return privateKeyCache.remove(sessionId);
    }

    /**
     * 会话信息载体
     */
    public record Session(String sessionId, String publicKey, String algorithm) {
    }
}
