package dev.midnightcoder.dashboard.identity.internal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * @author Glabay | Glabay-Studios
 * @project Midnight-Coder
 * @social Discord: Glabay
 * @since 2025-12-24
 */
@Repository
interface UserRepository extends JpaRepository<MidnightUser, String> {

    boolean existsByEmail(@Param("email") String email);

    boolean existsByNicknameIgnoreCase(@Param("nickname") String nickname);

    Optional<MidnightUser> findByEmail(@Param("email") String email);

    Optional<MidnightUser> findByNicknameIgnoreCase(@Param("nickname") String nickname);

    Optional<MidnightUser> findByDiscordId(String discordId);

    boolean existsByDiscordId(String discordId);

    List<MidnightUser> findByNicknameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            @Param("nickname") String nickname, @Param("email") String email);

}
