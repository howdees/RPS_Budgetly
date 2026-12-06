package ru.budgetly.budget;

import java.time.LocalDate;
import java.util.List;

public record TransactionPage(
        List<MoneyTransaction> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        TransactionSort sort,
        String q,
        String tag,
        String category,
        String type,
        LocalDate from,
        LocalDate to
) {
    public boolean hasPrevious() {
        return page > 0;
    }

    public boolean hasNext() {
        return page + 1 < totalPages;
    }

    public int displayPage() {
        return page + 1;
    }

    public long fromIndex() {
        if (totalElements == 0) {
            return 0;
        }
        return (long) page * size + 1;
    }

    public long toIndex() {
        return Math.min((long) (page + 1) * size, totalElements);
    }
}
