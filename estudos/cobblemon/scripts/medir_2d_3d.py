# Estudo 2: o que muda da arte 2D oficial para o modelo 3D do Cobblemon (paleta, proporção, o que vira plano).
# Uso: python -I medir_2d_3d.py <pasta_de_trabalho> <pasta_da_arte> <ferramentas/> <saida/>
#   <pasta_da_arte>: <número da Pokédex>.png (official-artwork do repositório PokeAPI/sprites)
import colorsys, json, os, re, sys
import numpy as np
from PIL import Image, ImageDraw

RAIZ, ARTE, FERR, SAIDA = sys.argv[1:5]
sys.path.insert(0, FERR)
import render_geo as rg  # noqa: E402

PARES = [(255, '0255_torchic', 'torchic_male', 'torchic'), (256, '0256_combusken', 'combusken_male', 'combusken'),
         (257, '0257_blaziken', 'blaziken_male', 'blaziken'), (663, '0663_talonflame', 'talonflame', 'talonflame'),
         (628, '0628_braviary', 'braviary', 'braviary'), (701, '0701_hawlucha', 'hawlucha', 'hawlucha'),
         (722, '0722_rowlet', 'rowlet', 'rowlet'), (724, '0724_decidueye', 'decidueye', 'decidueye'),
         (83, '0083_farfetchd', 'farfetchd', 'farfetchd'), (18, '0018_pidgeot', 'pidgeot', 'pidgeot'),
         (6, '0006_charizard', 'charizard', 'charizard'), (25, '0025_pikachu', 'pikachu_male', 'pikachu')]


def paleta(rgba, k=8, minimo=0.03):
    """Cores principais (k-médias simples) dos pixels opacos, sem o contorno quase preto."""
    px = rgba[rgba[..., 3] > 200][:, :3].astype(float)
    lum = (0.2126 * px[:, 0] + 0.7152 * px[:, 1] + 0.0722 * px[:, 2]) / 255
    contorno = float((lum < 0.13).mean())
    px = px[lum >= 0.13]
    rng = np.random.default_rng(1)
    if len(px) > 40000:
        px = px[rng.choice(len(px), 40000, replace=False)]
    c = px[rng.choice(len(px), k, replace=False)]
    for _ in range(25):
        lab = ((px[:, None, :] - c[None]) ** 2).sum(-1).argmin(1)
        c = np.array([px[lab == i].mean(0) if (lab == i).any() else c[i] for i in range(k)])
    frac = np.bincount(lab, minlength=k) / len(px)
    return [(tuple(c[i]), frac[i]) for i in np.argsort(-frac) if frac[i] >= minimo], contorno


def hls(c):
    h, l, s = colorsys.rgb_to_hls(*(np.array(c) / 255))
    return h * 360, l, s


def categoria(n):
    n = n.lower()
    for cat, rx in [('olho/palpebra', r'eye|pupil|lid|brow|highlight'), ('boca/bico', r'jaw|mouth|beak|tongue'),
                    ('asa', r'wing'), ('cauda', r'tail'), ('crista/pena/topete', r'crest|comb|feather|plume|hair|fluff|tuft|ear|cheek|flame|fire'),
                    ('braco/mao/garra', r'arm|hand|claw|finger'), ('perna/pe', r'leg|foot|toe|talon|nail'),
                    ('cabeca', r'head|face'), ('tronco', r'body|torso|waist|chest|neck|hip')]:
        if re.search(rx, n):
            return cat
    return 'outro'


resumo, pares_cor, planos_cat, solidos_cat, caixas = [], [], {}, {}, []
linhas = []
for dex, pasta, geo_n, tex_n in PARES:
    gp = f'{RAIZ}/M/models/{pasta}/{geo_n}.geo.json'
    tp = f'{RAIZ}/T/{pasta}/{tex_n}.png'
    ap = f'{ARTE}/{dex}.png'
    if not all(os.path.exists(x) for x in (gp, tp, ap)):
        print('faltou', pasta); continue
    arte = np.asarray(Image.open(ap).convert('RGBA'))
    tex = np.asarray(Image.open(tp).convert('RGBA'))
    pa, contorno = paleta(arte)
    pt, _ = paleta(tex)
    # cada cor da arte -> cor da textura mais próxima em matiz/saturação/luz
    for ca, fa in pa:
        ha, la, sa = hls(ca)
        melhor = min(pt, key=lambda t: ((min(abs(hls(t[0])[0] - ha), 360 - abs(hls(t[0])[0] - ha)) / 60) ** 2 * (sa > .15)
                                        + ((hls(t[0])[2] - sa) * 2) ** 2 + ((hls(t[0])[1] - la) * 1.5) ** 2))
        ht, lt, st_ = hls(melhor[0])
        dh = (ht - ha + 180) % 360 - 180
        pares_cor.append(dict(esp=tex_n, arte=[int(x) for x in ca], tex=[int(x) for x in melhor[0]], dL=round(lt - la, 3),
                              dS=round(st_ - sa, 3), dH=round(dh, 1), peso=round(float(fa), 3)))
    # geometria: o que é plano e o que é sólido, por categoria; caixas de cabeça e tronco
    geo = json.load(open(gp, encoding='utf-8-sig'))['minecraft:geometry'][0]
    nomes = {b['name']: b for b in geo['bones']}
    ys = []
    cab = None
    for b in geo['bones']:
        cat = categoria(b['name'])
        for c in b.get('cubes', []):
            s = [abs(x) for x in c['size']]
            ys += [c['origin'][1], c['origin'][1] + s[1]]
            if min(s) < 1e-6:
                planos_cat[cat] = planos_cat.get(cat, 0) + 1
            else:
                solidos_cat[cat] = solidos_cat.get(cat, 0) + 1
                if b['name'].lower() in ('head', 'head_angle') or (cat == 'cabeca' and not cab):
                    if cab is None or s[0] * s[1] * s[2] > cab[0] * cab[1] * cab[2]:
                        cab = s
    H = max(ys) - min(ys)
    torso = None
    for n in ('torso', 'body', 'chest', 'torso2'):
        if n in nomes:
            cs = [[abs(x) for x in c['size']] for c in nomes[n].get('cubes', []) if min(abs(x) for x in c['size']) > 0]
            if cs:
                torso = max(cs, key=lambda s: s[0] * s[1] * s[2]); break
    caixas.append(dict(esp=tex_n, H=round(H, 1), cabeca=cab, torso=torso,
                       cab_prof_sobre_larg=round(cab[2] / cab[0], 2) if cab else None,
                       torso_prof_sobre_larg=round(torso[2] / torso[0], 2) if torso else None,
                       contorno_preto_na_arte=round(contorno, 3)))
    # prancha: arte | 3/4 | lado
    anim = f'{RAIZ}/A/animations/{pasta}/{tex_n}.animation.json'
    am = rg.carregar_animacao(anim, f'animation.{tex_n}.ground_idle') if os.path.exists(anim) else None
    faces = rg.faces_do_modelo(json.load(open(gp, encoding='utf-8-sig')), am)
    texf = tex.astype(np.float32)
    v34 = rg.desenhar(faces, texf, 35, -15, 5)
    vlado = rg.desenhar(faces, texf, 90, 0, 5)
    alt = 190
    a_im = Image.open(ap).convert('RGBA'); bb = a_im.getbbox(); a_im = a_im.crop(bb)
    a_im = a_im.resize((max(1, int(a_im.width * alt / a_im.height)), alt), Image.LANCZOS)
    fundo = Image.new('RGB', a_im.size, (235, 235, 230)); fundo.paste(a_im, (0, 0), a_im)
    ims = [fundo] + [i.resize((max(1, int(i.width * alt / i.height)), alt), Image.NEAREST) for i in (v34, vlado)]
    # faixa de paleta: arte em cima, textura embaixo
    pal = Image.new('RGB', (40, alt), (235, 235, 230)); d = ImageDraw.Draw(pal)
    for i, (c, f) in enumerate(pa[:6]):
        d.rectangle([2, 4 + i * 30, 18, 30 + i * 30], fill=tuple(int(x) for x in c))
    for i, (c, f) in enumerate(pt[:6]):
        d.rectangle([22, 4 + i * 30, 38, 30 + i * 30], fill=tuple(int(x) for x in c))
    ims.append(pal)
    linha = Image.new('RGB', (sum(i.width for i in ims) + 10 * len(ims), alt + 6), (235, 235, 230))
    x = 0
    for i in ims:
        linha.paste(i, (x, 3)); x += i.width + 10
    linhas.append(linha)

W = max(l.width for l in linhas)
for parte in range(0, len(linhas), 6):
    grupo = linhas[parte:parte + 6]
    folha = Image.new('RGB', (W, sum(l.height for l in grupo)), (235, 235, 230))
    y = 0
    for l in grupo:
        folha.paste(l, (0, y)); y += l.height
    folha.save(f'{SAIDA}/arte2d_vs_modelo_{parte // 6 + 1}.png')

dL = [p['dL'] for p in pares_cor]; dS = [p['dS'] for p in pares_cor]; dH = [abs(p['dH']) for p in pares_cor if p['arte'] and max(p['arte']) - min(p['arte']) > 30]
out = dict(cores_pareadas=len(pares_cor), dL_med=round(float(np.median(dL)), 3), dL_p25=round(float(np.percentile(dL, 25)), 3),
           dL_p75=round(float(np.percentile(dL, 75)), 3), dS_med=round(float(np.median(dS)), 3),
           dS_p25=round(float(np.percentile(dS, 25)), 3), dS_p75=round(float(np.percentile(dS, 75)), 3),
           dH_abs_med=round(float(np.median(dH)), 1), planos_por_categoria=planos_cat, solidos_por_categoria=solidos_cat,
           caixas=caixas, pares=pares_cor)
json.dump(out, open(f'{RAIZ}/arte2d_3d.json', 'w'), indent=1, ensure_ascii=False)
print(json.dumps({k: v for k, v in out.items() if k != 'pares'}, indent=1, ensure_ascii=False))
