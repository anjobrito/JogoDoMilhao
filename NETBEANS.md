# Executar Jogo do Milhão no Apache NetBeans 19 (Windows)

Este projeto continua sendo **JavaFX 8 + Ant**, com execução pela classe
`jogodomilhao.JogoDoMilhao`. A branch principal não deve ser alterada
até que a versão de desenvolvimento seja testada localmente.

## Preserve sua apresentação e os sons antes de atualizar

**Não utilize Git Reset --hard, Git Clean, nem exclua a pasta do projeto.**
Primeiro copie para uma pasta de segurança:

- `src/jogodomilhao/images/show_do_milhao_start.png` (sua apresentação local);
- `src/jogodomilhao/sounds/` e `sounds/` (se você personalizou os MP3);
- quaisquer outras alterações locais não publicadas.

O PNG pode existir apenas na sua máquina. O GitHub contém o JPG padrão
`src/jogodomilhao/images/show_do_milhao_start.jpg`. O carregador prioriza
seu PNG quando ele estiver presente; não exclua nem substitua o arquivo.

## JavaFX e plataforma

1. Em **Tools > Java Platforms**, confirme que existe um **JDK 8 com JavaFX**.
   Na instalação, procure `jre/lib/ext/jfxrt.jar`.
2. Em **Project Properties > Libraries**, selecione a plataforma **JDK 1.8**.
3. Se o Ant reclamar de `platforms.JDK_1.8.home`, verifique se o nome da
   plataforma cadastrada corresponde ao `platform.active=JDK_1.8` do
   `nbproject/project.properties`.
4. Como solução **local e não versionada**, é possível adicionar ao arquivo
   `nbproject/private/private.properties` a propriedade:
   `platforms.JDK_1.8.home=C:/CAMINHO/REAL/DO/SEU/JDK8`.
   Use exatamente a pasta mostrada como *Platform Folder* no NetBeans,
   sem incluir `/bin` e sem copiar esse caminho para o repositório.
5. O item `javafx.classpath.extension` não deve apontar para bibliotecas
   `javaws.jar`, `deploy.jar` ou `plugin.jar` ausentes; ele fica vazio.
   O JavaFX em si vem com o JDK 8 FX.

## Execução

1. Mantenha a branch `feature/difficulty-responsive-ui` selecionada.
2. Atualize o repositório com **Git > Remote > Pull**, depois de proteger
   os arquivos personalizados.
3. Execute **Clean and Build**, depois **F6 (Run Project)**.
4. Se houver erro, copie o texto integral da janela **Output**.
5. Confirme visualmente a tela de apresentação, música de abertura, efeitos,
   troca de idioma, 10 perguntas, 50:50, 2 pulos, cronômetro e histórico.

## Recursos esperados

| Recurso | Arquivo |
| --- | --- |
| Apresentação personalizada | `src/jogodomilhao/images/show_do_milhao_start.png` (opcional, priorizado) |
| Apresentação padrão | `src/jogodomilhao/images/show_do_milhao_start.jpg` |
| Música de abertura | `sounds/intro.mp3` / `src/jogodomilhao/sounds/intro.mp3` |
| Efeito da rodada | `sounds/terror.mp3` |
| Acerto | `sounds/correct.mp3` |
| Erro | `sounds/error.mp3` |
| Confirmação | `sounds/areyousure.mp3` |
| Transição | `sounds/transition.mp3` |
| Clique | `sounds/click.mp3` (opcional; não está no GitHub) |
| Perguntas atualizadas | `questions_PT.txt`, `questions_EN.txt` |

O software também aceita os sons do diretório `src/jogodomilhao/sounds/`.
A compilação e os testes automatizados são realizados pelo workflow
`.github/workflows/javafx-validation.yml`. Isso não substitui o teste
de áudio no próprio Windows.
