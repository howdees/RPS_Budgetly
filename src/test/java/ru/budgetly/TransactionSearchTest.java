package ru.budgetly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import ru.budgetly.budget.TransactionPage;
import ru.budgetly.budget.TransactionSort;
import ru.budgetly.user.AppUser;
import ru.budgetly.user.UserService;

@SpringBootTest
@Transactional
class TransactionSearchTest {

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private UserService userService;

    @Test
    void searchSupportsSortFilterAndPagination() {
        AppUser anna = userService.findByEmail("anna@example.com").orElseThrow();
        TransactionPage first = budgetService.searchTransactions(
                anna, null, null, null, null, null, null, "DATE_DESC", 0, 5);
        assertEquals(5, first.content().size());
        assertTrue(first.totalElements() > 5);
        assertTrue(first.totalPages() > 1);
        assertEquals(TransactionSort.DATE_DESC, first.sort());

        TransactionPage second = budgetService.searchTransactions(
                anna, null, null, null, null, null, null, "DATE_DESC", 1, 5);
        assertFalse(first.content().get(0).getId().equals(second.content().get(0).getId()));

        TransactionPage expenses = budgetService.searchTransactions(
                anna, null, null, null, "EXPENSE", null, null, "AMOUNT_DESC", 0, 10);
        assertFalse(expenses.content().isEmpty());
        assertTrue(expenses.content().stream()
                .allMatch(tx -> tx.getCategory().getType().name().equals("EXPENSE")));
    }

    @Test
    void tagFilterKeepsAllTagsOnPagedRows() {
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
                            new BigDecimal("42.00"),
                            LocalDate.now(),
                            "две метки для пагинации",
                            List.of(tags.get(0).getId(), tags.get(1).getId()));
                });
        String tagName = source.getTags().iterator().next().getName();
        TransactionPage page = budgetService.searchTransactions(
                anna, null, tagName, null, null, null, null, "DATE_DESC", 0, 20);
        MoneyTransaction filtered = page.content().stream()
                .filter(tx -> tx.getId().equals(source.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(source.getTags().size(), filtered.getTags().size());
    }
}
