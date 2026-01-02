package org.tricol.supplierchain.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.tricol.supplierchain.entity.AuditLog;
import org.tricol.supplierchain.repository.AuditLogRepository;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public void log(String action, Long userId, String details) {
        AuditLog log = AuditLog.builder()
                .action(action)
                .userId(userId)
                .details(details)
                .build();
        auditLogRepository.save(log);
    }

    public void log(String action, Long userId, String details, String ipAddress) {
        AuditLog log = AuditLog.builder()
                .action(action)
                .userId(userId)
                .details(details)
                .ipAddress(ipAddress)
                .build();
        auditLogRepository.save(log);
    }
}
