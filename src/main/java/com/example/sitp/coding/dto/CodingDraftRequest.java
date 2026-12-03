package com.example.sitp.coding.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CodingDraftRequest {

    private String code;

    private Boolean completed;
}
