import { Component, inject } from '@angular/core';
import { NotificationService } from './notification.service';

@Component({
  selector: 'app-toast-host',
  standalone: true,
  template: `
    @if (notifications.current(); as toast) {
      <div class="toast" [class.toast-error]="toast.type === 'error'"
           [class.toast-info]="toast.type === 'info'" role="status">
        <span>{{ toast.text }}</span>
        <button type="button" aria-label="Fermer la notification"
                (click)="notifications.dismiss()">×</button>
      </div>
    }
  `,
})
export class ToastHostComponent {
  readonly notifications = inject(NotificationService);
}
