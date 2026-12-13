package discodeit.hrbank.demo.domain.employee.repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeSearchRequestDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class EmployeeQueryRepositoryImpl implements EmployeeQueryRepository {

    private final EntityManager entityManager;

    @Override
    public long countEmployees(EmployeeStatus status, LocalDate fromDate, LocalDate toDate) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> query = builder.createQuery(Long.class);
        Root<Employee> employee = query.from(Employee.class);
        List<Predicate> conditions = createStatusAndHireDateConditions(
                builder, employee, status, fromDate, toDate);

        query.select(builder.count(employee))
                .where(conditions.toArray(Predicate[]::new));
        return entityManager.createQuery(query).getSingleResult();
    }

    @Override
    public List<Employee> findBySearchCondition(EmployeeSearchRequestDto request) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Employee> query = builder.createQuery(Employee.class);
        Root<Employee> employee = query.from(Employee.class);
        // N + 1 방지 (응답에 부서명이 필요하기 때문에)
        employee.fetch("department");
        List<Predicate> conditions = createSearchConditions(builder, employee, request);

        if (request.idAfter() != null) {
            conditions.add(
                    createCursorCondition(builder, employee, request)
            );
        }

        query.select(employee)
                .where(conditions.toArray(Predicate[]::new))
                .orderBy(createSortOrders(builder, employee, request));

        return entityManager.createQuery(query)
                .setMaxResults(request.size() + 1)
                .getResultList();
    }

    @Override
    public long countBySearchCondition(EmployeeSearchRequestDto request) {
        CriteriaBuilder builder =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<Long> query =
                builder.createQuery(Long.class);

        Root<Employee> employee = query.from(Employee.class);

        // 전체 검색 결과 개수를 반환해야 하므로 커서 조건은 제외한다.
        List<Predicate> conditions =
                createSearchConditions(builder, employee, request);

        query.select(builder.count(employee))
                .where(conditions.toArray(Predicate[]::new));

        return entityManager.createQuery(query)
                .getSingleResult();
    }

    private List<Predicate> createSearchConditions(
            CriteriaBuilder builder,
            Root<Employee> employee,
            EmployeeSearchRequestDto request
    ) {
        List<Predicate> conditions = createStatusAndHireDateConditions(
                builder, employee, request.status(), request.hireDateFrom(), request.hireDateTo());

        // 이름 또는 이메일 부분 일치: (name LIKE '%값%' OR email LIKE '%값%')
        if (request.nameOrEmail() != null && !request.nameOrEmail().isBlank()) {
            String pattern = createContainsPattern(request.nameOrEmail());

            conditions.add(
                    builder.or(
                            builder.like(employee.get("name"), pattern, '\\'),
                            builder.like(employee.get("email"), pattern, '\\')
                    )
            );
        }

        if (request.employeeNumber() != null && !request.employeeNumber().isBlank()) {
            String pattern = createContainsPattern(request.employeeNumber());
            conditions.add(
                    builder.like(employee.get("employeeNumber"), pattern, '\\')
            );
        }

        if (request.departmentName() != null && !request.departmentName().isBlank()) {
            String pattern = createContainsPattern(request.departmentName());

            conditions.add(
                    builder.like(employee.get("department").get("name"), pattern, '\\')
            );
        }

        if (request.position() != null && !request.position().isBlank()) {
            String pattern = createContainsPattern(request.position());
            conditions.add(
                    builder.like(employee.get("position"), pattern, '\\')
            );
        }

        return conditions;
    }

    private List<Predicate> createStatusAndHireDateConditions(
            CriteriaBuilder builder, Root<Employee> employee,
            EmployeeStatus status, LocalDate fromDate, LocalDate toDate
    ) {
        List<Predicate> conditions = new ArrayList<>();
        if (status != null) {
            conditions.add(builder.equal(employee.get("status"), status));
        }
        if (fromDate != null) {
            conditions.add(builder.greaterThanOrEqualTo(employee.<LocalDate>get("hireDate"), fromDate));
        }
        if (toDate != null) {
            conditions.add(builder.lessThanOrEqualTo(employee.<LocalDate>get("hireDate"), toDate));
        }

        return conditions;
    }

    // 검색어에 포함된 LIKE 특수문자를 실제 문자로 검색하도록 처리한다.
    private String createContainsPattern(String keyword) {
        return "%" + keyword
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_") + "%";
    }

    private Predicate createCursorCondition(
            CriteriaBuilder builder,
            Root<Employee> employee,
            EmployeeSearchRequestDto request
    ) {
        Predicate idCondition = createAfterCondition(
                builder,
                employee.<Long>get("id"),
                request.idAfter(),
                request.isAscending()
        );

        return switch (request.sortField()) {
            case NAME -> createCursorConditionWithId(
                    builder,
                    employee.<String>get("name"),
                    request.cursor(),
                    idCondition,
                    request.isAscending()
            );

            case EMPLOYEE_NUMBER -> createCursorConditionWithId(
                    builder,
                    employee.<String>get("employeeNumber"),
                    request.cursor(),
                    idCondition,
                    request.isAscending()
            );

            case HIRE_DATE -> createCursorConditionWithId(
                    builder,
                    employee.get("hireDate"),
                    LocalDate.parse(request.cursor()),
                    idCondition,
                    request.isAscending()
            );
        };
    }

    private List<Order> createSortOrders(
            CriteriaBuilder builder,
            Root<Employee> employee,
            EmployeeSearchRequestDto request
    ) {
        List<Order> orders = new ArrayList<>();

        Expression<?> sortExpression = switch (request.sortField()) {
            case NAME -> employee.get("name");
            case EMPLOYEE_NUMBER -> employee.get("employeeNumber");
            case HIRE_DATE -> employee.get("hireDate");
        };

        orders.add(
                createSortOrder(
                        builder,
                        sortExpression,
                        request.isAscending()
                )
        );

        // 정렬 값이 같은 직원이 페이지 사이에서 누락·중복되지 않도록 ID를 보조 정렬 기준으로 사용한다.
        orders.add(
                createSortOrder(
                        builder,
                        employee.get("id"),
                        request.isAscending()
                )
        );

        return orders;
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

}
