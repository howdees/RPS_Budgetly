package ru.budgetly.budget;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import ru.budgetly.user.AppUser;

@Service
public class TransactionQueryService {

    private static final int DEFAULT_SIZE = 10;
    private static final int MAX_SIZE = 50;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<MoneyTransaction> findByOwnerAndCategoryNameCriteria(AppUser owner, String categoryName) {
        return search(
                owner,
                null,
                null,
                categoryName,
                null,
                null,
                null,
                TransactionSort.DATE_DESC,
                0,
                Integer.MAX_VALUE
        ).content();
    }

    @Transactional(readOnly = true)
    public TransactionPage search(AppUser owner,
                                  String q,
                                  String tag,
                                  String category,
                                  String type,
                                  LocalDate from,
                                  LocalDate to,
                                  TransactionSort sort,
                                  int page,
                                  int size) {
        TransactionSort safeSort = sort == null ? TransactionSort.DATE_DESC : sort;
        int safeSize = size <= 0 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        int safePage = Math.max(page, 0);

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<MoneyTransaction> countRoot = countQuery.from(MoneyTransaction.class);
        countQuery.select(cb.count(countRoot.get("id")))
                .where(buildPredicates(cb, countQuery, countRoot, owner, q, tag, category, type, from, to)
                        .toArray(Predicate[]::new));
        long total = entityManager.createQuery(countQuery).getSingleResult();
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);
        if (totalPages > 0 && safePage >= totalPages) {
            safePage = totalPages - 1;
        }

        if (total == 0) {
            return emptyPage(safePage, safeSize, safeSort, q, tag, category, type, from, to);
        }

        CriteriaQuery<Long> idQuery = cb.createQuery(Long.class);
        Root<MoneyTransaction> idRoot = idQuery.from(MoneyTransaction.class);
        idQuery.select(idRoot.get("id"))
                .where(buildPredicates(cb, idQuery, idRoot, owner, q, tag, category, type, from, to)
                        .toArray(Predicate[]::new))
                .orderBy(buildOrders(cb, idRoot, safeSort));
        TypedQuery<Long> typedIdQuery = entityManager.createQuery(idQuery);
        if (safeSize != Integer.MAX_VALUE) {
            typedIdQuery.setFirstResult(safePage * safeSize);
            typedIdQuery.setMaxResults(safeSize);
        }
        List<Long> ids = typedIdQuery.getResultList();
        if (ids.isEmpty()) {
            return new TransactionPage(
                    List.of(), safePage, safeSize, total, totalPages, safeSort,
                    blankToNull(q), blankToNull(tag), blankToNull(category), blankToNull(type), from, to
            );
        }

        CriteriaQuery<MoneyTransaction> dataQuery = cb.createQuery(MoneyTransaction.class);
        Root<MoneyTransaction> dataRoot = dataQuery.from(MoneyTransaction.class);
        dataRoot.fetch("category", JoinType.INNER);
        dataRoot.fetch("tags", JoinType.LEFT);
        dataQuery.select(dataRoot).distinct(true)
                .where(dataRoot.get("id").in(ids));
        List<MoneyTransaction> fetched = entityManager.createQuery(dataQuery).getResultList();

        Map<Long, MoneyTransaction> byId = new HashMap<>();
        for (MoneyTransaction tx : fetched) {
            byId.put(tx.getId(), tx);
        }
        List<MoneyTransaction> ordered = new ArrayList<>(ids.size());
        for (Long id : ids) {
            MoneyTransaction tx = byId.get(id);
            if (tx != null) {
                ordered.add(tx);
            }
        }

        return new TransactionPage(
                ordered,
                safePage,
                safeSize,
                total,
                totalPages,
                safeSort,
                blankToNull(q),
                blankToNull(tag),
                blankToNull(category),
                blankToNull(type),
                from,
                to
        );
    }

    private TransactionPage emptyPage(int page,
                                      int size,
                                      TransactionSort sort,
                                      String q,
                                      String tag,
                                      String category,
                                      String type,
                                      LocalDate from,
                                      LocalDate to) {
        return new TransactionPage(
                List.of(), page, size, 0, 0, sort,
                blankToNull(q), blankToNull(tag), blankToNull(category), blankToNull(type), from, to
        );
    }

    private List<Predicate> buildPredicates(CriteriaBuilder cb,
                                            CriteriaQuery<?> query,
                                            Root<MoneyTransaction> root,
                                            AppUser owner,
                                            String q,
                                            String tag,
                                            String category,
                                            String type,
                                            LocalDate from,
                                            LocalDate to) {
        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(root.get("owner"), owner));

        Join<MoneyTransaction, Category> categoryJoin = null;
        if ((category != null && !category.isBlank()) || (type != null && !type.isBlank())) {
            categoryJoin = root.join("category", JoinType.INNER);
        }
        if (category != null && !category.isBlank()) {
            predicates.add(cb.like(cb.lower(categoryJoin.get("name")), "%" + category.trim().toLowerCase() + "%"));
        }
        if (type != null && !type.isBlank()) {
            CategoryType parsed = parseType(type);
            if (parsed != null) {
                predicates.add(cb.equal(categoryJoin.get("type"), parsed));
            }
        }
        if (tag != null && !tag.isBlank()) {
            Subquery<Long> tagSubquery = query.subquery(Long.class);
            Root<MoneyTransaction> subRoot = tagSubquery.from(MoneyTransaction.class);
            Join<MoneyTransaction, Tag> tagJoin = subRoot.join("tags", JoinType.INNER);
            tagSubquery.select(subRoot.get("id"))
                    .where(
                            cb.equal(subRoot.get("id"), root.get("id")),
                            cb.equal(cb.lower(tagJoin.get("name")), tag.trim().toLowerCase())
                    );
            predicates.add(cb.exists(tagSubquery));
        }
        if (q != null && !q.isBlank()) {
            predicates.add(cb.like(cb.lower(cb.coalesce(root.get("comment"), "")), "%" + q.trim().toLowerCase() + "%"));
        }
        if (from != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("operatedOn"), from));
        }
        if (to != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("operatedOn"), to));
        }
        return predicates;
    }

    private List<Order> buildOrders(CriteriaBuilder cb, Root<MoneyTransaction> root, TransactionSort sort) {
        return switch (sort) {
            case DATE_ASC -> List.of(cb.asc(root.get("operatedOn")), cb.asc(root.get("id")));
            case AMOUNT_DESC -> List.of(cb.desc(root.get("amount")), cb.desc(root.get("id")));
            case AMOUNT_ASC -> List.of(cb.asc(root.get("amount")), cb.asc(root.get("id")));
            case DATE_DESC -> List.of(cb.desc(root.get("operatedOn")), cb.desc(root.get("id")));
        };
    }

    private CategoryType parseType(String type) {
        try {
            return CategoryType.valueOf(type.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
