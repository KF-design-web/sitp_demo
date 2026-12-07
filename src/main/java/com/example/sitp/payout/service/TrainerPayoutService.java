package com.example.sitp.payout.service;

import com.example.sitp.payout.dto.AdminTrainerPayoutResponse;
import com.example.sitp.payout.dto.TrainerPayoutResponse;
import java.math.BigDecimal;
import java.util.List;

public interface TrainerPayoutService {

    TrainerPayoutResponse forTrainer(Long trainerId);
    List<AdminTrainerPayoutResponse> adminRows();
    AdminTrainerPayoutResponse updateShare(Long trainerId, BigDecimal percent);
}
