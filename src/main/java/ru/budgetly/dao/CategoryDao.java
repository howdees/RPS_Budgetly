package ru.budgetly.dao;

import java.util.List;
import java.util.Optional;

import ru.budgetly.budget.Category;
import ru.budgetly.user.AppUser;

public interface CategoryDao {

    List<Category> findByOwnerOrderByNameAsc(AppUser owner);

    Optional<Category> findByIdAndOwner(Long id, AppUser owner);
}
