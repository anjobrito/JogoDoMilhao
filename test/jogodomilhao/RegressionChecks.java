package jogodomilhao;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Headless regression checks for the real GameScreen question-selection code.
 *
 * This class deliberately never starts the GUI. JavaFX compilation is covered
 * by the CI build; a human must still validate visual layout and audio on
 * the target Windows/NetBeans environment.
 */
public final class RegressionChecks {

    private static int assertions;
    private static final Class<?> SCREEN;
    private static final Constructor<?> SCREEN_CTOR;

    static {
        try {
            SCREEN = Class.forName("jogodomilhao.JogoDoMilhao$GameScreen");
            SCREEN_CTOR = SCREEN.getDeclaredConstructor(JogoDoMilhao.class, String.class);
            SCREEN_CTOR.setAccessible(true);
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private RegressionChecks() {}

    private static void verify(boolean condition, String description) {
        assertions++;
        if (!condition) throw new AssertionError(description);
    }

    private static Object screen(String language) throws Exception {
        return SCREEN_CTOR.newInstance(new JogoDoMilhao(), language);
    }

    private static Object call(Object screen, String name, Class<?>[] params, Object... args) throws Exception {
        Method method = SCREEN.getDeclaredMethod(name, params);
        method.setAccessible(true);
        return method.invoke(screen, args);
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object screen, String name) throws Exception {
        Field f = SCREEN.getDeclaredField(name);
        f.setAccessible(true);
        return (T) f.get(screen);
    }

    private static String[] answers(JogoDoMilhao.Question q) {
        return new String[]{q.a, q.b, q.c, q.d};
    }

    private static String correctAnswer(JogoDoMilhao.Question q) {
        return answers(q)[q.correct - 'A'];
    }

    private static void testBank(String language, int expectedSize) throws Exception {
        Object g = screen(language);
        call(g, "loadPrizes", new Class<?>[0]);
        call(g, "loadQuestions", new Class<?>[0]);
        List<JogoDoMilhao.Question> pool = field(g, "questionPool");
        List<JogoDoMilhao.Question> game = field(g, "questions");
        List<Integer> prizes = field(g, "prizes");
        verify(pool.size() == expectedSize, language + " bank size: " + pool.size());
        // Guard the newly expanded four-level bank against accidental deletion
        // or future reclassification that breaks prize progression.
        int easy = 0, medium = 0, hard = 0, expert = 0;
        for (JogoDoMilhao.Question q : pool) {
            if (q.difficulty == JogoDoMilhao.Difficulty.EASY) easy++;
            else if (q.difficulty == JogoDoMilhao.Difficulty.MEDIUM) medium++;
            else if (q.difficulty == JogoDoMilhao.Difficulty.HARD) hard++;
            else if (q.difficulty == JogoDoMilhao.Difficulty.EXPERT) expert++;
        }
        verify(easy == 120, language + " EASY tier count: " + easy);
        verify(medium == ("pt".equals(language) ? 99 : 110),
                language + " MEDIUM tier count: " + medium);
        verify(hard == 72, language + " HARD tier count: " + hard);
        verify(expert == 24, language + " EXPERT tier count: " + expert);
        verify(game.size() == 1, "Only first question should be reserved");
        verify(prizes.size() == 10 && prizes.get(9) == 1000000,
                "Prize ladder must end at 1,000,000");
        Set<String> keys = new HashSet<>();
        for (JogoDoMilhao.Question q : pool) {
            verify(keys.add(q.text.trim().toLowerCase(java.util.Locale.ROOT)),
                    "Duplicate question in " + language + ": " + q.text);
            verify(q.correct >= 'A' && q.correct <= 'D', "Invalid correct key " + q.text);
            verify(!q.text.trim().isEmpty(), "Empty question in " + language);
            List<String> original = new ArrayList<>(Arrays.asList(answers(q)));
            Collections.sort(original);
            for (int i = 0; i < 30; i++) {
                JogoDoMilhao.Question shuffled = (JogoDoMilhao.Question)
                        call(g, "shuffleAnswers", new Class<?>[]{JogoDoMilhao.Question.class}, q);
                verify(correctAnswer(q).equals(correctAnswer(shuffled)),
                        "Answer moved incorrectly for: " + q.text);
                List<String> randomized = new ArrayList<>(Arrays.asList(answers(shuffled)));
                Collections.sort(randomized);
                verify(original.equals(randomized),
                        "Shuffle lost an option for: " + q.text);
            }
        }

        Set<String> shown = new HashSet<>();
        for (int round = 0; round < 10; round++) {
            JogoDoMilhao.Question next;
            if (round == 0) {
                List<JogoDoMilhao.Question> gameQuestions = field(g, "questions");
                next = gameQuestions.get(0);
            } else {
                JogoDoMilhao.Difficulty difficulty = (JogoDoMilhao.Difficulty)
                        call(g, "difficultyForRound", new Class<?>[]{int.class}, round);
                next = (JogoDoMilhao.Question) call(g, "selectUnusedQuestion",
                        new Class<?>[]{JogoDoMilhao.Difficulty.class}, difficulty);
            }
            verify(next != null, language + " question missing at round " + round);
            JogoDoMilhao.Difficulty expected = round < 3 ? JogoDoMilhao.Difficulty.EASY
                    : round < 6 ? JogoDoMilhao.Difficulty.MEDIUM
                    : round < 9 ? JogoDoMilhao.Difficulty.HARD
                    : JogoDoMilhao.Difficulty.EXPERT;
            verify(next.difficulty == expected,
                    "Difficulty regression at round " + (round + 1)
                    + " in " + language + ": expected " + expected + ", got " + next.difficulty);
            verify(shown.add(next.text), "Repeated question in single game");
            call(g, "markQuestionAsUsed", new Class<?>[]{JogoDoMilhao.Question.class}, next);
        }

        Path history = (Path) call(g, "getQuestionHistoryFile", new Class<?>[0]);
        verify(Files.exists(history), "Question history is not stored");
        verify(Files.readAllLines(history, StandardCharsets.UTF_8).size() == 10,
                "History must track all 10 questions actually shown");

        Object second = screen(language);
        call(second, "loadPrizes", new Class<?>[0]);
        call(second, "loadQuestions", new Class<?>[0]);
        List<JogoDoMilhao.Question> secondGame = field(second, "questions");
        verify(!shown.contains(secondGame.get(0).text),
                "History must prevent repeat across sessions");

        // Directly test the resource classpath fallback (project directory absent).
        String cwd = System.getProperty("user.dir");
        try {
            System.setProperty("user.dir", Files.createTempDirectory("jdmmissingbank").toString());
            List<String> read = (List<String>) call(g, "readQuestionLines",
                    new Class<?>[]{String.class}, "questions_" + language.toUpperCase() + ".txt");
            verify(read != null && read.size() >= expectedSize,
                    "Classpath question data unavailable from alternate work directory");
        } finally {
            System.setProperty("user.dir", cwd);
        }

        System.out.println(language.toUpperCase() + ": " + pool.size()
                + " questions checked; randomized answers, ten rounds, history, fallback: OK");
    }

    private static void testNewCultureQuestions(String language) throws Exception {
        Object g = screen(language);
        call(g, "loadPrizes", new Class<?>[0]);
        call(g, "loadQuestions", new Class<?>[0]);
        List<JogoDoMilhao.Question> pool = field(g, "questionPool");
        // Samples from all three new themes, including both Forrest Gump
        // questions and a high-difficulty film question.
        String[][] samples = "pt".equals(language)
                ? new String[][] {
                    {"No filme Forrest Gump, como a inteligência de Forrest", "Com QI abaixo da média", "EASY"},
                    {"No filme Forrest Gump, em qual esporte Forrest", "Tênis de mesa", "HARD"},
                    {"Qual personagem da Turma da Mônica costuma trocar", "Cebolinha", "EASY"},
                    {"Qual cachorro azul estrelou as primeiras", "Bidu", "HARD"},
                    {"Qual piloto brasileiro conquistou três títulos", "Ayrton Senna", "EASY"},
                    {"Qual escritora brasileira publicou Quarto de Despejo", "Carolina Maria de Jesus", "EXPERT"},
                    {"No filme Blade Runner (1982)", "Tyrell Corporation", "EXPERT"}
                }
                : new String[][] {
                    {"In Forrest Gump, how is Forrest's intelligence", "As having a below-average IQ", "EASY"},
                    {"In Forrest Gump, which sport does Forrest", "Table tennis", "HARD"},
                    {"Which character from Brazil's Monica's Gang", "Cebolinha", "EASY"},
                    {"Which blue dog starred in Mauricio de Sousa", "Bidu", "HARD"},
                    {"Which Brazilian driver won three Formula One", "Ayrton Senna", "EASY"},
                    {"Which Brazilian writer published Child of the Dark", "Carolina Maria de Jesus", "EXPERT"},
                    {"In Blade Runner (1982)", "Tyrell Corporation", "EXPERT"}
                };
        for (String[] sample : samples) {
            JogoDoMilhao.Question found = null;
            for (JogoDoMilhao.Question q : pool) {
                if (q.text.startsWith(sample[0])) {
                    found = q;
                    break;
                }
            }
            verify(found != null, "Missing new question: " + sample[0]);
            verify(correctAnswer(found).equals(sample[1]),
                    "Wrong answer key for new question: " + sample[0]);
            verify(found.difficulty.name().equals(sample[2]),
                    "Incorrect difficulty for new question: " + sample[0]);
        }
        System.out.println("PASS: " + language.toUpperCase()
                + " new Brazilian culture, personalities and film question samples");
    }

    private static void testHistoryCycle() throws Exception {
        Object g = screen("pt");
        call(g, "loadPrizes", new Class<?>[0]);
        call(g, "loadQuestions", new Class<?>[0]);
        List<JogoDoMilhao.Question> pool = field(g, "questionPool");
        Path history = (Path) call(g, "getQuestionHistoryFile", new Class<?>[0]);
        Set<String> all = new HashSet<>();
        for (JogoDoMilhao.Question question : pool) {
            all.add(question.text.trim().toLowerCase(java.util.Locale.ROOT));
        }
        Files.write(history, all, StandardCharsets.UTF_8);
        call(g, "loadPersistentQuestionUsage", new Class<?>[0]);
        call(g, "buildQuestionsForGame", new Class<?>[0]);
        List<JogoDoMilhao.Question> selected = field(g, "questions");
        verify(selected.size() == 1, "New cycle must have a first question");
        call(g, "markQuestionAsUsed",
                new Class<?>[]{JogoDoMilhao.Question.class}, selected.get(0));
        verify(Files.readAllLines(history, StandardCharsets.UTF_8).size() == 1,
                "New global history cycle should restart after all questions were seen");

        // Reserve one more question to represent a shown question of the current cycle.
        JogoDoMilhao.Question second = (JogoDoMilhao.Question) call(g, "selectUnusedQuestion",
                new Class<?>[]{JogoDoMilhao.Difficulty.class}, JogoDoMilhao.Difficulty.MEDIUM);
        verify(second != null, "Should find second question for current cycle");
        call(g, "markQuestionAsUsed",
                new Class<?>[]{JogoDoMilhao.Question.class}, second);
        call(g, "resetPersistentQuestionHistory", new Class<?>[0]);
        Set<String> saved = new HashSet<>(Files.readAllLines(history, StandardCharsets.UTF_8));
        verify(saved.contains(selected.get(0).text.trim().toLowerCase(java.util.Locale.ROOT)),
                "Cycle rollover lost previously shown question");
        verify(saved.contains(second.text.trim().toLowerCase(java.util.Locale.ROOT)),
                "Cycle rollover lost current round question");
    }

    private static void testTierExhaustion(String language) throws Exception {
        Object game = screen(language);
        call(game, "loadPrizes", new Class<?>[0]);
        call(game, "loadQuestions", new Class<?>[0]);
        List<JogoDoMilhao.Question> pool = field(game, "questionPool");
        Set<String> used = field(game, "persistentUsedQuestionKeys");
        Set<String> reserved = field(game, "sessionReservedQuestionKeys");

        // Simulate several sessions that used every EASY question, while
        // MEDIUM/HARD/EXPERT questions are still unseen.
        used.clear();
        int easyCount = 0;
        for (JogoDoMilhao.Question question : pool) {
            if (question.difficulty == JogoDoMilhao.Difficulty.EASY) {
                used.add(question.text.trim().toLowerCase(java.util.Locale.ROOT));
                easyCount++;
            }
        }
        verify(easyCount >= 5, "Missing EASY bank in " + language);
        call(game, "savePersistentQuestionUsage", new Class<?>[0]);

        JogoDoMilhao.Question first = (JogoDoMilhao.Question) call(
                game, "selectUnusedQuestion",
                new Class<?>[]{JogoDoMilhao.Difficulty.class},
                JogoDoMilhao.Difficulty.EASY);
        verify(first != null && first.difficulty == JogoDoMilhao.Difficulty.EASY,
                "An exhausted easy bucket must never serve a harder question");
        verify(!reserved.isEmpty(), "Current-game reservations lost after tier recycle");

        // Even after skipping, the replacement must be EASY and unique.
        JogoDoMilhao.Question second = (JogoDoMilhao.Question) call(
                game, "selectUnusedQuestion",
                new Class<?>[]{JogoDoMilhao.Difficulty.class},
                JogoDoMilhao.Difficulty.EASY);
        verify(second != null && second.difficulty == JogoDoMilhao.Difficulty.EASY,
                "Skipped EASY question must stay in its tier");
        verify(!first.text.equals(second.text), "Tier recycle repeated in current game");

        Object freshSession = screen(language);
        call(freshSession, "loadPrizes", new Class<?>[0]);
        call(freshSession, "loadQuestions", new Class<?>[0]);
        List<JogoDoMilhao.Question> freshQuestions = field(freshSession, "questions");
        verify(freshQuestions.size() == 1
                        && freshQuestions.get(0).difficulty == JogoDoMilhao.Difficulty.EASY,
                "Restart should open with a genuinely EASY question");
        System.out.println("PASS: " + language.toUpperCase()
                + " difficulty tier recovery and no cross-tier fallback");
    }


    /**
     * HUMAN ACCEPTANCE REGRESSION: a player reported five repeated questions
     * on the seventh game without closing the application. Simulate SEVEN
     * complete consecutive games and two skips per game, asserting that
     * every displayed question remains unique, survives restart, and retains
     * the strict tier ladder. Run for both languages and all help placements.
     *
     * Reuse a GameScreen to simulate staying in-game; recreate it to simulate
     * replay or restarting the application with the same persisted history.
     */
    private static void testSevenHumanPlaythroughs(
            String language, JogoDoMilhao.Difficulty skipTier, boolean reuseScreen)
            throws Exception {
        String previousHome = System.getProperty("user.home");
        Path isolatedHome = Files.createTempDirectory("jdm-human-seven-" + language + "-");
        System.setProperty("user.home", isolatedHome.toString());
        try {
            Object game = null;
            Set<String> allSeen = new HashSet<>();
            for (int match = 0; match < 7; match++) {
                if (!reuseScreen || game == null) {
                    game = screen(language);
                    call(game, "loadPrizes", new Class<?>[0]);
                }
                call(game, "loadQuestions", new Class<?>[0]);
                List<JogoDoMilhao.Question> opening = field(game, "questions");
                verify(opening.size() == 1, "Match " + match + " missing opening question");

                int skipRound = skipTier == JogoDoMilhao.Difficulty.EASY ? 0
                        : skipTier == JogoDoMilhao.Difficulty.MEDIUM ? 4 : 7;
                for (int round = 0; round < 10; round++) {
                    JogoDoMilhao.Difficulty required =
                            (JogoDoMilhao.Difficulty) call(game,
                                    "difficultyForRound", new Class<?>[]{int.class}, round);
                    JogoDoMilhao.Question q = round == 0
                            ? opening.get(0)
                            : (JogoDoMilhao.Question) call(game, "selectUnusedQuestion",
                                    new Class<?>[]{JogoDoMilhao.Difficulty.class}, required);
                    verify(q != null, "Question absent at match " + (match + 1)
                            + ", round " + (round + 1) + ", " + language);
                    verify(q.difficulty == required,
                            "Tier progression broken for " + language);
                    String key = q.text.trim().toLowerCase(java.util.Locale.ROOT);
                    verify(allSeen.add(key), "HUMAN BUG: question repeated on match "
                            + (match + 1) + " in " + language + ": " + q.text);
                    call(game, "markQuestionAsUsed",
                            new Class<?>[]{JogoDoMilhao.Question.class}, q);

                    if (round == skipRound) {
                        for (int skip = 0; skip < 2; skip++) {
                            JogoDoMilhao.Question replacement =
                                    (JogoDoMilhao.Question) call(game, "selectUnusedQuestion",
                                            new Class<?>[]{JogoDoMilhao.Difficulty.class}, required);
                            verify(replacement != null,
                                    "Skip replacement missing at match " + (match + 1));
                            verify(replacement.difficulty == required,
                                    "Skip changed question difficulty");
                            String replacementKey = replacement.text.trim()
                                    .toLowerCase(java.util.Locale.ROOT);
                            verify(allSeen.add(replacementKey),
                                    "HUMAN BUG: skip repeated question on match "
                                            + (match + 1) + ": " + replacement.text);
                            call(game, "markQuestionAsUsed",
                                    new Class<?>[]{JogoDoMilhao.Question.class}, replacement);
                        }
                    }
                }
                Path history = (Path) call(game, "getQuestionHistoryFile", new Class<?>[0]);
                List<String> historyLines = Files.readAllLines(history, StandardCharsets.UTF_8);
                verify(historyLines.size() == (match + 1) * 12,
                        "Persistent question-history count reset after match " + (match + 1)
                                + ": " + historyLines.size());
                verify(new HashSet<>(historyLines).containsAll(allSeen),
                        "Persistent history lost displayed questions after match " + (match + 1));
            }
            verify(allSeen.size() == 84,
                    "Seven games with skips must display 84 different questions");
            // Even a new object (new JVM would read the same file) may not
            // repeat questions shown during the seven human test sessions.
            Object after = screen(language);
            call(after, "loadPrizes", new Class<?>[0]);
            call(after, "loadQuestions", new Class<?>[0]);
            List<JogoDoMilhao.Question> nextGame = field(after, "questions");
            verify(nextGame.size() == 1 && !allSeen.contains(nextGame.get(0).text
                            .trim().toLowerCase(java.util.Locale.ROOT)),
                    "History did not survive player opening an eighth game");
            System.out.println("PASS: human playtest: " + language + ", skips="
                    + skipTier + ", " + (reuseScreen ? "same application" : "new sessions")
                    + ", seven games, 84 unique questions, persistent history");
        } finally {
            System.setProperty("user.home", previousHome);
        }
    }


    /**
     * 24 complete games without skipping use all 72 HARD questions and
     * all 24 EXPERT questions exactly once. Additional targeted scenarios
     * spend both skips at the same difficulty and prove its cycle capacity.
     *
     * Each run has its own fresh persistent history. Unlike the seven-game
     * smoke test, this verifies the new capacities, not merely one week
     * of user sessions.
     */
    private static void testExpandedCapacity(
            String language, JogoDoMilhao.Difficulty skipTier, int games)
            throws Exception {
        String previousHome = System.getProperty("user.home");
        Path isolated = Files.createTempDirectory("jdm-capacity-" + language + "-");
        System.setProperty("user.home", isolated.toString());
        try {
            Set<String> seen = new HashSet<>();
            for (int match = 0; match < games; match++) {
                Object g = screen(language);
                call(g, "loadPrizes", new Class<?>[0]);
                call(g, "loadQuestions", new Class<?>[0]);
                List<JogoDoMilhao.Question> first = field(g, "questions");
                verify(first.size() == 1,
                        "Capacity test: failed to open match " + (match + 1));
                for (int round = 0; round < 10; round++) {
                    JogoDoMilhao.Difficulty tier = (JogoDoMilhao.Difficulty)
                            call(g, "difficultyForRound", new Class<?>[]{int.class}, round);
                    JogoDoMilhao.Question q = round == 0 ? first.get(0)
                            : (JogoDoMilhao.Question) call(g,
                                    "selectUnusedQuestion",
                                    new Class<?>[]{JogoDoMilhao.Difficulty.class}, tier);
                    verify(q != null && q.difficulty == tier,
                            "Missing or wrong-tier question at match " + (match + 1));
                    verify(seen.add(q.text.toLowerCase(java.util.Locale.ROOT)),
                            "Repeated question before advertised capacity: " + q.text);
                    call(g, "markQuestionAsUsed",
                            new Class<?>[]{JogoDoMilhao.Question.class}, q);
                    if (tier == skipTier
                            && (round == 0 || round == 4 || round == 7 || round == 9)) {
                        for (int skip = 0; skip < 2; skip++) {
                            JogoDoMilhao.Question replacement =
                                    (JogoDoMilhao.Question) call(g,
                                            "selectUnusedQuestion",
                                            new Class<?>[]{JogoDoMilhao.Difficulty.class}, tier);
                            verify(replacement != null && replacement.difficulty == tier,
                                    "No skip replacement in " + tier);
                            verify(seen.add(replacement.text.toLowerCase(
                                            java.util.Locale.ROOT)),
                                    "Repeated skipped question before capacity: " + replacement.text);
                            call(g, "markQuestionAsUsed",
                                    new Class<?>[]{JogoDoMilhao.Question.class}, replacement);
                        }
                    }
                }
                Path history = (Path) call(g, "getQuestionHistoryFile", new Class<?>[0]);
                List<String> saved = Files.readAllLines(history, StandardCharsets.UTF_8);
                verify(saved.size() == seen.size(),
                        "Expanded history did not grow; " + match
                                + " matches, saved=" + saved.size()
                                + ", shown=" + seen.size());
            }
            int expected = games * (skipTier == null ? 10 : 12);
            verify(seen.size() == expected,
                    "Expected " + expected + " unique shown questions, got " + seen.size());
            System.out.println("PASS: expanded bank " + language + ", "
                    + games + " continuous games, "
                    + (skipTier == null ? "without skips" : "two skips in " + skipTier)
                    + ", " + expected + " unique questions");
        } finally {
            System.setProperty("user.home", previousHome);
        }
    }

    private static void testNewExpandedQuestions(String language) throws Exception {
        Object g = screen(language);
        call(g, "loadPrizes", new Class<?>[0]);
        call(g, "loadQuestions", new Class<?>[0]);
        List<JogoDoMilhao.Question> pool = field(g, "questionPool");
        String[][] samples = language.equals("pt")
                ? new String[][] {
                    {"Quantos vértices possui um cubo?", "Oito", "EASY"},
                    {"Qual instrumento de percussão é formado por dois discos", "Pratos", "EASY"},
                    {"Qual aparelho é utilizado para medir a pressão atmosférica?", "Barômetro", "EASY"},
                    {"Qual gás não inflamável é usado para encher balões", "Hélio", "EASY"},
                    {"Em qual país fica a Acrópole de Atenas?", "Grécia", "EASY"},
                    {"Qual estrutura celular modifica e empacota proteínas", "Complexo de Golgi", "MEDIUM"},
                    {"Qual elemento químico tem símbolo K", "Potássio", "MEDIUM"},
                    {"Em Forrest Gump, qual amigo de Forrest", "Bubba", "MEDIUM"},
                    {"Qual é a fórmula molecular do benzeno?", "C6H6", "HARD"},
                    {"Qual escritor italiano é o autor de O Nome da Rosa?", "Umberto Eco", "HARD"},
                    {"Qual exoplaneta descoberto em 1995", "51 Pegasi b", "EXPERT"},
                    {"Quem dirigiu o longa de animação japonês Akira", "Katsuhiro Otomo", "EXPERT"}
                }
                : new String[][] {
                    {"How many vertices does a cube have?", "Eight", "EASY"},
                    {"Which percussion instrument consists of two metal disks", "Cymbals", "EASY"},
                    {"Which instrument measures atmospheric pressure?", "Barometer", "EASY"},
                    {"Which nonflammable gas is often used to fill", "Helium", "EASY"},
                    {"In which country is the Acropolis of Athens located?", "Greece", "EASY"},
                    {"Which cell structure modifies and packages proteins", "Golgi apparatus", "MEDIUM"},
                    {"Which chemical element has the symbol K?", "Potassium", "MEDIUM"},
                    {"In Forrest Gump, which friend dreams", "Bubba", "MEDIUM"},
                    {"What is the molecular formula of benzene?", "C6H6", "HARD"},
                    {"Which Italian writer authored The Name of the Rose?", "Umberto Eco", "HARD"},
                    {"Which exoplanet discovered in 1995", "51 Pegasi b", "EXPERT"},
                    {"Who directed the 1988 Japanese animated feature Akira?", "Katsuhiro Otomo", "EXPERT"}
                };
        for (String[] sample : samples) {
            JogoDoMilhao.Question found = null;
            for (JogoDoMilhao.Question q : pool) {
                if (q.text.startsWith(sample[0])) {
                    found = q;
                    break;
                }
            }
            verify(found != null, "New expansion missing: " + sample[0]);
            verify(correctAnswer(found).equals(sample[1]),
                    "Incorrect new answer: " + sample[0]);
            verify(found.difficulty.name().equals(sample[2]),
                    "Incorrect tier: " + sample[0]);
        }
        System.out.println("PASS: bilingual new question answer keys, Brazilian culture, "
                + "film, geography, science and expert trivia");
    }

    private static void testSoundResolution() throws Exception {
        JogoDoMilhao app = new JogoDoMilhao();
        Method method = JogoDoMilhao.class.getDeclaredMethod("locateSound", String.class);
        method.setAccessible(true);
        for (String name : new String[]{
                "intro.mp3", "areyousure.mp3", "correct.mp3",
                "error.mp3", "terror.mp3", "transition.mp3"}) {
            String located = (String) method.invoke(app, name);
            String expected = Paths.get(System.getProperty("user.dir"),
                    "sounds", name).toAbsolutePath().toUri().toString();
            verify(expected.equals(located),
                    "Custom local sound must take precedence: " + name);
        }
        System.out.println("PASS: Original six local sound files take precedence.");
    }

    public static void main(String[] args) throws Exception {
        Path isolatedHome = Files.createTempDirectory("jogodomilhao-regression-");
        System.setProperty("user.home", isolatedHome.toString());
        testBank("pt", 315);
        testNewCultureQuestions("pt");
        testNewExpandedQuestions("pt");
        testBank("en", 326);
        testNewCultureQuestions("en");
        testNewExpandedQuestions("en");
        testHistoryCycle();
        testTierExhaustion("pt");
        testTierExhaustion("en");
        for (String lang : new String[]{"pt", "en"}) {
            for (JogoDoMilhao.Difficulty tier : new JogoDoMilhao.Difficulty[]{
                    JogoDoMilhao.Difficulty.EASY,
                    JogoDoMilhao.Difficulty.MEDIUM,
                    JogoDoMilhao.Difficulty.HARD}) {
                testSevenHumanPlaythroughs(lang, tier, true);
                testSevenHumanPlaythroughs(lang, tier, false);
            }
        }
        for (String lang : new String[]{"pt", "en"}) {
            testExpandedCapacity(lang, null, 24);
            testExpandedCapacity(lang, JogoDoMilhao.Difficulty.EASY, 24);
            testExpandedCapacity(lang, JogoDoMilhao.Difficulty.MEDIUM, 19);
            testExpandedCapacity(lang, JogoDoMilhao.Difficulty.HARD, 14);
            testExpandedCapacity(lang, JogoDoMilhao.Difficulty.EXPERT, 8);
        }
        testSoundResolution();
        System.out.println("PASS: " + assertions + " headless regression assertions");
    }
}
