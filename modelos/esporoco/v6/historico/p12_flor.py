"""Esporocó v8c — close da flor: sino 8 × 5 × 8 + boca 10 × 2 × 10 lia "cartola / bolo no prato". Na ficha é um SINO:
estreito no cálice e abrindo aos poucos até a barra em gomos. Passa a ter 4 degraus (4 → 6 → 8 → 10) e a barra
recortada em gomos nos 4 lados; a metade de baixo fica no vermelho vivo da ficha (era quase toda vinho escuro)."""
import os, shutil
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')
shutil.copy('parte_cauda.js', 'parte_cauda_v7.js.bak')


def bloco(p, ini, fim, novo):
    s = open(p, encoding='utf8').read()
    i0 = s.index(ini); i1 = s.index(fim, i0)
    open(p, 'w', encoding='utf8').write(s[:i0] + novo + s[i1:])


bloco('parte_cauda.js', '  // ---------- flor ----------', '  const AM = ', '''  // ---------- flor (v8c): sino em DEGRAUS — cálice 4, sino alto 6, sino baixo 8, boca 10 com a barra em gomos ----------
  const haste = () => tom("cipo", 2);
  const calice = (f, i, j, w, h) => f === "up" ? tom("vinho", 3) : f === "down" ? tom("vinho", 4) : tom("vinho", j === 0 ? 3 : 4);
  // sino alto: vinho escuro; a ponta da sépala desce no meio de cada face
  const sinoAlto = (f, i, j, w, h) => {
    if (f === "up") return tom("vinho", 3);
    if (f === "down") return tom("vinho", 4);
    const m = Math.abs(i + 0.5 - w / 2);
    if (j === 0) return tom("vinho", 4);                               // sombra do cálice
    if (m < 1 && j === 1) return tom("vinho", 4);                      // ponta da sépala
    return tom("vinho", (i === 0 || i === w - 1) ? 3 : 2);
  };
  // sino baixo: o vermelho da ficha, com a dobra clara de cada pétala no meio da face
  const sinoBaixo = (f, i, j, w, h) => {
    if (f === "up") return tom("vinho", 2);
    if (f === "down") return tom("vinho", 4);
    if (j === 0) return tom("vinho", 2);                               // sombra do degrau de cima
    if (i === 0 || i === w - 1) return tom("vinho", 2);                // quina
    if (i === w / 2) return tom("vinho", 0);                           // brilho da dobra
    return tom("vinho", 1);
  };
  const boca = (f, i, j, w, h) => {
    if (f === "up") return tom("vinho", 1);
    if (f === "down") {
      const aro = Math.min(i, j, w - 1 - i, h - 1 - j);
      return aro === 0 ? tom("vinho", 1) : aro === 1 ? tom("rosa", 2) : aro === 2 ? tom("rosa", 3) : tom("vinho", 4);
    }
    return tom("vinho", j === 0 ? 0 : 1);                              // luz na dobra da boca
  };
  // barra em gomos (10 × 2): 3 gomos por lado, a ponta mais clara
  const GOMO = ["bbbbbbbbbb", ".bb.bb.bb."];
  const gomo = lado => (f, i, j, w, h) => {
    const ch = GOMO[j] && GOMO[j][lado ? col(f, i, w) : i];
    return (!ch || ch === ".") ? null : tom("vinho", j === 1 ? 0 : 1);
  };
''')
bloco('parte_cauda.js', '  const ESTAME_1 = ', '  const ESPORO_1 = ', '''  const ESTAME_1 = [".a.a", ".a.a", ".a.a", ".a.A", ".A.."];
  const ESTAME_2 = ["a.a.", "a.a.", "a.a.", "A.a.", "..A."];
''')
bloco('parte_cauda.js', '  C("flor", [-2, 37, 5], [4, 2, 4], calice', '  return Cube.all.length;', '''  C("flor", [-2, 37, 5], [4, 2, 4], calice, { nome: "flor_calice" });
  C("flor", [-3, 34, 4], [6, 3, 6], sinoAlto, { nome: "flor_sino_alto" });
  C("flor", [-4, 31, 3], [8, 3, 8], sinoBaixo, { nome: "flor_sino_baixo" });
  C("flor", [-5, 29, 2], [10, 2, 10], boca, { nome: "flor_boca" });
  C("flor", [-5, 27, 2], [10, 2, 0], gomo(false), { nome: "flor_gomos_f" });
  C("flor", [-5, 27, 12], [10, 2, 0], gomo(false), { nome: "flor_gomos_t" });
  C("flor", [-5, 27, 2], [0, 2, 10], gomo(true), { nome: "flor_gomos_d" });
  C("flor", [5, 27, 2], [0, 2, 10], gomo(true), { nome: "flor_gomos_e" });
  G("estames_brilho", "flor", [0, 29, 7]);
  C("estames_brilho", [-2, 24, 7], [4, 5, 0], mapa(ESTAME_1, AM), { nome: "flor_estames_1" });
  C("estames_brilho", [0, 24, 5], [0, 5, 4], mapa(ESTAME_2, AM, true), { nome: "flor_estames_2" });
  G("esporos_brilho", "flor", [0, 24, 7]);
  C("esporos_brilho", [-2, 18, 7], [4, 5, 0], mapa(ESPORO_1, AM), { nome: "flor_esporos_1" });
  C("esporos_brilho", [0, 18, 5], [0, 5, 4], mapa(ESPORO_2, AM, true), { nome: "flor_esporos_2" });
''')
print('ok')
