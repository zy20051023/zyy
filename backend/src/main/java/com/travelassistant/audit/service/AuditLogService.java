package com.travelassistant.audit.service;

import com.travelassistant.audit.model.AuditLog;
import com.travelassistant.audit.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class AuditLogService {
    private final AuditLogRepository repository;

    public AuditLogService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public AuditLog record(String action, String targetType, Object targetId, String details) {
        AuditLog log = new AuditLog();
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId == null ? "" : String.valueOf(targetId));
        log.setOperatorRole("admin");
        log.setDetails(details == null ? "" : details);
        return repository.save(log);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> search(String keyword, String action, String targetType, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return repository.findAll(buildSpec(keyword, action, targetType), pageable);
    }

    private Specification<AuditLog> buildSpec(String keyword, String action, String targetType) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(action)) {
                predicates.add(criteriaBuilder.equal(root.get("action"), action.trim()));
            }
            if (StringUtils.hasText(targetType)) {
                predicates.add(criteriaBuilder.equal(root.get("targetType"), targetType.trim()));
            }
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("action")), like),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("targetType")), like),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("targetId")), like),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("operatorRole")), like),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("details")), like)
                ));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
