package ru.budgetly.dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ru.budgetly.budget.Category;
import ru.budgetly.budget.MoneyTransaction;
import ru.budgetly.user.AppUser;


public interface TransactionDao {

    @Query("""
            select t from MoneyTransaction t
            join fetch t.category c
            left join fetch t.tags
            where t.owner = :owner
            order by t.operatedOn desc, t.id desc
            """)
    List<MoneyTransaction> findAllByOwnerWithDetails(@Param("owner") AppUser owner);

    @Query("""
            select t.id from MoneyTransaction t
            join t.tags tag
            where t.owner = :owner and lower(tag.name) = lower(:tagName)
            """)
    List<Long> findIdsByOwnerAndTagNameJpql(@Param("owner") AppUser owner, @Param("tagName") String tagName);

    @Query("""
            select distinct t from MoneyTransaction t
            join fetch t.category
            left join fetch t.tags
            where t.id in :ids
            order by t.operatedOn desc, t.id desc
            """)
    List<MoneyTransaction> findByIdsWithDetails(@Param("ids") List<Long> ids);

    Optional<MoneyTransaction> findByIdAndOwner(Long id, AppUser owner);

    long countByCategory(Category category);
}