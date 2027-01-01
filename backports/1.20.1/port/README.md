# Área de trabalho do port completo

`honeydusk/` contém a base de 1.21.1 para adaptação. `reference/`
contém as fontes específicas das versões publicadas no repositório original
26.1.2, 26.2 e 26.3, obtidas no commit b67097a86b583f60a9c011798335ab6c70701f63.
Não foi encontrada uma versão 26.4 nesse repositório.

Esta árvore ainda não compila para 1.20.1 e não é incluída no JAR distribuído.
O diagnóstico inicial com Java 21 registrou 529 erros de compilação.
As classes e mixins de renderização precisam de adaptação às APIs do
Minecraft 1.20.1. A compatibilidade Java 17 também permanece pendente.

O build em `../forge` continua produzindo a implementação parcial.
