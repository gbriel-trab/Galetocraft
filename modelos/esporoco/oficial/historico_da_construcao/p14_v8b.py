"""Esporocó v8b — acertos depois da 1ª montagem da v8:
- topete: as peças da grande mecha estavam finas (de frente liam "galhos"): base 8 × 4 × 8, meio 6 × 6 × 6, ponta
  5 × 5 × 5, gancho 6 × 6; a mecha da esquerda 5 × 5 × 5; a pétala do meio 6 × 8;
- pescoço nasce do ALTO do peito (a cunha ficava solta, com um vão até o pescoço): 4 × 8 × 4 a 30°;
- peito: 2 marcas de penugem em V na metade de baixo (a face lisa 6 × 8 lia "avental")."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_crina.js', [
('''  const PETALA_MEIO = ["..b..", ".lbb.", ".lbb.", "lbbbd", "lbbbd", "lbbbd", ".bbb."];
  // ponta da grande mecha (5 × 5): cai em gancho na ponta de fora
  const GANCHO = ["b....", "bb...", "lbb..", "lbbb.", ".lbbb"];
  const PONTA_ESQ = [".b.", "lbb", "lbd"];''',
 '''  const PETALA_MEIO = ["..bb..", "..bb..", ".lbbb.", ".lbbb.", "lbbbbd", "lbbbbd", "lbbbbd", ".bbbb."];
  // ponta da grande mecha (6 × 6): cai em gancho na ponta de fora
  const GANCHO = ["b.....", "bb....", "lbb...", "lbbb..", "lbbbb.", ".lbbbb"];
  const PONTA_ESQ = ["..b.", ".lbb", "lbbd", "lbbd"];'''),
('''  C("topete", [-3, 36, -7], [6, 4, 7], mecha(3, 0), { nome: "topete_base", rot: [8, 0, 0], pivo: [0, 37, -7] });
  C("topete", [0, 35, -9], [0, 11, 16], mapa(PERFIL, true), { nome: "topete_perfil" });
  C("topete", [-2.5, 39, -3.6], [5, 7, 0], mapa(PETALA_MEIO), { nome: "topete_petala_meio", rot: [-8, 0, 0], pivo: [0, 39, -3.6] });
  // a GRANDE mecha: sobe 35° para a direita dela, deita e termina em gancho
  G("topete2", "topete", [-1, 39, -3.5], [0, 0, -35]);
  C("topete2", [-3.5, 39, -6.5], [5, 5, 6], mecha(5, 0), { nome: "topete_meio" });
  G("topete3", "topete2", [-2.5, 44, -3.5], [0, 0, -50]);
  C("topete3", [-4, 43, -5.5], [3, 5, 4], mecha(3, 0), { nome: "topete_ponta" });
  C("topete3", [-5, 47, -3.5], [5, 5, 0], mapa(GANCHO), { nome: "topete_gancho" });
  // a mecha menor, para a esquerda dela
  G("topete_e", "topete", [2, 39, -3.5], [0, 0, 28]);
  C("topete_e", [0.5, 38, -6], [4, 5, 5], mecha(4, 1), { nome: "topete_esq" });
  C("topete_e", [1, 43, -3.5], [3, 3, 0], mapa(PONTA_ESQ), { nome: "topete_esq_ponta" });''',
 '''  C("topete", [-4, 36, -7], [8, 4, 8], mecha(4, 0), { nome: "topete_base", rot: [8, 0, 0], pivo: [0, 37, -7] });
  C("topete", [0, 35, -9], [0, 11, 16], mapa(PERFIL, true), { nome: "topete_perfil" });
  C("topete", [-3, 38, -3.6], [6, 8, 0], mapa(PETALA_MEIO), { nome: "topete_petala_meio", rot: [-8, 0, 0], pivo: [0, 38, -3.6] });
  // a GRANDE mecha (v8b: peças gordas): sobe 35° para a direita dela, deita e termina em gancho
  G("topete2", "topete", [-1.5, 38, -3.5], [0, 0, -35]);
  C("topete2", [-4.5, 38, -6.5], [6, 6, 6], mecha(3, 0), { nome: "topete_meio" });
  G("topete3", "topete2", [-2.5, 43, -3.5], [0, 0, -45]);
  C("topete3", [-5, 42, -6], [5, 5, 5], mecha(5, 0), { nome: "topete_ponta" });
  C("topete3", [-5.5, 46, -3.5], [6, 6, 0], mapa(GANCHO), { nome: "topete_gancho" });
  // a mecha menor, para a esquerda dela
  G("topete_e", "topete", [2.5, 38, -3.5], [0, 0, 30]);
  C("topete_e", [0.5, 37, -6], [5, 5, 5], mecha(5, 1), { nome: "topete_esq" });
  C("topete_e", [1, 42, -3.5], [4, 4, 0], mapa(PONTA_ESQ), { nome: "topete_esq_ponta" });'''),
])
troca('parte_tronco.js', [
('''    if (f === "north") return tom("cre", j === 0 ? 0 : j >= h - 1 ? 2 : 1);
    return tom("cre", 2);
  };''',
 '''    if (f === "north") {
      if (j === 0) return tom("cre", 0);
      if (j === 4 && (i === 1 || i === 4)) return tom("cre", 2);       // 2 marcas de penugem em V
      if (j === 5 && (i === 2 || i === 3)) return tom("cre", 2);
      return tom("cre", j >= h - 1 ? 2 : 1);
    }
    return tom("cre", 2);
  };'''),
('''  C("corpo", [-2, 22, -7], [4, 7, 4], pescoco, { nome: "pescoco", rot: [-22, 0, 0], pivo: [0, 22, -5] });''',
 '''  // v8b: o pescoço nasce do alto do peito e sobe 30° para trás até a cabeça (a linha em S fica contínua)
  C("corpo", [-2, 21, -10], [4, 8, 4], pescoco, { nome: "pescoco", rot: [-30, 0, 0], pivo: [0, 21, -8] });'''),
])
print('ok')
