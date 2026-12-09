package com.election.system.service;

import com.election.system.dto.AdminDtos.AuditLogDto;
import com.election.system.entity.AuditLog;
import com.election.system.entity.User;
import com.election.system.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(User actor, String action, String entityType, String entityId, String details) {
        AuditLog entry = new AuditLog();
        if (actor != null) {
            entry.setActorUser(actor);
            entry.setActorEmail(actor.getEmail());
            String roles = actor.getRoles().stream()
                    .map(r -> r.getName().name())
                    .collect(Collectors.joining(","));
            entry.setActorRole(roles);
        } else {
            entry.setActorEmail("SYSTEM");
            entry.setActorRole("SYSTEM");
        }
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        entry.setIpAddress(resolveClientIp());
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditLogDto> getRecentActivities() {
        return auditLogRepository.findTop15ByOrderByCreatedAtDesc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<AuditLogDto> searchLogs(String action, String search, Pageable pageable) {
        return auditLogRepository.searchLogs(action, search, pageable).map(this::toDto);
    }

    public AuditLogDto toDto(AuditLog log) {
        return new AuditLogDto(
                log.getId(),
                log.getActorEmail(),
                log.getActorRole(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getDetails(),
                log.getIpAddress(),
                log.getCreatedAt()
        );
    }

    private String resolveClientIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        }
        return "internal";
    }
}
