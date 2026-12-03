import { Routes } from '@angular/router';
import { LoginPage } from './pages/login/login';
import { RegisterPage } from './pages/register/register';
import { WelcomePage } from './pages/welcome/welcome';
import { ForgotPasswordPage } from './pages/forgot-password/forgot-password';
import { VerifyEmailPage } from './pages/verify-email/verify-email';
import { DashboardPage } from './pages/dashboard/dashboard';
import { authGuard, rolesGuard } from './core/auth.guard';

const ADMIN_ROLES = ['BOSS', 'ADMIN_ASSISTANT'];

const landingPage = () =>
  import('./pages/landing/landing').then((m) => m.LandingPage);
const catalogPage = () =>
  import('./pages/catalog/catalog').then((m) => m.CatalogPage);
const courseDetailPage = () =>
  import('./pages/course-detail/course-detail').then((m) => m.CourseDetailPage);
const learnPage = () =>
  import('./pages/learn/learn').then((m) => m.LearnPage);
const placeholderPage = () =>
  import('./pages/placeholder/placeholder').then((m) => m.PlaceholderPage);
const notificationsPage = () =>
  import('./pages/notifications/notifications').then((m) => m.NotificationsPage);
const adminDashboardPage = () =>
  import('./pages/admin-dashboard/admin-dashboard').then((m) => m.AdminDashboardPage);
const adminActivityPage = () =>
  import('./pages/admin-activity/admin-activity').then((m) => m.AdminActivityPage);
const adminUsersPage = () =>
  import('./pages/admin-users/admin-users').then((m) => m.AdminUsersPage);
const adminPerformancePage = () =>
  import('./pages/admin-performance/admin-performance').then((m) => m.AdminPerformancePage);
const adminCertificatesPage = () =>
  import('./pages/admin-certificates/admin-certificates').then((m) => m.AdminCertificatesPage);
const verifyCertificatePage = () =>
  import('./pages/verify-certificate/verify-certificate').then((m) => m.VerifyCertificatePage);
const errorPage = () =>
  import('./pages/error-page/error-page').then((m) => m.ErrorPage);

export const routes: Routes = [
  { path: '', loadComponent: landingPage, title: 'SITP — Learn' },
  { path: 'login', component: LoginPage, title: 'SITP — Sign in' },
  { path: 'register', component: RegisterPage, title: 'SITP — Create account' },
  { path: 'forgot-password', component: ForgotPasswordPage, title: 'SITP — Forgot password' },
  { path: 'verify-email', component: VerifyEmailPage, title: 'SITP — Verify email' },
  { path: 'welcome', component: WelcomePage, title: 'SITP — Welcome' },
  { path: 'verify/:serial', loadComponent: verifyCertificatePage, title: 'SITP — Certificate' },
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
  { path: 'courses', loadComponent: catalogPage, title: 'SITP — Courses' },
  {
    path: 'categories',
    loadComponent: () => import('./pages/categories/categories').then((m) => m.CategoriesPage),
    title: 'SITP — Categories',
  },
  {
    path: 'categories/:slug',
    loadComponent: () => import('./pages/category/category').then((m) => m.CategoryPage),
    title: 'SITP — Category',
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
    path: 'playground',
    loadComponent: () =>
      import('./pages/playground/playground').then((m) => m.PlaygroundPage),
    title: 'SITP — Code playground',
  },
  {
    path: 'my-learning',
    component: DashboardPage,
    canActivate: [authGuard],
    title: 'SITP — My learning',
  },
  { path: 'dashboard', redirectTo: 'my-learning', pathMatch: 'full' },
  {
    path: 'learn/:courseId/:chapterId',
    loadComponent: learnPage,
    canActivate: [authGuard],
    title: 'SITP — Learning',
  },
  {
    path: 'certificates',
    loadComponent: () =>
      import('./pages/my-certificates/my-certificates').then((m) => m.MyCertificatesPage),
    canActivate: [authGuard],
    title: 'SITP — Certificates',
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
    loadComponent: notificationsPage,
    canActivate: [authGuard],
    title: 'SITP - Notifications',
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
    loadComponent: () =>
      import('./pages/trainer-public/trainer-public').then((m) => m.TrainerPublicPage),
    title: 'SITP — Instructor',
  },

  {
    path: 'admin',
    loadComponent: adminDashboardPage,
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
    loadComponent: () =>
      import('./pages/payments-queue/payments-queue').then((m) => m.PaymentsQueuePage),
    canActivate: [rolesGuard(...ADMIN_ROLES)],
    title: 'SITP — Payments queue',
  },
  {
    path: 'admin/codes',
    loadComponent: () =>
      import('./pages/codes-list/codes-list').then((m) => m.CodesListPage),
    canActivate: [rolesGuard(...ADMIN_ROLES)],
    title: 'SITP — Access codes',
  },
  {
    path: 'admin/codes/create',
    loadComponent: () =>
      import('./pages/create-codes/create-codes').then((m) => m.CreateCodesPage),
    canActivate: [rolesGuard(...ADMIN_ROLES)],
    title: 'SITP — Create codes',
  },
  {
    path: 'admin/users',
    loadComponent: adminUsersPage,
    canActivate: [rolesGuard(...ADMIN_ROLES)],
    title: 'SITP — Users',
  },
  {
    path: 'admin/performance',
    loadComponent: adminPerformancePage,
    canActivate: [rolesGuard('BOSS')],
    title: 'SITP — Performance',
  },
  {
    path: 'admin/certificates',
    loadComponent: adminCertificatesPage,
    canActivate: [rolesGuard('BOSS')],
    title: 'SITP — Certificates',
  },
  {
    path: 'admin/activity',
    loadComponent: adminActivityPage,
    canActivate: [rolesGuard('BOSS')],
    title: 'SITP — Action history',
  },
  {
    path: 'admin/categories',
    loadComponent: () =>
      import('./pages/admin-categories/admin-categories').then((m) => m.AdminCategoriesPage),
    canActivate: [rolesGuard('BOSS')],
    title: 'SITP — Categories',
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
