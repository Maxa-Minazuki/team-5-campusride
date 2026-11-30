package kz.campusride.user;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Data access for {@link Faculty}.
 */
public interface FacultyRepository extends JpaRepository<Faculty, Long> {

    List<Faculty> findAllByOrderByNameKkAsc();

    Optional<Faculty> findByCode(String code);
}
