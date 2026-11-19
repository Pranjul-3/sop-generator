package com.sopgenerator.library;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SopThreadRepository extends JpaRepository<SopThreadEntity, UUID> {

    List<SopThreadEntity> findBySopIdOrderByCreatedAt(UUID sopId);

    /** Per SOP: [sopId, threads, open threads, open threads waiting for the owner], for one list page. */
    @Query("""
            select t.sopId, count(t),
                   sum(case when t.resolved = false then 1 else 0 end),
                   sum(case when t.resolved = false and t.awaitingOwner = true then 1 else 0 end)
            from SopThreadEntity t where t.sopId in :sopIds group by t.sopId
            """)
    List<Object[]> countsBySop(@Param("sopIds") Collection<UUID> sopIds);

    /** Open threads where the owner still has to reply. */
    long countBySopIdAndResolvedFalseAndAwaitingOwnerTrue(UUID sopId);
}
