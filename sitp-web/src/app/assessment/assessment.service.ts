import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';
import {
  AssessmentGrantRequest,
  AssessmentGrantRow,
  AssessmentSettings,
  CourseResult,
  CourseResults,
  LearnerResults,
} from './assessment.models';

@Injectable({ providedIn: 'root' })
export class AssessmentService {
  private http = inject(HttpClient);

  myResult(courseId: number) {
    return this.http.get<CourseResult>(
      `${API_URL}/courses/${courseId}/results/mine`,
    );
  }

  trainerResults(courseId: number) {
    return this.http.get<CourseResults>(
      `${API_URL}/trainer/courses/${courseId}/results`,
    );
  }

  adminLearnerResults(learnerId: number) {
    return this.http.get<LearnerResults>(
      `${API_URL}/admin/performance/learners/${learnerId}/results`,
    );
  }

  adminCourseResults(courseId: number) {
    return this.http.get<CourseResults>(
      `${API_URL}/admin/performance/courses/${courseId}/results`,
    );
  }

  settings() {
    return this.http.get<AssessmentSettings>(`${API_URL}/admin/assessment-settings`);
  }

  saveSettings(settings: AssessmentSettings) {
    const params = new HttpParams()
      .set('quizWeightPercent', String(settings.quizWeightPercent))
      .set('examWeightPercent', String(settings.examWeightPercent))
      .set('passGradePercent', String(settings.passGradePercent))
      .set('examPassPercent', String(settings.examPassPercent))
      .set('examQuestionCount', String(settings.examQuestionCount))
      .set('examMaxAttempts', String(settings.examMaxAttempts))
      .set('examCooldownDays', String(settings.examCooldownDays))
      .set('examTimeLimitMinutes', String(settings.examTimeLimitMinutes))
      .set('certificateThresholdPercent', String(settings.certificateThresholdPercent));
    return this.http.put<AssessmentSettings>(
      `${API_URL}/admin/assessment-settings`,
      params,
    );
  }

  grantAsTrainer(grant: AssessmentGrantRequest) {
    return this.http.post<AssessmentGrantRow>(
      `${API_URL}/trainer/assessment-grants`,
      this.grantParams(grant),
    );
  }

  grantAsAdmin(grant: AssessmentGrantRequest) {
    return this.http.post<AssessmentGrantRow>(
      `${API_URL}/admin/assessment-grants`,
      this.grantParams(grant),
    );
  }

  private grantParams(grant: AssessmentGrantRequest): HttpParams {
    let params = new HttpParams()
      .set('learnerId', String(grant.learnerId))
      .set('courseId', String(grant.courseId))
      .set('kind', grant.kind)
      .set('reason', grant.reason);
    if (grant.quizId != null) {
      params = params.set('quizId', String(grant.quizId));
    }
    if (grant.examId != null) {
      params = params.set('examId', String(grant.examId));
    }
    return params;
  }
}
