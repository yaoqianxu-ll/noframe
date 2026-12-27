package com.noframe.config;

import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;
import java.util.Set;

/**
 * 只读管理员保护：
 * <ol>
 *   <li>只有 READONLY 角色、没有 ADMIN / SUPER_ADMIN 的账号只能发起 GET / HEAD / OPTIONS 请求；</li>
 *   <li>只允许访问白名单内的后台模块；站点配置、用户、日志、备份、代理、AI、Agent、定时任务等模块一律 403。</li>
 * </ol>
 * 采用白名单（默认拒绝）而非黑名单，后续新增的后台接口不会自动对只读账号开放。
 */
public class ReadOnlyGuardInterceptor implements HandlerInterceptor {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    /** 只读账号允许查看的后台模块（只匹配 GET）。 */
    private static final List<String> ALLOWED_PREFIXES = List.of(
            "/api/v1/admin/statistics",
            "/api/v1/admin/articles",
            "/api/v1/admin/comments",
            "/api/v1/admin/categories",
            "/api/v1/admin/tags",
            "/api/v1/admin/series",
            "/api/v1/admin/notes",
            "/api/v1/admin/snippets",
            "/api/v1/admin/projects",
            "/api/v1/admin/labs",
            "/api/v1/admin/albums",
            "/api/v1/admin/banners",
            "/api/v1/admin/questions",
            "/api/v1/admin/guestbook",
            "/api/v1/admin/friend-links",
            "/api/v1/admin/webmentions",
            "/api/v1/admin/avatar-reviews",
            "/api/v1/admin/notices",
            "/api/v1/admin/notifications",
            "/api/v1/admin/newsletter",
            "/api/v1/admin/federation",
            "/api/v1/admin/digests",
            "/api/v1/admin/files"
    );

    /** 只读账号额外允许的精确路径：菜单树（渲染侧边栏）与两步验证状态（个人资料页）。 */
    private static final Set<String> ALLOWED_EXACT = Set.of(
            "/api/v1/admin/admin-menus/tree",
            "/api/v1/admin/2fa/status"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!StpUtil.isLogin()) {
            return true;
        }
        if (StpUtil.hasRole("ADMIN") || StpUtil.hasRole("SUPER_ADMIN")) {
            return true;
        }
        if (!StpUtil.hasRole("READONLY")) {
            return true;
        }
        if (!SAFE_METHODS.contains(request.getMethod())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只读账号仅可查看，不能修改数据");
        }
        String path = request.getRequestURI();
        if (ALLOWED_EXACT.contains(path) || isAllowed(path)) {
            return true;
        }
        throw new BusinessException(ResultCode.FORBIDDEN, "只读账号无权查看该模块");
    }

    private boolean isAllowed(String path) {
        for (String prefix : ALLOWED_PREFIXES) {
            if (path.equals(prefix) || path.startsWith(prefix + "/")) {
                return true;
            }
        }
        return false;
    }
}
