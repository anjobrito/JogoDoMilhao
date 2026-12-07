package jogodomilhao;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Drives the actual final answer twice, checks that TWO clicks are still
 * required, verifies the million-prize win and both restart/menu actions.
 * No source changes, fake audio or shortcuts to the win callback.
 */
public final class VictorySmoke extends Application {
    private JogoDoMilhao app;
    private Stage window;
    private int wins;

    private void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private void later(double seconds, Runnable action) {
        PauseTransition pause = new PauseTransition(Duration.seconds(seconds));
        pause.setOnFinished(e -> {
            try { action.run(); } catch (Throwable error) { fail(error); }
        });
        pause.play();
    }

    private Object read(Object target, String field) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        return f.get(target);
    }

    private void write(Object target, String field, int value) throws Exception {
        Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.setInt(target, value);
    }

    private Button button(Node node, String name) {
        if (node instanceof Button && ((Button)node).getText().startsWith(name)) {
            return (Button) node;
        }
        if (node instanceof Parent) {
            for (Node child : ((Parent) node).getChildrenUnmodifiable()) {
                Button match = button(child, name);
                if (match != null) return match;
            }
        }
        return null;
    }

    private void exerciseFinalQuestion() {
        try {
            Object game = read(app, "activeGame");
            assertTrue(game != null, "No active game after introduction");
            @SuppressWarnings("unchecked")
            List<JogoDoMilhao.Question> questions =
                    (List<JogoDoMilhao.Question>) read(game, "questions");
            @SuppressWarnings("unchecked")
            List<JogoDoMilhao.Question> pool =
                    (List<JogoDoMilhao.Question>) read(game, "questionPool");
            JogoDoMilhao.Question expert = null;
            for (JogoDoMilhao.Question q : pool) {
                if (q.difficulty == JogoDoMilhao.Difficulty.EXPERT) {
                    expert = q;
                    break;
                }
            }
            assertTrue(expert != null, "No expert question for final round");
            while (questions.size() < 9) questions.add(pool.get(questions.size()));
            if (questions.size() == 9) questions.add(expert);
            else questions.set(9, expert);

            write(game, "currentQuestion", 9);
            Method show = game.getClass().getDeclaredMethod(
                    "showQuestion", int.class, boolean.class);
            show.setAccessible(true);
            show.invoke(game, 9, true);

            // Test the original double-click + 'tem certeza' interaction.
            String[] answerFields = {"btnA", "btnB", "btnC", "btnD"};
            Button correct = (Button) read(game, answerFields[expert.correct - 'A']);
            int oldPrize = (Integer) read(game, "currentPrize");
            correct.fire();
            assertTrue((Boolean) read(game, "awaitingConfirmation"),
                    "First click MUST select and ask 'Tem certeza?'");
            assertTrue((Integer) read(game, "currentPrize") == oldPrize,
                    "First click must never award money");
            assertTrue(correct.getStyle().contains("selected") ||
                            correct.getStyle().contains("#edb937"),
                    "First click must show selected gold answer");

            correct.fire();
            assertTrue(!(Boolean) read(game, "awaitingConfirmation"),
                    "Second click must finish answer confirmation");
            assertTrue((Integer) read(game, "currentPrize") == 1000000,
                    "Correct expert answer must award exactly R$ 1,000,000");

            later(1.8, this::checkVictory);
        } catch (Throwable ex) {
            fail(ex);
        }
    }

    private void checkVictory() {
        try {
            wins++;
            Scene scene = window.getScene();
            Parent root = scene.getRoot();
            root.applyCss();
            root.layout();
            Node card = root.lookup("#victory-card");
            Node title = root.lookup("#victory-title");
            Node ingot = root.lookup("#victory-gold-bar");
            Node confetti = root.lookup("#victory-confetti");
            Button replay = (Button) root.lookup("#victory-play-again");
            Button menu = (Button) root.lookup("#victory-menu");
            assertTrue(card != null && title != null && ingot != null && confetti != null,
                    "Golden celebration screen was not displayed");
            assertTrue(((Label) title).getText().equals("PARABÉNS!"),
                    "Missing congratulations heading");
            assertTrue(ingot.lookup("#victory-gold-stamp") != null,
                    "The gold bar must display 1 MILHÃO");
            assertTrue(((javafx.scene.layout.Pane) confetti).getChildren().size() >= 50,
                    "Confetti should be falling in the victory scene");
            assertTrue(replay != null && menu != null,
                    "Victory screen must offer replay and menu");

            // Verify visual bounds at the screen formats used by connected TVs.
            window.setFullScreen(false);
            window.setWidth(1280);
            window.setHeight(720);
            later(0.4, () -> {
                Bounds b = card.localToScene(card.getBoundsInLocal());
                assertTrue(b.getMinX() >= -5 && b.getMaxX() <= scene.getWidth() + 5
                                && b.getMinY() >= -5 && b.getMaxY() <= scene.getHeight() + 5,
                        "Victory screen clipped at 720p: " + b);
                savePreview(scene, wins);
                if (wins == 1) {
                    replay.fire();
                    later(3.4, () -> {
                        try {
                            assertTrue(read(app, "activeGame") != null,
                                    "Replay didn't create a new game");
                            Button answer = button(window.getScene().getRoot(), "A)");
                            assertTrue(answer != null && !answer.isDisabled(),
                                    "Replay did not return to a playable question");
                            System.out.println("PASS: Victory replay returned to a fresh round.");
                            exerciseFinalQuestion();
                        } catch (Throwable err) { fail(err); }
                    });
                } else {
                    menu.fire();
                    later(0.3, () -> {
                        assertTrue(window.getScene().getRoot() instanceof BorderPane,
                                "Victory menu didn't return to splash screen");
                        assertTrue(button(window.getScene().getRoot(), "INICIO") != null,
                                "Splash screen missing after win");
                        System.out.println("PASS: Two-click final answer, winner art, confetti, 720p, replay and menu.");
                        exit(0);
                    });
                }
            });
        } catch (Throwable ex) { fail(ex); }
    }

    private void savePreview(Scene scene, int turn) {
        try {
            java.io.File folder = new java.io.File("build/hud-previews");
            if (!folder.exists() && !folder.mkdirs())
                throw new java.io.IOException("Cannot create preview folder");
            javafx.scene.image.WritableImage shot = scene.snapshot(null);
            javax.imageio.ImageIO.write(
                    javafx.embed.swing.SwingFXUtils.fromFXImage(shot, null),
                    "png", new java.io.File(folder, "victory-" + turn + "-720p.png"));
        } catch (Exception e) { throw new AssertionError("Cannot capture victory image", e); }
    }

    @Override
    public void start(Stage stage) {
        window = stage;
        try {
            app = new JogoDoMilhao();
            app.start(stage);
            Button begin = button(window.getScene().getRoot(), "INICIO");
            assertTrue(begin != null, "Start button missing");
            begin.fire();
            later(3.4, this::exerciseFinalQuestion);
        } catch (Throwable e) { fail(e); }
    }

    private void exit(int status) {
        window.close();
        Platform.exit();
        System.exit(status);
    }

    private void fail(Throwable e) {
        e.printStackTrace();
        exit(1);
    }

    public static void main(String[] args) { launch(args); }
}
