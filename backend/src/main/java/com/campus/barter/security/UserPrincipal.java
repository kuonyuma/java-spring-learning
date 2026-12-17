package com.campus.barter.security;

import com.campus.barter.entity.Enums.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String studentNo;
    private final String nickname;
    private final Role role;
    private final String tokenJti;

    public UserPrincipal(Long id, String studentNo, String nickname, Role role, String tokenJti) {
        this.id = id;
        this.studentNo = studentNo;
        this.nickname = nickname;
        this.role = role;
        this.tokenJti = tokenJti;
    }

    public Long getId() {
        return id;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public String getNickname() {
        return nickname;
    }

    public Role getRole() {
        return role;
    }

    public String getTokenJti() {
        return tokenJti;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return studentNo;
    }
}
