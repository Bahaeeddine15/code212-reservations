package ma.uca.code212;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StatistiquesReservationsTest {
    private final LocalDateTime debut = LocalDateTime.of(2026, 12, 15, 9, 0);
    private final Reservation courte = new Reservation(1, "CAM-01", "Equipe A", debut, debut.plusMinutes(30));
    private final Reservation longue = new Reservation(2, "CAM-01", "Equipe B", debut.plusHours(1), debut.plusHours(3));
    private final Reservation casque = new Reservation(3, "VR-01", "Equipe A", debut, debut.plusHours(1));
    private final StatistiquesReservations statistiques =
        new StatistiquesReservations(List.of(courte, longue, casque));

    @Test
    void additionneLesMinutesParMateriel() {
        assertEquals(Map.of("CAM-01", 150L, "VR-01", 60L), statistiques.minutesParMateriel());
    }

    @Test
    void compteLesReservationsParDemandeur() {
        assertEquals(Map.of("Equipe A", 2, "Equipe B", 1), statistiques.nombreParDemandeur());
    }

    @Test
    void calculeLaDureeMoyenneEtLaPlusLongue() {
        assertEquals(70, statistiques.dureeMoyenne());
        assertEquals(Optional.of(longue), statistiques.plusLongue());
    }

    @Test
    void accepteUneListeVide() {
        var vide = new StatistiquesReservations(List.of());
        assertEquals(0, vide.dureeMoyenne());
        assertTrue(vide.plusLongue().isEmpty());
        assertTrue(vide.minutesParMateriel().isEmpty());
    }
}
