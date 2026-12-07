package jogodomilhao;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Automated smoke test for a real JavaFX window under a virtual X11 display.
 * It does not replace a user acceptance test on Windows/NetBeans.
 */
public final class GuiSmoke extends Application {
    private JogoDoMilhao game;
    private Stage window;

    private static void expect(boolean yes, String message) {
        if (!yes) throw new AssertionError(message);
    }

    private static void collect(Node parent, List<Node> nodes) {
        nodes.add(parent);
        if (parent instanceof Parent) {
            for (Node child : ((Parent) parent).getChildrenUnmodifiable()) {
                collect(child, nodes);
            }
        }
    }

    private List<Node> allNodes() {
        List<Node> nodes = new ArrayList<>();
        collect(window.getScene().getRoot(), nodes);
        return nodes;
    }

    private Button button(String prefix) {
        for (Node node : allNodes()) {
            if (node instanceof Button && ((Button) node).getText().startsWith(prefix)) {
                return (Button) node;
            }
        }
        throw new AssertionError("Missing game button: " + prefix);
    }

    private void assertNoWhiteFrame(String label) {
        String style = button(label).getStyle();
        expect(style != null && !style.contains("-fx-border-color: white")
                        && style.contains("-fx-background-insets:")
                        && style.contains("-fx-border-color:"),
                "White outline or incomplete style on button " + label + ": " + style);
    }

    private Label question() {
        for (Node node : allNodes()) {
            if (node instanceof Label
                    && node.getStyle() != null
                    && node.getStyle().contains("#163467")) {
                return (Label) node;
            }
        }
        throw new AssertionError("Missing question label");
    }

    @SuppressWarnings("unchecked")
    private ComboBox<String> language() {
        for (Node node : allNodes()) {
            if (node instanceof ComboBox) return (ComboBox<String>) node;
        }
        throw new AssertionError("Missing language selector");
    }

    private void later(double seconds, Runnable callback) {
        PauseTransition pause = new PauseTransition(Duration.seconds(seconds));
        pause.setOnFinished(event -> {
            try {
                callback.run();
            } catch (Throwable error) {
                fail(error);
            }
        });
        pause.play();
    }

    @Override
    public void start(Stage stage) {
        this.window = stage;
        try {
            this.game = new JogoDoMilhao();
            game.start(window);
            expect(window.isShowing(), "Start window not shown");
            expect(window.getScene().getRoot() instanceof BorderPane,
                    "Start scene is not a BorderPane");
            BorderPane presentation = (BorderPane) window.getScene().getRoot();
            expect(presentation.getBackground() != null
                            && !presentation.getBackground().getImages().isEmpty(),
                    "Welcome artwork did not load");
            javafx.scene.image.Image displayedArtwork =
                    presentation.getBackground().getImages().get(0).getImage();
            // The test creates a 3x3 customized PNG; the bundled JPG is larger.
            // JavaFX 8 lacks Image.getUrl(), so check which pixels were loaded.
            expect(displayedArtwork.getWidth() == 3 && displayedArtwork.getHeight() == 3,
                    "User's local PNG must be preferred over bundled JPG");
            System.out.println("PASS: Personalized PNG welcome artwork takes precedence.");

            assertNoWhiteFrame("INICIO");
            assertNoWhiteFrame("SAIR");
            for (String name : new String[]{"INICIO", "SAIR"}) {
                Button menuButton = button(name);
                String style = menuButton.getStyle();
                expect(style.contains("-fx-font-family: 'Arial Black'")
                                && style.contains("linear-gradient")
                                && style.contains("#48270c"),
                        "Welcome button lost metallic gold style: " + name);
                expect(menuButton.getOnMouseEntered() != null
                                && menuButton.getOnMouseExited() != null
                                && menuButton.getOnMousePressed() != null
                                && menuButton.getOnMouseReleased() != null,
                        "Metallic button hover/press feedback missing: " + name);
            }
            expect(button("INICIO").getWidth() == 170
                            && button("INICIO").getHeight() == 51,
                    "Start button size must match reference proportions");
            expect(button("SAIR").getWidth() == 170
                            && button("SAIR").getHeight() == 51,
                    "Exit button size must match reference proportions");
            expect(button("INICIO").getParent() instanceof javafx.scene.layout.HBox,
                    "Start menu buttons must be on the same horizontal row");
            javafx.scene.layout.HBox startMenu =
                    (javafx.scene.layout.HBox) button("INICIO").getParent();
            expect(startMenu.getChildren().contains(button("SAIR")),
                    "Both welcome buttons must be in the same horizontal menu");
            expect(Math.abs(startMenu.getLayoutX() - (
                    (window.getScene().getWidth() - 468) / 2.0 - 22)) <= 2,
                    "Welcome menu horizontal alignment changed");
            expect(Math.abs(startMenu.getLayoutY()
                    - window.getScene().getHeight() * 0.806) <= 2,
                    "Welcome menu vertical alignment changed");
            ComboBox<String> startLanguage = language();
            expect(startLanguage.getLayoutX() >= window.getScene().getWidth() * 0.65
                            && startLanguage.getLayoutY() > startMenu.getLayoutY(),
                    "Language selector must sit in the lower-right corner");
            expect(startLanguage.getItems().size() == 2,
                    "Both language options must remain available");
            expect(startLanguage.getStyle().contains("#c2943a")
                            && startLanguage.getStyle().contains("linear-gradient")
                            && startLanguage.getButtonCell() != null
                            && startLanguage.getButtonCell().getStyle().contains("Arial Black"),
                    "Welcome language selector lost blue-gold metallic finish");
            button("INICIO").fire();
            later(3.4, () -> {
                expect(window.getScene().getRoot() instanceof javafx.scene.layout.StackPane,
                        "Premium animated HUD not installed");
                for (String label : new String[]{
                        "A)", "B)", "C)", "D)", "50:50", "Pular",
                        "Universitários", "Desistir"}) {
                    assertNoWhiteFrame(label);
                }
                expect(button("Pular").getGraphic() != null
                                && button("Universitários").getGraphic() != null
                                && button("50:50").getGraphic() != null
                                && button("Desistir").getGraphic() != null,
                        "Vector lifeline illustrations missing");
                javafx.scene.control.ScrollPane questionScroll = null;
                for (Node node : allNodes()) {
                    if (node instanceof javafx.scene.control.ScrollPane) {
                        questionScroll = (javafx.scene.control.ScrollPane) node;
                        break;
                    }
                }
                expect(questionScroll != null && questionScroll.isFitToWidth()
                                && questionScroll.getVbarPolicy()
                                        == javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED,
                        "Questions and answers lack adaptive scrolling fallback");
                String firstQuestion = question().getText();
                expect(!firstQuestion.isEmpty() && !firstQuestion.contains("Carregando"),
                        "No initial question after transition");
                expect(!button("Pular").isDisabled(),
                        "Skip unavailable at round start");
                button("Pular").fire();
                String nextQuestion = question().getText();
                expect(!firstQuestion.equals(nextQuestion),
                        "Skip did not replace question");
                expect(button("Pular").getText().contains("(1)"),
                        "Skip count did not decrease");

                button("50:50").fire();
                int disabledAnswers = 0;
                for (String label : new String[]{"A)", "B)", "C)", "D)"}) {
                    if (button(label).isDisabled()) disabledAnswers++;
                }
                expect(disabledAnswers == 2, "50:50 must disable exactly two options");
                expect(!language().isDisabled(), "Language selection unavailable");
                language().setValue("English");
                later(3.4, () -> {
                    expect(!question().getText().contains("Carregando"),
                            "Language change did not load questions");
                    expect(button("Pular").getText().contains("(2)"),
                            "Skip count not restored after language change");
                    expect(!button("50:50").isDisabled(),
                            "50:50 not restored after language change");
                    expect(!button("Desistir").isDisabled(),
                            "Exit unavailable during active question");
                    System.out.println("PASS: Game start, transition, skip, 50:50, language switch and reset.");
                    String pendingQuestion = question().getText();
                    String[] answerTexts = null;
                    try {
                        java.util.List<String> lines = java.nio.file.Files.readAllLines(
                                java.nio.file.Paths.get("questions_EN.txt"),
                                java.nio.charset.StandardCharsets.UTF_8);
                        for (String line : lines) {
                            String[] parts = line.split("\\|", -1);
                            if (parts.length == 7 && parts[1].trim().equals(pendingQuestion)) {
                                answerTexts = new String[]{parts[2], parts[3], parts[4], parts[5]};
                                String answer = answerTexts[parts[6].trim().charAt(0) - 'A'];
                                Button matching = null;
                                for (String label : new String[]{"A)", "B)", "C)", "D)"}) {
                                    Button candidate = button(label);
                                    if (candidate.getText().equals(label.substring(0, 1) + ") " + answer)) {
                                        matching = candidate;
                                        break;
                                    }
                                }
                                expect(matching != null, "Correct answer not displayed among options");
                                matching.fire();
                                expect(!matching.getStyle().contains("-fx-border-color: white"),
                                        "Selected answer must not reintroduce white frame");
                                matching.fire();
                                String prizeText = null;
                                for (Node node : allNodes()) {
                                    if (node instanceof Label && ((Label) node).getText().startsWith("Prêmio atual:")) {
                                        prizeText = ((Label) node).getText();
                                    }
                                }
                                expect(prizeText != null && prizeText.contains("1.000"),
                                        "Correct answer must award first prize");
                                later(4.0, () -> {
                                    expect(!question().getText().equals(pendingQuestion),
                                            "Next question did not appear after correct answer");
                                    expect(button("Pular").getText().contains("(2)"),
                                            "Skipped count changed on regular progression");
                                    System.out.println("PASS: Double-click confirmation, correct prize and next round.");
                                    testHudResolution(1280, 720, () ->
                                        testHudResolution(1024, 768, () ->
                                            testHudResolution(1920, 1080, () ->
                                                testHudResolution(3840, 2160, () ->
                                                    testSmallScreenLongQuestion(this::gameExit)
                                                )
                                            )
                                        )
                                    );
                                });
                                return;
                            }
                        }
                    } catch (java.io.IOException err) {
                        throw new RuntimeException(err);
                    }
                    throw new AssertionError("Current English question missing from bank");
                });
            });
        } catch (Throwable error) {
            fail(error);
        }
    }

    private javafx.scene.control.ScrollPane questionScroller() {
        for (Node node : allNodes()) {
            if (node instanceof javafx.scene.control.ScrollPane) {
                return (javafx.scene.control.ScrollPane) node;
            }
        }
        throw new AssertionError("Question viewport missing");
    }

    private void captureHud(int width, int height) {
        if (width > 1920) return; // Limit screenshot memory, still test 4K layout.
        try {
            java.io.File folder = new java.io.File("build/hud-previews");
            if (!folder.exists() && !folder.mkdirs()) {
                throw new java.io.IOException("Cannot create screenshot directory");
            }
            javafx.scene.image.WritableImage shot = window.getScene().snapshot(null);
            javax.imageio.ImageIO.write(
                    javafx.embed.swing.SwingFXUtils.fromFXImage(shot, null),
                    "png", new java.io.File(folder, "hud-" + width + "x" + height + ".png"));
        } catch (Exception ex) {
            throw new AssertionError("Unable to save resolution preview", ex);
        }
    }

    private void testHudResolution(int width, int height, Runnable next) {
        window.setFullScreen(false);
        window.setWidth(width);
        window.setHeight(height);
        later(0.7, () -> {
            Parent root = window.getScene().getRoot();
            root.applyCss();
            root.layout();
            javafx.scene.control.ScrollPane scroll = questionScroller();
            double viewportWidth = scroll.getViewportBounds().getWidth();
            double viewportHeight = scroll.getViewportBounds().getHeight();
            expect(viewportWidth > 260 && viewportHeight > 100,
                    "Question viewport is too small at " + width + "x" + height);
            expect(scroll.getHbarPolicy()
                    == javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER,
                    "Horizontal question scrolling is unacceptable");
            expect(question().isWrapText(), "Question must wrap rather than clip");
            double max = scroll.getContent().getLayoutBounds().getWidth();
            expect(max <= viewportWidth + 4,
                    "Question panel exceeds available width at " + width + "x" + height
                            + " (panel=" + max + ", viewport=" + viewportWidth + ")");
            for (String label : new String[]{"A)", "B)", "C)", "D)"}) {
                Button answer = button(label);
                expect(answer.isWrapText() && answer.getWidth() > 250,
                        "Answer not legible at " + width + "x" + height + ": " + label);
                expect(answer.getBoundsInParent().getMaxX() <= max + 2,
                        "Answer extends beyond its scroll-safe panel: " + label);
            }
            expect(button("Pular").getGraphic() != null,
                    "Vector skip icon lost after changing resolution");
            captureHud(width, height);
            System.out.println("PASS: HUD viewport and all answers at "
                    + width + "x" + height + ", viewport=" + viewportWidth + "x" + viewportHeight);
            next.run();
        });
    }

    private void testSmallScreenLongQuestion(Runnable next) {
        Label label = question();
        String original = label.getText();
        Button[] answers = {button("A)"), button("B)"), button("C)"), button("D)")};
        String[] text = new String[4];
        for (int i = 0; i < answers.length; i++) text[i] = answers[i].getText();
        label.setText("Pergunta longa de teste de legibilidade em telas menores: "
                + "este enunciado deve continuar visível por completo, em múltiplas linhas, "
                + "sem desaparecer atrás do cronômetro ou da escada de prêmios, "
                + "inclusive em televisores de resolução reduzida.");
        for (int i = 0; i < answers.length; i++) {
            answers[i].setText(text[i] + " — complemento de teste para verificar o ajuste "
                    + "automático de textos longos sem cortes visuais de respostas.");
        }
        window.setFullScreen(false);
        window.setWidth(800);
        window.setHeight(600);
        later(0.8, () -> {
            javafx.scene.control.ScrollPane scroller = questionScroller();
            expect(scroller.getViewportBounds().getHeight() > 90,
                    "Long question viewport disappeared at 800x600");
            expect(scroller.getVbarPolicy()
                    == javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED,
                    "Missing vertical scroll fallback");
            scroller.setVvalue(1.0);
            later(0.3, () -> {
                expect(button("D)").getWidth() > 250 && button("D)").isWrapText(),
                        "Last answer is not accessible in a long question");
                label.setText(original);
                for (int i = 0; i < answers.length; i++) {
                    answers[i].setText(text[i]);
                }
                scroller.setVvalue(0.0);
                System.out.println("PASS: Long question and long answers remain scroll-accessible on 800x600");
                next.run();
            });
        });
    }

    private void gameExit() {
        window.close();
        Platform.exit();
        System.exit(0);
    }

    private void fail(Throwable error) {
        error.printStackTrace();
        try { window.close(); } catch (Exception ignored) {}
        Platform.exit();
        System.exit(1);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
