package com.example.auth.services.custom;

import com.example.auth.entity.User;
import com.example.auth.enums.Role;
import com.example.auth.enums.SubscriptionPlan;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class CustomUserDetails implements UserDetails {

    private final User user;

    public CustomUserDetails(User user) {
        this.user = user;
    }


    public UUID getId()                          { return user.getId(); }
    public String getEmail()                     { return user.getEmail(); }
    public Role getRole()                        { return user.getRole(); }
    public Boolean getActive()                   { return user.getActive(); }
    public SubscriptionPlan getSubscriptionPlan(){ return user.getSubscriptionPlan(); }
    public LocalDateTime getCreatedAt()          { return user.getCreatedAt(); }
    public User getUser()                        { return user; }


    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(() -> "ROLE_" + user.getRole().name());
    }

    @Override public String getPassword()              { return user.getPassword(); }
    @Override public String getUsername()              { return user.getEmail(); }
    @Override public boolean isAccountNonExpired()     { return true; }
    @Override public boolean isAccountNonLocked()      { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled()               { return Boolean.TRUE.equals(user.getActive()); }
}
