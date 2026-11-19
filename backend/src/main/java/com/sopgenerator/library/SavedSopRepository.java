package com.sopgenerator.library;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Search matches name, number, client or owner email, case-insensitive; a blank search matches all. */
public interface SavedSopRepository extends JpaRepository<SavedSopEntity, UUID> {

    String MATCHES = """
            (:search = ''
             or lower(s.sopName) like concat('%', :search, '%')
             or lower(s.sopNumber) like concat('%', :search, '%')
             or lower(s.clientName) like concat('%', :search, '%')
             or lower(s.ownerEmail) like concat('%', :search, '%'))
            """;

    /**
     * Other people's SOPs the viewer may see (see Visibility):
     * authors' public SOPs to everyone, authors' private SOPs to admins, admins' public SOPs to admins.
     */
    String SHARED_WITH_VIEWER = """
            s.ownerId <> :viewerId
            and ((s.ownerAdmin = false and (s.visibility = com.sopgenerator.library.Visibility.PUBLIC or :viewerAdmin = true))
                 or (s.ownerAdmin = true and s.visibility = com.sopgenerator.library.Visibility.PUBLIC and :viewerAdmin = true))
            """;

    /** The viewer's own SOPs (public and private). `search` must already be lower-case. */
    @Query("select s from SavedSopEntity s where s.ownerId = :ownerId and " + MATCHES)
    Page<SavedSopEntity> searchOwn(@Param("ownerId") String ownerId, @Param("search") String search, Pageable pageable);

    /** Other people's SOPs shared with the viewer (never the viewer's own). `search` must be lower-case. */
    @Query("select s from SavedSopEntity s where " + SHARED_WITH_VIEWER + " and " + MATCHES)
    Page<SavedSopEntity> searchShared(@Param("viewerId") String viewerId, @Param("viewerAdmin") boolean viewerAdmin,
                                      @Param("search") String search, Pageable pageable);
}
