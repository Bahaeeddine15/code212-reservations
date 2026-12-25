package ma.uca.code212;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReservationsParMaterielTest {
    private final ServiceReservations service = new ServiceReservations();
    private final LocalDateTime debut = LocalDateTime.of(2026, 12, 15, 9, 0);

    @Test
    void unAutreMaterielEstExclu() {
        var camera = service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("VR-01", "Equipe B", debut, debut.plusHours(1));
        assertEquals(List.of(camera), service.listerParMateriel("CAM-01"));
    }

    @Test
    void uneListeVideEstPossible() {
        service.reserver("VR-01", "Equipe B", debut, debut.plusHours(1));
        assertTrue(service.listerParMateriel("CAM-01").isEmpty());
    }

    @Test
    void unMaterielInconnuEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> service.listerParMateriel("INCONNU"));
        assertThrows(IllegalArgumentException.class, () -> service.listerParMateriel(null));
    }
}
