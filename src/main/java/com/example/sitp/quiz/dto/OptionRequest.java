package com.example.sitp.quiz.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class OptionRequest {

    private String text;

    private Boolean correct;
}
