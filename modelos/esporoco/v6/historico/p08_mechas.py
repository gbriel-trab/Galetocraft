"""Esporocó v7b — as mechas dos ombros em caixa liam "suspensórios". Passam a ser PLANOS recortados em S
(4 de largura), com filete de brilho, deitados sobre a frente das asas."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_crina.js', [
('''  const PONTA_LONGA = ["bbb", "cbb", ".bb", "..d"];
  const PONTA_CURTA = ["bbb", ".bb", "..d"];''',
 '''  // v7b: mecha em S (coluna 0 = junto do pescoço): abre para fora, volta e termina em ponta virada para dentro
  const PONTA_LONGA = ["bbb.", "cbb.", "cbbd", ".cbb", ".cbb", ".cbb", ".cbd", "cbb.", "cbb.", "bbd.", "bb..", "bd..", "d..."];
  const PONTA_CURTA = ["bbb.", "cbb.", ".cbb", ".cbb", ".cbd", "cbb.", "bd..", "d..."];'''),
('''  G("mecha_e", "corpo", [5.5, 26, -8.5], [12, 0, 0]);
  C("mecha_e", [4, 17, -9], [3, 9, 1], mechaOmbro, { nome: "mecha_e" });
  C("mecha_e", [4, 13, -8.5], [3, 4, 0], pontaMecha(PONTA_LONGA, 1), { nome: "mecha_e_ponta" });
  G("mecha_d", "corpo", [-5.5, 26, -8.5], [12, 0, 0]);
  C("mecha_d", [-7, 21, -9], [3, 5, 1], mechaOmbro, { nome: "mecha_d" });
  C("mecha_d", [-7, 18, -8.5], [3, 3, 0], pontaMecha(PONTA_CURTA, -1), { nome: "mecha_d_ponta" });''',
 '''  G("mecha_e", "corpo", [6, 26, -8.6], [12, 0, 0]);
  C("mecha_e", [4, 13, -8.6], [4, 13, 0], pontaMecha(PONTA_LONGA, 1), { nome: "mecha_e" });
  G("mecha_d", "corpo", [-6, 26, -8.6], [12, 0, 0]);
  C("mecha_d", [-8, 18, -8.6], [4, 8, 0], pontaMecha(PONTA_CURTA, -1), { nome: "mecha_d" });'''),
])
print('ok')
