package com.copyright.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.copyright.common.R;
import com.copyright.entity.*;
import com.copyright.service.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Api(tags = "仪表盘统计")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final WorkService workService;
    private final LicenseService licenseService;
    private final TransferService transferService;
    private final InfringementService infringementService;

    @ApiOperation("创作者仪表盘统计")
    @GetMapping("/stats")
    public R<Map<String, Object>> stats(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Map<String, Object> data = new LinkedHashMap<>();

        // 作品统计
        long totalWorks = workService.count(
                new LambdaQueryWrapper<Work>().eq(Work::getUserId, userId));
        long confirmedWorks = workService.count(
                new LambdaQueryWrapper<Work>().eq(Work::getUserId, userId).eq(Work::getStatus, 1));
        data.put("totalWorks", totalWorks);
        data.put("confirmedWorks", confirmedWorks);

        // 授权统计（我发出的授权）
        long totalLicensesOut = licenseService.count(
                new LambdaQueryWrapper<License>().eq(License::getLicensorId, userId));
        long activeLicenses = licenseService.count(
                new LambdaQueryWrapper<License>().eq(License::getLicensorId, userId).eq(License::getStatus, 1));
        data.put("totalLicensesOut", totalLicensesOut);
        data.put("activeLicenses", activeLicenses);

        // 授权收入（已生效的授权 price 之和）
        List<License> paidLicenses = licenseService.list(
                new LambdaQueryWrapper<License>()
                        .eq(License::getLicensorId, userId)
                        .eq(License::getStatus, 1)
                        .isNotNull(License::getPrice));
        BigDecimal licenseIncome = paidLicenses.stream()
                .map(License::getPrice)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        data.put("licenseIncome", licenseIncome);

        // 转让统计
        long totalTransfers = transferService.count(
                new LambdaQueryWrapper<Transfer>().eq(Transfer::getSellerId, userId));
        long completedTransfers = transferService.count(
                new LambdaQueryWrapper<Transfer>().eq(Transfer::getSellerId, userId).eq(Transfer::getStatus, 2));
        data.put("totalTransfers", totalTransfers);
        data.put("completedTransfers", completedTransfers);

        // 转让收入
        List<Transfer> paidTransfers = transferService.list(
                new LambdaQueryWrapper<Transfer>()
                        .eq(Transfer::getSellerId, userId)
                        .eq(Transfer::getStatus, 2)
                        .isNotNull(Transfer::getPrice));
        BigDecimal transferIncome = paidTransfers.stream()
                .map(Transfer::getPrice)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        data.put("transferIncome", transferIncome);

        // 总收入
        data.put("totalIncome", licenseIncome.add(transferIncome));

        // 被侵权举报数（作品被举报的数量）
        List<Long> myWorkIds = new ArrayList<>();
        workService.list(new LambdaQueryWrapper<Work>().eq(Work::getUserId, userId).select(Work::getId))
                .forEach(w -> myWorkIds.add(w.getId()));
        long infringementCount = 0;
        if (!myWorkIds.isEmpty()) {
            infringementCount = infringementService.count(
                    new LambdaQueryWrapper<Infringement>().in(Infringement::getWorkId, myWorkIds));
        }
        data.put("infringementCount", infringementCount);

        return R.ok(data);
    }

    @ApiOperation("趋势数据（最近N天每日统计）")
    @GetMapping("/trend")
    public R<Map<String, Object>> trend(
            Authentication auth,
            @RequestParam(defaultValue = "7") int days) {
        Long userId = (Long) auth.getPrincipal();
        days = Math.min(days, 30);

        List<String> labels = new ArrayList<>();
        List<Long> workCounts = new ArrayList<>();
        List<Long> licenseCounts = new ArrayList<>();
        List<Long> transferCounts = new ArrayList<>();

        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.atTime(LocalTime.MAX);
            labels.add(date.toString());

            long wc = workService.count(
                    new LambdaQueryWrapper<Work>()
                            .eq(Work::getUserId, userId)
                            .ge(Work::getCreatedAt, start)
                            .le(Work::getCreatedAt, end));
            workCounts.add(wc);

            long lc = licenseService.count(
                    new LambdaQueryWrapper<License>()
                            .eq(License::getLicensorId, userId)
                            .ge(License::getCreatedAt, start)
                            .le(License::getCreatedAt, end));
            licenseCounts.add(lc);

            long tc = transferService.count(
                    new LambdaQueryWrapper<Transfer>()
                            .eq(Transfer::getSellerId, userId)
                            .ge(Transfer::getCreatedAt, start)
                            .le(Transfer::getCreatedAt, end));
            transferCounts.add(tc);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("labels", labels);
        result.put("works", workCounts);
        result.put("licenses", licenseCounts);
        result.put("transfers", transferCounts);
        return R.ok(result);
    }

    @ApiOperation("作品类型分布")
    @GetMapping("/type-distribution")
    public R<List<Map<String, Object>>> typeDistribution(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        List<Map<String, Object>> result = new ArrayList<>();

        String[] typeNames = {"图片", "音频", "视频"};
        int[] typeValues = {1, 2, 3};

        for (int i = 0; i < typeNames.length; i++) {
            long count = workService.count(
                    new LambdaQueryWrapper<Work>()
                            .eq(Work::getUserId, userId)
                            .eq(Work::getWorkType, typeValues[i]));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", typeNames[i]);
            item.put("value", count);
            result.add(item);
        }
        return R.ok(result);
    }
}
