package com.sopgenerator.users;

import java.util.Optional;

/** Stores the one approver. A second registration fails with APPROVER_EXISTS, also under concurrent requests. */
public interface ApproverRegistry {

    Optional<Approver> current();

    void register(Approver approver);

    /** Does nothing when the user is not the approver. */
    void remove(String userId);
}
