package kz.campusride.user;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Data access for {@link User}.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = "faculty")
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "faculty")
    @Query("select u from User u where u.id = :id")
    Optional<User> findWithFacultyById(Long id);

    @EntityGraph(attributePaths = "faculty")
    Page<User> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByRole(Role role);

    Optional<User> findByTelegramLinkCode(String telegramLinkCode);

    Optional<User> findByTelegramChatId(Long telegramChatId);

    @Query("select u.id from User u where u.role = :role and u.enabled = true")
    List<Long> findActiveIdsByRole(@Param("role") Role role);
}
