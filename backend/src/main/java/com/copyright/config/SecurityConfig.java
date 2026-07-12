package com.copyright.config;

import com.copyright.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors().and()
            .csrf().disable()
            .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            .and()
            .authorizeRequests()
                .antMatchers("/api/auth/**").permitAll()
                .antMatchers("/api/pay/notify", "/api/pay/query", "/api/pay/return").permitAll()
                .antMatchers("/api/certificate/verify", "/api/certificate/public-key", "/api/certificate/verify-signature").permitAll()
                .antMatchers("/api/work/public").permitAll()
                .antMatchers("/doc.html", "/webjars/**", "/swagger-resources/**", "/v2/api-docs/**").permitAll()
                .antMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            .and()
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * CORS 配置：浏览器规范禁止 `Access-Control-Allow-Origin: *` 与
     * `Access-Control-Allow-Credentials: true` 共存。
     * 这里改用 `setAllowedOriginPatterns`（Spring 5.3+），既能用通配符（覆盖
     * 任意 localhost 端口、CEP 插件的 file:// 页面发出的 `null` Origin），
     * 又能同时保留 allowCredentials=true。
     *
     * 默认 pattern：
     *   - http(s)://localhost:* / 127.0.0.1:* —— 前端开发 / 管理后台
     *   - "null" —— CEP（PS 插件）加载 file:// 页面时 fetch 的 Origin
     *   - file:// —— 兜底（部分版本浏览器/CEF 不规范）
     *   - chrome-extension://* —— Chrome / CEP 扩展
     *
     * 如需自定义，可通过环境变量 APP_CORS_ALLOWED_ORIGINS 覆盖（逗号分隔）。
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        String envOrigins = System.getenv("APP_CORS_ALLOWED_ORIGINS");
        List<String> allowedOriginPatterns = (envOrigins != null && !envOrigins.isBlank())
                ? List.of(envOrigins.split(","))
                : List.of(
                    "http://localhost:*",
                    "http://127.0.0.1:*",
                    "https://localhost:*",
                    "https://127.0.0.1:*",
                    "null",                       // CEP 面板 file:// 加载时
                    "file://",                    // 兜底
                    "chrome-extension://*"        // Chrome / CEP 扩展兜底
                );

        CorsConfiguration config = new CorsConfiguration();
        // 关键：用 setAllowedOriginPatterns 而不是 setAllowedOrigins，
        // 才能在 allowCredentials=true 的同时支持通配符。
        config.setAllowedOriginPatterns(allowedOriginPatterns);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With", "Accept", "Origin"));
        config.setExposedHeaders(List.of("Authorization", "Content-Disposition"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
