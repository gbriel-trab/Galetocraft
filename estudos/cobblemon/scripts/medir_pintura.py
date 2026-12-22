# Estudo 2: como a textura do Cobblemon é pintada, medido face por face pelo UV de caixa.
# Uso: python -I medir_pintura.py <pasta_de_trabalho>   (M/models, T/ — ver LEIA_ME.md)
import colorsys, glob, json, math, os, statistics as st, sys
from collections import Counter, defaultdict
import numpy as np
from PIL import Image

RAIZ = sys.argv[1]
M, T = RAIZ + '/M/models', RAIZ + '/T'
AVES = ['torchic', 'combusken', 'blaziken', 'talonflame', 'fletchinder', 'braviary', 'pidgeot', 'pidgey', 'staraptor',
        'hawlucha', 'corviknight', 'moltres', 'hooh', 'decidueye', 'farfetchd', 'sirfetchd', 'rowlet', 'noctowl', 'delibird', 'cocorrego', 'esporoco', 'pirococo']


def uv_caixa(u, v, tam):
    w, h, d = (math.floor(abs(x) + 1e-4) for x in tam)
    return {'east': (u, v + d, d, h), 'west': (u + d + w, v + d, d, h), 'up': (u + d, v, w, d),
            'down': (u + d + w, v, w, d), 'south': (u + 2 * d + w, v + d, w, h), 'north': (u + d, v + d, w, h)}


def achar_textura(pasta, base, tw, th):
    cands = sorted(glob.glob(f'{T}/{pasta}/*.png'))
    ruins = ('shiny', 'emissive', 'alpha', 'glow', '_eyes', 'frame', '_anim')
    boas = [c for c in cands if not any(r in os.path.basename(c) for r in ruins)]
    pref = [c for c in boas if os.path.basename(c)[:-4] == base] + \
           [c for c in boas if base.startswith(os.path.basename(c)[:-4])] + boas
    for c in pref:
        try:
            im = Image.open(c)
            if im.size == (tw, th):
                return np.asarray(im.convert('RGBA')).astype(float)
        except Exception:
            pass
    return None


def hls(rgb):
    """HLS vetorizado: matiz em graus, luz e saturação de 0 a 1 (igual ao colorsys)."""
    mx, mn = rgb.max(-1), rgb.min(-1)
    l = (mx + mn) / 2
    d = mx - mn
    s = np.where(d == 0, 0, d / np.where(l <= 0.5, mx + mn, 2 - mx - mn + 1e-9) )
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    dd = np.where(d == 0, 1, d)
    h = np.where(mx == r, ((g - b) / dd) % 6, np.where(mx == g, (b - r) / dd + 2, (r - g) / dd + 4)) * 60
    return np.where(d == 0, 0, h), l, s


def luma(a):
    return 0.2126 * a[..., 0] + 0.7152 * a[..., 1] + 0.0722 * a[..., 2]


face_rel = defaultdict(list)        # brilho de cada face / média do cubo
grad_vert = []                      # topo/base nas faces laterais
borda_int = []                      # borda/miolo das faces grandes
pares = []                          # (dL, dHue, dSat) entre vizinhos do mesmo material
tons_familia = []                   # tons por família de cor
isolados = []                       # pixels sem vizinho igual (grão)
plano_borda = []                    # borda recortada / miolo nos planos
plano_transp = []                   # fração transparente nos planos
cont_val = []                       # amplitude de valor (p95-p5)
cores_face, grao_face, area_face = [], [], []  # faces grandes (>= 6x6): cores, grão e área
por_modelo = {}
n_mod = 0
for pasta in sorted(os.listdir(M)):
    for f in glob.glob(f'{M}/{pasta}/*.geo.json'):
        try:
            g = json.load(open(f, encoding='utf-8-sig'))
        except Exception:
            continue
        for geo in g.get('minecraft:geometry', []):
            d = geo['description']
            tw, th = d.get('texture_width'), d.get('texture_height')
            base = os.path.basename(f).replace('.geo.json', '')
            tex = achar_textura(pasta, base, tw, th)
            if tex is None:
                continue
            n_mod += 1
            A = tex[..., 3] > 127
            L = luma(tex)
            meu = defaultdict(list)
            for b in geo.get('bones', []):
                for c in b.get('cubes', []):
                    s = [abs(x) for x in c['size']]
                    if isinstance(c.get('uv'), list):
                        fr = uv_caixa(c['uv'][0], c['uv'][1], s)
                    elif isinstance(c.get('uv'), dict):  # UV por face (nossos modelos)
                        fr = {}
                        for nome, fc in c['uv'].items():
                            (u, v), (w, h) = fc['uv'], fc.get('uv_size', [0, 0])
                            fr[nome] = (min(u, u + w), min(v, v + h), round(abs(w)), round(abs(h)))
                    else:
                        continue
                    plano = min(s) < 1e-6
                    vals = {}
                    for nome, (u, v, w, h) in fr.items():
                        u, v = int(u), int(v)
                        if w < 1 or h < 1 or u < 0 or v < 0 or u + w > tw or v + h > th:
                            continue
                        a, l = A[v:v + h, u:u + w], L[v:v + h, u:u + w]
                        if plano:
                            if w >= 3 and h >= 3 and a.sum() > 4:
                                plano_transp.append(1 - a.mean())
                                # borda recortada = pixel opaco com vizinho transparente
                                pad = np.pad(a, 1, constant_values=False)
                                viz_t = ~pad[:-2, 1:-1] | ~pad[2:, 1:-1] | ~pad[1:-1, :-2] | ~pad[1:-1, 2:]
                                bo, mi = a & viz_t, a & ~viz_t
                                if bo.sum() >= 3 and mi.sum() >= 3:
                                    plano_borda.append(l[bo].mean() / max(l[mi].mean(), 1))
                            continue
                        if a.mean() < 0.95:
                            continue
                        vals[nome] = l.mean()
                        if nome in ('north', 'south', 'east', 'west') and h >= 4:
                            t3 = max(1, h // 3)
                            grad_vert.append(l[:t3].mean() / max(l[-t3:].mean(), 1))
                        if w >= 6 and h >= 6:
                            # dentro de uma face grande: quantas cores e quanto grão (pixel sem vizinho igual)
                            cf = tex[v:v + h, u:u + w, :3]
                            cores_face.append(len({tuple(p) for p in cf.reshape(-1, 3).astype(int)})); area_face.append(w * h)
                            ig = np.zeros((h - 2, w - 2), bool)
                            mio_c = cf[1:-1, 1:-1]
                            for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
                                ig |= np.abs(cf[1 + dy:h - 1 + dy, 1 + dx:w - 1 + dx] - mio_c).sum(-1) < 1
                            grao_face.append(1 - ig.mean())
                        if w >= 5 and h >= 5:
                            mio = l[1:-1, 1:-1].mean()
                            borda = (l.sum() - l[1:-1, 1:-1].sum()) / (w * h - (w - 2) * (h - 2))
                            borda_int.append(borda / max(mio, 1))
                    if not plano and min(s) >= 2 and len(vals) == 6:
                        mm = st.mean(vals.values())
                        if mm > 10:
                            for k, x in vals.items():
                                lado = k if k in ('up', 'down', 'north', 'south') else 'lados'
                                face_rel[lado].append(x / mm)
                                meu[lado].append(x / mm)
            # textura inteira: vizinhos de cor diferente do mesmo material
            rgb = tex[..., :3] / 255
            H, Ll, S = hls(rgb)
            for dy, dx in ((0, 1), (1, 0)):
                a1 = A[:A.shape[0] - dy, :A.shape[1] - dx] & A[dy:, dx:]
                c1, c2 = tex[:tex.shape[0] - dy, :tex.shape[1] - dx, :3], tex[dy:, dx:, :3]
                dif = (np.abs(c1 - c2).sum(-1) > 6) & a1
                h1, h2 = H[:H.shape[0] - dy, :H.shape[1] - dx][dif], H[dy:, dx:][dif]
                l1, l2 = Ll[:Ll.shape[0] - dy, :Ll.shape[1] - dx][dif], Ll[dy:, dx:][dif]
                s1, s2 = S[:S.shape[0] - dy, :S.shape[1] - dx][dif], S[dy:, dx:][dif]
                for i in range(0, len(h1), max(1, len(h1) // 400)):
                    if min(s1[i], s2[i]) < 0.15:
                        continue
                    dh = (h2[i] - h1[i] + 180) % 360 - 180
                    if abs(dh) > 35 or abs(l1[i] - l2[i]) < 0.03:
                        continue
                    # ordena: claro -> escuro
                    if l2[i] > l1[i]:
                        lc, le, hc, he, sc, se = l2[i], l1[i], h2[i], h1[i], s2[i], s1[i]
                    else:
                        lc, le, hc, he, sc, se = l1[i], l2[i], h1[i], h2[i], s1[i], s2[i]
                    dhe = (he - hc + 180) % 360 - 180
                    # o escuro anda para o azul (240) ou para o amarelo (60)?
                    rumo_azul = (abs((he - 240 + 180) % 360 - 180) < abs((hc - 240 + 180) % 360 - 180))
                    pares.append((lc - le, dhe, se - sc, rumo_azul, hc))
            # tons por família (cor com >= 0,5% dos pixels opacos)
            op = tex[A][:, :3].astype(int)
            if len(op) > 50:
                cnt = Counter(map(tuple, op))
                fam = defaultdict(int)
                for col, k in cnt.items():
                    if k / len(op) < 0.005:
                        continue
                    h, l, s = colorsys.rgb_to_hls(*(np.array(col) / 255))
                    key = 'cinza' if s < 0.12 or l < 0.08 or l > 0.95 else int(h * 360 // 30)
                    fam[key] += 1
                tons_familia += [v for v in fam.values() if v >= 1]
                # grão: pixel opaco sem nenhum dos 4 vizinhos da mesma cor
                c = tex[..., :3]
                igual = np.zeros(A.shape, bool)
                for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
                    sh = np.roll(np.roll(c, dy, 0), dx, 1)
                    igual |= (np.abs(sh - c).sum(-1) < 1)
                isolados.append(((~igual) & A).sum() / A.sum())
                lv = L[A]
                cont_val.append(np.percentile(lv, 95) - np.percentile(lv, 5))
            if any(base.startswith(a) for a in AVES):
                por_modelo[base] = {k: round(st.median(v), 2) for k, v in meu.items()}


def q(v, p):
    if len(v) == 0:
        return None
    return round(float(np.percentile(v, p)), 3)


out = {'modelos': n_mod}
out['face_rel'] = {k: dict(n=len(v), p25=q(v, 25), med=q(v, 50), p75=q(v, 75)) for k, v in face_rel.items()}
out['grad_vert_topo_sobre_base'] = dict(n=len(grad_vert), p25=q(grad_vert, 25), med=q(grad_vert, 50), p75=q(grad_vert, 75),
                                       frac_topo_mais_claro=round(float(np.mean(np.array(grad_vert) > 1.03)), 3))
out['borda_sobre_miolo'] = dict(n=len(borda_int), p25=q(borda_int, 25), med=q(borda_int, 50), p75=q(borda_int, 75),
                                frac_borda_mais_escura=round(float(np.mean(np.array(borda_int) < 0.95)), 3))
P = np.array([p[:4] for p in pares], float)
out['rampas'] = dict(n=len(P), dL_med=q(P[:, 0], 50), dL_p25=q(P[:, 0], 25), dL_p75=q(P[:, 0], 75),
                     dHue_abs_med=q(np.abs(P[:, 1]), 50), dSat_med=q(P[:, 2], 50),
                     frac_sombra_mais_saturada=round(float(np.mean(P[:, 2] > 0.02)), 3),
                     frac_sombra_gira_para_azul=round(float(np.mean(P[:, 3])), 3),
                     frac_sem_giro=round(float(np.mean(np.abs(P[:, 1]) < 3)), 3))
# giro de matiz por família do tom claro
fam = defaultdict(list)
for dl, dh, ds, az, hc in pares:
    fam[int(hc // 30) * 30].append((dh, az, ds))
out['rampas_por_matiz'] = {f'{k}-{k+30}': dict(n=len(v), dHue_med=round(st.median([x[0] for x in v]), 1),
                                                 azul=round(np.mean([x[1] for x in v]), 2),
                                                 dSat=round(st.median([x[2] for x in v]), 3))
                           for k, v in sorted(fam.items()) if len(v) > 200}
out['tons_por_familia'] = dict(p25=q(tons_familia, 25), med=q(tons_familia, 50), p75=q(tons_familia, 75), p90=q(tons_familia, 90))
out['pixels_isolados'] = dict(p25=q(isolados, 25), med=q(isolados, 50), p75=q(isolados, 75))
out['amplitude_valor_p5_p95'] = dict(p25=q(cont_val, 25), med=q(cont_val, 50), p75=q(cont_val, 75))
out['faces_grandes'] = dict(n=len(cores_face), area_med=q(area_face, 50), cores_med=q(cores_face, 50), cores_p25=q(cores_face, 25), cores_p75=q(cores_face, 75),
                           grao_med=q(grao_face, 50), grao_p25=q(grao_face, 25), grao_p75=q(grao_face, 75))
out['planos'] = dict(n=len(plano_transp), transp_med=q(plano_transp, 50),
                     borda_recorte_sobre_miolo_med=q(plano_borda, 50),
                     frac_borda_recorte_escura=round(float(np.mean(np.array(plano_borda) < 0.95)), 3) if plano_borda else None)
out['aves_face_rel'] = por_modelo
json.dump(out, open(RAIZ + '/pintura.json', 'w'), indent=1, ensure_ascii=False)
print(json.dumps(out, indent=1, ensure_ascii=False))
