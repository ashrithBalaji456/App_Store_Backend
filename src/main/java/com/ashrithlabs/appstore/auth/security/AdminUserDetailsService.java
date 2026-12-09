package com.ashrithlabs.appstore.auth.security;

import com.ashrithlabs.appstore.auth.entity.AdminUser;
import com.ashrithlabs.appstore.auth.repository.AdminUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AdminUserDetailsService implements UserDetailsService {

    private final AdminUserRepository adminUserRepository;

    public AdminUserDetailsService(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        AdminUser user = adminUserRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Administrator not found"));
        return new AdminUserPrincipal(user);
    }

    public UserDetails loadUserById(UUID id) {
        AdminUser user = adminUserRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Administrator not found"));
        return new AdminUserPrincipal(user);
    }
}
