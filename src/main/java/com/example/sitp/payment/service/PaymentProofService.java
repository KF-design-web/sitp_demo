package com.example.sitp.payment.service;

import com.example.sitp.payment.dto.PaymentProofResponse;
import com.example.sitp.payment.dto.SubmitProofRequest;
import java.util.List;

public interface PaymentProofService {

    PaymentProofResponse submitProof(SubmitProofRequest request, Long uploaderId);
    List<PaymentProofResponse> pendingQueue();
    List<PaymentProofResponse> history();
    List<PaymentProofResponse> paymentsForTrainer(Long trainerId);
    PaymentProofResponse approve(Long proofId);
    PaymentProofResponse approve(Long proofId, Long deciderId);
    PaymentProofResponse reject(Long proofId);
    PaymentProofResponse reject(Long proofId, Long deciderId);
}
