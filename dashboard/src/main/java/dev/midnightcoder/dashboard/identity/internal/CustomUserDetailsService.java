package dev.midnightcoder.dashboard.identity.internal;

import dev.midnightcoder.dashboard.common.error.services.ResourceNotFoundException;
import dev.midnightcoder.dashboard.common.error.services.UnauthorizedOperationException;
import dev.midnightcoder.dashboard.identity.ICustomUserDetailsService;
import dev.midnightcoder.dashboard.identity.IUserRoleService;
import dev.midnightcoder.dashboard.identity.dto.ActivityStatus;
import dev.midnightcoder.dashboard.identity.dto.LoginRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Role;
import org.jspecify.annotations.NullMarked;
import org.springframework.cache.annotation.CachePut;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2026-03-23
 */
@Slf4j
@Service
@NullMarked
@RequiredArgsConstructor
class CustomUserDetailsService implements ICustomUserDetailsService {
    private final UserRepository userRepository;
    private final IUserRoleService roleService;
    private final PasswordEncoder passwordEncoder;
    private final JDA jda;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        MidnightUser user;
        if (username.contains("@")) {
            user = userRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        } else {
            user = userRepository.findByNicknameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        }
        return userToUserDetails(user);
    }

    @Override
    public UserDetails loadAuthenticatedUser(LoginRequest request) {
        return userRepository.findByNicknameIgnoreCase(request.username())
            .or(() -> userRepository.findByEmail(request.username()))
            .filter(user -> matchesPassword(user, request.password()))
            .map(this::userToUserDetails)
            .orElseThrow(() -> new UnauthorizedOperationException("Login"));
    }

    @Override
    public UserDetails loadAuthenticatedUser(OAuth2User oauthUser) {
        var attributes = oauthUser.getAttributes();
        var discordId = (String) attributes.get("id");
        return userRepository.findByDiscordId(discordId)
            .map(this::userToUserDetails)
            .orElseThrow(() -> new UnauthorizedOperationException("Login"));
    }

    private boolean matchesPassword(MidnightUser user, String rawPassword) {
        return passwordEncoder.matches(rawPassword, user.getPasswordHash());
    }

    private User userToUserDetails(MidnightUser user) {
        boolean enabled = user.getStatus() != ActivityStatus.INACTIVE;
        boolean accountNonLocked = user.getStatus() != ActivityStatus.SUSPENDED;

        return new User(user.getEmail(), user.getPasswordHash(), enabled, true, true,
                accountNonLocked, getAuthorities(user));
    }

    private List<SimpleGrantedAuthority> getAuthorities(MidnightUser user) {
        var cachedRoles = roleService.getRolesForEmail(user.getEmail());
        var authorities = new ArrayList<>(cachedRoles.stream().map(this::getAuthority).toList());

        if (authorities.isEmpty())
            authorities.add(new SimpleGrantedAuthority("ROLE_USER"));

        if (userHasRole(Long.parseLong(user.getDiscordId()), "Admin"))
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));

        if (userHasRole(Long.parseLong(user.getDiscordId()), "Moderator"))
            authorities.add(new SimpleGrantedAuthority("ROLE_MODERATOR"));

        return authorities;
    }

    private SimpleGrantedAuthority getAuthority(String role) {
        return new SimpleGrantedAuthority(role.startsWith("ROLE_") ? role : "ROLE_" + role);
    }

    private boolean userHasRole(long userId, String roleName) {
        try {
            return getRolesForUser(userId).stream()
                .anyMatch(role -> role.getName().equals(roleName));
        } catch (ResourceNotFoundException e) {
            log.warn("User has no roles: {}", userId);
            return false;
        }
    }

    @CachePut(value = "roles", key = "#userId")
    public List<Role> getRolesForUser(long userId) throws ResourceNotFoundException {
        final String GUILD_NAME = "Together Java";
        var guildList = jda.getGuildsByName(GUILD_NAME, true);
        var tjGuildId = -1L;

        if (guildList.isEmpty())
            throw new ResourceNotFoundException("Guild not found: ", GUILD_NAME);

        tjGuildId = guildList.getFirst().getIdLong();

        if (tjGuildId < 0)
            throw new ResourceNotFoundException("Guild not found: ", GUILD_NAME);

        var guild = jda.getGuildById(tjGuildId);
        if (guild == null)
            throw new ResourceNotFoundException("Guild not found: ", tjGuildId);

        var member = guild.retrieveMemberById(userId).complete();
        return member.getRoles();
    }
}
