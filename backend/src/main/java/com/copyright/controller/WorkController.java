package com.copyright.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.copyright.common.BusinessException;
import com.copyright.common.R;
import com.copyright.entity.Work;
import com.copyright.service.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Api(tags = "作品管理")
@RestController
@RequestMapping("/api/work")
@RequiredArgsConstructor
public class WorkController {

    private final WorkService workService;
    private final IpfsService ipfsService;
    private final BlockchainService blockchainService;
    private final PHashService pHashService;
    private final AudioFingerprintService audioFingerprintService;
    private final DidCredentialService didCredentialService;
    private final WorkAccessService workAccessService;

    @ApiOperation("上传作品并存证")
    @PostMapping("/upload")
    public R<Work> upload(@RequestParam("file") MultipartFile file,
                          @RequestParam("title") String title,
                          @RequestParam(value = "description", required = false) String description,
                          @RequestParam("workType") Integer workType,
                          @RequestParam(value = "licensePrice", required = false) java.math.BigDecimal licensePrice,
                          @RequestParam(value = "exclusivePrice", required = false) java.math.BigDecimal exclusivePrice,
                          @RequestParam(value = "sharedPrice", required = false) java.math.BigDecimal sharedPrice,
                          Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        // 计算哈希
        String fileHash = workService.calculateHash(file);
        if (workService.isHashRegistered(fileHash)) {
            throw new BusinessException("该作品已被存证，文件哈希重复");
        }

        // 上传 IPFS
        String ipfsCid = ipfsService.uploadFile(file);

        // 链上存证：使用真实 W3C 兼容 DID（优先库中已存在，缺失则自动生成并持久化）
        String authorDid = didCredentialService.getOrCreateDid(userId);
        BlockchainService.ChainResult chainResult = blockchainService.registerCopyright(
                fileHash, authorDid, ipfsCid != null ? ipfsCid : "", title, workType);

        Work work = new Work();
        work.setUserId(userId);
        work.setTitle(title);
        work.setDescription(description);
        work.setWorkType(workType);
        work.setFileHash(fileHash);
        work.setIpfsCid(ipfsCid);
        work.setFileSize(file.getSize());
        work.setLicensePrice(licensePrice);
        work.setExclusivePrice(exclusivePrice);
        work.setSharedPrice(sharedPrice);
        // 图片类型计算感知哈希
        if (workType == 1) {
            String pHash = pHashService.computePHash(file);
            work.setPHash(pHash);
        }
        // 音频类型计算音频指纹
        if (workType == 2) {
            String audioFp = audioFingerprintService.computeFingerprint(file);
            work.setAudioFingerprint(audioFp);
        }
        if (chainResult != null && chainResult.getTransactionHash() != null) {
            work.setTxHash(chainResult.getTransactionHash());
            work.setBlockNumber(chainResult.getBlockNumber());
            work.setChainTime(java.time.LocalDateTime.now());
            work.setStatus(1); // 已确权
        } else {
            work.setStatus(0); // 链上失败则待确权
        }
        workService.save(work);

        return R.ok(work);
    }

    @ApiOperation("我的作品列表")
    @GetMapping("/my")
    public R<Page<Work>> myWorks(@RequestParam(defaultValue = "1") int page,
                                  @RequestParam(defaultValue = "10") int size,
                                  Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return R.ok(workService.getUserWorks(userId, page, size));
    }

    @ApiOperation("公开作品列表")
    @GetMapping("/public")
    public R<Page<Work>> publicWorks(@RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "10") int size,
                                     @RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) Integer workType) {
        return R.ok(workService.getPublicWorks(page, size, keyword, workType));
    }

    @ApiOperation("作品详情")
    @GetMapping("/{id}")
    public R<Work> detail(@PathVariable Long id, Authentication auth) {
        Work work = workService.getById(id);
        if (work == null) {
            throw new BusinessException("作品不存在");
        }
        Long userId = (Long) auth.getPrincipal();
        workAccessService.enrichDownloadAccess(work, userId, isAdmin(auth));
        return R.ok(work);
    }

    @ApiOperation("下载作品源文件")
    @GetMapping("/{id}/source")
    public ResponseEntity<byte[]> downloadSource(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        if (!workAccessService.canDownloadProtectedArtifacts(id, userId, isAdmin(auth))) {
            throw new BusinessException("无权下载该作品源文件");
        }

        Work work = workAccessService.requireWork(id);
        if (work.getIpfsCid() == null || work.getIpfsCid().isBlank()) {
            throw new BusinessException("作品源文件不存在");
        }

        byte[] bytes = ipfsService.catFile(work.getIpfsCid());
        if (bytes == null || bytes.length == 0) {
            throw new BusinessException("作品源文件读取失败");
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=work-source-" + id)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }

    @ApiOperation("设置授权价格")
    @PutMapping("/{id}/price")
    public R<Void> setPrice(@PathVariable Long id,
                            @RequestParam(required = false) java.math.BigDecimal price,
                            @RequestParam(required = false) java.math.BigDecimal exclusivePrice,
                            @RequestParam(required = false) java.math.BigDecimal sharedPrice,
                            Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Work work = workService.getById(id);
        if (work == null) throw new BusinessException("作品不存在");
        if (!work.getUserId().equals(userId)) throw new BusinessException("无权操作他人作品");
        if (price != null) work.setLicensePrice(price);
        if (exclusivePrice != null) work.setExclusivePrice(exclusivePrice);
        if (sharedPrice != null) work.setSharedPrice(sharedPrice);
        workService.updateById(work);
        return R.ok(null);
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
