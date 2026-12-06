package ru.budgetly.dao;

import java.util.Optional;

import ru.budgetly.user.AppUser;

public interface UserDao {

    Optional<AppUser> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
