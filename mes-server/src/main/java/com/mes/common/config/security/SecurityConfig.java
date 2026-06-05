package com.mes.common.config.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 安全配置：JWT + 角色/权限 Authority 注入
 * - /api/v1/auth/** 放行
 * - 其余 anyRequest().authenticated()，方法级 @PreAuthorize 控权
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtTokenProvider jwtTokenProvider;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/v1/auth/**").permitAll()
                .requestMatchers("/api-docs/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/ws/**").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/error").permitAll()
                .anyRequest().authenticated())
            .addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public OncePerRequestFilter jwtAuthenticationFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
                    throws ServletException, IOException {
                String token = resolveToken(req);
                if (token != null && jwtTokenProvider.validateToken(token)) {
                    Claims c = jwtTokenProvider.getClaims(token);

                    // 角色 -> SimpleGrantedAuthority('ROLE_XXX')；SYS_ADMIN 直接放行通过 super admin role
                    List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                    String role = c.get("roleCode", String.class);
                    if (role != null) authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                    authorities.add(new SimpleGrantedAuthority("ROLE_USER"));

                    // 权限点 -> hasAuthority('xxx:yyy') 直接生效
                    Object perms = c.get("perms");
                    if (perms instanceof List<?> list) {
                        for (Object p : list) {
                            if (p != null) authorities.add(new SimpleGrantedAuthority(String.valueOf(p)));
                        }
                    }
                    if (role != null && "SYS_ADMIN".equals(role)) {
                        authorities.add(new SimpleGrantedAuthority("*:*:*"));
                    }

                    var auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                            c.getSubject(), token, authorities);
                    var ctx = SecurityContextHolder.createEmptyContext();
                    ctx.setAuthentication(auth);
                    SecurityContextHolder.setContext(ctx);

                    // 透传上下文到 request attribute（供 Service/Mapper/MyBatis 拦截器用）
                    req.setAttribute("currentUserId",    c.get("userId", Long.class));
                    req.setAttribute("currentUsername",  c.getSubject());
                    req.setAttribute("currentRoleCode",  c.get("roleCode", String.class));
                    req.setAttribute("currentDataScope", c.get("dataScope", String.class));
                    req.setAttribute("currentEmployeeId",c.get("employeeId", Long.class));
                    req.setAttribute("currentTeamId",    c.get("teamId", Long.class));
                    req.setAttribute("currentLineId",    c.get("lineId", Long.class));
                    req.setAttribute("currentTenantId",  c.get("tenantId", String.class));
                }
                chain.doFilter(req, resp);
            }

            private String resolveToken(HttpServletRequest req) {
                String bearer = req.getHeader("Authorization");
                if (bearer != null && bearer.startsWith("Bearer ")) return bearer.substring(7);
                return null;
            }
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
