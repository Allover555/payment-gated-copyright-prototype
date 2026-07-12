package com.copyright.controller;

import com.copyright.common.R;
import com.copyright.entity.SysUser;
import com.copyright.entity.Work;
import com.copyright.service.DidCredentialService;
import com.copyright.service.UserService;
import com.copyright.service.WorkService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.Authentication;
import java.util.Map;

@Api(tags = "DID与凭证")
@RestController
@RequestMapping("/api/did")
@RequiredArgsConstructor
public class DidController {

    private final DidCredentialService didCredentialService;
    private final UserService userService;
    private final WorkService workService;

    @ApiOperation("获取当前用户DID Document")
    @GetMapping("/document")
    public R<Map<String, Object>> getDidDocument(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        SysUser user = userService.getById(userId);
        if (user == null) return R.fail("用户不存在");

        if (user.getDid() == null || user.getDid().isEmpty()) {
            user.setDid(didCredentialService.generateDid(userId));
            String docJson = toJson(didCredentialService.generateDidDocument(user));
            user.setDidDoc(docJson);
            userService.updateById(user);
        }

        Map<String, Object> doc = didCredentialService.generateDidDocument(user);
        return R.ok(doc);
    }

    @ApiOperation("签发版权确权凭证")
    @PostMapping("/credential/issue/{workId}")
    public R<Map<String, Object>> issueCredential(
            @PathVariable Long workId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        SysUser user = userService.getById(userId);
        Work work = workService.getById(workId);
        if (work == null) return R.fail("作品不存在");
        if (!work.getUserId().equals(userId)) return R.fail("无权操作此作品");

        Map<String, Object> vc = didCredentialService.issueCredential(user, work);

        // 保存凭证ID到作品
        work.setCredentialId((String) vc.get("id"));
        workService.updateById(work);

        return R.ok(vc);
    }

    @ApiOperation("验证凭证")
    @PostMapping("/credential/verify")
    public R<Map<String, Object>> verifyCredential(@RequestBody Map<String, Object> vc) {
        Map<String, Object> result = didCredentialService.verifyCredential(vc);
        return R.ok(result);
    }

    @ApiOperation("查看作品凭证")
    @GetMapping("/credential/{workId}")
    public R<Map<String, Object>> getWorkCredential(@PathVariable Long workId) {
        Work work = workService.getById(workId);
        if (work == null) return R.fail("作品不存在");

        SysUser user = userService.getById(work.getUserId());
        Map<String, Object> vc = didCredentialService.issueCredential(user, work);
        return R.ok(vc);
    }

    private String toJson(Map<String, Object> map) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(map);
        } catch (Exception e) {
            return "{}";
        }
    }
}
