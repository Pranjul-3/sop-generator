package com.sopgenerator.library;

import java.util.Collection;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Saved SOPs. The list queries follow {@link SopAccess}. Search matches name, number, client or
 * owner email, case-insensitive (`search` must already be lower-case); a blank search matches all.
 * `statuses` filters by workflow status (pass every status for no filter).
 */
public interface SavedSopRepository extends JpaRepository<SavedSopEntity, UUID> {

    String MATCHES = """
            (:search = ''
             or lower(s.sopName) like concat('%', :search, '%')
             or lower(s.sopNumber) like concat('%', :search, '%')
             or lower(s.clientName) like concat('%', :search, '%')
             or lower(s.ownerEmail) like concat('%', :search, '%'))
            """;

    /** The viewer's own SOPs. */
    @Query("select s from SavedSopEntity s where s.ownerId = :ownerId and s.status in :statuses and " + MATCHES)
    Page<SavedSopEntity> searchOwn(@Param("ownerId") String ownerId, @Param("statuses") Collection<SopStatus> statuses,
                                   @Param("search") String search, Pageable pageable);

    /** Other people's approved, public SOPs (an admin's only for admins). Never the viewer's own. */
    @Query("""
            select s from SavedSopEntity s
            where s.ownerId <> :viewerId
              and s.status = com.sopgenerator.library.SopStatus.APPROVED
              and s.visibility = com.sopgenerator.library.Visibility.PUBLIC
              and (s.ownerAdmin = false or :viewerAdmin = true)
              and """ + MATCHES)
    Page<SavedSopEntity> searchShared(@Param("viewerId") String viewerId, @Param("viewerAdmin") boolean viewerAdmin,
                                      @Param("search") String search, Pageable pageable);

    /** Everything the approver may see: submitted, rejected and approved SOPs of all owners. */
    @Query("select s from SavedSopEntity s where s.status in :statuses and " + MATCHES)
    Page<SavedSopEntity> searchForApprover(@Param("statuses") Collection<SopStatus> statuses,
                                           @Param("search") String search, Pageable pageable);

    boolean existsByOwnerIdAndNameKey(String ownerId, String nameKey);

    boolean existsByOwnerIdAndNameKeyAndIdNot(String ownerId, String nameKey, UUID id);
}
