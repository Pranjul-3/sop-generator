package com.sopgenerator.library;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SopCommentRepository extends JpaRepository<SopCommentEntity, UUID> {

    List<SopCommentEntity> findByThreadIdInOrderByCreatedAt(Collection<UUID> threadIds);
}
