package ru.budgetly.budget;

public enum TransactionSort {
    DATE_DESC,
    DATE_ASC,
    AMOUNT_DESC,
    AMOUNT_ASC;

    public static TransactionSort from(String value) {
        if (value == null || value.isBlank()) {
            return DATE_DESC;
        }
        try {
            return TransactionSort.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return DATE_DESC;
        }
    }
}
