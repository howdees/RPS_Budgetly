package ru.budgetly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import ru.budgetly.budget.BudgetService;
import ru.budgetly.budget.Category;
import ru.budgetly.budget.MoneyTransaction;
import ru.budgetly.budget.Tag;
import ru.budgetly.user.AppUser;
import ru.budgetly.user.UserService;

@SpringBootTest
@Transactional
class BudgetRulesTest {

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private UserService userService;

    @Test
    void amountMustBePositiveOnServer() {
        AppUser anna = userService.findByEmail("anna@example.com").orElseThrow();
        Category category = budgetService.listCategories(anna).get(0);
        assertThrows(IllegalArgumentException.class, () -> budgetService.createTransaction(
                anna, category.getId(), new BigDecimal("-10"), LocalDate.now(), "минус", List.of()));
        assertThrows(IllegalArgumentException.class, () -> budgetService.createTransaction(
                anna, category.getId(), BigDecimal.ZERO, LocalDate.now(), "ноль", List.of()));
    }

    @Test
    void sameTagNameBelongsToEachUser() {
        AppUser anna = userService.findByEmail("anna@example.com").orElseThrow();
        AppUser igor = userService.findByEmail("igor@example.com").orElseThrow();
        Tag annaTag = budgetService.listTags(anna).stream()
                .filter(tag -> tag.getName().equals("дом"))
                .findFirst()
                .orElseThrow();
        Tag igorTag = budgetService.listTags(igor).stream()
                .filter(tag -> tag.getName().equals("дом"))
                .findFirst()
                .orElseThrow();
        assertTrue(annaTag.getId() != null && !annaTag.getId().equals(igorTag.getId()));
    }

    @Test
    void tagFilterKeepsTheRestOfTheTags() {
        AppUser anna = userService.findByEmail("anna@example.com").orElseThrow();
        MoneyTransaction source = budgetService.listTransactions(anna).stream()
                .filter(tx -> tx.getTags().size() >= 2)
                .findFirst()
                .orElseGet(() -> {
                    Category category = budgetService.listCategories(anna).get(0);
                    List<Tag> tags = budgetService.listTags(anna);
                    return budgetService.createTransaction(
                            anna,
                            category.getId(),
                            new BigDecimal("15.00"),
                            LocalDate.now(),
                            "две метки",
                            List.of(tags.get(0).getId(), tags.get(1).getId()));
                });
        int expected = source.getTags().size();
        String tagName = source.getTags().iterator().next().getName();
        MoneyTransaction filtered = budgetService.findTransactionsByTagJpql(anna, tagName).stream()
                .filter(tx -> tx.getId().equals(source.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(expected, filtered.getTags().size());
    }
}
