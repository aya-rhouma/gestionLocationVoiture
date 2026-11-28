import { Injectable, signal } from '@angular/core';
import { ToastMessage } from './models';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  readonly current = signal<ToastMessage | null>(null);
  private timeoutId: ReturnType<typeof setTimeout> | null = null;

  show(text: string, type: ToastMessage['type'] = 'success'): void {
    this.current.set({ text, type });
    if (this.timeoutId) {
      clearTimeout(this.timeoutId);
    }
    this.timeoutId = setTimeout(() => this.current.set(null), 4200);
  }

  dismiss(): void {
    if (this.timeoutId) {
      clearTimeout(this.timeoutId);
      this.timeoutId = null;
    }
    this.current.set(null);
  }
}
