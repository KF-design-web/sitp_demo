package com.example.sitp.coding.model;

import com.example.sitp.course.model.Chapter;
import com.example.sitp.quiz.model.Quiz;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Entity
@Table(name = "coding_exercises")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CodingExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chapter_id", unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Chapter chapter;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Quiz quiz;

    @Column(length = 200)
    private String title;

    @Column(length = 2000, nullable = false)
    private String prompt;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private CodingLanguage language;

    @Column(name = "starter_code", length = 20000, nullable = false)
    private String starterCode;

    @Column(name = "expected_output", length = 20000)
    private String expectedOutput;

    @Column(name = "solution_code", length = 20000)
    private String solutionCode;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
