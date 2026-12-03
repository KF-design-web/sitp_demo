import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';
import {
  Quiz,
  QuizAttempt,
  QuizDraft,
  QuizResult,
} from './quiz.models';

export interface QuizAnswer {
  questionId: number;
  optionIds: number[];
}

@Injectable({ providedIn: 'root' })
export class QuizService {
  private http = inject(HttpClient);

  learnerQuiz(chapterId: number) {
    return this.http.get<Quiz>(`${API_URL}/chapters/${chapterId}/quiz`);
  }

  submit(chapterId: number, answers: QuizAnswer[]) {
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
    return this.http.post<QuizResult>(
      `${API_URL}/chapters/${chapterId}/quiz/submit`,
      params,
    );
  }

  myAttempts(chapterId: number) {
    return this.http.get<QuizAttempt[]>(
      `${API_URL}/chapters/${chapterId}/quiz/attempts/mine`,
    );
  }

  trainerQuiz(chapterId: number) {
    return this.http.get<Quiz>(`${API_URL}/trainer/chapters/${chapterId}/quiz`);
  }

  save(chapterId: number, draft: QuizDraft) {
    let params = new HttpParams()
      .set('title', draft.title)
      .set('passPercent', String(draft.passPercent));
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
    return this.http.put<Quiz>(
      `${API_URL}/trainer/chapters/${chapterId}/quiz`,
      params,
    );
  }

  remove(chapterId: number) {
    return this.http.delete<void>(`${API_URL}/trainer/chapters/${chapterId}/quiz`);
  }
}
