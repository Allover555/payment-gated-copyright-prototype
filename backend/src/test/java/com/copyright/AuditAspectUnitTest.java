package com.copyright;

import com.copyright.aspect.AuditAspect;
import com.copyright.controller.AuthController;
import com.copyright.service.AuditLogService;
import org.aspectj.lang.JoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditAspectUnitTest {

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private JoinPoint joinPoint;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginAuditTargetDoesNotContainPassword() {
        AuthController.LoginDTO dto = new AuthController.LoginDTO();
        dto.setUsername("creator");
        dto.setPassword("sensitive-password-value");
        when(joinPoint.getArgs()).thenReturn(new Object[]{dto});

        AuditAspect aspect = new AuditAspect(auditLogService);
        aspect.afterLogin(joinPoint);

        ArgumentCaptor<String> target = ArgumentCaptor.forClass(String.class);
        verify(auditLogService).record(
                isNull(),
                eq("anonymous"),
                eq("LOGIN"),
                target.capture(),
                eq("用户登录"),
                isNull());

        assertEquals("username=creator", target.getValue());
        assertFalse(target.getValue().contains(dto.getPassword()));
    }
}
