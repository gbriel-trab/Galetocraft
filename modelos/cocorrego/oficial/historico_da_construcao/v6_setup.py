import os, shutil
R = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego'
os.makedirs(R + '/v6/blockbench', exist_ok=True)
os.makedirs(R + '/v6/saida', exist_ok=True)
os.makedirs(R + '/v6/revisao', exist_ok=True)
for f in ('lib.js', 'sessao.js', 'animacoes.py'):
    shutil.copy(R + '/v5/blockbench/' + f, R + '/v6/blockbench/' + f)


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:60]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


B = R + '/v6/blockbench/'
troca(B + 'sessao.js', [
    ("modelos\\\\cocorrego\\\\v5\\\\blockbench\\\\", "modelos\\\\cocorrego\\\\v6\\\\blockbench\\\\"),
    ("modelos\\\\cocorrego\\\\v5\\\\saida\\\\", "modelos\\\\cocorrego\\\\v6\\\\saida\\\\"),
    ("window.CRUZA = () => CRUZAM(/^(manga_|mao_)/, /^(quimono|faixa|perna_|pe_)/);",
     "window.CRUZA = () => CRUZAM(/^(manga_|mao_)/, /^(torso|saia|barra|faixa|perna_|pe_)/);"),
    ("  if (partes.includes('pernas') && partes.includes('tronco')) SUBIR_CORPO(window.PERNA_DP ?? 6, window.PESCOCO_DN ?? 0);",
     "  // v6: os scripts estão em coordenadas do mundo (sem SUBIR_CORPO)"),
    ("  const dt = window.TRONCO_DT ?? 5;   // opção B", "  const dt = 0;   // v6: coordenadas do mundo"),
])
troca(B + 'lib.js', [
    # v6: sem granulado aleatório; o volume vem do sombreamento por faixa com pontilhado na transição
    ("  const noGrao = c => {\n    if (c.size().some(v => v === 0)) return 0;",
     "  const noGrao = c => {\n    return 0;   // v6 (estudo 19/11): sem granulado aleatório (lia \"lixa\")\n    if (c.size().some(v => v === 0)) return 0;"),
    ("  // ---------------- pintores ----------------",
     """  // ---------------- v6: sombreamento por volume ----------------
  // dth: tom contínuo v -> tom inteiro; perto do meio entre dois tons, pontilha (pixel sim, pixel não, por hash):
  // faixas largas de tom com transição pontilhada, como nas texturas do Cobblemon (nada de granulado solto)
  const dth = (v, i, j, k = 0) => {
    const f = v - Math.floor(v); let t = Math.floor(v);
    if (f > 0.7) t += 1; else if (f > 0.3 && hsh(i * 7 + 3, j * 13 + 5, k) < 50) t += 1;
    return t;
  };
  const sv = (r, v, i, j, k = 0) => tom(r, dth(v, i, j, k));
  // volume: face de cima 1 tom mais clara, de baixo 1 mais escura; nas laterais o tom desce de (base − amp) em cima
  // para (base + amp) embaixo. Com o.y0/o.y1/o.topo (y do mundo) o degradê é contínuo entre peças empilhadas.
  const volume = (r, base = 2, amp = 0.9, o = {}) => (f, i, j, w, h) => {
    if (f === "up") return sv(r, base - 1 + (o.cimaEsc || 0), i, j);
    if (f === "down") return tom(r, base + 1.6);
    let u = (j + 0.5) / h;
    if (o.topo !== undefined) u = (o.y1 - (o.topo - j - 0.5)) / (o.y1 - o.y0);
    let v = base - amp + 2 * amp * u;
    if (f === "south") v += (o.tras ?? 0.4);
    return sv(r, v, i, j);
  };

  // ---------------- pintores ----------------"""),
    ("  return { RAMPA, tom, mosq, hsh, frente, deTras, Des, G, C, X, pintar, pintores, faces, liso, vol, prata, ouro,",
     "  return { RAMPA, tom, mosq, hsh, frente, deTras, Des, G, C, X, pintar, pintores, faces, liso, vol, prata, ouro, dth, sv, volume,"),
])
troca(B + 'animacoes.py', [
    ('"corpo": {"position": [0, sin(90, 0.35), 0], "rotation": [sin(90, 0.6, 40), 0, 0]},',
     '"corpo": {"position": [0, sin(90, 0.25), 0], "rotation": [sin(90, 0.6, 40), 0, 0]},'),
    ('''"corpo": {"position": [0, f"math.abs(math.sin({T}*360))*-0.6", 0],''',
     '''"corpo": {"position": [0, f"math.abs(math.sin({T}*360))*-0.4", 0],'''),
])
print('ok')
