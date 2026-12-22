# Cocórak v80 — MAPAS DA FICHA (23/11). Reduz as 3 vistas da ficha (frente, perfil, costas) a 1 pixel por unidade do
# modelo e converte cada pixel para o tom mais próximo das rampas (sem o contorno preto: pixels muito escuros não votam).
# Saída: blockbench/mapas_ficha.js (window.MAPA), usado pelo pintor de projeção K.proj (parte_tinta.js).
# Âncoras: chão = pé mais baixo; altura 67 u até o topo da crista; frente: x = 0 no eixo do corpo; perfil: frente do
# peito em z = −14,5; costas: espelhado. Uso: python -I mapas_ficha.py
import json, re, numpy as np
from PIL import Image
RAIZ = 'C:/Users/rafae/Desktop/GALETOCRAFT/'
ficha = np.asarray(Image.open(RAIZ + 'modelos/referencias/004_cocorak_ficha_galetario_v2.png').convert('RGB')).astype(float)
lib = open(RAIZ + 'modelos/cocorak/v80/blockbench/lib.js', encoding='utf-8').read()
RAMPAS = ['kouro', 'kcreme', 'kroxo', 'kverm', 'kmarrom', 'kamarelo', 'kescuro']
pal, nomes = [], []
for r in RAMPAS:
    cores = re.search(r + r':\s*\[([^\]]*)\]', lib).group(1)
    for t, h in enumerate(re.findall(r'#([0-9a-fA-F]{6})', cores)):
        pal.append([int(h[k:k + 2], 16) for k in (0, 2, 4)]); nomes.append((r, t))
pal = np.array(pal, float)
def lab(c):
    c = c / 255.0; c = np.where(c > 0.04045, ((c + 0.055) / 1.055) ** 2.4, c / 12.92)
    M = np.array([[0.4124, 0.3576, 0.1805], [0.2126, 0.7152, 0.0722], [0.0193, 0.1192, 0.9505]])
    xyz = c @ M.T / np.array([0.9505, 1.0, 1.089])
    f = np.where(xyz > 0.008856, np.cbrt(xyz), 7.787 * xyz + 16 / 116)
    return np.stack([116 * f[..., 1] - 16, 500 * (f[..., 0] - f[..., 1]), 200 * (f[..., 1] - f[..., 2])], -1)
PL = lab(pal)
VISTAS = {'frente': (584, 787), 'perfil': (799, 1035), 'costas': (1039, 1238)}
ALT = 67.0
CH = '0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJ'
saida = {'paleta': [list(n) for n in nomes]}
for vista, (x0, x1) in VISTAS.items():
    reg = ficha[150:428, x0 - 4:x1 + 5]          # só a figura (sem o título em cima e a etiqueta embaixo)
    lum = reg.mean(2); sat = reg.max(2) - reg.min(2)
    fundo = (lum > 236) & (sat < 22)
    sombra = (sat < 28) & (lum > 120) & (lum < 215)          # sombra do chão (cinza arroxeado) e cinzas soltos
    m = ~fundo & ~sombra
    ys, xs = np.nonzero(m); topo, base = ys.min(), ys.max()
    s = (base - topo) / ALT                                    # px por unidade
    def linha(yu): return int(round(base - yu * s))
    # eixo: meio do corpo (frente/costas) entre y 18 e 30; perfil: frente do peito entre y 22 e 30
    faixa = m[linha(30):linha(18)]
    cols = [np.nonzero(r)[0] for r in faixa if r.any()]
    if vista == 'perfil':
        ref = np.median([c.min() for c in cols]); u0 = -14.5
    else:
        ref = np.median([(c.min() + c.max()) / 2 for c in cols]); u0 = 0.0
    umin = u0 + (0 - ref) / s; umax = u0 + (m.shape[1] - ref) / s
    U0, U1, Y1 = int(np.floor(umin)), int(np.ceil(umax)), int(np.ceil(ALT)) + 1
    cel = []
    for yu in range(Y1 - 1, -1, -1):                            # de cima para baixo
        linha_c = ''
        for uu in range(U0, U1):
            px0 = ref + (uu - u0) * s; px1 = px0 + s
            py0 = base - (yu + 1) * s; py1 = base - yu * s
            a, b, c_, d = int(max(0, py0)), int(min(m.shape[0], py1)), int(max(0, px0)), int(min(m.shape[1], px1))
            if b <= a or d <= c_: linha_c += '.'; continue
            bm = m[a:b, c_:d]; bp = reg[a:b, c_:d][bm]
            if bm.mean() < 0.5 or len(bp) == 0: linha_c += '.'; continue
            v = bp.max(1) / 255.0
            bp = bp[v > 0.24] if (v > 0.24).sum() >= max(1, len(bp) // 4) else bp   # o contorno preto não vota
            L = lab(bp); dist = ((L[:, None, :] - PL[None]) ** 2).sum(2); idx = dist.argmin(1)
            linha_c += CH[np.bincount(idx, minlength=len(pal)).argmax()]
        cel.append(linha_c)
    # limpeza (pixel art limpa, Estudo 12: ruído controlado, nada de ponto solto): contorno escuro (kescuro) vira o
    # vizinho mais comum; depois 2 passes de moda 3 × 3 (o pixel fica se tiver pelo menos 3 iguais em volta, senão vira a
    # moda dos vizinhos), sem mexer no fundo
    def moda(cel, tirar=()):
        H_, W_ = len(cel), len(cel[0]); g = [list(r) for r in cel]; out = [r[:] for r in g]
        for j in range(H_):
            for i in range(W_):
                if g[j][i] == '.': continue
                viz = [g[b][a] for b in range(max(0, j - 1), min(H_, j + 2)) for a in range(max(0, i - 1), min(W_, i + 2)) if (a, b) != (i, j) and g[b][a] != '.' and g[b][a] not in tirar]
                if not viz: continue
                if g[j][i] in tirar or viz.count(g[j][i]) < 2:
                    out[j][i] = max(set(viz), key=viz.count)
        return [''.join(r) for r in out]
    escuros = tuple(CH[k] for k, n in enumerate(nomes) if n[0] == 'kescuro')
    cel = moda(moda(cel, escuros), escuros)
    # tom liso dentro de cada material (Snorlax: zonas de tom, não granulado): o tom de cada pixel de dourado ou creme
    # vira a mediana dos tons do MESMO material num raio de 2 (a fronteira entre materiais não se mexe)
    def alisa(cel, rampas=('kouro', 'kcreme'), r=2):
        H_, W_ = len(cel), len(cel[0]); g = [list(x) for x in cel]; out = [x[:] for x in g]
        for j in range(H_):
            for i in range(W_):
                ch = g[j][i]
                if ch == '.': continue
                ram, _ = nomes[CH.index(ch)]
                if ram not in rampas: continue
                ts = sorted(nomes[CH.index(g[b][a])][1] for b in range(max(0, j - r), min(H_, j + r + 1)) for a in range(max(0, i - r), min(W_, i + r + 1))
                            if g[b][a] != '.' and nomes[CH.index(g[b][a])][0] == ram)
                t = ts[len(ts) // 2]; out[j][i] = CH[nomes.index((ram, t))]
        return [''.join(x) for x in out]
    cel = alisa(cel)
    if vista == 'costas':                                       # costas: o lado esquerdo da imagem é o +x do bicho
        cel = [r[::-1] for r in cel]; U0, U1 = -U1 + 1, -U0 + 1
    saida[vista] = {'u0': U0, 'ytop': Y1 - 1, 'cel': cel}
    print(vista, 'px/u %.2f' % s, 'u', U0, U1, 'linhas', len(cel))
open(RAIZ + 'modelos/cocorak/v80/blockbench/mapas_ficha.js', 'w', encoding='utf-8').write(
    '// gerado por ferramentas/mapas_ficha.py — 1 px por unidade, tons das rampas (ver o script)\nwindow.MAPA = ' + json.dumps(saida) + ';\n"ok";\n')
# prévia
CORES = {k: pal[i] for i, k in enumerate(CH[:len(pal)])}
for vista in VISTAS:
    cel = saida[vista]['cel']; im = np.full((len(cel), len(cel[0]), 3), 236, np.uint8)
    for j, r in enumerate(cel):
        for i, ch in enumerate(r):
            if ch != '.': im[j, i] = CORES[ch]
    Image.fromarray(im).resize((im.shape[1] * 6, im.shape[0] * 6), Image.NEAREST).save(RAIZ + f'modelos/cocorak/v80/revisao/mapa_{vista}.png')
