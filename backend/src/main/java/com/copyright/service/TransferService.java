package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.copyright.common.BusinessException;
import com.copyright.entity.SysUser;
import com.copyright.entity.Transfer;
import com.copyright.entity.Work;
import com.copyright.mapper.TransferMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransferService extends ServiceImpl<TransferMapper, Transfer> {

    private final WorkService workService;
    private final BlockchainService blockchainService;
    private final UserService userService;

    /**
     * 发起转让
     */
    public Transfer createTransfer(Long workId, Long sellerId, Long buyerId, BigDecimal price) {
        Work work = workService.getById(workId);
        if (work == null) throw new BusinessException("作品不存在");
        if (work.getStatus() != 1) throw new BusinessException("作品未确权，无法转让");
        if (!work.getUserId().equals(sellerId)) throw new BusinessException("只有版权人才能转让");
        if (sellerId.equals(buyerId)) throw new BusinessException("不能转让给自己");

        // 检查是否已有进行中的转让
        Long pendingCount = count(new LambdaQueryWrapper<Transfer>()
                .eq(Transfer::getWorkId, workId)
                .in(Transfer::getStatus, 0, 1));
        if (pendingCount > 0) throw new BusinessException("该作品已有进行中的转让");

        Transfer transfer = new Transfer();
        transfer.setWorkId(workId);
        transfer.setSellerId(sellerId);
        transfer.setBuyerId(buyerId);
        transfer.setPrice(price);
        transfer.setPayStatus(0);
        transfer.setStatus(0);
        save(transfer);

        // 链上创建转让记录
        recordTransferOnChain(transfer, work);

        enrichTransfers(Collections.singletonList(transfer));
        return transfer;
    }

    /**
     * 标记已支付（支付宝回调后调用）
     */
    public void markPaid(Long id, String payOrderNo) {
        Transfer transfer = getById(id);
        if (transfer == null) throw new BusinessException("转让记录不存在");
        if (transfer.getStatus() != 0) throw new BusinessException("当前状态不可支付");
        transfer.setPayStatus(1);
        transfer.setPayOrderNo(payOrderNo);
        transfer.setStatus(1);

        // 链上调用 TransferManager.markPaid() + 回写txHash
        try {
            BlockchainService.ChainResult result = blockchainService.markPaidOnChain(id, payOrderNo);
            if (result != null && result.getTransactionHash() != null) {
                transfer.setTxHash(result.getTransactionHash());
            }
        } catch (Exception e) {
            log.warn("链上标记支付失败: {}", e.getMessage());
        }
        updateById(transfer);
    }

    /**
     * 沙箱演示兜底：支付宝沙箱已显示付款但无法回跳/通知时，由买方手动确认本地订单。
     */
    public void confirmSandboxPaid(Long id, Long buyerId) {
        Transfer transfer = getById(id);
        if (transfer == null) throw new BusinessException("转让记录不存在");
        if (!transfer.getBuyerId().equals(buyerId)) throw new BusinessException("只有买方可以确认支付");
        if (transfer.getPayStatus() != null && transfer.getPayStatus() == 1) return;
        if (transfer.getStatus() != 0) throw new BusinessException("当前状态不可支付");

        markPaid(id, "SANDBOX_MANUAL_" + id + "_" + System.currentTimeMillis());
    }

    /**
     * 确认转让完成（权属变更）
     */
    @Transactional
    public void confirm(Long id, Long userId) {
        Transfer transfer = getById(id);
        if (transfer == null) throw new BusinessException("转让记录不存在");
        if (!transfer.getSellerId().equals(userId)) throw new BusinessException("只有卖方可以确认转让");
        if (transfer.getStatus() != 1) throw new BusinessException("未支付，不可确认");

        transfer.setStatus(2);

        // 链上调用 TransferManager.confirm() + 回写txHash
        try {
            BlockchainService.ChainResult result = blockchainService.confirmTransferOnChain(id);
            if (result != null && result.getTransactionHash() != null) {
                transfer.setTxHash(result.getTransactionHash());
            }
        } catch (Exception e) {
            log.warn("链上确认转让失败: {}", e.getMessage());
        }
        updateById(transfer);

        // 变更作品所有权
        Work work = workService.getById(transfer.getWorkId());
        work.setUserId(transfer.getBuyerId());
        workService.updateById(work);
    }

    /**
     * 取消转让
     */
    public void cancel(Long id, Long userId) {
        Transfer transfer = getById(id);
        if (transfer == null) throw new BusinessException("转让记录不存在");
        if (!transfer.getSellerId().equals(userId) && !transfer.getBuyerId().equals(userId)) {
            throw new BusinessException("无权操作");
        }
        if (transfer.getStatus() > 1) throw new BusinessException("当前状态不可取消");
        transfer.setStatus(3);
        updateById(transfer);
    }

    /**
     * 我的转让记录（卖出+买入）
     */
    public Page<Transfer> getMyTransfers(Long userId, int page, int size) {
        Page<Transfer> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<Transfer>()
                        .and(w -> w.eq(Transfer::getSellerId, userId)
                                   .or().eq(Transfer::getBuyerId, userId))
                        .orderByDesc(Transfer::getCreatedAt));
        return enrichPage(result);
    }

    /**
     * 管理端全部转让记录
     */
    public Page<Transfer> getAllTransfers(int page, int size) {
        Page<Transfer> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<Transfer>().orderByDesc(Transfer::getCreatedAt));
        return enrichPage(result);
    }

    /**
     * 转让详情
     */
    public Transfer getTransferDetail(Long id) {
        Transfer transfer = getById(id);
        if (transfer != null) {
            enrichTransfers(Collections.singletonList(transfer));
        }
        return transfer;
    }

    public Transfer getTransferDetail(Long id, Long userId, boolean admin) {
        Transfer transfer = getTransferDetail(id);
        if (transfer == null) {
            return null;
        }
        if (!admin && !transfer.getSellerId().equals(userId) && !transfer.getBuyerId().equals(userId)) {
            throw new BusinessException("无权查看该转让记录");
        }
        return transfer;
    }

    /**
     * 链上创建转让记录并回写txHash
     */
    private void recordTransferOnChain(Transfer transfer, Work work) {
        try {
            String fileHash = work.getFileHash();
            String sellerDid = buildDid(transfer.getSellerId());
            String buyerDid = buildDid(transfer.getBuyerId());
            long priceCents = transfer.getPrice() != null
                    ? transfer.getPrice().multiply(BigDecimal.valueOf(100)).longValue() : 0;

            BlockchainService.ChainResult result = blockchainService.createTransferOnChain(
                    fileHash, sellerDid, buyerDid, priceCents);

            if (result != null && result.getTransactionHash() != null) {
                transfer.setTxHash(result.getTransactionHash());
                updateById(transfer);
                log.info("转让上链成功: transferId={}, txHash={}", transfer.getId(), result.getTransactionHash());
            }
        } catch (Exception e) {
            log.warn("转让上链失败: transferId={}, error={}", transfer.getId(), e.getMessage());
        }
    }

    /**
     * 构建DID字符串
     */
    private String buildDid(Long userId) {
        if (userId == null) return "did:weid:unknown";
        try {
            SysUser user = userService.getById(userId);
            if (user != null && user.getDid() != null && !user.getDid().isEmpty()) {
                return user.getDid();
            }
        } catch (Exception ignored) {}
        return "did:weid:" + userId;
    }

    private Page<Transfer> enrichPage(Page<Transfer> result) {
        enrichTransfers(result.getRecords());
        return result;
    }

    private void enrichTransfers(List<Transfer> transfers) {
        if (transfers == null || transfers.isEmpty()) return;

        Set<Long> userIds = transfers.stream()
                .flatMap(t -> java.util.stream.Stream.of(t.getSellerId(), t.getBuyerId()))
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Set<Long> workIds = transfers.stream()
                .map(Transfer::getWorkId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        Map<Long, SysUser> users = userIds.isEmpty()
                ? Collections.emptyMap()
                : userService.listByIds(userIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
        Map<Long, Work> works = workIds.isEmpty()
                ? Collections.emptyMap()
                : workService.listByIds(workIds).stream()
                        .collect(Collectors.toMap(Work::getId, Function.identity(), (a, b) -> a));

        for (Transfer transfer : transfers) {
            String sellerName = displayName(users.get(transfer.getSellerId()));
            String buyerName = displayName(users.get(transfer.getBuyerId()));
            transfer.setSellerName(sellerName);
            transfer.setBuyerName(buyerName);
            transfer.setFromUserName(sellerName);
            transfer.setToUserName(buyerName);

            Work work = works.get(transfer.getWorkId());
            if (work != null) {
                transfer.setWorkTitle(work.getTitle());
            }
        }
    }

    private String displayName(SysUser user) {
        if (user == null) return "未知用户";
        if (user.getNickname() != null && !user.getNickname().isBlank()) return user.getNickname();
        if (user.getUsername() != null && !user.getUsername().isBlank()) return user.getUsername();
        return "未知用户";
    }
}
