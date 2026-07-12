package com.copyright.controller;

import com.copyright.common.R;
import com.copyright.entity.Evidence;
import com.copyright.service.EvidenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 网页取证控制器
 */
@RestController
@RequestMapping("/api/evidence")
@RequiredArgsConstructor
public class EvidenceController {

    private final EvidenceService evidenceService;

    /**
     * 发起网页取证
     */
    @PostMapping("/capture")
    public R<Evidence> capture(@RequestBody Map<String, String> body, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String url = body.get("url");
        if (url == null || url.isBlank()) {
            return R.fail("请输入目标URL");
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }
        Evidence evidence = evidenceService.captureWebPage(userId, url);
        if (evidence.getStatus() == 2) {
            return R.fail("取证失败: " + evidence.getFailReason());
        }
        return R.ok(evidence);
    }

    /**
     * 我的取证记录
     */
    @GetMapping("/my")
    public R<List<Evidence>> myEvidence(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return R.ok(evidenceService.getMyEvidence(userId));
    }

    /**
     * 取证详情
     */
    @GetMapping("/{id}")
    public R<Evidence> detail(@PathVariable Long id, Authentication auth) {
        Evidence evidence = evidenceService.getDetail(id);
        if (evidence == null) {
            return R.fail("取证记录不存在");
        }
        Long userId = (Long) auth.getPrincipal();
        if (!isAdmin(auth) && !evidence.getUserId().equals(userId)) {
            return R.fail("无权查看该取证记录");
        }
        return R.ok(evidence);
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
