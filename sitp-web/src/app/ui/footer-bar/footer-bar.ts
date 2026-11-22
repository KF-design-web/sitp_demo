import { ChangeDetectionStrategy, Component } from '@angular/core';
import { BRAND } from '../../core/brand';

@Component({
  selector: 'app-footer-bar',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <footer class="mt-12 border-t border-line bg-surface">
      <div
        class="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-2 px-8 py-6 text-xs text-muted md:px-4"
      >
        <p>{{ brand.fullName }} · {{ brand.shortName }}</p>
        <p>© {{ year }}</p>
      </div>
    </footer>
  `,
})
export class FooterBar {
  protected readonly brand = BRAND;
  protected readonly year = new Date().getFullYear();
}
