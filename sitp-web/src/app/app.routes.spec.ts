import { routes } from './app.routes';

describe('R2 route map', () => {
  const paths = routes
    .map((route) => route.path)
    .filter((path): path is string => path !== undefined);

  it('resolves every public, learner, trainer and admin screen from the map', () => {
    const required = [
      '',
      'courses',
      'categories',
      'categories/:slug',
      'search',
      'courses/:id',
      'playground',
      'trainer/:id',
      'my-learning',
      'learn/:courseId/:chapterId',
      'certificates',
      'payments',
      'account/profile',
      'account/security',
      'account/notifications',
      'profile/:username',
      'trainer',
      'trainer/courses',
      'trainer/courses/new',
      'trainer/courses/:id/manage',
      'trainer/performance',
      'trainer/insights',
      'trainer/payouts',
      'trainer/communications',
      'admin',
      'admin/courses/review',
      'admin/payments',
      'admin/codes',
      'admin/users',
    ];

    for (const path of required) {
      expect(paths, `missing route: ${path}`).toContain(path);
    }
  });

  it('keeps the 404 wildcard last and the error screens resolvable', () => {
    expect(routes.at(-1)?.path).toBe('**');
    expect(paths).toContain('403');
    expect(paths).toContain('404');
    expect(paths).toContain('500');
  });

  it('does not define the same path twice', () => {
    expect(new Set(paths).size).toBe(paths.length);
  });
});
