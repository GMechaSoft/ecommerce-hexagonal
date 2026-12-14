package com.ecommerce.persistence.audit;

import com.ecommerce.domain.audit.AuditRecord;
import com.ecommerce.domain.audit.AuditSearchCriteria;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.audit.AuditTrailReader;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.Session;

/**
 * {@link AuditTrailReader} in two queries per page (ADR 0005): a JPQL projection that filters,
 * sorts and pages the entries with their actor's email, and a native one that unfolds the
 * {@code jsonb} details of that page into rows with {@code jsonb_each_text}, so no JSON parser
 * is needed. Filters are fixed fragments with bound values.
 */
public class JpaAuditTrailReader implements AuditTrailReader {

    private static final String FROM = " FROM AuditEntryEntity a";

    private static final String SELECT = "SELECT a.id, a.occurredAt, a.actorId, u.email, a.action, a.targetType,"
            + " a.targetId" + FROM + " LEFT JOIN UserEntity u ON u.id = a.actorId";

    private static final String DETAILS = """
            SELECT a.id AS id, d.key AS key, d.value AS value
            FROM audit_entry a CROSS JOIN LATERAL jsonb_each_text(a.details) d
            WHERE a.id IN (:ids)""";

    private final EntityManager entityManager;

    public JpaAuditTrailReader(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Page<AuditRecord> search(AuditSearchCriteria criteria, PageRequest pageRequest) {
        var filter = Filter.from(criteria);
        var rows = bind(entityManager.createQuery(SELECT + filter.where + " ORDER BY a.occurredAt DESC, a.id",
                AuditRow.class), filter.parameters)
                .setFirstResult(Math.toIntExact(pageRequest.offset()))
                .setMaxResults(pageRequest.size())
                .getResultList();
        var total = bind(entityManager.createQuery("SELECT count(a)" + FROM + filter.where, Long.class),
                filter.parameters)
                .getSingleResult();
        var details = detailsOf(rows.stream().map(AuditRow::id).toList());
        var records = rows.stream()
                .map(row -> toRecord(row, details.getOrDefault(row.id(), Map.of())))
                .toList();
        return Page.of(records, pageRequest, total);
    }

    private Map<UUID, Map<String, String>> detailsOf(List<UUID> ids) {
        var details = new HashMap<UUID, Map<String, String>>();
        if (ids.isEmpty()) {
            return details;
        }
        entityManager.unwrap(Session.class)
                .createNativeQuery(DETAILS, Tuple.class)
                .setParameterList("ids", ids)
                .getResultList()
                .forEach(row -> details.computeIfAbsent(row.get("id", UUID.class), id -> new LinkedHashMap<>())
                        .put(row.get("key", String.class), row.get("value", String.class)));
        return details;
    }

    private static AuditRecord toRecord(AuditRow row, Map<String, String> details) {
        var actorId = row.actorId();
        var actorEmail = row.actorEmail();
        var targetType = row.targetType();
        var targetId = row.targetId();
        return new AuditRecord(row.id(), row.occurredAt(),
                actorId == null ? null : new UserId(actorId),
                actorEmail == null ? null : new Email(actorEmail),
                row.action(),
                targetType == null || targetId == null ? null : new AuditTarget(targetType, targetId),
                details);
    }

    private static <T> TypedQuery<T> bind(TypedQuery<T> query, Map<String, Object> parameters) {
        parameters.forEach(query::setParameter);
        return query;
    }

    /** The WHERE clause for the filters present, and the values to bind. */
    private record Filter(String where, Map<String, Object> parameters) {

        static Filter from(AuditSearchCriteria criteria) {
            var conditions = new ArrayList<String>();
            var parameters = new LinkedHashMap<String, Object>();
            var actor = criteria.actor();
            if (actor != null) {
                conditions.add("a.actorId = :actor");
                parameters.put("actor", actor.value());
            }
            var action = criteria.action();
            if (action != null) {
                conditions.add("a.action = :action");
                parameters.put("action", action);
            }
            var from = criteria.from();
            if (from != null) {
                conditions.add("a.occurredAt >= :from");
                parameters.put("from", from);
            }
            var to = criteria.to();
            if (to != null) {
                conditions.add("a.occurredAt < :to");
                parameters.put("to", to);
            }
            var where = conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
            return new Filter(where, parameters);
        }
    }
}
