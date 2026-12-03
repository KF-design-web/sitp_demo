package com.example.sitp.progress.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProgressUpdateRequest {

    private String status;

    private Integer positionSeconds;
}
