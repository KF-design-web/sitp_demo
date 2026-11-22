import { Routes } from '@angular/router';
import { LoginPage } from './pages/login/login';
import { CatalogPage } from './pages/catalog/catalog';
import { RegisterPage } from './pages/register/register';
import { WelcomePage } from './pages/welcome/welcome';
import { ForgotPasswordPage } from './pages/forgot-password/forgot-password';
import { VerifyEmailPage } from './pages/verify-email/verify-email';
import { CreateCodesPage } from './pages/create-codes/create-codes';
import { CodesListPage } from './pages/codes-list/codes-list';
import { DashboardPage } from './pages/dashboard/dashboard';
import { PaymentsQueuePage } from './pages/payments-queue/payments-queue';
import { authGuard, rolesGuard } from './core/auth.guard';

const ADMIN_ROLES = ['BOSS', 'ADMIN_ASSISTANT'];

const landingPage = () =>
  import('./pages/landing/landing').then((m) => m.LandingPage);
const courseDetailPage = () =>
  import('./pages/course-detail/course-detail').then((m) => m.CourseDetailPage);
const placeholderPage = () =>
  import('./pages/placeholder/placeholder').then((m) => m.PlaceholderPage);
const adminOverviewPage = () =>
  import('./pages/admin-overview/admin-overview').then((m) => m.AdminOverviewPage);
const errorPage = () =>
  import('./pages/error-page/error-page').then((m) => m.ErrorPage);

export const routes: Routes = [
  { path: '', loadComponent: landingPage, title: 'SITP — Learn' },
  { path: 'login', component: LoginPage, title: 'SITP — Sign in' },
  { path: 'register', component: RegisterPage, title: 'SITP — Create account' },
  { path: 'forgot-password', component: ForgotPasswordPage, title: 'SITP — Forgot password' },
  { path: 'verify-email', component: VerifyEmailPage, title: 'SITP — Verify email' },
  { path: 'welcome', component: WelcomePage, title: 'SITP — Welcome' },
  {
    path: 'teach',
    loadComponent: placeholderPage,
    title: 'SITP — Teach on SITP',
    data: {
      titleKey: 'teach.title',
      textKey: 'teach.text',
      ctaKey: 'teach.cta',
      ctaLink: '/register',
    },
  },
  { path: 'courses', component: CatalogPage, title: 'SITP — Courses' },
  {
    path: 'categories',
    loadComponent: placeholderPage,
    title: 'SITP — Categories',
    data: {
      titleKey: 'categories.title',
      textKey: 'categories.text',
      ctaKey: 'categories.cta',
      ctaLink: '/courses',
    },
  },
  {
    path: 'categories/:slug',
    loadComponent: placeholderPage,
    title: 'SITP — Category',
    data: {
      titleKey: 'category.title',
      textKey: 'category.text',
      paramName: 'slug',
      paramLabelKey: 'category.label',
      ctaKey: 'categories.cta',
      ctaLink: '/courses',
    },
  },
  {
    path: 'search',
    loadComponent: placeholderPage,
    title: 'SITP — Search',
    data: {
      titleKey: 'search.title',
      textKey: 'search.text',
      ctaKey: 'search.cta',
      ctaLink: '/courses',
    },
  },
  { path: 'courses/:id', loadComponent: courseDetailPage, title: 'SITP — Course' },

  {
    path: 'my-learning',
    component: DashboardPage,
    canActivate: [authGuard],
    title: 'SITP — My learning',
  },
  { path: 'dashboard', redirectTo: 'my-learning', pathMatch: 'full' },
  {
    path: 'learn/:courseId/:chapterId',
    loadComponent: placeholderPage,
    canActivate: [authGuard],
    title: 'SITP — Learning',
    data: {
      titleKey: 'learn.title',
      textKey: 'learn.text',
      paramName: 'courseId',
      paramLabelKey: 'learn.courseLabel',
      ctaKey: 'learn.cta',
      ctaLink: '/my-learning',
    },
  },
  {
    path: 'certificates',
    loadComponent: placeholderPage,
    canActivate: [authGuard],
    title: 'SITP — Certificates',
    data: {
      titleKey: 'certificates.title',
      textKey: 'certificates.text',
      ctaKey: 'certificates.cta',
      ctaLink: '/my-learning',
    },
  },
  {
    path: 'payments',
    loadComponent: placeholderPage,
    canActivate: [authGuard],
    title: 'SITP — Payments',
    data: {
      titleKey: 'learnerPayments.title',
      textKey: 'learnerPayments.text',
      ctaKey: 'learnerPayments.cta',
      ctaLink: '/my-learning',
    },
  },
  {
    path: 'account/profile',
    loadComponent: placeholderPage,
    canActivate: [authGuard],
    title: 'SITP — Account profile',
    data: {
      titleKey: 'accountProfile.title',
      textKey: 'accountProfile.text',
      ctaKey: 'accountProfile.cta',
      ctaLink: '/my-learning',
    },
  },
  {
    path: 'account/security',
    loadComponent: placeholderPage,
    canActivate: [authGuard],
    title: 'SITP — Account security',
    data: {
      titleKey: 'accountSecurity.title',
      textKey: 'accountSecurity.text',
      ctaKey: 'accountSecurity.cta',
      ctaLink: '/account/profile',
    },
  },
  {
    path: 'account/notifications',
    loadComponent: placeholderPage,
    canActivate: [authGuard],
    title: 'SITP — Notifications',
    data: {
      titleKey: 'accountNotifications.title',
      textKey: 'accountNotifications.text',
      ctaKey: 'accountNotifications.cta',
      ctaLink: '/my-learning',
    },
  },
  {
    path: 'profile/:username',
    loadComponent: placeholderPage,
    title: 'SITP — Profile',
    data: {
      titleKey: 'publicProfile.title',
      textKey: 'publicProfile.text',
      paramName: 'username',
      paramLabelKey: 'publicProfile.label',
      ctaKey: 'publicProfile.cta',
      ctaLink: '/courses',
    },
  },

  {
    path: 'trainer',
    loadComponent: () =>
      import('./pages/trainer-dashboard/trainer-dashboard').then((m) => m.TrainerDashboardPage),
    canActivate: [rolesGuard('TRAINER')],
    title: 'SITP — Trainer studio',
  },
  {
    path: 'trainer/courses',
    loadComponent: () =>
      import('./pages/trainer-courses/trainer-courses').then((m) => m.TrainerCoursesPage),
    canActivate: [rolesGuard('TRAINER')],
    title: 'SITP — Trainer courses',
  },
  {
    path: 'trainer/courses/new',
    loadComponent: () =>
      import('./pages/trainer-course-form/trainer-course-form').then((m) => m.TrainerCourseFormPage),
    canActivate: [rolesGuard('TRAINER')],
    title: 'SITP — New course',
  },
  {
    path: 'trainer/courses/:id/edit',
    loadComponent: () =>
      import('./pages/trainer-course-form/trainer-course-form').then((m) => m.TrainerCourseFormPage),
    canActivate: [rolesGuard('TRAINER')],
    title: 'SITP — Edit course',
  },
  {
    path: 'trainer/courses/:id/manage',
    loadComponent: () =>
      import('./pages/trainer-course/trainer-course').then((m) => m.TrainerCoursePage),
    canActivate: [rolesGuard('TRAINER')],
    title: 'SITP — Manage course',
  },
  {
    path: 'trainer/courses/:id',
    loadComponent: () =>
      import('./pages/trainer-course/trainer-course').then((m) => m.TrainerCoursePage),
    canActivate: [rolesGuard('TRAINER')],
    title: 'SITP — Manage course',
  },
  {
    path: 'trainer/performance',
    loadComponent: placeholderPage,
    canActivate: [rolesGuard('TRAINER')],
    title: 'SITP — Performance',
    data: {
      titleKey: 'trainerPerformance.title',
      textKey: 'trainerPerformance.text',
      ctaKey: 'trainerPerformance.cta',
      ctaLink: '/trainer',
    },
  },
  {
    path: 'trainer/insights',
    loadComponent: placeholderPage,
    canActivate: [rolesGuard('TRAINER')],
    title: 'SITP — Insights',
    data: {
      titleKey: 'trainerInsights.title',
      textKey: 'trainerInsights.text',
      ctaKey: 'trainerInsights.cta',
      ctaLink: '/trainer',
    },
  },
  {
    path: 'trainer/payouts',
    loadComponent: placeholderPage,
    canActivate: [rolesGuard('TRAINER')],
    title: 'SITP — Payouts',
    data: {
      titleKey: 'trainerPayouts.title',
      textKey: 'trainerPayouts.text',
      ctaKey: 'trainerPayouts.cta',
      ctaLink: '/trainer',
    },
  },
  {
    path: 'trainer/communications',
    loadComponent: placeholderPage,
    canActivate: [rolesGuard('TRAINER')],
    title: 'SITP — Communications',
    data: {
      titleKey: 'trainerCommunications.title',
      textKey: 'trainerCommunications.text',
      ctaKey: 'trainerCommunications.cta',
      ctaLink: '/trainer',
    },
  },

  {
    path: 'trainer/:id',
    loadComponent: placeholderPage,
    title: 'SITP — Instructor',
    data: {
      titleKey: 'publicTrainer.title',
      textKey: 'publicTrainer.text',
      paramName: 'id',
      paramLabelKey: 'publicTrainer.label',
      ctaKey: 'publicTrainer.cta',
      ctaLink: '/courses',
    },
  },

  {
    path: 'admin',
    loadComponent: adminOverviewPage,
    canActivate: [rolesGuard(...ADMIN_ROLES)],
    title: 'SITP — Admin',
  },
  {
    path: 'admin/courses/review',
    loadComponent: () =>
      import('./pages/admin-course-review/admin-course-review').then((m) => m.AdminCourseReviewPage),
    canActivate: [rolesGuard(...ADMIN_ROLES)],
    title: 'SITP — Course review',
  },
  {
    path: 'admin/payments',
    component: PaymentsQueuePage,
    canActivate: [rolesGuard(...ADMIN_ROLES)],
    title: 'SITP — Payments queue',
  },
  {
    path: 'admin/codes',
    component: CodesListPage,
    canActivate: [rolesGuard(...ADMIN_ROLES)],
    title: 'SITP — Access codes',
  },
  {
    path: 'admin/codes/create',
    component: CreateCodesPage,
    canActivate: [rolesGuard(...ADMIN_ROLES)],
    title: 'SITP — Create codes',
  },
  {
    path: 'admin/users',
    loadComponent: placeholderPage,
    canActivate: [rolesGuard(...ADMIN_ROLES)],
    title: 'SITP — Users',
    data: {
      titleKey: 'adminUsers.title',
      textKey: 'adminUsers.text',
      ctaKey: 'adminUsers.cta',
      ctaLink: '/admin',
    },
  },

  { path: 'codes', redirectTo: 'admin/codes', pathMatch: 'full' },
  { path: 'codes/create', redirectTo: 'admin/codes/create', pathMatch: 'full' },
  { path: 'account', redirectTo: 'account/profile', pathMatch: 'full' },
  { path: 'learn', redirectTo: 'my-learning', pathMatch: 'full' },
  { path: 'profile', redirectTo: 'my-learning', pathMatch: 'full' },
  { path: 'admin/courses', redirectTo: 'admin/courses/review', pathMatch: 'full' },

  {
    path: '403',
    loadComponent: errorPage,
    title: 'SITP — Forbidden',
    data: { code: '403', titleKey: 'errors.403.title', textKey: 'errors.403.text' },
  },
  {
    path: '500',
    loadComponent: errorPage,
    title: 'SITP — Server error',
    data: { code: '500', titleKey: 'errors.500.title', textKey: 'errors.500.text' },
  },
  {
    path: '404',
    loadComponent: errorPage,
    title: 'SITP — Not found',
    data: { code: '404', titleKey: 'errors.404.title', textKey: 'errors.404.text' },
  },
  {
    path: '**',
    loadComponent: errorPage,
    title: 'SITP — Not found',
    data: { code: '404', titleKey: 'errors.404.title', textKey: 'errors.404.text' },
  },
];
