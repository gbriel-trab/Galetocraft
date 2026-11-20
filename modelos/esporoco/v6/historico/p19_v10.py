"""Esporocó v10 — 3ª nota do revisor (v9: reconhecimento 7,5, sensualidade 6,5, encaixe 7,5). A crina foi reescrita à
parte (parte_crina.js: a grande pluma assimétrica formando um S com a mecha do olho, cabelo em 2 tons lisos sem
listras, contornos em degraus). Aqui:
- PEITO: o pescoço passa a ter 5 de largura na base e fica só 1 px atrás do alto do peito (cobre a face de cima:
  some a "prateleira"); frente no mesmo creme do rosto com as 2 linhas de baixo 1 tom abaixo e 2 "v" de pena
  empilhados no meio (lado a lado virariam "carinha");
- CIPÓ virado 45° para a direita dela e o 3º trecho com 8 px: a flor pendura fora da asa, na altura do peito, e
  aparece de frente e em 3/4; face de cima do cipó escura (clara lia "alça"); 3 pares de espinhos em planos de
  frente;
- marca de olho das penas da cauda com halo cheio (o halo em losango pontilhava em xadrez)."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_tronco.js', [
('''    if (f === "north") {
      if (j <= 1) return tom("cre", 0);                                // o alto do peito pega a luz
      return tom("cre", j >= h - 1 ? 2 : 1);
    }
    return tom("cre", j <= 1 ? 1 : 2);
  };''',
 '''    if (f === "north") {
      if (j >= h - 2) return tom("cre", 2);                            // só as 2 linhas de baixo 1 tom abaixo
      // 2 "v" de pena de 3 px, empilhados no meio
      if ((j === 1 || j === 3) && (i === 2 || i === 4)) return tom("cre", 2);
      if ((j === 2 || j === 4) && i === 3) return tom("cre", 2);
      return tom("cre", 1);                                            // o mesmo creme do rosto
    }
    return tom("cre", 2);
  };'''),
('''    if (f === "north") return tom("cre", j < 2 ? 2 : 1);              // sombra do queixo e da barbela em cima''',
 '''    if (f === "north") return tom("cre", j < 2 ? 2 : 1);              // sombra do queixo e da barbela em cima
    if (f === "east" || f === "west") return tom("cre", 2);'''),
('''  C("corpo", [-2, 22, -7], [4, 7, 4], pescoco, { nome: "pescoco", rot: [-18, 0, 0], pivo: [0, 22, -5] });''',
 '''  // v10: 5 de largura e só 1 px atrás do alto do peito (cobre a face de cima do peito)
  C("corpo", [-2.5, 22, -8], [5, 7, 4], pescoco, { nome: "pescoco", rot: [-18, 0, 0], pivo: [0, 22, -6] });'''),
])

troca('parte_cauda.js', [
('''    "..bsb..", ".bsssb.", ".bsssb.", "bsssssb", "bsssssb", "bsshssb", "bshchsb", "bhcechb", "bhcechb", "bhcechb", "bshchsb",
    "bsshssb", ".bsssb.", ".bsssb.", "..bsb..", "...b...",''',
 '''    "..bsb..", ".bsssb.", ".bsssb.", "bsssssb", "bsssssb", "bshhhsb", "bhhchhb", "bhcechb", "bhcechb", "bhcechb", "bhhchhb",
    "bshhhsb", ".bsssb.", ".bsssb.", "..bsb..", "...b...",'''),
('''    if (f === "up" || f === "down") return tom("cipo", 2);''',
 '''    if (f === "up" || f === "down") return tom("cipo", 3);          // v10: escuro em cima (claro lia "alça")'''),
('''  const ESP_B = ["Tt....", ".t....", "......", "......"];''',
 '''  const ESP_B = ["Tt....", ".t....", "......", "......"];
  // par de espinhos visto de FRENTE (6 × 2; o cipó ocupa as colunas 2 e 3)
  const ESP_PAR = ["T....T", ".t..t."];'''),
('''  G("cipo", "corpo", [0, 20, 5], [0, -28, 0]);''', '''  G("cipo", "corpo", [0, 20, 5], [0, -45, 0]);'''),
('''  C("cipo1", [-5, 25, 5], [4, 4, 0], mapa(FOLHA_M, FOLHA), { nome: "cipo_folha_a" });''',
 '''  C("cipo1", [-5, 25, 5], [4, 4, 0], mapa(FOLHA_M, FOLHA), { nome: "cipo_folha_a" });
  C("cipo1", [-3, 28, 5], [6, 2, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_a" });'''),
('''  C("cipo2", [0, 34, 2], [0, 4, 6], mapa(ESP_B, VINHO, true), { nome: "cipo_espinhos_b" });
  G("cipo3", "cipo2", [0, 39, 5], [-50, 0, 0]);
  C("cipo3", [-1, 38, 4], [2, 6, 2], cipo, { nome: "cipo_c" });
  C("cipo3", [0, 40, 6], [0, 4, 4], mapa(FOLHA_M, FOLHA, true), { nome: "cipo_folha_c" });
  G("cipo4", "cipo3", [0, 44, 5], [-50, 0, 0]);
  C("cipo4", [-1, 43, 4], [2, 4, 2], cipo, { nome: "cipo_d" });

  G("flor", "cipo4", [0, 47, 5], [160, 0, 0]);                         // desfaz −18 − 42 − 50 − 50: a flor pende a prumo''',
 '''  C("cipo2", [0, 34, 2], [0, 4, 6], mapa(ESP_B, VINHO, true), { nome: "cipo_espinhos_b" });
  C("cipo2", [-3, 35, 5], [6, 2, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_b" });
  G("cipo3", "cipo2", [0, 39, 5], [-50, 0, 0]);
  C("cipo3", [-1, 38, 4], [2, 9, 2], cipo, { nome: "cipo_c" });        // v10: 8 px (eram 5)
  C("cipo3", [0, 40, 6], [0, 4, 4], mapa(FOLHA_M, FOLHA, true), { nome: "cipo_folha_c" });
  C("cipo3", [-3, 43, 5], [6, 2, 0], mapa(ESP_PAR, VINHO), { nome: "cipo_espinhos_par_c" });
  G("cipo4", "cipo3", [0, 47, 5], [-50, 0, 0]);
  C("cipo4", [-1, 46, 4], [2, 4, 2], cipo, { nome: "cipo_d" });

  G("flor", "cipo4", [0, 50, 5], [160, 0, 0]);                         // desfaz −18 − 42 − 50 − 50: a flor pende a prumo'''),
])
# a flor inteira desce… não: no espaço local ela SOBE 3 px junto com o 4º trecho (o cipó ficou 3 px mais comprido)
s = open('parte_cauda.js', encoding='utf8').read()
i0 = s.index('  C("flor", [-0.5, 45, 4.5]'); i1 = s.index('  return Cube.all.length;', i0)
bloco = s[i0:i1]
import re


def sobe(m):
    nums = [float(v) for v in m.group(1).split(',')]
    nums[1] += 3
    return '[' + ', '.join(('%g' % v) for v in nums) + ']'


novo = []
for linha in bloco.split('\n'):
    if linha.strip().startswith('C(') or linha.strip().startswith('G('):
        # 1º vetor de 3 números = posição (C) ou pivô (G); o pivô da opção { pivo: [...] } também sobe
        k = [0]

        def troca1(m):
            k[0] += 1
            nums = m.group(1).split(',')
            if len(nums) != 3: return m.group(0)
            if linha.strip().startswith('C(') and k[0] == 2: return m.group(0)        # tamanho do cubo
            if 'rot: ' in linha and m.start() == linha.index('rot: ') + 5: return m.group(0)   # rotação
            return sobe(m)
        linha = re.sub(r'\[([-0-9., ]+)\]', troca1, linha)
    novo.append(linha)
s = s[:i0] + '\n'.join(novo) + s[i1:]
open('parte_cauda.js', 'w', encoding='utf8').write(s)
print('ok')
