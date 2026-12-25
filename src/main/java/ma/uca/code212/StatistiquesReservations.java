package ma.uca.code212;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** Synthèse d'une liste de réservations (code ajouté pour le TP 4). */
public final class StatistiquesReservations {
    private static final ZoneId FUSEAU = ZoneId.of("Africa/Casablanca");

    private final List<Reservation> reservations;

    public StatistiquesReservations(List<Reservation> reservations) {
        this.reservations = List.copyOf(reservations);
    }

    public Map<String, Long> minutesParMateriel() {
        var minutes = new TreeMap<String, Long>();
        for (var reservation : reservations) {
            long duree = duree(reservation);
            minutes.merge(reservation.materiel(), duree, Long::sum);
        }
        return minutes;
    }

    public Map<String, Integer> nombreParDemandeur() {
        var nombres = new TreeMap<String, Integer>();
        for (var reservation : reservations) {
            nombres.merge(reservation.demandeur(), 1, Integer::sum);
        }
        return nombres;
    }

    public long dureeMoyenne() {
        if (reservations.isEmpty()) {
            return 0;
        }
        long total = 0;
        for (var reservation : reservations) {
            total += duree(reservation);
        }
        return total / reservations.size();
    }

    public Optional<Reservation> plusLongue() {
        Reservation resultat = null;
        for (var reservation : reservations) {
            if (resultat == null || duree(reservation) > duree(resultat)) {
                resultat = reservation;
            }
        }
        return Optional.ofNullable(resultat);
    }

    private static long duree(Reservation reservation) {
        return Duration.between(
            reservation.debut().atZone(FUSEAU), reservation.fin().atZone(FUSEAU)).toMinutes();
    }
}
