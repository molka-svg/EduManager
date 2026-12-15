import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

import { Notifications } from './shared/notifications/notifications';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, Notifications],
  template: `
    <router-outlet />
    <app-notifications />
  `,
})
export class App {}
