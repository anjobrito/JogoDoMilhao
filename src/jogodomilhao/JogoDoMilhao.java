package jogodomilhao;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCombination;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Jogo do Milhão - versão JavaFX 8
 *
 * Arquivo completo com as correções solicitadas: - pular não altera prize e não
 * mostra transição - highlight só no acerto - timer pausado ao clicar
 * Universitários - timer pausado ao selecionar uma alternativa (primeiro
 * clique) - transição mostra valor da rodada atual
 *
 * Ajuste paths/sons/perguntas conforme seu ambiente.
 */
public class JogoDoMilhao extends Application {

    // ------- Inner Question -------
    public enum Difficulty {
        EASY, MEDIUM, HARD, EXPERT
    }

    public static class Question {

        String text, a, b, c, d;
        char correct;
        Difficulty difficulty;
        boolean used;

        public Question(String text, String a, String b, String c, String d, char correct) {
            this(text, a, b, c, d, correct, Difficulty.MEDIUM);
        }

        public Question(String text, String a, String b, String c, String d, char correct, Difficulty difficulty) {
            this.text = text;
            this.a = a;
            this.b = b;
            this.c = c;
            this.d = d;
            this.correct = correct;
            this.difficulty = difficulty;
            this.used = false;
        }
    }

    // fields
    private Stage primaryStage;
    private Scene startScene;
    private MediaPlayer introPlayer, clickPlayer, terrorPlayer, errorPlayer, correctPlayer, areYouSurePlayer, transitionPlayer;
    private String chosenLanguage = "pt";

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        prepareSounds();
        showStartScreen();
    }

    /**
     * Load media from classpath first (NetBeans build/classes or a packaged JAR),
     * falling back to the project/resource folders when running from source.
     * JavaFX Media requires a file or supported URI, so JAR resources are copied
     * to a temporary local file before playback.
     */
    private String locateSound(String name) {
        // Preserve the original behavior: custom sounds in the project
        // directory take precedence over packaged defaults.
        Path workDir = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath();
        Path[] localLocations = {
            workDir.resolve("sounds").resolve(name),
            workDir.resolve("src/jogodomilhao/sounds").resolve(name),
            workDir.resolve("src/sounds").resolve(name),
            workDir.resolve("../sounds").resolve(name)
        };
        for (Path candidate : localLocations) {
            if (Files.isRegularFile(candidate)) {
                return candidate.toUri().toString();
            }
        }

        // NetBeans / packaged JAR fallback when started outside the project folder.
        String[] classpathLocations = {
            "/jogodomilhao/sounds/" + name,
            "/sounds/" + name
        };
        for (String resource : classpathLocations) {
            URL url = getClass().getResource(resource);
            if (url == null) continue;
            try {
                if ("file".equalsIgnoreCase(url.getProtocol())) {
                    return Paths.get(url.toURI()).toUri().toString();
                }
                Path extracted = Files.createTempFile("jogodomilhao-audio-", "-" + name);
                extracted.toFile().deleteOnExit();
                try (java.io.InputStream stream = url.openStream()) {
                    Files.copy(stream, extracted, StandardCopyOption.REPLACE_EXISTING);
                }
                return extracted.toUri().toString();
            } catch (Exception ex) {
                System.err.println("Falha ao preparar áudio " + resource + ": " + ex.getMessage());
            }
        }
        System.err.println("Áudio não encontrado: " + name
                + " (diretório de execução: " + workDir + ")");
        return null;
    }

    private MediaPlayer loadSound(String name, boolean repeat) {
        String source = locateSound(name);
        if (source == null) return null;
        try {
            MediaPlayer player = new MediaPlayer(new Media(source));
            if (repeat) player.setCycleCount(MediaPlayer.INDEFINITE);
            player.setOnError(() -> System.err.println("Falha no áudio " + name
                    + ": " + player.getError()));
            return player;
        } catch (Exception ex) {
            System.err.println("Não foi possível abrir " + name + ": " + ex.getMessage());
            return null;
        }
    }

    private void prepareSounds() {
        introPlayer = loadSound("intro.mp3", true);
        clickPlayer = loadSound("click.mp3", false); // Optional: file may not exist.
        terrorPlayer = loadSound("terror.mp3", false);
        errorPlayer = loadSound("error.mp3", false);
        correctPlayer = loadSound("correct.mp3", false);
        areYouSurePlayer = loadSound("areyousure.mp3", false);
        transitionPlayer = loadSound("transition.mp3", false);
    }

    // Start screen: keep the custom background and match the reference layout.
    private void showStartScreen() {
        BorderPane root = new BorderPane();
        root.setPadding(Insets.EMPTY);
        applyStartScreenBackground(root);

        // The logo is already part of the user's splash image. Only show a text
        // fallback when no image was found, so it is never drawn twice.
        if (root.getBackground() == null
                || root.getBackground().getImages().isEmpty()) {
            Label fallbackTitle = new Label("JOGO DO MILHÃO");
            fallbackTitle.setFont(Font.font("Arial Black", FontWeight.BOLD, 46));
            fallbackTitle.setTextFill(Color.GOLD);
            BorderPane.setAlignment(fallbackTitle, Pos.CENTER);
            root.setTop(fallbackTitle);
        }

        // Pane honors explicit responsive position bindings (AnchorPane would
        // relocate managed children and reject writes to bound layoutX/Y).
        Pane overlay = new Pane();
        root.setCenter(overlay);

        Button btnStart = createMenuButton("INICIO");
        Button btnExit = createMenuButton("SAIR");

        // Two flat red buttons, centered horizontally near the bottom.
        HBox menu = new HBox(128, btnStart, btnExit);
        menu.setAlignment(Pos.CENTER);
        menu.setPrefSize(468, 51);
        menu.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        menu.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        menu.layoutXProperty().bind(
                overlay.widthProperty().subtract(menu.widthProperty()).divide(2).subtract(22));
        menu.layoutYProperty().bind(overlay.heightProperty().multiply(0.806));

        // Language selector stays independent of the central buttons.
        ComboBox<String> cmbLang = new ComboBox<>();
        cmbLang.getItems().addAll("Português 🇧🇷", "English 🇺🇸");
        cmbLang.setPromptText("language");
        if ("en".equals(chosenLanguage)) {
            cmbLang.setValue("English 🇺🇸");
        }
        cmbLang.setPrefSize(232, 32);
        cmbLang.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        // Blue steel and a muted gold bezel to echo the original logo.
        cmbLang.setStyle("-fx-background-color: "
                + "linear-gradient(to bottom, #3b5288 0%, #182e63 30%, #071536 100%);"
                + " -fx-background-radius: 7; -fx-background-insets: 0;"
                + " -fx-border-color: #c2943a; -fx-border-width: 1.5;"
                + " -fx-border-radius: 7; -fx-border-insets: 0;"
                + " -fx-focus-color: transparent; -fx-faint-focus-color: transparent;"
                + " -fx-mark-color: #f9d66d; -fx-cursor: hand;"
                + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.45), 8, 0.25, 0, 3);");
        ListCell<String> selectedLanguage = new ListCell<String>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? "IDIOMA / LANGUAGE" : value);
            }
        };
        selectedLanguage.setStyle("-fx-background-color: transparent;"
                + " -fx-text-fill: #ffe4a3; -fx-font-family: 'Arial Black';"
                + " -fx-font-size: 12px; -fx-font-weight: bold;"
                + " -fx-padding: 0 4 0 9;");
        cmbLang.setButtonCell(selectedLanguage);
        cmbLang.layoutXProperty().bind(
                overlay.widthProperty().subtract(272.0));
        cmbLang.layoutYProperty().bind(
                overlay.heightProperty().subtract(76.0));

        cmbLang.setOnAction(e -> {
            if (cmbLang.getValue() == null) return;
            playClick();
            chosenLanguage = cmbLang.getValue().startsWith("English") ? "en" : "pt";
        });

        btnStart.setOnAction(e -> {
            playClick();
            if (introPlayer != null) {
                introPlayer.stop();
            }
            showGameScreen(chosenLanguage);
        });
        btnExit.setOnAction(e -> {
            playClick();
            if (introPlayer != null) {
                introPlayer.stop();
            }
            primaryStage.close();
        });

        overlay.getChildren().addAll(menu, cmbLang);
        startScene = new Scene(root, 1100, 700);
        primaryStage.setScene(startScene);
        primaryStage.setTitle("Jogo do Milhão");
        primaryStage.setFullScreen(true);
        primaryStage.setFullScreenExitHint("");
        primaryStage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        primaryStage.show();
        if (introPlayer != null) {
            introPlayer.play();
        }
    }

    /**
     * Keep the original welcome artwork visible in NetBeans and in packaged
     * builds, independently of the current working directory.
     */
    private void applyStartScreenBackground(BorderPane root) {
        // Order matters: the locally customized PNG must not be masked
        // by the default JPG present in the repository/classpath.
        Path workDir = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath();
        List<URL> candidates = new ArrayList<>();

        Path[] localPngs = {
            workDir.resolve("src/jogodomilhao/images/show_do_milhao_start.png"),
            workDir.resolve("jogodomilhao/images/show_do_milhao_start.png"),
            workDir.resolve("images/show_do_milhao_start.png"),
            workDir.resolve("src/images/show_do_milhao_start.png")
        };
        for (Path path : localPngs) {
            if (Files.isRegularFile(path)) {
                try { candidates.add(path.toUri().toURL()); }
                catch (Exception e) { System.err.println("Imagem PNG: " + e.getMessage()); }
            }
        }

        URL classpathPng = getClass().getResource(
                "/jogodomilhao/images/show_do_milhao_start.png");
        if (classpathPng != null) candidates.add(classpathPng);

        Path[] localJpgs = {
            workDir.resolve("src/jogodomilhao/images/show_do_milhao_start.jpg"),
            workDir.resolve("jogodomilhao/images/show_do_milhao_start.jpg"),
            workDir.resolve("images/show_do_milhao_start.jpg"),
            workDir.resolve("src/images/show_do_milhao_start.jpg")
        };
        for (Path path : localJpgs) {
            if (Files.isRegularFile(path)) {
                try { candidates.add(path.toUri().toURL()); }
                catch (Exception e) { System.err.println("Imagem JPG: " + e.getMessage()); }
            }
        }
        URL classpathJpg = getClass().getResource(
                "/jogodomilhao/images/show_do_milhao_start.jpg");
        if (classpathJpg != null) candidates.add(classpathJpg);

        for (URL candidate : candidates) {
            try {
                Image image = new Image(candidate.toExternalForm(), false);
                if (!image.isError() && image.getWidth() > 0 && image.getHeight() > 0) {
                    root.setBackground(new Background(new BackgroundImage(
                            image,
                            BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT,
                            BackgroundPosition.CENTER,
                            new BackgroundSize(100, 100, true, true, false, true)
                    )));
                    System.out.println("Imagem de apresentação carregada: " + candidate);
                    return;
                }
                System.err.println("Imagem inválida: " + candidate);
            } catch (Exception e) {
                System.err.println("Falha ao abrir imagem " + candidate + ": " + e.getMessage());
            }
        }
        System.err.println("Imagem de apresentação não encontrada ou inválida.");
        root.setStyle("-fx-background-color: linear-gradient(to bottom, #001850, #000a24);");
    }

    private Button createMenuButton(String text) {
        Button b = new Button(text);
        b.setFont(Font.font("Arial Black", FontWeight.BOLD, 18));
        b.setTextFill(Color.web("#19294c"));
        b.setPrefSize(170, 51);
        b.setMinSize(170, 51);
        b.setMaxSize(170, 51);

        String normal = metallicMenuButtonStyle(false, false);
        String hovered = metallicMenuButtonStyle(true, false);
        String pressed = metallicMenuButtonStyle(false, true);
        b.setStyle(normal);

        // Small physical movement enhances the metal/plaque effect without
        // affecting the menu layout or the existing click handlers.
        b.setOnMouseEntered(e -> {
            b.setStyle(hovered);
            b.setTranslateY(-2);
        });
        b.setOnMouseExited(e -> {
            b.setStyle(normal);
            b.setTranslateY(0);
        });
        b.setOnMousePressed(e -> {
            b.setStyle(pressed);
            b.setTranslateY(1);
        });
        b.setOnMouseReleased(e -> {
            b.setStyle(b.isHover() ? hovered : normal);
            b.setTranslateY(b.isHover() ? -2 : 0);
        });
        return b;
    }

    // The two gradients create a bronze metal rim and a polished gold face.
    // Keep this styling exclusive to the welcome screen buttons.
    private String metallicMenuButtonStyle(boolean hover, boolean pressed) {
        String face = pressed
                ? "linear-gradient(to bottom, #9b6516 0%, #c28b20 30%, #a66a0b 72%, #76420b 100%)"
                : hover
                ? "linear-gradient(to bottom, #fff9d3 0%, #fff0a1 14%, #ffe063 35%, #f3b92b 68%, #c88112 100%)"
                : "linear-gradient(to bottom, #fff2b5 0%, #ffe088 13%, #f9ca4b 32%, #d99b20 66%, #ad6a11 100%)";
        String shadow = pressed
                ? "dropshadow(gaussian, rgba(0,0,0,0.40), 5, 0.25, 0, 1)"
                : hover
                ? "dropshadow(gaussian, rgba(245,187,54,0.65), 13, 0.32, 0, 2)"
                : "dropshadow(gaussian, rgba(0,0,0,0.58), 12, 0.28, 0, 5)";
        return "-fx-background-color: "
                + "linear-gradient(to bottom, #3c270f 0%, #af7930 32%, #5c330c 100%), "
                + face + ";"
                + " -fx-background-insets: 0, 2; -fx-background-radius: 10, 8;"
                + " -fx-border-color: #48270c; -fx-border-width: 1;"
                + " -fx-border-radius: 10; -fx-border-insets: 0;"
                + " -fx-font-family: 'Arial Black'; -fx-font-weight: bold;"
                + " -fx-font-size: 18px; -fx-text-fill: #19294c;"
                + " -fx-focus-color: transparent; -fx-faint-focus-color: transparent;"
                + " -fx-padding: 0; -fx-cursor: hand;"
                + " -fx-effect: " + shadow + ";";
    }

    private void playClick() {
        if (clickPlayer == null) {
            return;
        }
        try {
            clickPlayer.stop();
            clickPlayer.play();
        } catch (Exception ignored) {
        }
    }

    private void showGameScreen(String language) {
        GameScreen game = new GameScreen(language);
        game.start(primaryStage, this::showStartScreen);
    }

    // -------------------- GameScreen --------------------
    private class GameScreen {

        private String language;
        private List<Question> questions = new ArrayList<>();
        private final List<Question> questionPool = new ArrayList<>();
        private final Set<String> persistentUsedQuestionKeys = new HashSet<>();
        private final Set<String> sessionReservedQuestionKeys = new HashSet<>();
        private final Random random = new Random();
        private final List<Integer> prizes = new ArrayList<>();
        private String currentQuestionSetId = "pt";
        private int currentQuestion = 0;
        private int currentPrize = 0;
        private int skipsLeft = 2;
        private boolean fiftyUsed = false;
        private boolean universitariosUsed = false;
        private boolean awaitingConfirmation = false;
        private Button lastSelectedButton = null;

        // UI
        private Label lblPrize;
        private Label hudTitle;
        private Label lblQuestion;
        private Button btnA, btnB, btnC, btnD;
        private Button btnFiftyRef, btnSkipRef, btnUniversitariosRef, btnExitRef;
        private ComboBox<String> cmbLangRef;
        private boolean roundActive;
        private ListView<String> prizeListView;
        private BorderPane rootGame;
        private Scene sceneGame;
        private ScrollPane questionViewport;
        private VBox questionContent;
        private VBox answersContent;
        private VBox ladderPanel;
        private FlowPane helpBar;
        private HudTheme.AnimatedBackdrop hudBackdrop;

        // Timer
        private static final int TIMER_SECONDS = 30;
        private int remainingSeconds = TIMER_SECONDS;
        private Timeline countdown;
        private Timeline correctAnswerBlink;
        private Label timerLabel;
        private Region timerBar;
        private DoubleProperty timerProgress = new SimpleDoubleProperty(1.0);

        private Runnable onGameEndRef;

        public GameScreen(String lang) {
            this.language = lang;
        }

        public void start(Stage stage, final Runnable onGameEnd) {
            this.onGameEndRef = onGameEnd;
            loadPrizes();
            loadQuestions();

            rootGame = new BorderPane();
            rootGame.setPadding(new Insets(13, 18, 12, 18));
            rootGame.setStyle("-fx-background-color: transparent;");

            HBox top = new HBox(14);
            top.setAlignment(Pos.CENTER_LEFT);
            top.setPadding(new Insets(10, 14, 10, 14));
            top.setStyle(HudTheme.PANEL);
            hudTitle = new Label("◆ SHOW DO MILHÃO");
            hudTitle.setFont(Font.font("Arial Black", FontWeight.BOLD, 29));
            hudTitle.setTextFill(Color.web("#ffe19a"));
            lblPrize = new Label("Prêmio atual: R$ 0");
            lblPrize.setFont(Font.font("Arial Black", FontWeight.BOLD, 22));
            lblPrize.setTextFill(Color.web("#fff6d8"));
            lblPrize.setPadding(new Insets(8, 15, 8, 15));
            lblPrize.setStyle("-fx-background-color: linear-gradient(to bottom, #1c4f82, #08244c);"
                    + " -fx-background-radius: 12; -fx-border-color: #d1a84e;"
                    + " -fx-border-radius: 12; -fx-border-width: 1.4;");

            ComboBox<String> cmbLang = new ComboBox<>();
            cmbLang.getItems().addAll("Português", "English");
            cmbLang.setValue(language.equals("en") ? "English" : "Português");
            cmbLang.setPrefWidth(150);
            cmbLang.setStyle("-fx-background-color: #153768; -fx-background-radius: 8;"
                    + " -fx-border-color: #c9a353; -fx-border-radius: 8;"
                    + " -fx-border-width: 1; -fx-mark-color: #ffd47a;"
                    + " -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
            cmbLangRef = cmbLang;
            cmbLang.setOnAction(e -> {
                playClick();
                if (!roundActive && !questions.isEmpty()) return;
                language = "English".equals(cmbLang.getValue()) ? "en" : "pt";
                chosenLanguage = language;
                resetGame();
            });

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            top.getChildren().addAll(hudTitle, spacer, lblPrize, cmbLang);
            rootGame.setTop(top);

            // A scrolling safety net prevents lost answers on 720p, 4:3 or
            // unusually long question text. Normal 1080p fits without scroll.
            questionContent = new VBox(12);
            questionContent.setAlignment(Pos.TOP_CENTER);
            questionContent.setPadding(new Insets(12, 14, 12, 14));
            questionContent.setMaxWidth(Double.MAX_VALUE);

            lblQuestion = new Label("Carregando perguntas...");
            lblQuestion.setWrapText(true);
            lblQuestion.setFont(Font.font("Arial Black", FontWeight.BOLD, 28));
            lblQuestion.setTextFill(Color.web("#fff6df"));
            lblQuestion.setStyle(HudTheme.QUESTION);
            lblQuestion.setPadding(new Insets(19, 17, 19, 17));
            lblQuestion.setAlignment(Pos.CENTER);
            lblQuestion.setMaxWidth(Double.MAX_VALUE);
            lblQuestion.setMinWidth(0);
            lblQuestion.setMinHeight(Region.USE_PREF_SIZE);

            btnA = createAnswerButton("A)");
            btnB = createAnswerButton("B)");
            btnC = createAnswerButton("C)");
            btnD = createAnswerButton("D)");

            answersContent = new VBox(10, btnA, btnB, btnC, btnD);
            answersContent.setAlignment(Pos.CENTER);
            answersContent.setMaxWidth(Double.MAX_VALUE);
            questionContent.getChildren().addAll(lblQuestion, answersContent);
            VBox.setVgrow(answersContent, Priority.ALWAYS);

            questionViewport = new ScrollPane(questionContent);
            questionViewport.setFitToWidth(true);
            questionViewport.setPannable(true);
            questionViewport.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            questionViewport.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            questionViewport.setStyle("-fx-background: transparent;"
                    + " -fx-background-color: transparent; -fx-padding: 0;");
            rootGame.setCenter(questionViewport);

            VBox right = new VBox(9);
            ladderPanel = right;
            right.setPadding(new Insets(13, 10, 12, 10));
            right.setAlignment(Pos.TOP_CENTER);
            right.setPrefWidth(230);
            right.setMinWidth(205);
            right.setStyle(HudTheme.PANEL);
            Label ladderTitle = new Label("◆ PRÊMIOS");
            ladderTitle.setFont(Font.font("Arial Black", FontWeight.BOLD, 19));
            ladderTitle.setTextFill(Color.web("#f9d578"));
            prizeListView = new ListView<>();
            prizeListView.setPrefWidth(218);
            prizeListView.setMinWidth(192);
            prizeListView.setFixedCellSize(38);
            prizeListView.setFocusTraversable(false);
            prizeListView.setStyle("-fx-background-color: #071a38;"
                    + " -fx-control-inner-background: #071a38;"
                    + " -fx-border-color: transparent; -fx-background-insets: 0;");
            prizeListView.setCellFactory(list -> {
                ListCell<String> cell = new ListCell<String>() {
                    @Override
                    protected void updateItem(String value, boolean empty) {
                        super.updateItem(value, empty);
                        setText(empty ? null : value);
                    }
                };
                cell.setFont(Font.font("Arial Black", FontWeight.BOLD, 14));
                cell.setAlignment(Pos.CENTER_LEFT);
                cell.selectedProperty().addListener((obs, previous, selected) -> {
                    cell.setStyle(selected
                            ? "-fx-background-color: #d59a28; -fx-text-fill: #101d3c;"
                            : "-fx-background-color: #0c254d; -fx-text-fill: #ffe6a8;");
                });
                cell.setStyle("-fx-background-color: #0c254d; -fx-text-fill: #ffe6a8;");
                return cell;
            });
            for (int i = prizes.size() - 1; i >= 0; i--) {
                prizeListView.getItems().add((i + 1) + " - R$ "
                        + String.format("%,d", prizes.get(i)).replace(',', '.'));
            }
            VBox.setVgrow(prizeListView, Priority.ALWAYS);
            right.getChildren().addAll(ladderTitle, prizeListView);
            rootGame.setRight(right);

            // Custom vector symbols: split coin, jumping rabbit, graduation
            // cap, and money bag. FlowPane wraps instead of cutting buttons.
            Button btnFifty = HudTheme.helpButton("50:50", "fifty");
            Button btnSkip = HudTheme.helpButton("Pular (" + skipsLeft + ")", "skip");
            Button btnUniversitarios = HudTheme.helpButton("Universitários", "university");
            Button btnExit = HudTheme.helpButton("Desistir", "leave");
            this.btnExitRef = btnExit;
            this.btnFiftyRef = btnFifty;
            this.btnSkipRef = btnSkip;
            this.btnUniversitariosRef = btnUniversitarios;

            helpBar = new FlowPane(12, 8, btnFifty, btnSkip, btnUniversitarios, btnExit);
            helpBar.setAlignment(Pos.CENTER);
            helpBar.setPadding(new Insets(10, 12, 10, 12));
            helpBar.setStyle(HudTheme.PANEL);
            helpBar.prefWrapLengthProperty().bind(rootGame.widthProperty().subtract(52));

            StackPane timerContainer = new StackPane();
            timerContainer.setMinHeight(48);
            timerContainer.setPrefHeight(48);
            timerContainer.setMaxWidth(Double.MAX_VALUE);
            timerContainer.setStyle("-fx-background-color: #0b1b3a;"
                    + " -fx-background-radius: 10; -fx-border-radius: 10;"
                    + " -fx-border-color: #b78b39; -fx-border-width: 1.4;");

            timerBar = new Region();
            timerBar.setStyle("-fx-background-color: linear-gradient(to bottom,"
                    + " #fff4ba, #f3c044 52%, #bb7915);"
                    + " -fx-background-radius: 9;");
            timerBar.setPrefHeight(43);
            timerBar.setMaxHeight(43);
            timerBar.prefWidthProperty().bind(timerContainer.widthProperty().multiply(timerProgress));

            timerLabel = new Label();
            timerLabel.setFont(Font.font("Arial Black", FontWeight.BOLD, 25));
            timerLabel.setTextFill(Color.web("#09224a"));
            timerLabel.setStyle("-fx-effect: dropshadow(gaussian, rgba(255,255,255,0.75), 2, 0.2, 0, 0);");

            timerContainer.getChildren().addAll(timerBar, timerLabel);
            StackPane.setAlignment(timerBar, Pos.CENTER_LEFT);
            VBox footer = new VBox(8, timerContainer, helpBar);
            footer.setPadding(new Insets(8, 0, 0, 0));
            rootGame.setBottom(footer);

            // Handlers
            btnA.setOnAction(e -> handleAnswerClick(btnA, 'A', onGameEnd));
            btnB.setOnAction(e -> handleAnswerClick(btnB, 'B', onGameEnd));
            btnC.setOnAction(e -> handleAnswerClick(btnC, 'C', onGameEnd));
            btnD.setOnAction(e -> handleAnswerClick(btnD, 'D', onGameEnd));

            btnExit.setOnAction(e -> {
                if (!roundActive && !questions.isEmpty()) return;
                setRoundActive(false);
                playClick();
                stopTimer();
                if (terrorPlayer != null) terrorPlayer.stop();
                GameAlert.show(primaryStage, "Você desistiu! \n Você saiu do jogo com R$ " + currentPrize);
                onGameEnd.run();
            });

            // SKIP: não muda prize, não mostra transição, só troca pergunta e reinicia timer
            btnSkip.setOnAction(e -> {
                if (!roundActive) return;
                playClick();
                if (skipsLeft > 0) {
                    if (skipQuestion()) {
                        skipsLeft--;
                        btnSkip.setText("Pular (" + skipsLeft + ")");
                        btnSkip.setDisable(skipsLeft == 0);
                    }
                } else {
                    GameAlert.show(primaryStage, "Você não tem mais pulos!");
                }
            });

            btnFifty.setOnAction(e -> {
                if (!roundActive) return;
                playClick();
                if (fiftyUsed) {
                    GameAlert.show(primaryStage, "Você já usou o 50:50!");
                } else {
                    fiftyUsed = true;
                    useFifty();
                    btnFifty.setDisable(true);
                }
            });

            // Universitários: pausar timer e desabilitar
            btnUniversitarios.setOnAction(e -> {
                if (!roundActive) return;
                playClick();
                stopTimer(); // PAUSA o cronômetro aqui
                universitariosUsed = true;
                btnUniversitarios.setDisable(true);
            });

            // Rotating geometric fractals sit behind (never over) the text.
            hudBackdrop = new HudTheme.AnimatedBackdrop();
            StackPane gameFrame = new StackPane(hudBackdrop, rootGame);
            hudBackdrop.resizePattern(1100, 700);
            rootGame.sceneProperty().addListener((obs, oldSceneValue, newSceneValue) -> {
                if (newSceneValue == null) hudBackdrop.stop();
            });
            sceneGame = new Scene(gameFrame, 1100, 700);
            sceneGame.widthProperty().addListener((obs, oldValue, newValue) -> applyResponsiveFonts());
            sceneGame.heightProperty().addListener((obs, oldValue, newValue) -> applyResponsiveFonts());
            primaryStage.setScene(sceneGame);
            primaryStage.setTitle("Jogo do Milhão");
            primaryStage.setFullScreen(true);
            primaryStage.setFullScreenExitHint("");
            primaryStage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
            primaryStage.show();

            // start: if questions exist, show transition for first round, then question 0
            if (!questions.isEmpty()) {
                int firstRoundPrize = prizes.get(0);
                showTransitionScreen(firstRoundPrize, () -> showQuestion(0, true));
            } else {
                lblQuestion.setText("Nenhuma pergunta encontrada no arquivo.");
                setRoundActive(false);
                cmbLangRef.setDisable(false);
                btnExitRef.setDisable(false);
            }


        }

        private Button createAnswerButton(String text) {
            Button b = new Button(text);
            b.setMaxWidth(Double.MAX_VALUE);
            b.setMinWidth(0);
            // Unlike a fixed-height button, USE_PREF_SIZE grows with wraps.
            b.setMinHeight(Region.USE_PREF_SIZE);
            b.setPrefHeight(Region.USE_COMPUTED_SIZE);
            b.setWrapText(true);
            b.setFont(Font.font("Arial Black", FontWeight.BOLD, 23));
            b.setAlignment(Pos.CENTER_LEFT);
            b.setTextFill(Color.WHITE);
            b.setPadding(new Insets(10, 18, 10, 18));
            b.setStyle(HudTheme.answerStyle("normal"));
            b.setOnMouseEntered(e -> {
                if (roundActive && lastSelectedButton != b && !b.isDisabled()) {
                    b.setStyle(HudTheme.answerStyle("hover"));
                }
            });
            b.setOnMouseExited(e -> {
                if (roundActive && lastSelectedButton != b && !b.isDisabled()) {
                    b.setStyle(HudTheme.answerStyle("normal"));
                }
            });
            return b;
        }

        private void loadPrizes() {
            prizes.clear();
            int[] v = {1000, 5000, 10000, 25000, 50000, 100000, 200000, 300000, 500000, 1000000};
            for (int x : v) {
                prizes.add(x);
            }
        }

        private void loadQuestions() {
            String filename = language.equals("en") ? "questions_EN.txt" : "questions_PT.txt";
            loadQuestionsFromFile(filename);
        }

        private void loadQuestionsFromFile(String filename) {
            questions.clear();
            questionPool.clear();
            sessionReservedQuestionKeys.clear();
            currentQuestionSetId = filename.toLowerCase(Locale.ROOT).contains("_en") ? "en" : "pt";

            try {
                List<String> lines = readQuestionLines(filename);
                if (lines == null) {
                    showAlert("Erro", "Banco de perguntas " + filename
                            + " não encontrado. Verifique a pasta do projeto.");
                    return;
                }
                for (String ln : lines) {
                    ln = ln.trim();
                    if (ln.isEmpty() || ln.startsWith("#")) {
                        continue;
                    }

                    String[] parts = ln.split("\\|", -1);

                    // New format:
                    // DIFFICULTY|Question|A|B|C|D|CORRECT
                    if (parts.length >= 7) {
                        Difficulty difficulty = parseDifficulty(parts[0]);
                        questionPool.add(new Question(
                                parts[1].trim(),
                                parts[2].trim(),
                                parts[3].trim(),
                                parts[4].trim(),
                                parts[5].trim(),
                                parts[6].trim().toUpperCase().charAt(0),
                                difficulty
                        ));
                    } else if (parts.length >= 6) {
                        // Backward compatibility with the original question bank.
                        questionPool.add(new Question(
                                parts[0].trim(),
                                parts[1].trim(),
                                parts[2].trim(),
                                parts[3].trim(),
                                parts[4].trim(),
                                parts[5].trim().toUpperCase().charAt(0),
                                Difficulty.MEDIUM
                        ));
                    }
                }

                loadPersistentQuestionUsage();
                buildQuestionsForGame();
            } catch (IOException e) {
                showAlert("Erro", "Falha ao ler " + filename + ": " + e.getMessage());
            }
        }

        /**
         * The root question banks are canonical for NetBeans and the Windows ZIP.
         * A classpath/source fallback supports running the JAR from other folders.
         */
        private List<String> readQuestionLines(String filename) throws IOException {
            Path base = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath();
            Path[] candidates = {
                base.resolve(filename),
                base.resolve("src/jogodomilhao").resolve(filename),
                base.resolve("../").resolve(filename)
            };
            for (Path candidate : candidates) {
                if (Files.isRegularFile(candidate)) {
                    return Files.readAllLines(candidate, StandardCharsets.UTF_8);
                }
            }
            String resource = "/jogodomilhao/" + filename;
            try (java.io.InputStream input = getClass().getResourceAsStream(resource)) {
                if (input == null) return null;
                List<String> lines = new ArrayList<>();
                try (java.io.BufferedReader reader = new java.io.BufferedReader(
                        new java.io.InputStreamReader(input, StandardCharsets.UTF_8))) {
                    for (String line; (line = reader.readLine()) != null; ) {
                        lines.add(line);
                    }
                }
                return lines;
            }
        }

        private Difficulty parseDifficulty(String value) {
            try {
                return Difficulty.valueOf(value.trim().toUpperCase());
            } catch (Exception ignored) {
                return Difficulty.MEDIUM;
            }
        }

        private Difficulty difficultyForRound(int round) {
            if (round <= 2) {
                return Difficulty.EASY;
            }
            if (round <= 6) {
                return Difficulty.MEDIUM;
            }
            if (round <= 8) {
                return Difficulty.HARD;
            }
            return Difficulty.EXPERT;
        }

        private void buildQuestionsForGame() {
            questions.clear();
            sessionReservedQuestionKeys.clear();
            resetQuestionUsage();
            applyPersistentQuestionUsage();

            Question first = selectUnusedQuestion(difficultyForRound(0));
            if (first != null) {
                questions.add(first);
            }
        }

        private Question selectUnusedQuestion(Difficulty difficulty) {
            /*
             * Repetition policy:
             * 1) Prefer an unseen question from the requested difficulty.
             * 2) If that difficulty is exhausted, use an unseen question from the
             *    nearest difficulty instead of repeating one already shown.
             * 3) Only when the ENTIRE language bank has been shown do we start a
             *    new global cycle.
             */
            List<Question> candidates = findUnusedCandidates(difficulty);

            if (candidates.isEmpty()) {
                candidates = findUnusedCandidatesFromNearestDifficulty(difficulty);
            }

            if (candidates.isEmpty() && !hasAnyUnseenQuestion() && hasUnreservedQuestion()) {
                resetPersistentQuestionHistory();
                candidates = findUnusedCandidates(difficulty);

                if (candidates.isEmpty()) {
                    candidates = findUnusedCandidatesFromNearestDifficulty(difficulty);
                }
            }

            if (candidates.isEmpty()) {
                return null;
            }

            Question selected = candidates.get(random.nextInt(candidates.size()));
            sessionReservedQuestionKeys.add(questionKey(selected));
            return shuffleAnswers(selected);
        }

        private List<Question> findUnusedCandidates(Difficulty difficulty) {
            List<Question> candidates = new ArrayList<>();

            for (Question q : questionPool) {
                String key = questionKey(q);
                if (q.difficulty == difficulty
                        && !persistentUsedQuestionKeys.contains(key)
                        && !sessionReservedQuestionKeys.contains(key)) {
                    candidates.add(q);
                }
            }

            return candidates;
        }

        private List<Question> findUnusedCandidatesFromNearestDifficulty(Difficulty requested) {
            Difficulty[] order;

            switch (requested) {
                case EASY:
                    order = new Difficulty[]{Difficulty.MEDIUM, Difficulty.HARD, Difficulty.EXPERT};
                    break;
                case MEDIUM:
                    order = new Difficulty[]{Difficulty.EASY, Difficulty.HARD, Difficulty.EXPERT};
                    break;
                case HARD:
                    order = new Difficulty[]{Difficulty.MEDIUM, Difficulty.EXPERT, Difficulty.EASY};
                    break;
                case EXPERT:
                    order = new Difficulty[]{Difficulty.HARD, Difficulty.MEDIUM, Difficulty.EASY};
                    break;
                default:
                    order = new Difficulty[]{Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD, Difficulty.EXPERT};
                    break;
            }

            for (Difficulty candidateDifficulty : order) {
                List<Question> candidates = findUnusedCandidates(candidateDifficulty);
                if (!candidates.isEmpty()) {
                    return candidates;
                }
            }

            return new ArrayList<>();
        }

        private boolean hasAnyUnseenQuestion() {
            for (Question q : questionPool) {
                String key = questionKey(q);
                if (!persistentUsedQuestionKeys.contains(key)) {
                    return true;
                }
            }
            return false;
        }

        private boolean hasUnreservedQuestion() {
            for (Question q : questionPool) {
                if (!sessionReservedQuestionKeys.contains(questionKey(q))) return true;
            }
            return false;
        }

        private Question shuffleAnswers(Question original) {
            List<Integer> positions = new ArrayList<>(Arrays.asList(0, 1, 2, 3));
            Collections.shuffle(positions, random);
            String[] answers = {original.a, original.b, original.c, original.d};
            char correct = (char) ('A' + positions.indexOf(original.correct - 'A'));
            return new Question(original.text, answers[positions.get(0)],
                    answers[positions.get(1)], answers[positions.get(2)],
                    answers[positions.get(3)], correct, original.difficulty);
        }

        private void setRoundActive(boolean active) {
            roundActive = active;
            btnSkipRef.setDisable(!active || skipsLeft == 0);
            btnFiftyRef.setDisable(!active || fiftyUsed);
            btnUniversitariosRef.setDisable(!active || universitariosUsed);
            btnExitRef.setDisable(!active);
            cmbLangRef.setDisable(!active);
        }

        private void resetQuestionUsage() {
            for (Question q : questionPool) {
                q.used = false;
            }
        }

        private void applyPersistentQuestionUsage() {
            for (Question q : questionPool) {
                q.used = persistentUsedQuestionKeys.contains(questionKey(q));
            }
        }

        private void markQuestionAsUsed(Question selected) {
            String selectedKey = questionKey(selected);

            if (persistentUsedQuestionKeys.add(selectedKey)) {
                for (Question q : questionPool) {
                    if (questionKey(q).equals(selectedKey)) {
                        q.used = true;
                    }
                }
                savePersistentQuestionUsage();
            }
        }

        private void resetPersistentQuestionHistory() {
            persistentUsedQuestionKeys.clear();
            // Keep questions already shown in the current game recorded in
            // the new cycle. Otherwise a cycle rollover loses their history.
            persistentUsedQuestionKeys.addAll(sessionReservedQuestionKeys);
            resetQuestionUsage();
            applyPersistentQuestionUsage();
            savePersistentQuestionUsage();
        }

        private void loadPersistentQuestionUsage() {
            persistentUsedQuestionKeys.clear();
            Path historyFile = getQuestionHistoryFile();

            if (!Files.exists(historyFile)) {
                return;
            }

            try {
                for (String line : Files.readAllLines(historyFile, StandardCharsets.UTF_8)) {
                    String key = line.trim();
                    if (!key.isEmpty()) {
                        persistentUsedQuestionKeys.add(key);
                    }
                }
            } catch (IOException e) {
                System.out.println("Aviso: não foi possível carregar o histórico de perguntas: " + e.getMessage());
            }
        }

        private void savePersistentQuestionUsage() {
            Path historyFile = getQuestionHistoryFile();

            try {
                Files.createDirectories(historyFile.getParent());

                List<String> keys = new ArrayList<>(persistentUsedQuestionKeys);
                Collections.sort(keys);

                Files.write(
                        historyFile,
                        keys,
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.TRUNCATE_EXISTING
                );
            } catch (IOException e) {
                System.out.println("Aviso: não foi possível salvar o histórico de perguntas: " + e.getMessage());
            }
        }

        private Path getQuestionHistoryFile() {
            return Paths.get(
                    System.getProperty("user.home"),
                    ".jogodomilhao",
                    "used_questions_" + currentQuestionSetId + ".txt"
            );
        }

        private String questionKey(Question q) {
            return q.text.trim().toLowerCase(Locale.ROOT);
        }

        /**
         * showQuestion com controle de highlight: highlight == true ->
         * seleciona na escada highlight == false -> NÃO altera highlight
         */
        private void showQuestion(int index, boolean highlight) {
            if (index < 0 || index >= questions.size()) return;
            stopCorrectAnswerBlink();
            resetTimer();
            resetButtonColors();
            if (terrorPlayer != null) try {
                terrorPlayer.play();
            } catch (Exception ignored) {
            }
            Question q = questions.get(index);

            // A question is persisted only when it is actually shown to the player.
            markQuestionAsUsed(q);

            lblQuestion.setText(q.text);
            if (questionViewport != null) questionViewport.setVvalue(0);
            btnA.setText("A) " + q.a);
            btnB.setText("B) " + q.b);
            btnC.setText("C) " + q.c);
            btnD.setText("D) " + q.d);
            Platform.runLater(this::applyResponsiveFonts);
            lblPrize.setText("Prêmio atual: R$ " + String.format("%,d", currentPrize).replace(',', '.'));
            // The ladder marks earned prizes only, after a correct answer.
            // Do not pre-highlight a round the player has not yet won.
            btnA.setDisable(false);
            btnB.setDisable(false);
            btnC.setDisable(false);
            btnD.setDisable(false);
            for (Button button : Arrays.asList(btnA, btnB, btnC, btnD)) {
                button.setMouseTransparent(false);
            }
            setRoundActive(true);
            awaitingConfirmation = false;
            lastSelectedButton = null;
        }

        // Skip keeps the player in the same round and replaces only the current question.
        // The replacement uses the same difficulty and can never repeat a question already seen.
        private boolean skipQuestion() {
            Question replacement = selectUnusedQuestion(difficultyForRound(currentQuestion));
            if (replacement == null) {
                GameAlert.show(primaryStage, "Não há mais perguntas disponíveis para esta partida.");
                return false;
            }

            stopTimer();
            resetButtonColors();
            questions.set(currentQuestion, replacement);
            showQuestion(currentQuestion, false);
            return true;
        }



        private int guaranteedPrize(int questionIndex) {
            if (questionIndex >= 5) {
                return prizes.get(4);
            }
            if (questionIndex >= 2) {
                return prizes.get(1);
            }
            return 0;
        }

        private void highlightPrize(int qIndex) {
            int idx = prizes.size() - 1 - qIndex;
            prizeListView.getSelectionModel().clearSelection();
            if (idx >= 0 && idx < prizeListView.getItems().size()) {
                prizeListView.getSelectionModel().select(idx);
            }
        }

        private void useFifty() {
            Question q = questions.get(currentQuestion);
            List<Button> all = Arrays.asList(btnA, btnB, btnC, btnD);
            Map<Button, Character> map = new HashMap<>();
            map.put(btnA, 'A');
            map.put(btnB, 'B');
            map.put(btnC, 'C');
            map.put(btnD, 'D');
            List<Button> wrong = new ArrayList<>();
            for (Button b : all) {
                if (map.get(b) != q.correct) {
                    wrong.add(b);
                }
            }
            Collections.shuffle(wrong);
            int removed = 0;
            for (Button b : wrong) {
                if (removed >= 2) {
                    break;
                }
                b.setDisable(true);
                removed++;
            }
        }

        // showTransitionScreen: overlay + fade, plays transition sound
        private void showTransitionScreen(int valor, final Runnable after) {
            stopCorrectAnswerBlink();
            setRoundActive(false);
            StackPane overlay = new StackPane();
            overlay.setStyle("-fx-background-color: rgba(0,0,0,0.85);");
            Label lbl = new Label(" Valendo R$ " + String.format("%,d", valor).replace(',', '.'));
            lbl.setFont(Font.font("Arial Black", FontWeight.BOLD, 50));
            lbl.setTextFill(Color.GOLD);
            overlay.getChildren().add(lbl);
            rootGame.setCenter(overlay);
            resetButtonColors();
            FadeTransition ft = new FadeTransition(Duration.seconds(1.6), overlay);
            ft.setFromValue(1.0);
            ft.setToValue(0.0);
            ft.setDelay(Duration.seconds(1.0));
            ft.setOnFinished(e -> {
                // Restore the same scroll-safe content (never reparent answers).
                rootGame.setCenter(questionViewport);
                questionViewport.setVvalue(0);
                after.run();
            });
            ft.play();

            if (terrorPlayer != null) try {
                terrorPlayer.stop();
            } catch (Exception ignored) {
            }
            playTransitionSound();
        }

        private void playTransitionSound() {
            if (transitionPlayer == null) {
                return;
            }
            try {
                transitionPlayer.stop();
                transitionPlayer.play();
            } catch (Exception ignored) {
            }
        }

        private void showAlert(String title, String message) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle(title);
                alert.setHeaderText(null);
                alert.setContentText(message);
                alert.showAndWait();
            });
        }

        // reset to initial state and show first question with transition
        private void resetGame() {
            stopTimer();
            stopCorrectAnswerBlink();
            setRoundActive(false);
            awaitingConfirmation = false;
            lastSelectedButton = null;
            currentQuestion = 0;
            currentPrize = 0;
            lblPrize.setText("Prêmio atual: R$ 0");
            skipsLeft = 2;
            fiftyUsed = false;
            universitariosUsed = false;
            if (btnSkipRef != null) {
                btnSkipRef.setText("Pular (" + skipsLeft + ")");
            }
            setRoundActive(false);
            loadQuestions();
            if (!questions.isEmpty()) {
                int firstRoundPrize = prizes.get(0);
                showTransitionScreen(firstRoundPrize, () -> showQuestion(0, true));
            } else {
                lblQuestion.setText("Nenhuma pergunta encontrada no arquivo.");
                setRoundActive(false);
                cmbLangRef.setDisable(false);
                btnExitRef.setDisable(false);
            }
        }

        /**
         * Quando o usuário clica em uma alternativa:
         * - Primeiro clique: apenas seleciona e pede confirmação; o timer continua.
         * - Segundo clique no mesmo botão: confirma, para o timer e processa a resposta.
         */
        private void handleAnswerClick(Button btn, char chosen, Runnable onGameEnd) {
            if (!roundActive || btn.isDisabled()) return;
            playClick();

            // Primeiro clique: apenas marca a alternativa. O relógio continua correndo.
            if (!awaitingConfirmation || lastSelectedButton != btn) {
                resetButtonColors();
                lastSelectedButton = btn;
                awaitingConfirmation = true;
                btn.setStyle(HudTheme.answerStyle("selected"));
                if (areYouSurePlayer != null) try {
                    areYouSurePlayer.stop();
                    areYouSurePlayer.play();
                } catch (Exception ignored) {
                }
                return;
            }

            // confirmação (segundo clique no mesmo botão)
            awaitingConfirmation = false;
            lastSelectedButton = null;
            setRoundActive(false);
            stopTimer(); // assegura timer parado enquanto processa
            Question q = questions.get(currentQuestion);

            if (q.correct == chosen) {
                if (correctPlayer != null) try {
                    correctPlayer.stop();
                    correctPlayer.play();
                } catch (Exception ignored) {
                }
                blinkButton(btn, "#4CAF50");
                // concede o prêmio desta pergunta
                currentPrize = prizes.get(Math.min(currentQuestion, prizes.size() - 1));
                lblPrize.setText("Prêmio atual: R$ " + String.format("%,d", currentPrize).replace(',', '.'));
                highlightPrize(currentQuestion);

                if (terrorPlayer != null) try {
                    terrorPlayer.stop();
                } catch (Exception ignored) {
                }
                // prepara próxima rodada: anunciar o próximo prêmio (se houver)
                int nextIndex = currentQuestion + 1;
                if (nextIndex < prizes.size()) {
                    Question next = selectUnusedQuestion(difficultyForRound(nextIndex));
                    if (next == null) {
                        stopCorrectAnswerBlink();
                        GameAlert.show(primaryStage, "Não há mais perguntas disponíveis. Você saiu com R$ " + currentPrize);
                        onGameEnd.run();
                        return;
                    }
                    questions.add(next);
                    int prizeNext = prizes.get(nextIndex);
                    // Allow the player to actually see the correct-answer
                    // feedback before the transition covers the buttons.
                    PauseTransition correctReveal = new PauseTransition(Duration.millis(900));
                    correctReveal.setOnFinished(event -> showTransitionScreen(prizeNext, () -> {
                        currentQuestion = nextIndex;
                        showQuestion(currentQuestion, true);
                    }));
                    correctReveal.play();
                } else {
                    PauseTransition finalReveal = new PauseTransition(Duration.millis(900));
                    finalReveal.setOnFinished(event -> {
                        stopCorrectAnswerBlink();
                        GameAlert.show(primaryStage, " Parabéns! \n Você venceu o jogo com R$ " + currentPrize);
                        onGameEndRef.run();
                    });
                    finalReveal.play();
                }
            } else {
                if (errorPlayer != null) try {
                    errorPlayer.stop();
                    errorPlayer.play();
                } catch (Exception ignored) {
                }

                // Mostra o erro e a resposta correta simultaneamente na própria tela.
                // A alternativa escolhida fica cinza e a correta fica verde.
                btn.setStyle(HudTheme.answerStyle("wrong"));
                Button correctButton = buttonForAnswer(q.correct);
                if (correctButton != null) {
                    correctButton.setStyle(HudTheme.answerStyle("correct"));
                }

                // Bloqueia novos cliques sem aplicar o efeito visual de botão desabilitado.
                btnA.setMouseTransparent(true);
                btnB.setMouseTransparent(true);
                btnC.setMouseTransparent(true);
                btnD.setMouseTransparent(true);

                int loss = (currentQuestion == 0) ? 0 : prizes.get(Math.max(0, currentQuestion - 1));
                String correctAnswer = getAnswerText(q);

                if (terrorPlayer != null) try {
                    terrorPlayer.stop();
                } catch (Exception ignored) {
                }

                // Keep the answer visible briefly before showing the game-over message.
                PauseTransition reveal = new PauseTransition(Duration.seconds(2.0));
                reveal.setOnFinished(event -> Platform.runLater(() -> {
                    GameAlert.show(primaryStage, 
                            "Resposta errada!\n\n"
                            + "A resposta correta era: " + correctAnswer
                            + "\n\nVocê saiu com R$ " + loss
                    );
                    onGameEnd.run();
                }));
                reveal.play();
            }
        }

        private Button buttonForAnswer(char answer) {
            switch (Character.toUpperCase(answer)) {
                case 'A':
                    return btnA;
                case 'B':
                    return btnB;
                case 'C':
                    return btnC;
                case 'D':
                    return btnD;
                default:
                    return null;
            }
        }

        private String getAnswerText(Question q) {
            switch (Character.toUpperCase(q.correct)) {
                case 'A':
                    return "A) " + q.a;
                case 'B':
                    return "B) " + q.b;
                case 'C':
                    return "C) " + q.c;
                case 'D':
                    return "D) " + q.d;
                default:
                    return "";
            }
        }

        private void applyResponsiveFonts() {
            if (sceneGame == null || lblQuestion == null || questionContent == null) return;

            double width = Math.max(640, sceneGame.getWidth());
            double height = Math.max(480, sceneGame.getHeight());
            boolean compact = width < 1190 || height < 780;
            boolean minimal = width < 900 || height < 650;

            rootGame.setPadding(minimal
                    ? new Insets(6, 8, 6, 8)
                    : new Insets(12, 18, 11, 18));
            if (ladderPanel != null) {
                boolean showLadder = width >= 1160 && height >= 670;
                ladderPanel.setVisible(showLadder);
                ladderPanel.setManaged(showLadder);
            }
            if (hudTitle != null) {
                hudTitle.setText(minimal ? "◆ MILHÃO" : "◆ SHOW DO MILHÃO");
                hudTitle.setFont(Font.font("Arial Black", FontWeight.BOLD,
                        minimal ? 17 : compact ? 22 : 29));
            }
            lblPrize.setFont(Font.font("Arial Black", FontWeight.BOLD,
                    minimal ? 15 : compact ? 19 : 22));
            if (cmbLangRef != null) cmbLangRef.setPrefWidth(minimal ? 115 : 150);
            questionContent.setSpacing(minimal ? 7 : compact ? 10 : 16);
            questionContent.setPadding(minimal
                    ? new Insets(5, 8, 5, 8)
                    : new Insets(12, 14, 12, 14));
            answersContent.setSpacing(minimal ? 6 : compact ? 8 : 12);
            if (helpBar != null) {
                helpBar.setHgap(minimal ? 7 : 12);
                helpBar.setVgap(minimal ? 6 : 8);
            }

            // Adapt font sizes to pixel resolution AND available panel width.
            // All text may wrap vertically; ScrollPane is the last-resort
            // safeguard on 4:3, 720p and projector-sized displays.
            double scale = Math.max(0.70, Math.min(1.80,
                    Math.min(width / 1440.0, height / 900.0)));
            double contentWidth = width - (width >= 1160 && height >= 670 ? 280 : 30);
            double availableWidth = Math.max(340, contentWidth - (minimal ? 32 : 64));
            double maxQuestionHeight = Math.max(88, height * 0.21);
            fitLabelFont(lblQuestion, Math.min(42, 32 * scale), 17,
                    availableWidth, maxQuestionHeight);

            for (Button answer : Arrays.asList(btnA, btnB, btnC, btnD)) {
                fitButtonFont(answer, Math.min(34, 26 * scale), 15, availableWidth);
                answer.setPrefWidth(availableWidth);
            }

            if (hudBackdrop != null) hudBackdrop.resizePattern(width, height);
        }

        private void fitLabelFont(Label label, double preferredSize, double minSize,
                                  double maxWidth, double maxHeight) {
            double size = Math.max(minSize, preferredSize);
            while (size > minSize) {
                Font font = Font.font("Arial Black", FontWeight.BOLD, size);
                Text probe = new Text(label.getText());
                probe.setFont(font);
                probe.setWrappingWidth(Math.max(100, maxWidth - 42));
                if (probe.getLayoutBounds().getHeight() <= maxHeight - 30) {
                    label.setFont(font);
                    return;
                }
                size -= 1.0;
            }
            label.setFont(Font.font("Arial Black", FontWeight.BOLD, minSize));
        }

        private void fitButtonFont(Button button, double preferredSize,
                                   double minSize, double maxWidth) {
            double size = Math.max(minSize, preferredSize);
            // Limit an answer to approximately three lines at a typical
            // screen size. The control itself expands if it needs more.
            double textWidth = Math.max(180, maxWidth - 55);
            while (size > minSize) {
                Font font = Font.font("Arial Black", FontWeight.BOLD, size);
                Text probe = new Text(button.getText());
                probe.setFont(font);
                probe.setWrappingWidth(textWidth);
                if (probe.getLayoutBounds().getHeight() <= size * 3.8) {
                    button.setFont(font);
                    return;
                }
                size -= 1.0;
            }
            button.setFont(Font.font("Arial Black", FontWeight.BOLD, minSize));
        }

        private void resetButtonColors() {
            for (Button answer : Arrays.asList(btnA, btnB, btnC, btnD)) {
                if (answer != null) answer.setStyle(HudTheme.answerStyle("normal"));
            }
        }

        private void stopCorrectAnswerBlink() {
            if (correctAnswerBlink != null) {
                correctAnswerBlink.stop();
                correctAnswerBlink = null;
            }
        }

        private void blinkButton(Button btn, String colorHex) {
            stopCorrectAnswerBlink();
            correctAnswerBlink = new Timeline(
                    new KeyFrame(Duration.seconds(0.2),
                            e -> btn.setStyle(HudTheme.answerStyle("blink"))),
                    new KeyFrame(Duration.seconds(0.4),
                            e -> btn.setStyle(HudTheme.answerStyle("correct")))
            );
            correctAnswerBlink.setCycleCount(Timeline.INDEFINITE);
            correctAnswerBlink.play();
        }

        // TIMER
        private void resetTimer() {
            stopTimer();
            remainingSeconds = TIMER_SECONDS;
            timerProgress.set(1.0);
            updateTimerLabel();
            startTimer();
        }

        private void startTimer() {
            if (countdown != null) {
                countdown.stop();
            }
            countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
                remainingSeconds--;
                double prog = Math.max(0.0, remainingSeconds / (double) TIMER_SECONDS);
                timerProgress.set(prog);
                updateTimerLabel();
                if (remainingSeconds <= 0) {
                    stopTimer();
                    onTimeExpired();
                }
            }));
            countdown.setCycleCount(TIMER_SECONDS);
            countdown.playFromStart();
        }

        private void stopTimer() {
            if (countdown != null) {
                countdown.stop();
            }
        }

        private void updateTimerLabel() {
            int s = Math.max(0, remainingSeconds);
            String fmt = String.format("00:00:%02d", s);
            timerLabel.setText(fmt);
        }

        private void onTimeExpired() {
            if (!roundActive) return;
            setRoundActive(false);
            if (errorPlayer != null) try {
                errorPlayer.stop();
                errorPlayer.play();
            } catch (Exception ignored) {
            }
            if (terrorPlayer != null) try {
                terrorPlayer.stop();
            } catch (Exception ignored) {
            }
            Platform.runLater(() -> {
                GameAlert.show(primaryStage, "Tempo esgotado! A resposta correta era: "
                        + getAnswerText(questions.get(currentQuestion))
                        + "\nVocê saiu com R$ " + currentPrize);
                onGameEndRef.run();
            });
        }
    } // end GameScreen

    // helpers
    private void playClickSoundOnce() {
        playClick();
    }

    private void playClickSilentSafe() {
        playClick();
    }

    private void playClickPlayerReset() {
    }

    private void playClickPlayerAgain() {
    }

    private void playClickIfExists() {
        playClick();
    }

    private void showGameScreenPlaceholder() {
    }

    private void showAlert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    private List<Question> loadQuestionsFromFileSimple(String filename) {
        List<Question> list = new ArrayList<>();
        Path p = Paths.get(System.getProperty("user.dir"), filename);
        if (!Files.exists(p)) {
            return list;
        }
        try {
            List<String> lines = Files.readAllLines(p);
            for (String ln : lines) {
                ln = ln.trim();
                if (ln.isEmpty() || ln.startsWith("#")) {
                    continue;
                }
                String[] parts = ln.split("\\|", -1);
                if (parts.length >= 6) {
                    list.add(new Question(parts[0].trim(), parts[1].trim(), parts[2].trim(), parts[3].trim(), parts[4].trim(), parts[5].trim().toUpperCase().charAt(0)));
                }
            }
        } catch (IOException e) {
            System.out.println(" Erro lendo " + filename + ": " + e.getMessage());
        }
        return list;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
