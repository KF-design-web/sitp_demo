import { CourseResult, CourseResults } from '../../assessment/assessment.models';
import { TrainerCourse } from '../../trainer/trainer.models';
import {
  averageOf,
  buildCoursePerformance,
  buildSummary,
  resultProgress,
} from './performance-summary';

function course(id: number, status: TrainerCourse['status'] = 'APPROVED'): TrainerCourse {
  return {
    id,
    title: `Course ${id}`,
    description: '',
    labels: null,
    thumbnailUrl: null,
    targetAudience: 'INTERN',
    priceVisible: false,
    status,
  };
}

function result(partial: Partial<CourseResult>): CourseResult {
  return {
    chaptersTotal: 0,
    chaptersCompleted: 0,
    quizAveragePercent: null,
    finalGradePercent: null,
    certificate: null,
    learnerId: 1,
    ...partial,
  } as CourseResult;
}

function page(courseId: number, learners: CourseResult[]): CourseResults {
  return {
    courseId,
    courseTitle: `Course ${courseId}`,
    trainerName: 'Trainer',
    learners,
  };
}

describe('trainer performance summary', () => {
  it('averages real values and ignores missing ones', () => {
    expect(averageOf([null, 50, 100])).toBe(75);
    expect(averageOf([null, null])).toBeNull();
    expect(averageOf([])).toBeNull();
  });

  it('computes progress from completed chapters and clamps it', () => {
    expect(resultProgress(result({ chaptersCompleted: 1, chaptersTotal: 2 }))).toBe(50);
    expect(resultProgress(result({ chaptersCompleted: 3, chaptersTotal: 2 }))).toBe(100);
    expect(resultProgress(result({ chaptersCompleted: 2, chaptersTotal: 0 }))).toBe(0);
  });

  it('builds per-course averages, certificates and learner counts', () => {
    const courses = [course(1), course(2)];
    const results = new Map<number, CourseResults>([
      [
        1,
        page(1, [
          result({
            learnerId: 10,
            chaptersCompleted: 1,
            chaptersTotal: 2,
            quizAveragePercent: 50,
            finalGradePercent: 60,
            certificate: { serial: 'SITP-2026-000001' } as unknown as CourseResult['certificate'],
          }),
          result({
            learnerId: 11,
            chaptersCompleted: 2,
            chaptersTotal: 2,
            quizAveragePercent: 100,
            finalGradePercent: 80,
          }),
        ]),
      ],
      [2, page(2, [result({ learnerId: 10, chaptersCompleted: 0, chaptersTotal: 4 })])],
    ]);

    const rows = buildCoursePerformance(courses, results);

    expect(rows[0].learners).toBe(2);
    expect(rows[0].averageProgress).toBe(75);
    expect(rows[0].averageQuiz).toBe(75);
    expect(rows[0].averageGrade).toBe(70);
    expect(rows[0].certificates).toBe(1);
    expect(rows[1].learners).toBe(1);
    expect(rows[1].averageProgress).toBe(0);
    expect(rows[1].averageQuiz).toBeNull();
    expect(rows[1].averageGrade).toBeNull();
    expect(rows[1].certificates).toBe(0);
  });

  it('summarises unique learners, enrolments and approved courses', () => {
    const courses = [course(1), course(2, 'PENDING')];
    const results = new Map<number, CourseResults>([
      [
        1,
        page(1, [
          result({ learnerId: 10, chaptersCompleted: 1, chaptersTotal: 2 }),
          result({ learnerId: 11, chaptersCompleted: 2, chaptersTotal: 2 }),
        ]),
      ],
      [2, page(2, [result({ learnerId: 10, chaptersCompleted: 0, chaptersTotal: 4 })])],
    ]);

    const rows = buildCoursePerformance(courses, results);
    const summary = buildSummary(rows, results);

    expect(summary.courses).toBe(2);
    expect(summary.approvedCourses).toBe(1);
    expect(summary.learners).toBe(2);
    expect(summary.enrolments).toBe(3);
    expect(summary.averageProgress).toBe(50);
    expect(summary.certificates).toBe(0);
  });
});
