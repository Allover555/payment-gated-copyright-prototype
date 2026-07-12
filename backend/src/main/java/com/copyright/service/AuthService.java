package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.copyright.common.BusinessException;
import com.copyright.entity.SysUser;
import com.copyright.mapper.SysUserMapper;
import com.copyright.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    /**
     * 注册
     */
    public SysUser register(String username, String password, String nickname, Integer role) {
        // 检查用户名重复
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
        );
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname);
        user.setRole(role != null ? role : 0);
        user.setStatus(1);
        userMapper.insert(user);

        return user;
    }

    /**
     * 根据关键字搜索用户（模糊匹配用户名或昵称）
     */
    public List<SysUser> searchUsers(String keyword) {
        return userMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .and(w -> w.like(SysUser::getUsername, keyword)
                                .or().like(SysUser::getNickname, keyword))
                        .eq(SysUser::getStatus, 1)
                        .last("LIMIT 20")
        );
    }

    /**
     * 登录
     */
    public Map<String, Object> login(String username, String password) {
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
        );
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException("密码错误");
        }

        String token = jwtUtils.generateToken(user.getId(), user.getUsername(), user.getRole());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("role", user.getRole());
        return result;
    }
}
