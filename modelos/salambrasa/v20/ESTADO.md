# salambrasa v20 — estado (ler só isto para continuar num chat novo)

- Molde: nenhum oficial é quadrúpede; base de scripts = Espinhocó/Morcegalo v20 (tinta com V.orienta, V.pl, mapas).
- Altura: tabela 1,1 bloco; régua 26,0 u (ponta da crista), 1,48 texel por pixel do jogo. Raridade: comum (250).
- Ficha: C:/Users/rafae/Desktop/GALETOCRAFT/modelos/referencias/012_salambrasa_ficha_galetario.png (recortes em galeto.json)
- Etapa: 4 (crítico). Rodada atual e9 (idle) e e9b (briga). Regra do dono 06/12: só mostrar com nota ≥ 7.
- Críticos: e4 4/10 · e7 5,5 · e8 6,0 (gola pente, crista cabide, pés tábua, manchas janela, chama horizontal): os 5
  itens aplicados na e9. Salvo da e8 em salvos/e8. Recortes em revisao/critico/.

## Feito (e9)
- 52 peças (45 sólidos, 7 planos); partes: tinta, corpo, cabeca, cauda, pernas.
- Gola: 3 línguas de frente que se tocam (raiz 4 → ponta 2, tom por dígito, vale #c2341f, ponta #ffc23a); de lado 2
  línguas para trás caindo 20°, a raiz 2 u atrás do olho.
- Crista: base 3×3×4 + lâmina 3×3×3 (1 u à frente) com as lâminas de perfil e de frente 8×7 DENTRO; gancho de 3 caindo
  sobre a testa e, de frente, para a direita de quem olha; giro Y −10°.
- Manchas: lentes 5×2 (V.lente): 3 por flanco, 3 no dorso, 2 na cauda.
- Chama da cauda: 2 línguas 4→2 que sobem da ponta.
- Pés: topo ameixa, 2 fileiras de dedos vermelhos, 4 garras sólidas 2×1×3 em leque (osso do pé gira 20° para fora).
- Animações idle, walk, briga, dor: CHECAR ok.

## Régua e9 (com sem_pena no galeto.json): 13 PASSA · 2 ATENÇÃO · 0 REPROVA
- Planos 13 % e na cabeça 18 %: pele lisa; as garras são objeto duro (lei 4: sólido), a gola, a crista e a chama são
  planos. Por isso `"sem_pena": true` no galeto.json (o portão de planos vira aviso).

## Próximo passo
- Com nota ≥ 7: GIF novo, escala e9, mostrar e9_prancha, e9b_prancha.
- Com o "aprovado": oficializar e integrar (`integrar_galeto.py salambrasa --blocos 1.1 ...`). Commit só com pedido.

## e10 (06/12) — PARADO: orçamento passou e o crítico oscila
- Críticos: e8 6,0 → e9 5,5 → e10 5,5. Cada passada pede o contrário da anterior (crista: e8 sólidos varridos, e9
  planos com capuz; manchas: e8 lentes 5×2, e10 "lentes leem raio, quero ovais"). Salvos em salvos/e8 e salvos/e9.
- Itens pendentes da e10 (se o dono quiser seguir): cauda em vírgula subindo 25–30° com a ponta voltando para a frente;
  pescoço −20° e bico 15° em #e0a81e, olho #ffd23a com V; crista baixa com capuz 3×1×4 e olho vazado; gola de frente
  girada 30–35° para fora e línguas de lado para baixo; manchas ovais 4×2/5×3.

## e11–e14 (06/12) — PARADO em 7 (nota mínima agora 8)
- Críticos: e11 6 → e12 6,5 → e13 6,5 → e14 7. e14: olho com o escuro junto por dentro, manchas em cúpula, chama em
  1 língua, juba 6×10 colada na bochecha, pescoço 35°, crista de frente estreita. Testes descartados: cauda subindo 15°
  (escorpião), juba 10 de largura (asa de fogo), massa da cauda +5° (descolava a ponta).
- Pendentes e14: olho 3×2 com sobrancelha #140a10 em V; crista cheia (base 3×5 + cacho 3×3); bico em 2 peças com
  gancho; juba presa à bochecha em degradê #c83a1e; peito salmão #c8605a e barbelas #b01e28.

## APROVADO (dono 06/12: "Os outros 2 estão aprovados e já pode fazer o commit")
- e14 oficial em modelos/salambrasa/oficial; no mod (1,1 bloco, largura 0,9, wooded_badlands e eroded_badlands,
  comum); commit e8ac8c0, sem push. Não conferido no jogo. Parte travada: só mexer com pedido do dono.
