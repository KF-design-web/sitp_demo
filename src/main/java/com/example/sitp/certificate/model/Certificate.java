package com.example.sitp.certificate.model;

import com.example.sitp.course.model.Course;
import com.example.sitp.user.model.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
@Table(name = "certificates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String serial;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User holder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Course course;

    @Column(name = "course_title", length = 300)
    private String courseTitle;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    @Column(name = "issued_by_name", length = 160)
    private String issuedByName;

    @Column(name = "institution_line", nullable = false, length = 200)
    private String institutionLine;

    @Column(name = "certificate_title", nullable = false, length = 200)
    private String certificateTitle;

    @Column(name = "signatory_name", nullable = false, length = 160)
    private String signatoryName;

    @Column(name = "signatory_title", nullable = false, length = 160)
    private String signatoryTitle;

    @Column(name = "footer_note", length = 500)
    private String footerNote;

    @Column(name = "signature_url", length = 500)
    private String signatureUrl;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "logo_mode", length = 20)
    private CertificateLogoMode logoMode;

    @Column(name = "final_grade_percent")
    private Double finalGradePercent;

    @Column(name = "exam_percent")
    private Double examPercent;

    @Column(name = "quiz_average_percent")
    private Double quizAveragePercent;

    @Column(name = "requirement_percent")
    private Integer requirementPercent;

    @Column(name = "issued_by_override", nullable = false)
    private boolean issuedByOverride;

    @Column(name = "override_reason", length = 1000)
    private String overrideReason;

    public String printedCourseTitle() {
        return courseTitle == null || courseTitle.isBlank() ? course.getTitle() : courseTitle;
    }

    public CertificateLogoMode effectiveLogoMode() {
        return logoMode == null ? CertificateLogoMode.BOTH : logoMode;
    }
}
