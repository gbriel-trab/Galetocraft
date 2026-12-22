"""r22: 3 opções de chifres e crista, escolhidas por window.KIT no Blockbench (sem KIT = a r21, intacta)."""
B = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/pirococo/v10/blockbench/'
p = B + 'parte_cabeca.js'
s = open(p, encoding='utf8').read()


def r(a, b):
    global s
    assert s.count(a) == 1, (a[:70], s.count(a))
    s = s.replace(a, b)


# ---------------- chifres ----------------
r('''    G(`chifre_${l}`, "cabeca", [6 * s, 37, -1.5], [-28, 0, 27 * s]);
    C(`chifre_${l}`, [X(s, 4.5, 7.5)[0], 37, -2.5], [3, 6, 2], chifre(s, true), { nome: `chifre_${l}` });
    G(`chifre_${l}_p`, `chifre_${l}`, [6 * s, 43, -1.5], [18, 0, -66 * s]);
    C(`chifre_${l}_p`, [X(s, 5, 7)[0], 43, -2.5], [2, 5, 2], chifre(s, false), { nome: `chifre_${l}_ponta` });''',
  '''    if (KIT.chifre === "planos") {
      // r22 opção "recorte": o chifre DESENHADO como na ficha, em 2 planos cruzados — de frente a meia-lua que sai da
      // bochecha, abre para fora e volta a ponta para dentro; de lado sai de trás do olho, abre para trás e a ponta
      // volta para cima e para a frente. Borda de fora clara, de dentro laranja.
      G(`chifre_${l}`, "cabeca", [6 * s, 36, -1.5], [-8, 0, 0]);
      C(`chifre_${l}`, [X(s, 4, 11)[0], 36, -1.5], [7, 11, 0], chifreFrente(s), { nome: `chifre_${l}` });
      C(`chifre_${l}`, [6.5 * s, 36, -4.5], [0, 11, 8], chifreLado, { nome: `chifre_${l}_lado` });
    } else if (KIT.chifre === "blocos2") {
      // r22 opção "foice fina": os 2 blocos de 2 de largura (a base de 3 lia "coluna grossa"), base abrindo 32° e
      // deitando 25°, ponta de 6 voltando 80° para dentro e 24° para a frente, afinando para 1 px em cima
      G(`chifre_${l}`, "cabeca", [6 * s, 36, -1.5], [-25, 0, 32 * s]);
      C(`chifre_${l}`, [X(s, 5, 7)[0], 36, -2.5], [2, 6, 2], chifre(s, true), { nome: `chifre_${l}` });
      G(`chifre_${l}_p`, `chifre_${l}`, [6 * s, 42, -1.5], [24, 0, -80 * s]);
      C(`chifre_${l}_p`, [X(s, 5, 7)[0], 42, -2.5], [2, 6, 2], chifre(s, false), { nome: `chifre_${l}_ponta` });
    } else {
    G(`chifre_${l}`, "cabeca", [6 * s, 37, -1.5], [-28, 0, 27 * s]);
    C(`chifre_${l}`, [X(s, 4.5, 7.5)[0], 37, -2.5], [3, 6, 2], chifre(s, true), { nome: `chifre_${l}` });
    G(`chifre_${l}_p`, `chifre_${l}`, [6 * s, 43, -1.5], [18, 0, -66 * s]);
    C(`chifre_${l}_p`, [X(s, 5, 7)[0], 43, -2.5], [2, 5, 2], chifre(s, false), { nome: `chifre_${l}_ponta` });
    }''')

# pintores novos (antes do primeiro uso): logo depois do pintor chifre()
r('''  // planos recortados (Des): chamas e mechas''',
  '''  // r22: KIT das opções de chifre e crista (window.KIT = { chifre, crista }); sem KIT fica a r21
  const KIT = window.KIT || {};
  // chifre desenhado (opção "recorte"): máscaras da ficha; cada linha: borda de DENTRO laranja, de FORA clara
  const CHIFRE_F = [   // 7 × 11, coluna 0 = lado de DENTRO (junto da cabeça), linha 0 = ponta
    ".x.....",
    ".xx....",
    "..xx...",
    "...xx..",
    "...xxx.",
    "....xxx",
    "....xxx",
    "...xxxx",
    "..xxxx.",
    ".xxxx..",
    ".xxx...",
  ];
  const CHIFRE_L = [   // 8 × 11, coluna 0 = FRENTE
    "....x...",
    "....xx..",
    ".....xx.",
    ".....xx.",
    "......xx",
    "......xx",
    ".....xxx",
    "....xxx.",
    "...xxx..",
    "..xxx...",
    "..xx....",
  ];
  const tomMasc = (m, c, j) => {
    const lin = m[j]; if (!lin || lin[c] !== "x") return null;
    const a = lin.indexOf("x"), b = lin.lastIndexOf("x");
    return { a, b };
  };
  const chifreFrente = (s) => (f, i, j, w) => {
    const c = (f === "north") === (s < 0) ? w - 1 - i : i;              // 0 = dentro
    const t = tomMasc(CHIFRE_F, c, j); if (!t) return null;
    if (j < 2) return tom("ouro", 0);
    if (j === CHIFRE_F.length - 1) return tom("ouro", 2);
    return c === t.a ? tom("cobre", 2) : c === t.b ? tom("ouro", 0) : tom("ouro", 1);
  };
  const chifreLado = (f, i, j, w) => {
    const c = col(f, i, w);                                               // 0 = frente
    const t = tomMasc(CHIFRE_L, c, j); if (!t) return null;
    if (j < 2) return tom("ouro", 0);
    return c === t.a ? tom("ouro", 0) : c === t.b ? tom("cobre", 2) : tom("ouro", 1);
  };
  // chama em bloco (opção "blocos" da crista): 2 × h × 3, a ponta afina para trás (fica só a coluna de trás em
  // cima), ponta clara
  const chamaBloco = (f, i, j, w, h) => {
    const t = j <= 2 ? 0 : j >= h - 2 ? 2 : 1;
    if (f === "up") return null;
    if (f === "down") return tom("verm", 3);
    if (f === "east" || f === "west") {
      const c = col(f, i, w);                                             // 0 = frente
      if (j === 0 && c < w - 1) return null;
      if (j === 1 && c < w - 2) return null;
      return tom("verm", c === 0 ? t : Math.min(t + 1, 3));
    }
    if (f === "north") { if (j < 2) return null; if (j === 2 && i === 0) return null; return tom("verm", t); }
    if (j === 0 && i === 0) return null;                                   // costas: ponta de 1 px
    return tom("verm", Math.min(t + 1, 3));
  };
  // planos recortados (Des): chamas e mechas''')

# ---------------- crista ----------------
r('''  C("crista", [0, 44, -4.5], [0, 8, 10], (f, i, j, w) => cristaP.get(col(f, i, w), j), { nome: "crista_perfil" });''',
  '''  // r22 opção "planos largos": os 2 planos cruzados com chamas mais LARGAS e 2 mais altas (10)
  const CRISTA_P2 = [
    ".......ab.",
    "......abb.",
    ".....abbb.",
    "....abbb.a",
    "...abbb.ab",
    "..abbb.abb",
    ".abbbbabbc",
    ".abbbbbbc.",
    ".bbbbbbcc.",
    "..bbbbcc..",
  ];
  const CRISTA2 = [
    "....a....",
    "...aab...",
    "a..abb..a",
    "aa.abbb.b",
    "ab.abbb.b",
    "abbabbbbb",
    ".abbbbbb.",
    ".bbbbbbb.",
    "..bbbbb..",
    "...ccc...",
  ];
  if (KIT.crista === "blocos") {
    // r22 opção "chamas em bloco": 3 chamas MACIÇAS deitando para trás (a do meio 2 × 8 × 3 a 35°, as de lado
    // 2 × 6 × 3 a 28° abrindo 24° para fora) — volume de todos os ângulos, sem plano
    G("chama_c", "crista", [0, 44, -1], [-35, 0, 0]);
    C("chama_c", [-1, 44, -2.5], [2, 8, 3], chamaBloco, { nome: "crista_chama_c" });
    for (const [s, l] of [[-1, "d"], [1, "e"]]) {
      G(`chama_${l}`, "crista", [1.5 * s, 44, -1], [-28, 0, 24 * s]);
      C(`chama_${l}`, [X(s, 0.5, 2.5)[0], 44, -2.5], [2, 6, 3], chamaBloco, { nome: `crista_chama_${l}` });
    }
  } else if (KIT.crista === "planos2") {
    const p2 = desenho(CRISTA_P2, "verm", { a: 0, b: 1, c: 2 });
    C("crista", [0, 44, -4.5], [0, 10, 10], (f, i, j, w) => p2.get(col(f, i, w), j), { nome: "crista_perfil" });
    C("crista", [-4.5, 44, -1], [9, 10, 0], desenho(CRISTA2, "verm", { a: 0, b: 1, c: 2 }).pintor(), { nome: "crista_frente" });
  } else {
  C("crista", [0, 44, -4.5], [0, 8, 10], (f, i, j, w) => cristaP.get(col(f, i, w), j), { nome: "crista_perfil" });''')
r('''  C("crista", [-4.5, 44, -1], [9, 8, 0], desenho(CRISTA, "verm", { a: 0, b: 1, c: 2 }).pintor(), { nome: "crista_frente" });''',
  '''  C("crista", [-4.5, 44, -1], [9, 8, 0], desenho(CRISTA, "verm", { a: 0, b: 1, c: 2 }).pintor(), { nome: "crista_frente" });
  }''')
open(p, 'w', encoding='utf8').write(s)
print('ok')
