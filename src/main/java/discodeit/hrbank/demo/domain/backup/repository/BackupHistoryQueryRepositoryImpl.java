package discodeit.hrbank.demo.domain.backup.repository;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistorySearchRequestDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class BackupHistoryQueryRepositoryImpl
        implements BackupHistoryQueryRepository {

    private final EntityManager entityManager;

    @Override
    public List<BackupHistory> findBySearchCondition(
            BackupHistorySearchRequestDto request
    ) {
        CriteriaBuilder builder =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<BackupHistory> query =
                builder.createQuery(BackupHistory.class);

        Root<BackupHistory> history =
                query.from(BackupHistory.class);

        List<Predicate> conditions =
                createSearchConditions(builder, history, request);

        if (request.idAfter() != null) {
            conditions.add(
                    createCursorCondition(builder, history, request)
            );
        }

        query.select(history)
                .where(conditions.toArray(Predicate[]::new))
                .orderBy(createSortOrders(builder, history, request));

        // 다음 페이지 존재 여부를 판단하기 위해 한 건을 추가 조회한다.
        return entityManager.createQuery(query)
                .setMaxResults(request.size() + 1)
                .getResultList();
    }

    @Override
    public long countBySearchCondition(
            BackupHistorySearchRequestDto request
    ) {
        CriteriaBuilder builder =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<Long> query =
                builder.createQuery(Long.class);

        Root<BackupHistory> history =
                query.from(BackupHistory.class);

        // 전체 검색 결과 개수를 반환해야 하므로 커서 조건은 제외한다.
        List<Predicate> conditions =
                createSearchConditions(builder, history, request);

        query.select(builder.count(history))
                .where(conditions.toArray(Predicate[]::new));

        return entityManager.createQuery(query)
                .getSingleResult();
    }

    private List<Predicate> createSearchConditions(
            CriteriaBuilder builder,
            Root<BackupHistory> history,
            BackupHistorySearchRequestDto request
    ) {
        List<Predicate> conditions = new ArrayList<>();

        if (request.worker() != null
                && !request.worker().isBlank()) {

            conditions.add(
                    builder.like(
                            history.get("worker"),
                            createContainsPattern(request.worker()),
                            '\\'
                    )
            );
        }

        if (request.status() != null) {
            conditions.add(
                    builder.equal(
                            history.get("status"),
                            request.status()
                    )
            );
        }

        if (request.startedAtFrom() != null) {
            conditions.add(
                    builder.greaterThanOrEqualTo(
                            history.<Instant>get("startedAt"),
                            request.startedAtFrom()
                    )
            );
        }

        if (request.startedAtTo() != null) {
            conditions.add(
                    builder.lessThanOrEqualTo(
                            history.<Instant>get("startedAt"),
                            request.startedAtTo()
                    )
            );
        }

        return conditions;
    }

    // 검색어에 포함된 LIKE 특수문자를 실제 문자로 검색하도록 처리한다.
    private String createContainsPattern(String worker) {
        return "%" + worker
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_") + "%";
    }

    private List<Order> createSortOrders(
            CriteriaBuilder builder,
            Root<BackupHistory> history,
            BackupHistorySearchRequestDto request
    ) {
        List<Order> orders = new ArrayList<>();

        if (request.sortField()
                == BackupHistorySearchRequestDto.SortField.ENDED_AT) {

            orders.add(createNullLastOrder(builder, history));
        }

        Expression<?> sortExpression = switch (request.sortField()) {
            case STARTED_AT -> history.get("startedAt");
            case ENDED_AT -> history.get("endedAt");
            case STATUS -> createStatusSortExpression(builder, history);
        };

        orders.add(
                createSortOrder(
                        builder,
                        sortExpression,
                        request.isAscending()
                )
        );

        // 동일한 정렬 값과 null 값을 구분하기 위해 ID를 보조 정렬 기준으로 사용한다.
        orders.add(
                createSortOrder(
                        builder,
                        history.get("id"),
                        request.isAscending()
                )
        );

        return orders;
    }

    private Order createNullLastOrder(
            CriteriaBuilder builder,
            Root<BackupHistory> history
    ) {
        // null에 1을 부여하고 먼저 오름차순 정렬하여 항상 마지막에 배치한다.
        return builder.asc(
                builder.<Integer>selectCase()
                        .when(builder.isNull(history.get("endedAt")), 1)
                        .otherwise(0)
        );
    }

    private Order createSortOrder(
            CriteriaBuilder builder,
            Expression<?> expression,
            boolean isAscending
    ) {
        return isAscending
                ? builder.asc(expression)
                : builder.desc(expression);
    }

    private Predicate createCursorCondition(
            CriteriaBuilder builder,
            Root<BackupHistory> history,
            BackupHistorySearchRequestDto request
    ) {
        Predicate idCondition = createAfterCondition(
                builder,
                history.<Long>get("id"),
                request.idAfter(),
                request.isAscending()
        );

        return switch (request.sortField()) {
            case STARTED_AT -> createCursorConditionWithId(
                    builder,
                    history.<Instant>get("startedAt"),
                    Instant.parse(request.cursor()),
                    idCondition,
                    request.isAscending()
            );

            case ENDED_AT -> createEndedAtCursorCondition(
                    builder,
                    history,
                    request,
                    idCondition
            );

            case STATUS -> createCursorConditionWithId(
                    builder,
                    createStatusSortExpression(builder, history),
                    getStatusSortRank(
                            BackupHistoryStatus.valueOf(request.cursor())
                    ),
                    idCondition,
                    request.isAscending()
            );
        };
    }

    private Predicate createEndedAtCursorCondition(
            CriteriaBuilder builder,
            Root<BackupHistory> history,
            BackupHistorySearchRequestDto request,
            Predicate idCondition
    ) {
        Path<Instant> endedAt = history.get("endedAt");

        // 커서가 null 구간에 진입한 경우에는 ID를 기준으로만 다음 데이터를 조회한다.
        if (BackupHistorySearchRequestDto.NULL_CURSOR
                .equals(request.cursor())) {

            return builder.and(
                    builder.isNull(endedAt),
                    idCondition
            );
        }

        // 종료 시간이 존재하는 구간 이후에는 null 데이터도 포함해야 한다.
        return builder.or(
                builder.isNull(endedAt),
                createCursorConditionWithId(
                        builder,
                        endedAt,
                        Instant.parse(request.cursor()),
                        idCondition,
                        request.isAscending()
                )
        );
    }

    private <T extends Comparable<? super T>>
    Predicate createCursorConditionWithId(
            CriteriaBuilder builder,
            Expression<T> expression,
            T cursorValue,
            Predicate idCondition,
            boolean isAscending
    ) {
        // 정렬 값이 같은 데이터가 페이지 사이에서 누락되지 않도록 ID 조건을 결합한다.
        return builder.or(
                createAfterCondition(
                        builder,
                        expression,
                        cursorValue,
                        isAscending
                ),
                builder.and(
                        builder.equal(expression, cursorValue),
                        idCondition
                )
        );
    }

    private <T extends Comparable<? super T>>
    Predicate createAfterCondition(
            CriteriaBuilder builder,
            Expression<T> expression,
            T cursorValue,
            boolean isAscending
    ) {
        return isAscending
                ? builder.greaterThan(expression, cursorValue)
                : builder.lessThan(expression, cursorValue);
    }

    private Expression<Integer> createStatusSortExpression(
            CriteriaBuilder builder,
            Root<BackupHistory> history
    ) {
        CriteriaBuilder.SimpleCase<BackupHistoryStatus, Integer>
                statusOrder = builder.selectCase(
                history.<BackupHistoryStatus>get("status")
        );

        for (BackupHistoryStatus status : BackupHistoryStatus.values()) {
            statusOrder.when(status, getStatusSortRank(status));
        }

        return statusOrder.otherwise(
                BackupHistoryStatus.values().length
        );
    }

    // Enum 선언 순서에 의존하지 않고 상태 정렬과 커서 비교에 동일한 기준을 적용한다.
    private int getStatusSortRank(BackupHistoryStatus status) {
        return switch (status) {
            case COMPLETED -> 0;
            case FAILED -> 1;
            case IN_PROGRESS -> 2;
            case SKIPPED -> 3;
        };
    }
}