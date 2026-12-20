package com.transit;

import com.transit.engine.Simulation;
import com.transit.map.CityReport;
import com.transit.map.MapStore;
import com.transit.model.CityMap;
import com.transit.settings.Settings;
import com.transit.ui.MainWindow;
import com.transit.ui.ScenarioChooser;
import com.transit.ui.ScenarioChooser.Choice;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Point d'entrée : choix du scénario, démarrage à froid (SQLite -> RAM), thread du moteur, fenêtre Swing.
 *
 * <p>Avec le bouton Play, une fenêtre propose les scénarios fournis. On peut aussi donner le chemin d'un
 * fichier de scénario en argument (ex. {@code mvn compile exec:java -Dexec.args="mon-scenario.properties"}).
 */
public class Main {

    private static final Path DB_FILE = Path.of("transit.db");

    public static void main(String[] args) throws IOException, InterruptedException, InvocationTargetException {
        Optional<Choice> choice = args.length > 0
                ? Optional.of(new Choice(args[0], Settings.load(Path.of(args[0]))))
                : chooseOnScreen();
        if (choice.isEmpty()) {
            return;
        }
        Settings settings = choice.get().settings();
        System.out.println("[Scénario] " + choice.get().label() + " : " + settings);

        long start = System.nanoTime();
        CityMap map = MapStore.loadOrGenerate(DB_FILE, settings.city(), settings.seed());
        System.out.printf("[Carte] %d nœuds, %d arêtes, %d lignes de bus (%d demandées), chargée en %d ms%n",
                map.nodeCount(), map.edges().size(), map.busLines().size(), settings.city().busLines(),
                (System.nanoTime() - start) / 1_000_000);

        CityMap.GraphProfile profile = map.graphProfile();
        String mostConnected = profile.mostConnected() < 0 ? "aucune"
                : profile.mostConnected() + " (degré " + profile.maxDegree() + ")";
        System.out.printf("[Graphe] Degré moyen : %.2f ; intersection la plus connectée : %s ; culs-de-sac : %d%n",
                profile.averageDegree(), mostConnected, profile.deadEnds());

        // TODO Q9 (FAIT) : statistiques des lignes lues une seule fois en SQL après le chargement de la carte.
        CityReport.Report report = CityReport.generate(DB_FILE);
        System.out.println("[Statistiques SQL des lignes]");
        report.lines().forEach(line -> System.out.printf("Ligne %d : %d arrêts%n", line.line(), line.stops()));
        System.out.printf("Ligne la plus longue : %d (%d nœuds)%n",
                report.longestLine().line(), report.longestLine().nodes());
        Simulation simulation = new Simulation(map, settings);
        Thread engine = simulation.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            engine.interrupt();
            try {
                engine.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "simulation-shutdown"));

        SwingUtilities.invokeLater(() -> new MainWindow(map, simulation, choice.get().label()).setVisible(true));
    }

    /** La fenêtre de choix doit s'afficher sur le thread de l'interface (EDT). */
    private static Optional<Choice> chooseOnScreen() throws InterruptedException, InvocationTargetException {
        AtomicReference<Optional<Choice>> result = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> result.set(ScenarioChooser.choose()));
        return result.get();
    }
}
