import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { HeaderBar } from './ui/header-bar/header-bar';
import { Breadcrumbs } from './ui/breadcrumbs/breadcrumbs';
import { SideNav } from './ui/side-nav/side-nav';
import { ToastHost } from './ui/toast-host/toast-host';
import { FooterBar } from './ui/footer-bar/footer-bar';
import { SessionExpiredModal } from './ui/session-expired-modal/session-expired-modal';
import { ServerErrorModal } from './ui/server-error-modal/server-error-modal';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, HeaderBar, Breadcrumbs, SideNav, ToastHost, FooterBar, SessionExpiredModal, ServerErrorModal],
  templateUrl: './app.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {}
