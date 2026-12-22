# Revisão completa da v37 (23/11, depois da aprovação)

Pedido do dono: "Use o revisor para fazer uma análise completa dele agora, o revisor tem de ser atualizado sobre
todos os estudos que fizemos relacionado a modelagem".

Como foi feita:
- **Revisor:** subagente sonnet, com a régua nova `.claude/skills/modelar-galo/REVISOR.md` (Estudos 1–9) e as decisões
  do dono como travadas.
- **Pranchas:** os arquivos `01`–`05` desta pasta.
- **Conferência:** cada ponto foi conferido por mim no modelo (medidas e cores lidas da textura no Blockbench).
- **Aplicação:** nada foi aplicado. A v37 está aprovada e travada.

## Notas do revisor (régua dura, 9 = nível de aprovado)

| parte | nota |
|---|---|
| leitura geral / de longe | 6,5 |
| rosto (olho, máscara, bico) | 5,5 |
| cabeça / crista / juba | 6 |
| pescoço / gola | 7 |
| tronco / faixa | 7 |
| braços e penas-lâmina | 7,5 |
| coxas / pernas / pés | 5,5 |
| cauda | 6,5 |
| pintura | 7 |
| animação | 6,5 |
| encaixe no Cobblemon | 6 |
| reconhecimento da ficha | 7 |

**Teste cego** (sem a ficha): "ave humanoide esguia, branca-lilás, mangas verdes, faixa vermelha, duas lâminas
longas". De longe, lê "ave" pelas pernas e pela crista. A cabeça vira uma mancha clara, e no 3/4 a juba lê como
"chifre ou tromba cinza curvada".

## Os 10 pontos, conferidos no modelo

| # | ponto do revisor | conferência | situação |
|---|---|---|---|
| 1 | pés "pretos inteiros", pintar de amarelo | **errado.** Os dedos são amarelos em cima (#f7d14c, 4 de 6 px) e só a ponta tem 2 px de garra escura (#463754), como as garras escuras da ficha. De frente só aparece a ponta. | descartado |
| 2 | "delineador" escuro do olho para trás (máscara do Estudo 4) | procede. O rosto tem pouco escuro: só a sobrancelha preta 2,7 × 0,6. Mudança só na textura, sem peça nova. | A/B |
| 3 | bico largo e pálido | medida certa: 3,6 u = 0,51 da cabeça (a regra do Estudo 9 é 0,43 ≈ 3 u). A cor é amarelo claro chapado (#f6cf45) e a ficha tem amarelo-ouro com o de baixo laranja. | A/B |
| 4 | V vermelho "espeta como chifre"; deitar rente ao rosto | são 4 planos (2,2 × 5,5 + 1,4 × 4,3 por lado). Faz parte da coroa em V da cabeça Braviary que o dono aprovou. | A/B, só se o dono quiser |
| 5 | juba de 3 cubos lê "tromba" no perfil e no 3/4 | procede. São 3 cubos lisos (6,4 / 8,4 / 6,4 de largura) com franja; no perfil viram um tubo curvo. Estudo 7: massa grossa = fileiras de tiras com dentes. | A/B |
| 6 | 3ª pena entre as plumas da crista | soma peças numa cabeça que já passa do limite de "2 elementos em cima" (o próprio revisor listou como conflito) | descartado |
| 7 | contraste das penas-lâmina (nervura e faixas) | procede em parte. Mudança só na textura. | A/B |
| 8 | punhos "sem garras" | **errado.** Cada mão tem 3 dedos de 4,2–4,6 u com garra branca (#f8e6e2). | descartado |
| 9 | cauda de perfil vira bloco verde | procede; é pequeno | A/B |
| 10 | faltam `golpe_fisico`, `golpe_especial`, `desmaio` | procede, mas é o sistema de animação da Rinha (Estudo 3 §9), que nenhum galeto tem ainda. Não é defeito do modelo. | tarefa separada |

## O revisor manda NÃO MEXER

Pescoço curto, colar de penas, olho 2×2 com pálpebras, geometria aberta, faixa vermelha, cicatrizes do peito, receita
de pintura, ossos da mandíbula e das pálpebras, canelas finas.

## Conflitos registrados (estudo × ficha × decisão do dono)

- **Cabeça:** mede 0,13 da altura, abaixo dos 0,20–0,30 do Estudo 9. A ficha pede assim e a crista carrega o volume.
- **Parte mais larga:** são as lâminas dos braços, não as coxas (funil do Tyranitar). A ficha é assim.
- **Alto da cabeça:** juba + auréola + leques + V + 3 penas deitadas passam o limite de 2 elementos do Estudo 5.
  Tudo isso é decisão do dono.
- **Simetria:** 0,92. A ficha é simétrica de frente; a assimetria fica para a animação.
- **Cor:** 59 % quase-branco e saturação 0,32, contra o pedido de "zonas mais fortes". A ficha é branca.
- **Máscara × contorno:** a máscara escura do Estudo 4 esbarra no "sem contorno" do Estudo 8.

## Depois: v38 (A/B)

O dono pediu "Faça completo". Os 6 pontos válidos foram aplicados numa v38 de teste (`cocorion_v38_revisao.bbmodel`, interruptor `COCORION_V38`). As pranchas estão em `revisao/ab_v38/`. A v37 continua oficial no mod.
