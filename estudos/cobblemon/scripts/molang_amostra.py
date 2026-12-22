"""Funções compartilhadas dos estudos: categoria do osso pelo nome e amostragem de canais de animação
(Molang avaliado em q.anim_time = t, outras consultas = 0; quadros-chave interpolados)."""

import math, re

import numpy as np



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

