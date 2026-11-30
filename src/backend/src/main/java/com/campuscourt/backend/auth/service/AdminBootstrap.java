package com.campuscourt.backend.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.user.entity.SysUser;
import com.campuscourt.backend.user.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class AdminBootstrap {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    @Bean
    ApplicationRunner bootstrapAdmin(SysUserMapper users, TransactionTemplate transactions,
                                     @Value("${CAMPUSCOURT_BOOTSTRAP_ADMIN_USERNAME:}") String userName,
                                     @Value("${CAMPUSCOURT_BOOTSTRAP_ADMIN_PASSWORD:}") String password) {
        return args -> transactions.executeWithoutResult(status -> createIfNeeded(users, userName, password));
    }

    public void createIfNeeded(SysUserMapper users, String userName, String password) {
        if (userName.isBlank() || password.isBlank()) return;
        if (password.length() < 12) throw new IllegalArgumentException("管理员初始密码至少 12 位");
        if (users.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRole, "ADMIN")) > 0) return;
        if (users.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUserName, userName)) > 0) {
            throw new IllegalStateException("管理员用户名已被占用");
        }
        SysUser admin = new SysUser();
        admin.setUserName(userName);
        admin.setPasswordHash(new BCryptPasswordEncoder().encode(password));
        admin.setRole("ADMIN");
        admin.setStatus("ACTIVE");
        users.insert(admin);
        log.info("已初始化管理员账号，ID：{}", admin.getUserId());
    }
}
