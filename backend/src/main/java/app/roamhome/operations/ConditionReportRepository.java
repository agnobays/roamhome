package app.roamhome.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConditionReportRepository extends JpaRepository<ConditionReport, UUID> {
    List<ConditionReport> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);
}
