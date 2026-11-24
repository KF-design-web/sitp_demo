package com.example.sitp.payment.dto;

import com.example.sitp.payment.model.PaymentMethod;

public record PaymentMethodResponse(String value, String label, boolean referenceRequired) {

    public static PaymentMethodResponse from(PaymentMethod method) {
        return new PaymentMethodResponse(method.name(), method.getLabel(), method.isReferenceRequired());
    }
}
