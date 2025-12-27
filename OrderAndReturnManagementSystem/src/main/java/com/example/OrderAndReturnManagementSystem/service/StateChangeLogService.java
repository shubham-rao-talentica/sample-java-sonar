package com.example.OrderAndReturnManagementSystem.service;

import com.example.OrderAndReturnManagementSystem.model.StateChangeLog;
import com.example.OrderAndReturnManagementSystem.repository.StateChangeLogRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Service responsible for recording state change audit logs for Orders and Returns.
 * Each change stores the entity type (ORDER or RETURN), entity id, from/to states, who changed it and a timestamp.
 */
@Service
public class StateChangeLogService {

    private final StateChangeLogRepository repository;

    public StateChangeLogService(StateChangeLogRepository repository) {
        this.repository = repository;
    }

    /**
     * Record a state change event.
     *
     * @param entityType e.g. "ORDER" or "RETURN"
     * @param entityId id of the entity
     * @param fromState previous state (may be empty)
     * @param toState new state
     * @param changedBy who performed the change (user id or system)
     * @param note optional note
     * @return saved StateChangeLog entity
     */
    public StateChangeLog record(String entityType, Long entityId, String fromState, String toState, String changedBy, String note) {
        StateChangeLog log = new StateChangeLog();
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setFromState(fromState);
        log.setToState(toState);
        log.setChangedBy(changedBy);
        log.setNote(note);
        log.setTimestamp(Instant.now());
        return repository.save(log);
    }
}
