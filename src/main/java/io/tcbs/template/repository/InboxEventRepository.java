package io.tcbs.template.repository;

import io.tcbs.template.enums.InboxStatus;
import io.tcbs.template.model.InboxEvent;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface InboxEventRepository extends JpaRepository<InboxEvent, Long> {
    boolean existsByKey(String key);

    @Modifying
    @Transactional
    @Query(
        """
        UPDATE InboxEvent e
        SET e.status = :status
        WHERE e.code = :code
        """
    )
    int markStatus(@Param("code") String code, @Param("status") InboxStatus status);

    @Modifying
    @Transactional
    @Query(
        """
        UPDATE InboxEvent e
        SET e.status = :status, e.processedAt = :processedAt
        WHERE e.code = :code
        """
    )
    int markStatus(@Param("code") String code, @Param("status") InboxStatus status, @Param("processedAt") Instant processedAt);
}
