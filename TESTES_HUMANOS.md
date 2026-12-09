# Testes humanos de aceitação — Jogo do Milhão

## Relatório do testador — 07/12/2026

**Relato:** Na sétima partida, o jogo repetiu aproximadamente cinco perguntas,
incluindo perguntas sobre Pelé e sobre o Brasil. O testador afirmou que
**não fechou nem reabriu o aplicativo** durante o problema.

**Classificação:** defeito funcional de prioridade alta, reproduzível por
esgotamento parcial dos níveis EASY/HARD combinado com reciclagem prematura.
O funcionamento anterior permitia reutilizar perguntas de um nível quando o
grupo se esgotava, mesmo com muitas perguntas de outros grupos ainda inéditas.

**Correção na branch de desenvolvimento:**
- Os grupos de dificuldade foram redistribuídos editorialmente, sem alterar
  as respostas corretas ou o sorteio e mantendo a escada 3/3/3/1.
- Banco português: EASY 48, MEDIUM 57, HARD 45, EXPERT 15.
- Banco inglês: EASY 48, MEDIUM 68, HARD 45, EXPERT 15.
- Três questões em português sobre deserto, floresta e elefante, que repetiam
  fatos já cobrados, foram substituídas por fatos diferentes.
- O histórico continua sendo marcado quando a pergunta é exibida ao jogador,
  independentemente de ele acertar, errar, pular ou encerrar a partida.

## Verificação automatizada vinculada ao teste humano

`test/jogodomilhao/RegressionChecks.java` executa 12 cenários:

- PT e EN;
- dois pulos em EASY, MEDIUM ou HARD;
- sete partidas dentro da mesma sessão ou recriando o objeto de jogo;
- **84 perguntas exibidas por cenário, sem repetição e com dificuldade correta**;
- arquivo de histórico persistente crescendo após cada partida;
- oitava partida iniciando com uma pergunta inédita.

Este ensaio evita repetição prematura em sete partidas, mas o banco é finito:
quando todas as questões de um mesmo nível tiverem sido vistas, a versão atual
poderá iniciar outro ciclo desse nível. Não se deve prometer exclusividade
ilimitada sem aumentar o banco. Novos relatos devem ser verificados levando
em conta qual nível se esgotou e quantos pulos foram utilizados.

## Teste humano no Windows / NetBeans ou standalone

Use uma versão recente da branch `feature/difficulty-responsive-ui`, sem
misturar o executável compilado anteriormente com os arquivos atualizados.

1. Inicie o jogo em Português e anote o número da partida.
2. Jogue sete partidas consecutivas, com até dois pulos por partida.
3. Registre o enunciado de cada pergunta realmente exibida, **inclusive as
   perguntas substituídas por um pulo**. Uma pergunta é consumida ao ser exibida.
4. Teste também **Jogar novamente** e uma execução com fechar/reabrir.
5. Compare os enunciados das partidas. Não deve haver repetição de perguntas
   nessas sete partidas de um histórico novo, nos cenários cobertos acima.
6. Confirme que o nível da rodada segue:
   1–3 fácil, 4–6 médio, 7–9 difícil, 10 expert.
7. Confira o áudio **Tem certeza?**, que deve continuar sendo reproduzido
   após o primeiro clique, com confirmação apenas no segundo.
8. Confirme que a última vitória exibe a barra de ouro, confetes, menu e replay.

**Histórico local:** `%USERPROFILE%\.jogodomilhao\used_questions_pt.txt`
(inglês: `used_questions_en.txt`). O arquivo deve crescer à medida que
perguntas novas são exibidas. **Não apague, zere ou renomeie o histórico do
testador durante o ensaio**, pois isso invalida a comparação.

Se houver repetição, registre: idioma, número da partida, rodada, enunciado
exato, pulos utilizados, se a janela foi fechada e tamanho do histórico.
Também anexe a captura de tela e informe se foi NetBeans ou standalone.
Sem a versão do executável e o histórico real, a análise não deve concluir
que o erro foi resolvido na máquina do testador.

## Critério de aceite

O defeito só será considerado encerrado depois de:
(a) testes automatizados completos e
(b) reteste humano no executável atualizado, sem reaparecimento do defeito.
A compilação bem-sucedida por si só não comprova a aceitação.
