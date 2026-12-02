package kz.campusride.complaint;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Data access for {@link Complaint}.
 */
public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    boolean existsByTripIdAndReporterIdAndReportedId(Long tripId, Long reporterId, Long reportedId);

    @EntityGraph(attributePaths = {"reporter", "reported", "trip"})
    Page<Complaint> findByStatusOrderByCreatedAtDesc(ComplaintStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"reporter", "reported", "trip"})
    Optional<Complaint> findWithPeopleById(Long id);

    long countByStatus(ComplaintStatus status);

    long countByReportedId(Long reportedId);
}
