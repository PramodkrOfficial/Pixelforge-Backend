package com.pixelforge.nexus.service;

import com.pixelforge.nexus.model.AuditLog;
import com.pixelforge.nexus.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repo;

    @Async
    public void log(String userId, String userEmail, String action,
                    String resource, String resourceId, String details) {
        repo.save(new AuditLog(userId, userEmail, action, resource, resourceId, details));
    }

    public Page<AuditLog> getRecent(int page, int size) {
        return repo.findAllByOrderByTimestampDesc(PageRequest.of(page, size));
    }

    public List<AuditLog> getByUser(String userId) {
        return repo.findByUserIdOrderByTimestampDesc(userId);
    }
}
