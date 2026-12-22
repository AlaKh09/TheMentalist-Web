import { Injectable, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

/** Messages de succès (les erreurs passent par errorInterceptor) */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly snackBar = inject(MatSnackBar);

  succes(message: string): void {
    this.snackBar.open(message, 'OK', { panelClass: 'snack-succes' });
  }

  info(message: string): void {
    this.snackBar.open(message, 'OK');
  }
}
