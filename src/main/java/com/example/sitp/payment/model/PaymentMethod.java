package com.example.sitp.payment.model;

public enum PaymentMethod {

    MTN_MOBILE_MONEY("MTN Mobile Money", true),
    ORANGE_MONEY("Orange Money", true),
    BANK_TRANSFER("Bank transfer", true),
    CASH_AT_OFFICE("Cash at the office", false);

    private final String label;
    private final boolean referenceRequired;

    PaymentMethod(String label, boolean referenceRequired) {
        this.label = label;
        this.referenceRequired = referenceRequired;
    }

    public String getLabel() {
        return label;
    }

    public boolean isReferenceRequired() {
        return referenceRequired;
    }

    public static PaymentMethod fromLabel(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        for (PaymentMethod method : values()) {
            if (method.label.equalsIgnoreCase(value) || method.name().equalsIgnoreCase(value)) {
                return method;
            }
        }
        return null;
    }
}
