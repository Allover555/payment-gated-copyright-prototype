package com.copyright.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.copyright.common.R;
import com.copyright.entity.Infringement;
import com.copyright.service.InfringementService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;

@Api(tags = "侵权取证")
@RestController
@RequestMapping("/api/infringement")
@RequiredArgsConstructor
public class InfringementController {

    private final InfringementService infringementService;

    @Data
    public static class ReportDTO {
        @NotBlank(message = "疑似侵权文件哈希不能为空")
        private String suspectHash;
    }

    @ApiOperation("提交侵权举报")
    @PostMapping("/report")
    public R<Infringement> report(@Valid @RequestBody ReportDTO dto, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Infringement inf = infringementService.report(userId, dto.getSuspectHash());
        return R.ok(inf);
    }

    @ApiOperation("我的举报记录")
    @GetMapping("/my")
    public R<Page<Infringement>> my(@RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "10") int size,
                                     Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return R.ok(infringementService.getMyReports(userId, page, size));
    }

    @ApiOperation("举报详情")
    @GetMapping("/{id}")
    public R<Infringement> detail(@PathVariable Long id, Authentication auth) {
        Infringement infringement = infringementService.getDetail(id);
        Long userId = (Long) auth.getPrincipal();
        if (!isAdmin(auth) && !infringement.getReporterId().equals(userId)) {
            return R.fail("无权查看该举报记录");
        }
        return R.ok(infringement);
    }

    @ApiOperation("上传图片进行相似度检测（pHash比对）")
    @PostMapping("/detect")
    public R<List<Map<String, Object>>> detect(@RequestParam("file") MultipartFile file,
                                               Authentication auth) {
        List<Map<String, Object>> results = infringementService.detectByImage(file);
        return R.ok(results);
    }

    @ApiOperation("上传音频进行指纹相似度检测")
    @PostMapping("/detect-audio")
    public R<List<Map<String, Object>>> detectAudio(@RequestParam("file") MultipartFile file,
                                                     Authentication auth) {
        List<Map<String, Object>> results = infringementService.detectByAudio(file);
        return R.ok(results);
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
