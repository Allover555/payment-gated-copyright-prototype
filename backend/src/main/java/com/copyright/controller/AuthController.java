package com.copyright.controller;

import com.copyright.common.R;
import com.copyright.entity.SysUser;
import com.copyright.service.AuthService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Api(tags = "认证管理")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Data
    public static class RegisterDTO {
        @NotBlank(message = "用户名不能为空")
        private String username;
        @NotBlank(message = "密码不能为空")
        private String password;
        private String nickname;
        /** 0-创作者 1-使用者 */
        private Integer role;
    }

    @Data
    public static class LoginDTO {
        @NotBlank(message = "用户名不能为空")
        private String username;
        @NotBlank(message = "密码不能为空")
        private String password;
    }

    @ApiOperation("注册")
    @PostMapping("/register")
    public R<Long> register(@Valid @RequestBody RegisterDTO dto) {
        SysUser user = authService.register(dto.getUsername(), dto.getPassword(),
                dto.getNickname(), dto.getRole());
        return R.ok(user.getId());
    }

    @ApiOperation("登录")
    @PostMapping("/login")
    public R<Map<String, Object>> login(@Valid @RequestBody LoginDTO dto) {
        Map<String, Object> result = authService.login(dto.getUsername(), dto.getPassword());
        return R.ok(result);
    }

    @ApiOperation("搜索用户（根据用户名/昵称关键字）")
    @GetMapping("/search-users")
    public R<List<Map<String, Object>>> searchUsers(@RequestParam String keyword) {
        List<SysUser> users = authService.searchUsers(keyword);
        List<Map<String, Object>> list = users.stream().map(u -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("nickname", u.getNickname());
            m.put("role", u.getRole());
            return m;
        }).collect(Collectors.toList());
        return R.ok(list);
    }
}
