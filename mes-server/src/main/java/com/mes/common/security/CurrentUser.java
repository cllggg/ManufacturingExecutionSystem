package com.mes.common.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 当前用户上下文（行级权限过滤用）
 * all    -> 不加 where
 * team   -> 只能看本班组
 * self   -> 只能看本人
 */
public final class CurrentUser {

    private CurrentUser() {}

    public static Long id()            { return attrLong("currentUserId"); }
    public static String username()    { return attrStr("currentUsername"); }
    public static String roleCode()    { return attrStr("currentRoleCode"); }
    public static String dataScope()   { return attrStr("currentDataScope"); }
    public static Long employeeId()    { return attrLong("currentEmployeeId"); }
    public static Long teamId()        { return attrLong("currentTeamId"); }
    public static Long lineId()        { return attrLong("currentLineId"); }
    public static String tenantId()    { return attrStr("currentTenantId"); }

    public static boolean isAdmin() {
        return "SYS_ADMIN".equals(roleCode());
    }
    public static boolean canSeeAll() {
        return isAdmin() || "all".equalsIgnoreCase(dataScope());
    }
    public static boolean scopeIsTeam() { return "team".equalsIgnoreCase(dataScope()); }
    public static boolean scopeIsSelf() { return "self".equalsIgnoreCase(dataScope()); }

    /** 在 MyBatis 拼接 SQL 时直接拼入 where 条件 */
    public static String tenantCondition(String alias) {
        String t = tenantId();
        if (t == null || t.isEmpty()) return "1=1";
        String a = (alias == null || alias.isEmpty()) ? "" : (alias + ".");
        return a + "tenant_id = '" + t + "'";
    }

    private static HttpServletRequest currentRequest() {
        ServletRequestAttributes sra = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return sra == null ? null : sra.getRequest();
    }
    private static String attrStr(String k) {
        HttpServletRequest r = currentRequest();
        Object v = r == null ? null : r.getAttribute(k);
        return v == null ? null : v.toString();
    }
    private static Long attrLong(String k) {
        HttpServletRequest r = currentRequest();
        Object v = r == null ? null : r.getAttribute(k);
        return v instanceof Number n ? n.longValue() : null;
    }
}
