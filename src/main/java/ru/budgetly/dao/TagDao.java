package ru.budgetly.dao;

import java.util.List;
import java.util.Optional;

import ru.budgetly.budget.Tag;
import ru.budgetly.user.AppUser;

public interface TagDao {

    List<Tag> findByOwnerOrderByNameAsc(AppUser owner);

    Optional<Tag> findByIdAndOwner(Long id, AppUser owner);

    Optional<Tag> findByOwnerAndNameIgnoreCase(AppUser owner, String name);

    boolean existsByOwnerAndNameIgnoreCase(AppUser owner, String name);
}
