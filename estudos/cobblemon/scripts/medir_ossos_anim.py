# Estudo 2: esqueleto (ossos, pivôs, cadeias) e animação (amplitude, período, atraso de fase) do Cobblemon.
# Uso: python -I medir_ossos_anim.py <pasta_de_trabalho>   (M/models, A/animations — ver LEIA_ME.md)
# As expressões Molang são avaliadas numa amostragem do tempo (q.anim_time = t; outras consultas = 0).
import glob, json, math, os, re, statistics as st, sys
from collections import Counter, defaultdict
import numpy as np

RAIZ = sys.argv[1]
MIN_N = int(sys.argv[2]) if len(sys.argv) > 2 else 25  # mínimo de casos para entrar na tabela
M, A = RAIZ + '/M/models', RAIZ + '/A/animations'


def categoria(n):
    n = n.lower()
    # nomes do Cobblemon (inglês) e do Galetocraft (português)
    regras = [('olho', r'eye(?!lid|brow)|pupil|iris|highlight|^olho'), ('palpebra', r'eyelid|lid|palpebra'),
              ('boca', r'jaw|mouth|beak|tongue|bico'),
              ('cabeca', r'^head$|^head_?ai$|^head\d?$|^cabeca$'), ('pescoco', r'neck|pescoco'),
              ('tronco', r'^body$|torso|chest|belly|hip|waist|^corpo$|^peito'),
              ('asa', r'wing|feather_wing|primar|secondar|^asa'), ('braco', r'arm|hand|shoulder|claw_|^manga|^mao|^braco'),
              ('perna', r'leg|thigh|shin|^perna'), ('pe', r'foot|feet|toe|talon|^pe_|^dedo'),
              ('cauda', r'tail|^cauda'),
              ('crista_pena', r'crest|comb|feather|plume|hair|fluff|tuft|ear|wattle|flame|fire|crista|pena|topete|juba|barbela|crina|mecha|chama')]
    for cat, rx in regras:
        if re.search(rx, n):
            return cat
    return 'outro'


# ---------------- esqueleto ----------------
ossos_n, vazios, prof, rest_rot, raiz_ok = [], [], [], [], 0
caminho_cabeca = Counter()
cadeia_cauda = []
piv_cabeca, piv_perna, piv_asa = [], [], []
cats_por_modelo = Counter()
n_mod = 0
for pasta in sorted(os.listdir(M)):
    for f in glob.glob(f'{M}/{pasta}/*.geo.json'):
        try:
            g = json.load(open(f, encoding='utf-8-sig'))
        except Exception:
            continue
        for geo in g.get('minecraft:geometry', []):
            bones = geo.get('bones', [])
            if not bones:
                continue
            n_mod += 1
            nomes = {b['name']: b for b in bones}
            filhos = defaultdict(list)
            for b in bones:
                filhos[b.get('parent')].append(b['name'])
            raiz = filhos[None]
            base = os.path.basename(f).replace('.geo.json', '').split('_')[0]
            if any(r.lower().startswith(base[:5]) for r in raiz):
                raiz_ok += 1

            def depth(n):
                d = 0
                while nomes.get(n, {}).get('parent'):
                    n = nomes[n]['parent']; d += 1
                return d
            ossos_n.append(len(bones))
            vazios.append(sum(1 for b in bones if not b.get('cubes')) / len(bones))
            prof.append(max(depth(b['name']) for b in bones))
            rest_rot.append(sum(1 for b in bones if any(abs(x) > 0.01 for x in b.get('rotation', [0, 0, 0]))) / len(bones))
            for c in {categoria(b['name']) for b in bones}:
                cats_por_modelo[c] += 1
            # todos os cubos sob um osso (com filhos)
            def cubos(n):
                out = list(nomes[n].get('cubes', []))
                for k in filhos[n]:
                    out += cubos(k)
                return out
            ys = [c['origin'][1] for b in bones for c in b.get('cubes', [])] + \
                 [c['origin'][1] + c['size'][1] for b in bones for c in b.get('cubes', [])]
            if not ys:
                continue
            H = max(ys) - min(ys) or 1
            if 'head' in nomes:
                p = [nomes['head']['name']]
                n = 'head'
                while nomes[n].get('parent'):
                    n = nomes[n]['parent']; p.append(n)
                caminho_cabeca[' > '.join(('RAIZ' if i == len(p) - 1 else x) for i, x in enumerate(reversed(p)))] += 1
                cc = [c for c in cubos('head') if min(abs(x) for x in c['size']) > 0]
                if cc:
                    y0 = min(c['origin'][1] for c in cc); y1 = max(c['origin'][1] + c['size'][1] for c in cc)
                    z0 = min(c['origin'][2] for c in cc); z1 = max(c['origin'][2] + c['size'][2] for c in cc)
                    pv = nomes['head'].get('pivot', [0, 0, 0])
                    piv_cabeca.append(((pv[1] - y0) / max(y1 - y0, 1), (pv[2] - z0) / max(z1 - z0, 1)))
            for b in bones:
                nm = b['name'].lower()
                if re.fullmatch(r'leg_?(left|right)\d?|(left|right)_?leg\d?', nm):
                    cc = cubos(b['name'])
                    if cc:
                        y1 = max(c['origin'][1] + c['size'][1] for c in cc); y0 = min(c['origin'][1] for c in cc)
                        piv_perna.append((b.get('pivot', [0, 0, 0])[1] - y0) / max(y1 - y0, 1))
                if re.fullmatch(r'wing_?(left|right)\d?', nm):
                    cc = cubos(b['name'])
                    if cc:
                        x0 = min(c['origin'][0] for c in cc); x1 = max(c['origin'][0] + c['size'][0] for c in cc)
                        px = b.get('pivot', [0, 0, 0])[0]
                        # 0 = pivô na ponta de dentro (ombro), 1 = na ponta de fora
                        fr = (px - x0) / max(x1 - x0, 1)
                        piv_asa.append(min(fr, 1 - fr))
            # cadeias de cauda: tail -> tail2 -> tail3...
            for b in bones:
                if b['name'].lower() in ('tail', 'tail1'):
                    n, k = b['name'], 1
                    while True:
                        ff = [x for x in filhos[n] if x.lower().startswith('tail')]
                        if not ff:
                            break
                        n = ff[0]; k += 1
                    cadeia_cauda.append(k)

# ---------------- animação ----------------
SEGURO = re.compile(r'^[0-9a-z_.+\-*/()<>=!?:,& |\s]*$')


def avaliar(expr, t):
    if isinstance(expr, (int, float)):
        return float(expr)
    e = expr.lower().replace('query.', 'q.').replace('variable.', 'v.')
    if not SEGURO.match(e) or '?' in e or ';' in e:
        return None
    e = re.sub(r'q\.anim_time', f'({t})', e)
    e = re.sub(r'\b[qv]\.[a-z_]+(\([^()]*\))?', '0', e)
    e = (e.replace('math.sin', '_s').replace('math.cos', '_c').replace('math.abs', 'abs').replace('math.clamp', '_cl')
         .replace('math.min', 'min').replace('math.max', 'max').replace('math.pi', str(math.pi)).replace('math.sqrt', '_r')
         .replace('math.pow', 'pow').replace('math.floor', '_f').replace('math.round', 'round').replace('math.mod', '_m'))
    if re.search(r'[a-z]{2,}', re.sub(r'\b(_s|_c|_cl|_r|_f|_m|abs|min|max|pow|round)\b', '', e)):
        return None
    try:
        return float(eval(e, {'__builtins__': {}}, {'_s': lambda x: math.sin(math.radians(x)), '_c': lambda x: math.cos(math.radians(x)),
                                                   '_cl': lambda x, a, b: max(a, min(b, x)), '_r': lambda x: math.sqrt(max(0, x)),
                                                   '_f': math.floor, '_m': math.fmod, 'abs': abs, 'min': min, 'max': max, 'pow': pow, 'round': round}))
    except Exception:
        return None


def ponto(v):
    if isinstance(v, dict):
        v = v.get('post', v.get('pre', v.get('vector', [0, 0, 0])))
    if isinstance(v, (int, float, str)):
        v = [v, v, v]
    return v


def amostrar(canal, comp, ts):
    """Lista de 3 séries (x, y, z) ou None."""
    if isinstance(canal, dict) and 'vector' not in canal and 'post' not in canal and 'pre' not in canal:
        try:
            ks = sorted((float(k), ponto(v)) for k, v in canal.items())
        except Exception:
            return None
        out = []
        for eixo in range(3):
            xs, vs = [], []
            for k, p in ks:
                val = avaliar(p[eixo] if len(p) > eixo else 0, k)
                if val is None:
                    return None
                xs.append(k); vs.append(val)
            out.append(np.interp(ts, xs, vs))
        return out, 'quadros'
    p = ponto(canal)
    out = []
    for eixo in range(3):
        s = [avaliar(p[eixo] if len(p) > eixo else 0, t) for t in ts]
        if any(x is None for x in s):
            return None
        out.append(np.array(s))
    mol = any(isinstance(x, str) and 'anim_time' in x for x in p)
    return out, ('molang' if mol else 'fixo')


def periodo(s, ts):
    s = s - s.mean()
    if np.abs(s).max() < 1e-6:
        return None
    sp = np.abs(np.fft.rfft(s * np.hanning(len(s))))
    fr = np.fft.rfftfreq(len(s), ts[1] - ts[0])
    k = sp[1:].argmax() + 1
    return 1 / fr[k] if fr[k] > 0 else None


TIPOS = ['ground_idle', 'battle_idle', 'ground_walk', 'blink', 'cry', 'sleep', 'faint', 'recoil', 'physical', 'special', 'air_idle', 'air_fly']
dur = defaultdict(list)
modo = defaultdict(Counter)                 # (tipo) -> molang / quadros / fixo
amp = defaultdict(list)                     # (tipo, categoria, canal, eixo) -> amplitude (meia)
per = defaultdict(list)                     # (tipo, categoria) -> período dominante (s)
atraso = defaultdict(list)                  # cadeia: atraso de fase em graus entre elos
blink_canal = Counter()
ossos_anim = defaultdict(list)
for pasta in sorted(os.listdir(A)):
    for f in glob.glob(f'{A}/{pasta}/*.animation.json'):
        try:
            d = json.load(open(f, encoding='utf-8-sig'))
        except Exception:
            continue
        for nome, an in d.get('animations', {}).items():
            tipo = nome.split('.')[-1]
            tipo = {'idle': 'ground_idle', 'walk': 'ground_walk'}.get(tipo, tipo)  # nomes do Galetocraft
            if tipo not in TIPOS:
                continue
            L = an.get('animation_length') or (4.0 if an.get('loop') else 2.0)
            dur[tipo].append(float(L))
            ts = np.linspace(0, float(L), 241)
            bones = an.get('bones', {})
            ossos_anim[tipo].append(len(bones))
            series = {}
            for bn, ch in bones.items():
                cat = categoria(bn)
                for cn in ('rotation', 'position', 'scale'):
                    if cn not in ch:
                        continue
                    r = amostrar(ch[cn], cn, ts)
                    if r is None:
                        continue
                    s, md = r
                    modo[tipo][md] += 1
                    if tipo == 'blink':
                        blink_canal[f'{cat}.{cn}'] += 1
                    for eixo in range(3):
                        a = (s[eixo].max() - s[eixo].min()) / 2
                        if a > 1e-4:
                            amp[(tipo, cat, cn, 'xyz'[eixo])].append(a)
                            if cn == 'rotation':
                                series[(bn.lower(), eixo)] = s[eixo]
                    if cn == 'rotation' and tipo in ('ground_idle', 'ground_walk', 'battle_idle'):
                        dom = max(range(3), key=lambda e: np.ptp(s[e]))
                        p = periodo(s[dom], ts)
                        if p:
                            per[(tipo, cat)].append(min(p, float(L)))
            # atraso de fase em cadeias: nome, nome2, nome3 (mesmo eixo)
            if tipo in ('ground_idle', 'ground_walk'):
                for (bn, eixo), s in series.items():
                    m = re.fullmatch(r'(.*?)(\d*)', bn)
                    raizn, num = m.group(1), m.group(2)
                    nxt = (raizn + str((int(num) if num else 1) + 1), eixo)
                    if nxt in series and np.ptp(s) > 0.5 and np.ptp(series[nxt]) > 0.5:
                        a, b = s - s.mean(), series[nxt] - series[nxt].mean()
                        cc = np.correlate(np.concatenate([b, b]), a, 'valid')[:len(a)]
                        lag = cc.argmax() / (len(a) - 1) * float(L)
                        p = periodo(a, ts)
                        if p:
                            ph = (lag % p) / p * 360
                            atraso[categoria(raizn)].append(ph if ph <= 180 else ph - 360)


def q(v, p=50):
    return round(float(np.percentile(v, p)), 3) if len(v) else None


out = {'modelos': n_mod,
       'ossos': dict(p10=q(ossos_n, 10), med=q(ossos_n), p90=q(ossos_n, 90)),
       'frac_ossos_sem_cubo': dict(med=q(vazios), p90=q(vazios, 90)),
       'profundidade_max': dict(p10=q(prof, 10), med=q(prof), p90=q(prof, 90)),
       'frac_ossos_girados_em_repouso': dict(med=q(rest_rot), p90=q(rest_rot, 90)),
       'raiz_com_nome_da_especie': round(raiz_ok / n_mod, 3),
       'modelos_com_categoria': {k: round(v / n_mod, 3) for k, v in cats_por_modelo.most_common()},
       'caminhos_da_cabeca': caminho_cabeca.most_common(12),
       'pivo_cabeca_alt_rel(0=base,1=topo)': dict(p25=q([p[0] for p in piv_cabeca], 25), med=q([p[0] for p in piv_cabeca]), p75=q([p[0] for p in piv_cabeca], 75)),
       'pivo_cabeca_prof_rel(0=frente,1=nuca)': dict(p25=q([p[1] for p in piv_cabeca], 25), med=q([p[1] for p in piv_cabeca]), p75=q([p[1] for p in piv_cabeca], 75)),
       'pivo_perna_alt_rel(1=topo)': dict(p25=q(piv_perna, 25), med=q(piv_perna), p75=q(piv_perna, 75), n=len(piv_perna)),
       'pivo_asa_dist_ombro_rel': dict(med=q(piv_asa), p75=q(piv_asa, 75), n=len(piv_asa)),
       'cadeia_cauda_elos': dict(Counter(cadeia_cauda).most_common()),
       'duracao': {k: dict(n=len(v), med=q(v), p10=q(v, 10), p90=q(v, 90), comuns=Counter(round(x, 2) for x in v).most_common(4)) for k, v in dur.items()},
       'modo_canais': {k: dict(v) for k, v in modo.items()},
       'ossos_animados_med': {k: q(v) for k, v in ossos_anim.items()},
       'blink_canais': blink_canal.most_common(8),
       'atraso_fase_cadeia_graus': {k: dict(n=len(v), med=q(v), p25=q(v, 25), p75=q(v, 75)) for k, v in atraso.items() if len(v) > 20}}
amps = {}
for (tipo, cat, cn, eixo), v in amp.items():
    if len(v) >= MIN_N and tipo in ('ground_idle', 'ground_walk', 'battle_idle', 'cry', 'sleep'):
        amps[f'{tipo}|{cat}|{cn}.{eixo}'] = dict(n=len(v), p25=q(v, 25), med=q(v), p75=q(v, 75))
out['amplitudes'] = amps
out['periodos'] = {f'{t}|{c}': dict(n=len(v), med=q(v), p25=q(v, 25), p75=q(v, 75)) for (t, c), v in per.items() if len(v) >= MIN_N}
json.dump(out, open(RAIZ + '/ossos_anim.json', 'w'), indent=1, ensure_ascii=False)
print(json.dumps({k: v for k, v in out.items() if k not in ('amplitudes',)}, indent=1, ensure_ascii=False))
