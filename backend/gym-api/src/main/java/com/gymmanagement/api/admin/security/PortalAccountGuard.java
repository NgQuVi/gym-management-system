package com.gymmanagement.api.admin.security;

import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.UUID;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class PortalAccountGuard implements WebMvcConfigurer {
    private final AppUserRepository accounts;
    public PortalAccountGuard(AppUserRepository accounts) { this.accounts = accounts; }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                var authentication = SecurityContextHolder.getContext().getAuthentication();
                if (authentication == null || !(authentication.getPrincipal() instanceof GymApiPrincipal principal)) return true;
                var account = accounts.findById(UUID.fromString(principal.id())).orElse(null);
                if (account == null || !account.isEnabled() || account.isLocked()
                        || account.getCredentialVersion() != principal.credentialVersion()
                        || !account.getRole().name().equals(principal.role())) {
                    SecurityContextHolder.clearContext();
                    var session = request.getSession(false);
                    if (session != null) session.invalidate();
                    response.sendRedirect(request.getContextPath() + "/login?expired");
                    return false;
                }
                if (account.getRole() == UserRole.RECEPTIONIST && account.isMustChangePassword()
                        && !"/staff/change-password".equals(request.getRequestURI().substring(request.getContextPath().length()))) {
                    response.sendRedirect(request.getContextPath() + "/staff/change-password");
                    return false;
                }
                return true;
            }
        }).addPathPatterns("/admin", "/admin/**", "/staff", "/staff/**");
    }
}
