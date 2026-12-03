package com.example.sitp.rating.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RateCourseRequest {

    private Integer stars;

    private String comment;
}
