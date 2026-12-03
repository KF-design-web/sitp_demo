import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';
import {
  ExamAttempt,
  ExamBank,
  ExamDraft,
  ExamResult,
  ExamStart,
  ExamSummary,
} from './exam.models';

export interface ExamAnswer {
  questionId: number;
  optionIds: number[];
}

@Injectable({ providedIn: 'root' })
export class ExamService {
  private http = inject(HttpClient);

  learnerExam(courseId: number) {
    return this.http.get<ExamSummary>(`${API_URL}/courses/${courseId}/exam`);
  }

  start(courseId: number) {
    return this.http.post<ExamStart>(
      `${API_URL}/courses/${courseId}/exam/attempts`,
      new HttpParams(),
    );
  }

  autosave(attemptId: number, answers: ExamAnswer[]) {
    return this.http.post<void>(
      `${API_URL}/exam-attempts/${attemptId}/autosave`,
      this.answersParams(answers),
    );
  }

  submit(attemptId: number, answers: ExamAnswer[]) {
    return this.http.post<ExamResult>(
      `${API_URL}/exam-attempts/${attemptId}/submit`,
      this.answersParams(answers),
    );
  }

  myAttempts(courseId: number) {
    return this.http.get<ExamAttempt[]>(
      `${API_URL}/courses/${courseId}/exam/attempts/mine`,
    );
  }

  trainerExam(courseId: number) {
    return this.http.get<ExamBank>(`${API_URL}/trainer/courses/${courseId}/exam`);
  }

  save(courseId: number, draft: ExamDraft) {
    let params = new HttpParams()
      .set('title', draft.title)
      .set('questionCount', String(draft.questionCount))
      .set('passPercent', String(draft.passPercent))
      .set('timeLimitMinutes', String(draft.timeLimitMinutes))
      .set('maxAttempts', String(draft.maxAttempts))
      .set('cooldownDays', String(draft.cooldownDays))
      .set('randomise', String(draft.randomise));
    draft.questions.forEach((question, questionIndex) => {
      params = params.set(`questions[${questionIndex}].prompt`, question.prompt);
      params = params.set(`questions[${questionIndex}].type`, question.type);
      question.options.forEach((option, optionIndex) => {
        params = params.set(
          `questions[${questionIndex}].options[${optionIndex}].text`,
          option.text,
        );
        params = params.set(
          `questions[${questionIndex}].options[${optionIndex}].correct`,
          String(option.correct),
        );
      });
    });
    return this.http.put<ExamBank>(
      `${API_URL}/trainer/courses/${courseId}/exam`,
      params,
    );
  }

  remove(courseId: number) {
    return this.http.delete<void>(`${API_URL}/trainer/courses/${courseId}/exam`);
  }

  private answersParams(answers: ExamAnswer[]): HttpParams {
    let params = new HttpParams();
    answers.forEach((answer, index) => {
      params = params.set(`answers[${index}].questionId`, String(answer.questionId));
      answer.optionIds.forEach((optionId, optionIndex) => {
        params = params.set(
          `answers[${index}].optionIds[${optionIndex}]`,
          String(optionId),
        );
      });
    });
    return params;
  }
}
