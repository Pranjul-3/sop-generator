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

    /** One user's SOPs. `search` must already be lower-case. */
    @Query("select s from SavedSopEntity s where s.ownerId = :ownerId and " + MATCHES)
    Page<SavedSopEntity> searchOwn(@Param("ownerId") String ownerId, @Param("search") String search, Pageable pageable);

    /** Everyone's SOPs (admins). `search` must already be lower-case. */
    @Query("select s from SavedSopEntity s where " + MATCHES)
    Page<SavedSopEntity> searchAll(@Param("search") String search, Pageable pageable);
}
