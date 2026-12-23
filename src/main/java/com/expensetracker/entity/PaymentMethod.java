package com.expensetracker.entity;

public enum PaymentMethod {
    CASH("Cash", "cash-coin"),
    UPI("UPI", "phone"),
    DEBIT_CARD("Debit Card", "credit-card-2-front"),
    CREDIT_CARD("Credit Card", "credit-card"),
    NET_BANKING("Net Banking", "bank"),
    BANK_TRANSFER("Bank Transfer", "arrow-left-right"),
    WALLET("Wallet", "wallet2"),
    OTHER("Other", "three-dots");

    private final String label;
    private final String icon;

    PaymentMethod(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String getLabel() {
        return label;
    }

    public String getIcon() {
        return icon;
    }
}
