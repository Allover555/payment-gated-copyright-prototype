package com.copyright.controller;

import com.copyright.common.BusinessException;
import com.copyright.common.R;
import com.copyright.entity.Work;
import com.copyright.entity.VersionRecord;
import com.copyright.service.VersionRecordService;
import com.copyright.service.WorkService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

@Api(tags = "版本记录")
@RestController
@RequestMapping("/api/version")
@RequiredArgsConstructor
public class VersionRecordController {

    private final VersionRecordService versionRecordService;
    private final WorkService workService;

    @Data
    public static class AddDTO {
        @NotNull(message = "作品ID不能为空")
        private Long workId;
        @NotNull(message = "文件哈希不能为空")
        private String fileHash;
        private String ipfsCid;
        private String description;
        /** web/word/ps/pr */
        private String source;
    }

    @ApiOperation("添加版本记录")
    @PostMapping
    public R<VersionRecord> add(@Valid @RequestBody AddDTO dto, Authentication auth) {
        assertCanModifyWork(dto.getWorkId(), auth);
        VersionRecord record = versionRecordService.addVersion(dto.getWorkId(),
                dto.getFileHash(), dto.getIpfsCid(), dto.getDescription(), dto.getSource(), null);
        return R.ok(record);
    }

    @ApiOperation("添加版本记录（带文件上传，自动上传IPFS）")
    @PostMapping("/upload")
    public R<VersionRecord> addWithFile(@RequestParam("workId") Long workId,
                                        @RequestParam("fileHash") String fileHash,
                                        @RequestParam(value = "description", required = false) String description,
                                        @RequestParam(value = "source", required = false) String source,
                                        @RequestParam(value = "file", required = false) MultipartFile file,
                                        Authentication auth) {
        assertCanModifyWork(workId, auth);
        VersionRecord record = versionRecordService.addVersion(workId, fileHash, null, description, source, file);
        return R.ok(record);
    }

    @ApiOperation("获取作品版本历史")
    @GetMapping("/history/{workId}")
    public R<List<VersionRecord>> history(@PathVariable Long workId) {
        return R.ok(versionRecordService.getVersionHistory(workId));
    }

    private void assertCanModifyWork(Long workId, Authentication auth) {
        Work work = workService.getById(workId);
        if (work == null) {
            throw new BusinessException("作品不存在");
        }
        Long userId = (Long) auth.getPrincipal();
        if (!isAdmin(auth) && !work.getUserId().equals(userId)) {
            throw new BusinessException("无权为他人作品添加版本");
        }
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
