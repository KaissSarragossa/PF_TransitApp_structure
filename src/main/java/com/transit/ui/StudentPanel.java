package com.transit.ui;

import com.transit.engine.Snapshot;
import com.transit.trip.ServiceArea;
import com.transit.agent.VehicleView;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

/**
 * La boîte « Vos fonctionnalités » du tableau de bord : c'est ici que les questions de
 * développement affichent leurs résultats (voir {@code docs/QUESTIONS.md}).
 *
 * <p>Pour afficher quelque chose : ajoutez une ligne à la liste dans {@link #refresh(Snapshot)}.
 * Si une donnée n'est pas encore dans le {@link Snapshot}, ajoutez-la d'abord dans
 * {@code Snapshot.capture} (thread du moteur), puis lisez-la ici (thread de l'interface).
 */
class StudentPanel extends JPanel {

    private static final Font FONT = new Font("SansSerif", Font.PLAIN, 12);
    /** Largeur du texte, en pixels, pour qu'il passe à la ligne dans la boîte. */
    private static final int TEXT_WIDTH = 210;
    private static final String EMPTY = "Vos fonctionnalités s'afficheront ici. "
            + "Voir docs/QUESTIONS.md et les FAIT Q1 à Q15 dans le code.";

    private final List<JLabel> labels = new ArrayList<>();
    private final ServiceArea.Zone zone;

    StudentPanel(ServiceArea.Zone zone) {
        this.zone = zone;
        setBackground(Palette.BACKGROUND);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Palette.WAITING_BUS),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
    }

    void refresh(Snapshot snapshot) {
        List<String> lines = new ArrayList<>();
        // FAIT Q1 : plus longue attente avant de monter
        lines.add(String.format("Plus longue attente : %.1f min", snapshot.stats().longestWaitMinutes()));
        // FAIT Q2 : clients en attente, ligne par ligne
        snapshot.stats().waitingByLine().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> lines.add("Ligne " + entry.getKey() + " : " + entry.getValue() + " client(s)"));
        // FAIT Q3 : taux d'occupation moyen des bus et bus le plus chargé
        Snapshot.Occupancy occupancy = snapshot.stats().busOccupancy();
        VehicleView busiest = occupancy.busiest();
        String mostLoaded = busiest == null ? "aucun bus"
                : String.format("%s (%d/%d)", busiest.id(), busiest.passengers(), busiest.capacity());
        lines.add(String.format("Occupation moyenne : %.0f %% — plus chargé : %s",
                occupancy.rate() * 100, mostLoaded));
        // TODO Q8 (FAIT) : nombre de clients ayant abandonné.
        lines.add("Clients ayant abandonné : " + snapshot.stats().abandoned());
        // TODO Q9 : statistiques SQL affichées au démarrage dans la console.
        // TODO Q10 (FAIT) : zone calculée une fois au démarrage par BFS.
        lines.add("Zone de " + zone.maxDistance() + " min autour de l'arrêt " + zone.stopId()
                + " : " + zone.intersectionCount() + " intersections");
        // FAIT Q11 : le snapshot contient déjà les événements du plus récent au plus ancien.
        snapshot.events().forEach(event -> lines.add(event.text()));
        show(lines.isEmpty() ? List.of(EMPTY) : lines);
    }

    /** Du HTML de largeur fixe : Swing passe alors à la ligne au lieu de couper le texte. */
    private static String wrapped(String text) {
        return "<html><div style='width:" + TEXT_WIDTH + "px'>" + text + "</div></html>";
    }

    /** Remplace le contenu de la boîte par ces lignes (réutilise les étiquettes existantes). */
    private void show(List<String> lines) {
        while (labels.size() < lines.size()) {
            JLabel label = new JLabel();
            label.setFont(FONT);
            label.setForeground(Palette.TEXT);
            labels.add(label);
            add(label);
        }
        for (int i = 0; i < labels.size(); i++) {
            labels.get(i).setText(i < lines.size() ? wrapped(lines.get(i)) : "");
            labels.get(i).setVisible(i < lines.size());
        }
    }
}
