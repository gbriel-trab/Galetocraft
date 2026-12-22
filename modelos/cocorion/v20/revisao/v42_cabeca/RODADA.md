# v42 — rosto e crista (23/11)

Pedido do dono: "Aplique agora o revisor apenas no rosto e crista dele especificamente". O revisor (`revisor-galeto`,
§4/§5/§10) auditou só a cabeça.

**Placar da cabeça na v41:** 1 de 5 traços A fiel (o olho) e 2 de 3 traços B.

## Conferido contra a ficha

| ponto | situação |
|---|---|
| V vermelho | procede. As penas vermelhas subiam acima da cabeça como chifres; na ficha o V fica colado na cara, por cima do olho, descendo até o bico. |
| Crista | procede. Na ficha é larga e espetada (de costas, ~1,5 × a cabeça), com topete alto na frente e mechas finas para trás; no modelo era uma placa lisa da largura da cabeça, terminando num chifre. |
| Bico | procede. De frente, o topo claro do gancho lia "2º bloco" (bico de pato). |
| Cicatrizes | procede. Na ficha são riscos visíveis; no modelo eram 2 px. |
| Cor da cabeça (rampa nova e sem grão) | não aplicado: mexe na pintura aprovada do Estudo 8 em todo o branco. |

## O que a v42 fez

Arquivo `parte_v42.js`, que roda depois da `v41`. Os ossos e a animação da cabeça Braviary não mudaram. São 132
peças (+3).

- **V vermelho rente à cara:** 1 plano por lado (3,8 × 1,6), do centro acima do bico subindo 26° para fora, por cima
  do olho. A sobrancelha preta fica na beira de baixo. Saem as 4 peças que subiam como chifre.
- **Crista mais larga:** a juba2 passou de 8,4 para 10 e a juba3 de 6,4 para 8 (franja e tufos acompanham). Entram
  2 tufos de lado na juba e 2 na juba3, inclinados 50° para aparecer de frente e de costas (+4), e uma fileira de
  pontas deitada no fim da juba (+1).
- **Topete da frente:** a pena do meio da auréola passou de 4,6 para 6,5, quase em pé, com a ponta curvando para a
  frente. As laterais cresceram de 4,3 para 5,5.
- **Mechas de trás:** as 2 plumas ficaram finas (2 u) e longas (7 + 5), com a ponta descendo em onda. Antes eram
  placas subindo.
- **Bico:** o gancho afinou (2 → 1,4) e escureceu, para ler como ponta curva.
- **Cicatrizes:** um X vermelho na testa (face de cima, de um lado só) e um risco de 3 px na bochecha.

As 8 regras de leitura deram todas dentro.

Prancha: `prancha_cabeca_ficha_v41_v42.png` (ficha | v41 | v42, em frente, 3/4, perfil, costas e de cima).
Projeto: `cocorion_v42_rosto_crista.bbmodel`. A v37 segue oficial no mod. Não foi testada no Minecraft.

## Correção: "Tampou o olho dele agora" (dono)
O V rente à cara estava com o giro invertido: a ponta de fora descia e a faixa cruzava o olho (medido no mundo: olho
y 39,7–41,9; faixa y 39,6–42,9). Agora o giro sobe para fora (−s·26°), a faixa fica 0,3 mais alta e mais fina (1,6 →
1,3): faixa y 41,8–44,4, o olho 2×2 fica inteiro embaixo da sobrancelha preta. Prancha `olho_corrigido.png`.
