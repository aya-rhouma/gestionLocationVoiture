import { FormControl, FormGroup } from '@angular/forms';
import { futureStartDateValidator, rentalPeriodValidator } from './date-validators';

describe('rentalPeriodValidator', () => {
  const period = (debut: string, fin: string): FormGroup =>
    new FormGroup({
      debut: new FormControl(debut),
      fin: new FormControl(fin),
    }, { validators: rentalPeriodValidator });

  it('rejects a return date that is not after departure', () => {
    expect(period('2026-06-10', '2026-06-10').hasError('dateOrder')).toBe(true);
  });

  it('rejects a rental longer than 30 days', () => {
    expect(period('2026-06-01', '2026-07-02').hasError('dateRange')).toBe(true);
  });

  it('accepts a valid rental period', () => {
    expect(period('2026-06-10', '2026-06-11').valid).toBe(true);
  });

  it('rejects a departure date in the past', () => {
    const form = period('2000-01-01', '2000-01-02');
    form.addValidators(futureStartDateValidator);
    form.updateValueAndValidity();
    expect(form.hasError('datePast')).toBe(true);
  });
});
