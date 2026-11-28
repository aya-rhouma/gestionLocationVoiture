package isims.gestionlocationvoiture.validation;

import java.time.LocalDateTime;

public interface PeriodeRequest {
    LocalDateTime getDateDebut();

    LocalDateTime getDateFin();
}
