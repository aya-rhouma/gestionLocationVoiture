package isims.gestionlocationvoiture.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PeriodeValideValidator implements ConstraintValidator<PeriodeValide, PeriodeRequest> {
    @Override
    public boolean isValid(PeriodeRequest request, ConstraintValidatorContext context) {
        return request == null || request.getDateDebut() == null || request.getDateFin() == null
                || request.getDateFin().isAfter(request.getDateDebut());
    }
}
