package ru.budgetly.dao;

import java.util.Optional;

import ru.budgetly.budget.BudgetProfile;
import ru.budgetly.user.AppUser;

public interface BudgetProfileDao {

    Optional<BudgetProfile> findByUser(AppUser user);

    boolean existsByUser(AppUser user);
}
