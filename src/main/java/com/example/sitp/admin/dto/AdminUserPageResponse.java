package com.example.sitp.admin.dto;

import java.util.List;

public record AdminUserPageResponse(
        List<AdminUserResponse> items,
        long total,
        int page,
        int size,
        int totalPages) {
}
