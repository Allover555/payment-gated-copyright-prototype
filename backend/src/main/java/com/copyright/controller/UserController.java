package com.copyright.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.copyright.common.R;
import com.copyright.entity.SysUser;
import com.copyright.entity.Work;
import com.copyright.service.UserService;
import com.copyright.service.WorkService;
import com.copyright.service.LicenseService;
import com.copyright.entity.License;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@Api(tags = "用户信息")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final WorkService workService;
    private final LicenseService licenseService;

    @ApiOperation("获取当前用户个人主页信息")
    @GetMapping("/profile")
    public R<Map<String, Object>> profile(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return R.ok(buildProfile(userId));
    }

    @ApiOperation("获取指定用户名片信息（公开）")
    @GetMapping("/{id}/card")
    public R<Map<String, Object>> userCard(@PathVariable Long id) {
        SysUser user = userService.getById(id);
        if (user == null) return R.fail("用户不存在");
        Map<String, Object> card = new LinkedHashMap<>();
        card.put("id", user.getId());
        card.put("username", user.getUsername());
        card.put("nickname", user.getNickname());
        card.put("avatar", user.getAvatar());
        card.put("role", user.getRole());
        card.put("did", user.getDid());
        card.put("createdAt", user.getCreatedAt());
        // 统计
        long workCount = workService.count(
                new LambdaQueryWrapper<Work>().eq(Work::getUserId, id));
        long confirmedCount = workService.count(
                new LambdaQueryWrapper<Work>().eq(Work::getUserId, id).eq(Work::getStatus, 1));
        long licensesOut = licenseService.count(
                new LambdaQueryWrapper<License>().eq(License::getLicensorId, id));
        long licensesIn = licenseService.count(
                new LambdaQueryWrapper<License>().eq(License::getLicenseeId, id));
        card.put("workCount", workCount);
        card.put("confirmedCount", confirmedCount);
        card.put("totalWorks", workCount);
        card.put("confirmedWorks", confirmedCount);
        card.put("licensesOut", licensesOut);
        card.put("licensesIn", licensesIn);
        return R.ok(card);
    }

    private Map<String, Object> buildProfile(Long userId) {
        SysUser user = userService.getById(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("nickname", user.getNickname());
        data.put("avatar", user.getAvatar());
        data.put("email", user.getEmail());
        data.put("phone", user.getPhone());
        data.put("role", user.getRole());
        data.put("did", user.getDid());
        data.put("status", user.getStatus());
        data.put("createdAt", user.getCreatedAt());
        // 作品统计
        long totalWorks = workService.count(
                new LambdaQueryWrapper<Work>().eq(Work::getUserId, userId));
        long confirmedWorks = workService.count(
                new LambdaQueryWrapper<Work>().eq(Work::getUserId, userId).eq(Work::getStatus, 1));
        data.put("totalWorks", totalWorks);
        data.put("confirmedWorks", confirmedWorks);
        // 授权统计
        long licensesOut = licenseService.count(
                new LambdaQueryWrapper<License>().eq(License::getLicensorId, userId));
        long licensesIn = licenseService.count(
                new LambdaQueryWrapper<License>().eq(License::getLicenseeId, userId));
        data.put("licensesOut", licensesOut);
        data.put("licensesIn", licensesIn);
        return data;
    }
}
