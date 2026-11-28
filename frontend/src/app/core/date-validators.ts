import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export const rentalPeriodValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const debut = control.get('debut')?.value as string | null;
  const fin = control.get('fin')?.value as string | null;
  if (!debut || !fin) {
    return null;
  }
  if (fin <= debut) {
    return { dateOrder: true };
  }

  const start = new Date(`${debut}T00:00:00`);
  const end = new Date(`${fin}T00:00:00`);
  const days = Math.round((end.getTime() - start.getTime()) / 86_400_000);
  return days < 1 || days > 30 ? { dateRange: true } : null;
};

export const futureStartDateValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const debut = control.get('debut')?.value as string | null;
  if (!debut) {
    return null;
  }
  const now = new Date();
  now.setMinutes(now.getMinutes() - now.getTimezoneOffset());
  return debut < now.toISOString().slice(0, 10) ? { datePast: true } : null;
};

export const dateRangeMessage = (control: AbstractControl): string | null => {
  if (control.hasError('datePast')) {
    return 'La date de départ ne peut pas être dans le passé.';
  }
  if (control.hasError('dateOrder')) {
    return 'La date de retour doit être postérieure à la date de départ.';
  }
  if (control.hasError('dateRange')) {
    return 'La durée doit être comprise entre 1 et 30 jours.';
  }
  return null;
};
