# CINDERS · REQUIEM — Paisagem

> O sol se apagou antes da fogueira.

De cabeça baixa, um cavaleiro vela o que resta do fogo. No vale, a névoa passa pelos arcos de uma abadia em ruínas.

<p align="center">
  <img src="preview.gif" width="960" alt="Um cavaleiro de armadura gasta junto à fogueira. Do outro lado do vale, uma abadia gótica sob o eclipse.">
</p>

**Animação em Java 2D** · ciclo de 12 segundos · paisagem 16:9 · 1920 × 1080 a 30 fps · sem áudio

## Abrir a animação

Extraia a pasta inteira e execute **Iniciar.cmd** no Windows. O pacote inclui o JAR e requer Java 17 ou mais recente com suporte a interface gráfica.

No PowerShell, Linux ou macOS, abra um terminal dentro da pasta e execute

```sh
java -jar Cinders.jar
```

A janela abre em ASCII. Para começar em outro estilo, acrescente `--style pontilhismo` ou `--style areia`. Pressione **H** para ver os controles. A janela inicia em 16:9. Em outras proporções, o modo padrão preenche o espaço sem esticar a arte, com recorte central. Use **V** para ver a composição inteira, com margens se necessário. As exportações sempre mostram o quadro 16:9 completo.

| Controle | Ação |
| --- | --- |
| **1**, **2**, **3** | ASCII, pontilhismo e areia, respectivamente |
| **←** ou **→** | Estilo anterior ou seguinte |
| **Espaço** ou clique esquerdo | Pausar ou continuar |
| **R** | Voltar ao início do ciclo |
| **F11** ou **F** | Alternar tela cheia |
| **V** | Alternar entre preencher a janela e exibir a composição inteira |
| **H** ou clique direito | Mostrar ou ocultar os controles |
| **P** | Salvar PNG |
| **G** | Exportar GIF em loop |
| **M** | Exportar MP4 em H.264 |
| **T** | Salvar o quadro ASCII como texto |
| **X** | Interromper a exportação de vídeo ou GIF |
| **Esc** | Fechar a ajuda, sair da tela cheia ou encerrar a janela |

## Exportar

Os atalhos salvam arquivos em `exports/` a partir do instante exibido. O GIF e o MP4 percorrem um ciclo completo. A janela continua disponível durante o processamento. Aguarde a confirmação antes de fechar o programa.

PNG e TXT usam apenas o Java. Para GIF e MP4, disponibilize o **FFmpeg** no PATH. O MP4 requer o encoder `libx264`. Para indicar o executável no PowerShell, defina `$env:FFMPEG = 'C:\ffmpeg\bin\ffmpeg.exe'` na sessão antes de iniciar o JAR.

Também é possível renderizar direto no terminal, inclusive sem abrir uma janela.

```sh
java -jar Cinders.jar --style ascii --out exports/Brasa.mp4
java -jar Cinders.jar --style pontilhismo --out exports/Torres.gif --size 640 --fps 10
java -jar Cinders.jar --style areia --out exports/Eclipse.png --time 4.5
java -jar Cinders.jar --style ascii --out exports/Vigilia.txt --time 7
```

| Opção | Comportamento |
| --- | --- |
| `--out` | A extensão escolhe o formato. Um arquivo existente é preservado. |
| `--style` | `ascii`, `pontilhismo` ou `areia` |
| `--size` | Largura em pixels, múltipla de 32, entre 320 e 3840. A altura é calculada em 16:9. PNG e MP4 usam 1920 × 1080 por padrão e GIF usa 640 × 360. |
| `--fps` | Entre 1 e 60. Padrão de 30 para MP4 e 12 para GIF. |
| `--time` | Início em segundos. Aceita fração com ponto decimal. |
| `--help` | Resumo das opções |

Para ver os caracteres individualmente, abra o PNG em 100%. O TXT tem 320 colunas e 135 linhas. Use fonte monoespaçada e desative a quebra automática de linhas. A proporção do texto depende da fonte.

## Construção da cena

A pintura digital em `assets/Abbey.png` define a pose do cavaleiro, a abadia, o terreno e a espada. O arquivo vai dentro do JAR. A câmera e o corpo do cavaleiro ficam imóveis durante a vigília.

O Java calcula as regiões de luz e de oclusão a partir das coordenadas da pintura. Campos de ruído periódicos movem a névoa e as nuvens em velocidades diferentes. A intensidade da chama controla o brilho das placas de aço e o reflexo na pedra molhada. As brasas e as cinzas seguem trajetórias independentes. As aves e as tiras soltas da capa são desenhadas a cada quadro.

Para trocar a pintura, ajuste também os contornos em `Depth.java`, a posição do fogo em `Hearth.java` e os pontos de origem das partículas e do tecido em `CindersWind.java`. As máscaras usam uma referência de 1672 pixels de largura. A iluminação da fogueira e as partículas usam coordenadas locais ancoradas na pilha de lenha. Recompile para incorporar a alteração ao JAR.

Cada quadro passa por um de três métodos de desenho.

- **ASCII** escolhe um glifo pela luminosidade da célula e recupera a cor dos realces. O alfabeto bitmap está no código.
- **Pontilhismo** distribui pontos de raio variável com um pequeno deslocamento fixo para cada posição.
- **Areia** converte a luz em densidade de grãos âmbar sobre um fundo escuro.

A prévia em tempo real usa uma resolução interna menor. A exportação recalcula a cena em intervalos regulares, sem capturar o conteúdo da janela. Para 30 fps, são 360 quadros. A amostragem exclui o instante final, que corresponderia ao primeiro quadro do ciclo seguinte.

## Código e testes

O projeto usa o JDK padrão. No Windows, execute **Compilar.cmd** para gerar um novo JAR. Para compilar e rodar os testes pelo terminal, use um JDK 17 ou mais recente.

```sh
javac --release 17 -encoding UTF-8 -d build -sourcepath src src/Cinders.java
jar --create --file Cinders.jar --main-class Cinders -C build . -C . assets
javac --release 17 -encoding UTF-8 -cp build -d build tests/CindersTest.java
java -cp build CindersTest
```

O teste verifica a mudança entre os primeiros quadros, a igualdade entre os instantes 0 e 12 segundos e as dimensões da malha ASCII e o enquadramento em diferentes tamanhos de tela.

| Arquivo em `src/` | Responsabilidade |
| --- | --- |
| `Cinders.java`, `Viewer.java` | Linha de comando, janela Swing e teclado |
| `Art.java`, `Depth.java` | Leitura da pintura, máscaras e iluminação |
| `Flow.java`, `Atmosphere.java` | Ruído, céu, eclipse e névoa |
| `Hearth.java`, `CindersWind.java`, `Scene.java` | Tecido, aves, partículas, fogo e composição |
| `Prints.java` | Conversão para os três estilos |
| `Export.java` | Arquivos de imagem e texto, envio dos quadros ao FFmpeg |
