package org.github.bm.base.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

@Slf4j
public class SecurityContextHolder {

    private static final ThreadLocal<AuthUser> contextHolder = new ThreadLocal<AuthUser>();

    public static AuthUser getAuthUser() {
        AuthUser userContextHolder = contextHolder.get();
        if (userContextHolder == null) {
            // 从request中获取
            RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
            if (requestAttributes != null) {
                AuthUser authUser = (AuthUser) requestAttributes.getAttribute(SecurityConstants.CONTEXT_HOLDER_USER_KEY, RequestAttributes.SCOPE_REQUEST);
                if (authUser != null) {
                    contextHolder.set(authUser);
                    return authUser;
                }
            }
        }
        return userContextHolder;
    }

    public static Long getAuthUserId() {
        // 优先从 request 中读取用户ID，避免与 getAuthUser() 的 ThreadLocal 缓存互相干扰
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes != null) {
            Object authUserId = requestAttributes.getAttribute(SecurityConstants.CONTEXT_HOLDER_USER_ID_KEY, RequestAttributes.SCOPE_REQUEST);
            if (authUserId != null) {
                return Long.valueOf(authUserId.toString());
            }
        }
        // 兜底：从已缓存的 AuthUser 中获取ID
        AuthUser authUser = contextHolder.get();
        return authUser == null ? null : authUser.getId();
    }

    public static void remove() {
        contextHolder.remove();
    }
}
