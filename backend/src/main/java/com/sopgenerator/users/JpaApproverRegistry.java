package com.sopgenerator.users;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import java.time.Instant;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/** {@link ApproverRegistry} in PostgreSQL. */
@Component
class JpaApproverRegistry implements ApproverRegistry {

    private final ApproverRepository repository;

    JpaApproverRegistry(ApproverRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Approver> current() {
        return repository.findAll().stream().findFirst().map(ApproverEntity::toApprover);
    }

    @Override
    public void register(Approver approver) {
        try {
            repository.saveAndFlush(new ApproverEntity(approver, Instant.now()));
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ErrorCode.APPROVER_EXISTS, "Second approver refused: " + approver.email(), ex);
        }
    }

    @Override
    public void remove(String userId) {
        repository.deleteById(userId);
    }
}
