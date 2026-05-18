package com.perfscope.server.security;

import com.perfscope.server.mapper.SysUserMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Aspect
@Component
public class RbacAspect {

    private static final Logger log = LoggerFactory.getLogger(RbacAspect.class);

    private final SysUserMapper sysUserMapper;

    public RbacAspect(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    @Around("@annotation(requirePermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint, RequirePermission requirePermission) throws Throwable {
        UserPrincipal user = UserContext.currentUser();
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }

        String requiredPerm = requirePermission.value();
        List<String> perms = sysUserMapper.selectPermissionsByUserId(user.getUserId());

        if (!perms.contains(requiredPerm) && !perms.contains("*")) {
            log.warn("[RBAC] User {} missing permission: {}", user.getUsername(), requiredPerm);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Missing permission: " + requiredPerm);
        }

        return joinPoint.proceed();
    }
}
