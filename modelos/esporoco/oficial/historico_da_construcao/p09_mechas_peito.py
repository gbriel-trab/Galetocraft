"""Esporocó v7c — as mechas em S de 4 px quase não apareciam de frente. Ficam mais largas (5 e 4 px) e mais para
fora, passando da linha do ombro como na ficha (do lado esquerdo dela a crina desce por fora da asa).
O peito ganha 8° de inclinação (o alto mais à frente): de lado a caixa reta lia "gaveta"."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('parte_crina.js', [
('''  const PONTA_LONGA = ["bbb.", "cbb.", "cbbd", ".cbb", ".cbb", ".cbb", ".cbd", "cbb.", "cbb.", "bbd.", "bb..", "bd..", "d..."];
  const PONTA_CURTA = ["bbb.", "cbb.", ".cbb", ".cbb", ".cbd", "cbb.", "bd..", "d..."];''',
 '''  const PONTA_LONGA = [".bbb.", "cbbbd", "cbbbd", ".cbbb", ".cbbb", "..cbb", "..cbb", ".cbbd", "cbbb.", "cbbd.", "bbd..", "bd..."];
  const PONTA_CURTA = [".bbb", "cbbd", ".cbb", ".cbb", "cbbd", "bbd.", "d..."];'''),
('''  C("mecha_e", [4, 13, -8.6], [4, 13, 0], pontaMecha(PONTA_LONGA, 1), { nome: "mecha_e" });''',
 '''  C("mecha_e", [6, 14, -8.6], [5, 12, 0], pontaMecha(PONTA_LONGA, 1), { nome: "mecha_e" });'''),
('''  C("mecha_d", [-8, 18, -8.6], [4, 8, 0], pontaMecha(PONTA_CURTA, -1), { nome: "mecha_d" });''',
 '''  C("mecha_d", [-10, 19, -8.6], [4, 7, 0], pontaMecha(PONTA_CURTA, -1), { nome: "mecha_d" });'''),
('''  G("mecha_e", "corpo", [6, 26, -8.6], [12, 0, 0]);''', '''  G("mecha_e", "corpo", [8, 26, -8.6], [12, 0, 0]);'''),
('''  G("mecha_d", "corpo", [-6, 26, -8.6], [12, 0, 0]);''', '''  G("mecha_d", "corpo", [-8, 26, -8.6], [12, 0, 0]);'''),
])
troca('parte_tronco.js', [
('''  C("corpo", [-4, 16, -10], [8, 7, 3], peito, { nome: "peito" });''',
 '''  C("corpo", [-4, 16, -10], [8, 7, 3], peito, { nome: "peito", rot: [8, 0, 0], pivo: [0, 16, -7] });'''),
])
print('ok')
