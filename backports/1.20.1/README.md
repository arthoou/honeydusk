# Honeydusk para Forge 1.20.1

Projeto independente para Java 17 e Forge 47.4.28. Execute `cd forge && ./gradlew build`.
O JAR reobfuscado fica em `forge/build/libs/`.

Abra o menu com K dentro de um mundo. As opções ficam em
`config/honeydusk-1201.properties`.

Esta primeira adaptação inclui brilho solar, nuvens procedurais e uma segunda
camada no preset Cinema. Os presets controlam esses efeitos. O renderizador
de terreno, sombras dinâmicas, água e pós-processamento da versão 1.21.1
ainda não foram portados. O preset Speed desativa os efeitos adicionais.
O ganho de FPS ainda não foi medido.
