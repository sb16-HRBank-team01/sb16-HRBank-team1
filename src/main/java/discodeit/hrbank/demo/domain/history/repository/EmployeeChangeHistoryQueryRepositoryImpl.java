package discodeit.hrbank.demo.domain.history.repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import discodeit.hrbank.demo.domain.history.dto.ChangeLogSearchRequestDto;
import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmployeeChangeHistoryQueryRepositoryImpl implements EmployeeChangeHistoryQueryRepository {

    private final EntityManager entityManager;

    @Override
    public List<EmployeeChangeHistory> findBySearchCondition(ChangeLogSearchRequestDto request) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<EmployeeChangeHistory> query = builder.createQuery(EmployeeChangeHistory.class);
        Root<EmployeeChangeHistory> history = query.from(EmployeeChangeHistory.class);

        List<Predicate> conditions = createSearchConditions(builder, history, request);

        if (request.idAfter() != null) {
            conditions.add(createCursorCondition(builder, history, request));
        }

        query.select(history)
                .where(conditions.toArray(Predicate[]::new))
                .orderBy(createSortOrders(builder, history, request));

        // 다음 페이지 존재 여부 판단을 위해 size + 1건 조회
        return entityManager.createQuery(query)
                .setMaxResults(request.size() + 1)
                .getResultList();
    }

    @Override
    public long countBySearchCondition(ChangeLogSearchRequestDto request) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> query = builder.createQuery(Long.class);
        Root<EmployeeChangeHistory> history = query.from(EmployeeChangeHistory.class);

        List<Predicate> conditions = createSearchConditions(builder, history, request);

        query.select(builder.count(history))
                .where(conditions.toArray(Predicate[]::new));

        return entityManager.createQuery(query).getSingleResult();
    }

    private List<Predicate> createSearchConditions(
            CriteriaBuilder builder,
            Root<EmployeeChangeHistory> history,
            ChangeLogSearchRequestDto request
    ) {
        List<Predicate> conditions = new ArrayList<>();

        if (request.employeeNumber() != null && !request.employeeNumber().isBlank()) {
            conditions.add(builder.like(
                    history.get("employeeNumber"),
                    createContainsPattern(request.employeeNumber()),
                    '\\'
            ));
        }

        if (request.type() != null) {
            conditions.add(builder.equal(history.get("type"), request.type()));
        }

        if (request.memo() != null && !request.memo().isBlank()) {
            conditions.add(builder.like(
                    history.get("memo"),
                    createContainsPattern(request.memo()),
                    '\\'
            ));
        }

        if (request.ipAddress() != null && !request.ipAddress().isBlank()) {
            conditions.add(builder.like(
                    history.get("ipAddress"),
                    createContainsPattern(request.ipAddress()),
                    '\\'
            ));
        }

        if (request.atFrom() != null) {
            conditions.add(builder.greaterThanOrEqualTo(
                    history.get("createdAt"),
                    request.atFrom()
            ));
        }

        if (request.atTo() != null) {
            conditions.add(builder.lessThanOrEqualTo(
                    history.get("createdAt"),
                    request.atTo()
            ));
        }

        return conditions;
    }

    private String createContainsPattern(String keyword) {
        return "%" + keyword
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_") + "%";
    }

    private List<Order> createSortOrders(
            CriteriaBuilder builder,
            Root<EmployeeChangeHistory> history,
            ChangeLogSearchRequestDto request
    ) {
        Expression<?> sortExpression = switch (request.sortField()) {
            case AT -> history.get("createdAt");
            case IP_ADDRESS -> history.get("ipAddress");
        };

        return List.of(
                createSortOrder(builder, sortExpression, request.isAscending()),
                createSortOrder(builder, history.get("id"), request.isAscending())
        );
    }

    private Order createSortOrder(CriteriaBuilder builder, Expression<?> expression, boolean isAscending) {
        return isAscending ? builder.asc(expression) : builder.desc(expression);
    }

    private Predicate createCursorCondition(
            CriteriaBuilder builder,
            Root<EmployeeChangeHistory> history,
            ChangeLogSearchRequestDto request
    ) {
        Predicate idCondition = createAfterCondition(
                builder,
                history.get("id"),
                request.idAfter(),
                request.isAscending()
        );

        return switch (request.sortField()) {
            case AT -> createCursorConditionWithId(
                    builder,
                    history.get("createdAt"),
                    Instant.parse(request.cursor()),
                    idCondition,
                    request.isAscending()
            );
            case IP_ADDRESS -> createCursorConditionWithId(
                    builder,
                    history.get("ipAddress"),
                    request.cursor(),
                    idCondition,
                    request.isAscending()
            );
        };
    }

    private <T extends Comparable<? super T>> Predicate createCursorConditionWithId(
            CriteriaBuilder builder,
            Expression<T> expression,
            T cursorValue,
            Predicate idCondition,
            boolean isAscending
    ) {
        return builder.or(
                createAfterCondition(builder, expression, cursorValue, isAscending),
                builder.and(builder.equal(expression, cursorValue), idCondition)
        );
    }

    private <T extends Comparable<? super T>> Predicate createAfterCondition(
            CriteriaBuilder builder,
            Expression<T> expression,
            T cursorValue,
            boolean isAscending
    ) {
        return isAscending
                ? builder.greaterThan(expression, cursorValue)
                : builder.lessThan(expression, cursorValue);
    }
}
