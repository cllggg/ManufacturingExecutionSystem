package com.mes.common.security;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;

/**
 * 数据范围行级过滤：
 *   apply(qw, "wo", "team_id", "created_by", null)
 * 按 dataScope 把 SQL 条件塞进 QueryWrapper
 *
 * selfAsTeam = true   -> self 范围也按 team 过滤（适用于"操作工看不到他班工单"等场景）
 *                       例如工单表：self 也按 team_id 过滤，因为操作工不创建工单。
 */
public final class DataScopeHelper {

    private DataScopeHelper() {}

    public static <T> void apply(QueryWrapper<T> qw, String alias, String teamColumn, String ownerColumn, Long forceTeamId) {
        apply(qw, alias, teamColumn, ownerColumn, forceTeamId, false);
    }

    public static <T> void apply(QueryWrapper<T> qw, String alias, String teamColumn, String ownerColumn, Long forceTeamId, boolean selfAsTeam) {
        if (CurrentUser.canSeeAll()) return;

        String scope = CurrentUser.dataScope();
        Long myTeam = forceTeamId != null ? forceTeamId : CurrentUser.teamId();
        Long myEmp  = CurrentUser.employeeId();
        String a = (alias == null || alias.isEmpty()) ? "" : (alias + ".");

        if ("team".equalsIgnoreCase(scope) && myTeam != null) {
            qw.apply(a + teamColumn + " = {0}", myTeam);
        } else if ("self".equalsIgnoreCase(scope)) {
            if (selfAsTeam) {
                // self 也按班组过滤（适用于"操作工看他产线上的工单"）
                if (myTeam != null) qw.apply(a + teamColumn + " = {0}", myTeam);
                else qw.apply("1=0");
            } else if (ownerColumn != null) {
                if (myEmp != null) qw.apply(a + ownerColumn + " = {0}", myEmp);
                else qw.apply("1=0");
            } else {
                qw.apply("1=0");
            }
        } else {
            qw.apply("1=0");
        }
    }
}
