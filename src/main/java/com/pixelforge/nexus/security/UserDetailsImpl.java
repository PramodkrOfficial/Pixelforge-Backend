package com.pixelforge.nexus.security;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.pixelforge.nexus.model.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Getter
public class UserDetailsImpl implements UserDetails {

    private final String id;
    private final String email;
    @JsonIgnore
    private final String password;
    private final User.Role role;
    private final boolean mfaEnabled;
    private final boolean active;
    private final boolean locked;
    private final Collection<? extends GrantedAuthority> authorities;

    private UserDetailsImpl(String id, String email, String password, User.Role role,
                            boolean mfaEnabled, boolean active, boolean locked,
                            Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.role = role;
        this.mfaEnabled = mfaEnabled;
        this.active = active;
        this.locked = locked;
        this.authorities = authorities;
    }

    public static UserDetailsImpl build(User user) {
        List<GrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + user.getRole().name())
        );
        return new UserDetailsImpl(
                user.getId(), user.getEmail(), user.getPassword(),
                user.getRole(), user.isMfaEnabled(), user.isActive(),
                user.isLocked(), authorities
        );
    }

    @Override public String getUsername()                 { return email; }
    @Override public boolean isAccountNonExpired()        { return true; }
    @Override public boolean isAccountNonLocked()         { return !locked; }
    @Override public boolean isCredentialsNonExpired()    { return true; }
    @Override public boolean isEnabled()                  { return active; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserDetailsImpl ud)) return false;
        return Objects.equals(id, ud.id);
    }

    @Override public int hashCode() { return Objects.hash(id); }
}
