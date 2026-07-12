package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.copyright.common.BusinessException;
import com.copyright.entity.SysUser;
import com.copyright.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

@Service
public class UserService extends ServiceImpl<SysUserMapper, SysUser> {

    /**
     * 分页查询用户。
     * 兜底：对 did 字段为空的用户，按 DidCredentialService.generateDid 规则现场填充展示用 DID，
     * 同时持久化回库，避免管理后台用户管理页 DID 列显示"未生成"（B08）。
     */
    public Page<SysUser> listUsers(int page, int size) {
        Page<SysUser> p = page(new Page<>(page, size),
                new LambdaQueryWrapper<SysUser>().orderByDesc(SysUser::getCreatedAt));
        for (SysUser u : p.getRecords()) {
            if (u.getDid() == null || u.getDid().isEmpty()) {
                String did = "did:weid:1:" + String.format("%040x", u.getId());
                u.setDid(did);
                // 持久化兜底（轻量字段更新，避免触碰其它字段）
                SysUser patch = new SysUser();
                patch.setId(u.getId());
                patch.setDid(did);
                updateById(patch);
            }
        }
        return p;
    }

    /**
     * 启用/禁用用户
     */
    public void toggleStatus(Long id) {
        SysUser user = getById(id);
        if (user == null) throw new BusinessException("用户不存在");
        user.setStatus(user.getStatus() == 1 ? 0 : 1);
        updateById(user);
    }
}
