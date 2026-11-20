"""Esporocó v8c — topete: a cadeia de caixas listradas lia "ripas / palmeira". Vira 3 GRANDES PÉTALAS, cada uma uma
placa fina (2 px) lisa com a ponta recortada, em profundidades diferentes:
- a do meio, alta e a prumo;
- a GRANDE, deitada 55° para a direita dela, com a ponta em gancho virando para baixo;
- a menor, 55° para a esquerda dela.
A base vira um calombo baixo e o plano de perfil continua (dá as pétalas de trás na vista de lado).
Pintura de pétala: vermelho liso, filete claro na borda de cima e escuro na de baixo (sem listras)."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def bloco(p, ini, fim, novo):
    s = open(p, encoding='utf8').read()
    i0 = s.index(ini); i1 = s.index(fim, i0)
    open(p, 'w', encoding='utf8').write(s[:i0] + novo + s[i1:])


bloco('parte_crina.js', '  const PETALA_MEIO = ', '  // ---------- juba e mechas dos ombros ----------', '''  // pétala: placa lisa; nas faces largas a borda de um lado clara e a do outro escura (volume de pétala)
  const petala = claro => (f, i, j, w, h) => {
    if (f === "up") return T(1);
    if (f === "down") return T(3);
    if (f === "north" || f === "south") {
      const u = f === "north" ? i : w - 1 - i;
      if (u === (claro === "e" ? w - 1 : 0)) return T(1);
      if (u === (claro === "e" ? 0 : w - 1)) return T(3);
      return T(2);
    }
    return T(3);
  };
  const PONTA_MEIO = ["..bb..", ".lbbd.", "lbbbbd"];
  // gancho da grande pétala (6 × 4, linha 0 = ponta): vira para baixo na ponta de fora
  const GANCHO = ["b.....", "lb....", "lbbb..", "lbbbbd"];
  const PONTA_ESQ = [".bb..", "lbbd.", "lbbbd"];

''')
bloco('parte_crina.js', '  C("topete", [-4, 36, -7], [8, 4, 8]', '  // juba das costas', '''  C("topete", [-4, 36, -7], [8, 2, 8], mecha(4, 0), { nome: "topete_base" });
  C("topete", [0, 35, -9], [0, 11, 16], mapa(PERFIL, true), { nome: "topete_perfil" });
  // pétala do meio: alta e a prumo (um pouco deitada para trás)
  G("topete_m", "topete", [0, 37, -3], [-8, 0, 0]);
  C("topete_m", [-3, 37, -4], [6, 6, 2], petala("d"), { nome: "topete_petala_meio" });
  C("topete_m", [-3, 43, -3], [6, 3, 0], mapa(PONTA_MEIO), { nome: "topete_petala_meio_ponta" });
  // a GRANDE pétala: deita 55° para a direita dela; a ponta em gancho vira mais 60° para baixo
  G("topete2", "topete", [-2, 37, -5], [0, 0, -55]);
  C("topete2", [-5, 37, -6], [6, 7, 2], petala("d"), { nome: "topete_petala_grande" });
  G("topete3", "topete2", [-2, 44, -5], [0, 0, -60]);
  C("topete3", [-5, 44, -5], [6, 4, 0], mapa(GANCHO), { nome: "topete_gancho" });
  // a pétala menor, 55° para a esquerda dela
  G("topete_e", "topete", [2, 37, -2], [0, 0, 55]);
  C("topete_e", [0, 37, -3], [5, 4, 2], petala("e"), { nome: "topete_petala_esq" });
  C("topete_e", [0, 41, -2], [5, 3, 0], mapa(PONTA_ESQ), { nome: "topete_petala_esq_ponta" });

''')
print('ok')
