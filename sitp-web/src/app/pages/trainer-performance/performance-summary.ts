import { CourseResult, CourseResults } from '../../assessment/assessment.models';
import { TrainerCourse } from '../../trainer/trainer.models';

export interface TrainerCoursePerformance {
  course: TrainerCourse;
  learners: number;
  averageProgress: number | null;
  averageQuiz: number | null;
  averageGrade: number | null;
  certificates: number;
}

export interface TrainerPerformanceSummary {
  courses: number;
  approvedCourses: number;
  learners: number;
  enrolments: number;
  averageProgress: number | null;
  certificates: number;
}

export function resultProgress(result: CourseResult): number {
  if (result.chaptersTotal <= 0) {
    return 0;
  }
  return Math.min(100, Math.max(0, (result.chaptersCompleted / result.chaptersTotal) * 100));
}

export function averageOf(values: Array<number | null>): number | null {
  const numbers = values.filter(
    (value): value is number => value !== null && Number.isFinite(value),
  );
  if (numbers.length === 0) {
    return null;
  }
  return numbers.reduce((sum, value) => sum + value, 0) / numbers.length;
}

export function buildCoursePerformance(
  courses: TrainerCourse[],
  results: ReadonlyMap<number, CourseResults>,
): TrainerCoursePerformance[] {
  return courses.map((course) => {
    const learners = results.get(course.id)?.learners ?? [];
    return {
      course,
      learners: learners.length,
      averageProgress: averageOf(learners.map(resultProgress)),
      averageQuiz: averageOf(learners.map((learner) => learner.quizAveragePercent)),
      averageGrade: averageOf(learners.map((learner) => learner.finalGradePercent)),
      certificates: learners.filter((learner) => learner.certificate !== null).length,
    };
  });
}

export function buildSummary(
  rows: TrainerCoursePerformance[],
  results: ReadonlyMap<number, CourseResults>,
): TrainerPerformanceSummary {
  const allLearners = [...results.values()].flatMap((page) => page.learners);
  const uniqueLearners = new Set<number>();
  for (const learner of allLearners) {
    if (learner.learnerId !== null) {
      uniqueLearners.add(learner.learnerId);
    }
  }
  return {
    courses: rows.length,
    approvedCourses: rows.filter((row) => row.course.status === 'APPROVED').length,
    learners: uniqueLearners.size,
    enrolments: allLearners.length,
    averageProgress: averageOf(allLearners.map(resultProgress)),
    certificates: allLearners.filter((learner) => learner.certificate !== null).length,
  };
}
