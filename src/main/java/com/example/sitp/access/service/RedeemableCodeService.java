package com.example.sitp.access.service;

import com.example.sitp.access.dto.CodeResponse;
import com.example.sitp.access.dto.RedeemResponse;
import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import java.time.LocalDate;
import java.util.List;

public interface RedeemableCodeService {

    List<RedeemableCode> generateCodes(Long courseId, int count);
    List<RedeemableCode> generateCodes(Long courseId, int count, Integer validityDays);
    List<RedeemableCode> listCodes(Long courseId, RedeemableCodeStatus status, Boolean claimed, LocalDate createdFrom, LocalDate createdTo, LocalDate revokedFrom, LocalDate revokedTo, String search, String claimant, String sort);
    RedeemResponse redeem(String codeString, Long userId);
    CodeResponse revoke(String codeString);
    CodeResponse revoke(String codeString, Long actorId);
}
