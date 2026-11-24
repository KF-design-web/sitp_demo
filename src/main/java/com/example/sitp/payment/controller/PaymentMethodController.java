package com.example.sitp.payment.controller;

import com.example.sitp.payment.dto.PaymentMethodResponse;
import com.example.sitp.payment.model.PaymentMethod;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/payment-methods")
@Tag(name = "Payment methods", description = "The one fixed list of payment methods the form and the tables share.")
public class PaymentMethodController {

    @Operation(summary = "The fixed payment-method list (any signed-in member).")
    @GetMapping
    public List<PaymentMethodResponse> list() {
        return Arrays.stream(PaymentMethod.values())
                .map(PaymentMethodResponse::from)
                .toList();
    }
}
