"""Animar por POSES: diz como o corpo está em cada momento forte e o resto se arruma sozinho.

    poses(c, [(0, {}), (.4, dict(y=-.2, pit=12, abre=30), "sai"), (.55, dict(...), "tiro"), ...])

Nomes dos controles nas poses:
  corpo   y x z pit yaw rol est          peito  ppit pyaw prol
  cabeça  cpit cyaw crol cx cy cz        cara   bico olhos cristaa cristay
  rabo    cauda cauday caudar leque
  asas    abre frente varre torce lequea dobra mao ax ay az     (as duas) · com d_ ou e_ na frente, uma só
  pés     px py pz ppe pyw prl  (as duas) · d_px... uma só       solto = o pé vai com o corpo (no ar)
O que uma pose não cita continua como estava. Cada parte do corpo chega um pouco depois da outra (ATRASO), como num bicho
de verdade: o quadril manda, o peito vai atrás, a cabeça, as asas, o rabo por último.
Pé que muda de lugar no chão levanta sozinho no caminho.
"""
import numpy as np
from curvas import K, JEITOS

CORPO = {"x", "y", "z", "pit", "yaw", "rol", "est"}
PEITO = {"ppit", "pyaw", "prol"}
CABECA = {"cpit", "cyaw", "crol", "cx", "cy", "cz", "bico", "olhos", "cristaa", "cristay"}
RABO = {"cauda", "cauday", "caudar", "leque"}
ASA = {"abre": "abre", "frente": "frente", "varre": "varre", "torce": "torce", "lequea": "leque", "dobra": "dobra", "mao": "mao", "ax": "x", "ay": "y", "az": "z"}
PE = {"px": "x", "py": "y", "pz": "z", "ppe": "pit", "pyw": "yaw", "prl": "rol"}
ATRASO = {"corpo": 0.0, "peito": .015, "cabeca": .03, "asa": .035, "rabo": .05, "pe": 0.0}

def _abre(d):
    """Troca os nomes das duas asas/pés pelos de cada lado."""
    r = {}
    for k, v in d.items():
        if k in ASA or k in PE or k == "solto":
            r.setdefault("d_" + k, v); r.setdefault("e_" + k, v)
    for k, v in d.items():
        if not (k in ASA or k in PE or k == "solto"): r[k] = v
    return r
def espelha(d):
    """A mesma pose do outro lado."""
    r = {}
    for k, v in d.items():
        if k[:2] in ("d_", "e_"): r[("e_" if k[0] == "d" else "d_") + k[2:]] = v
        elif k in ("x", "yaw", "rol", "pyaw", "prol", "cyaw", "crol", "cx", "cristay", "cauday", "caudar"): r[k] = -v
        else: r[k] = v
    return r
def mais(*ds):
    r = {}
    for d in ds:
        for k, v in _abre(d).items(): r[k] = r.get(k, 0) + v
    return r
def vezes(d, f): return {k: (1 + (v - 1) * f if k == "est" else v * f) for k, v in d.items()}

def poses(c, lista, atraso=1.0, passo=.3, peso=1.0, nada=None):
    """Soma as poses nos controles da cena c. peso multiplica tudo menos os pés no chão; passo = quanto o pé levanta ao mudar de lugar."""
    lista = [(p[0], _abre(p[1]), p[2] if len(p) > 2 else "io") for p in lista]
    nomes = []
    for _, d, _ in lista:
        for k in d:
            if k not in nomes: nomes.append(k)
    t = c.t; fim = c.dur
    def curva(k, at):
        z = 1.0 if k == "est" else 0.0; ant = z; ch = []; preso = None
        for i, (h, d, j) in enumerate(lista):
            v = d.get(k, None)
            if v is None:                                     # não citou: a próxima pose que citar parte daqui
                if i == 0: ch.append((0.0, z, j)); ant = z; ult = h
                continue
            if ch and i and k not in lista[i - 1][1] and lista[i - 1][0] > ch[-1][0]: ch.append((lista[i - 1][0], ant, "lin"))
            ch.append((h, v, j)); ant = v
        if at: ch = [(h + (at if 0 < h < fim - .02 else 0), v, j) for h, v, j in ch]
        return K(t, ch) if len(ch) > 1 else np.full(c.n, float(ch[0][1]) if ch else z)
    A = {k: v * atraso for k, v in ATRASO.items()}
    val = {}
    for k in nomes:
        q = k[2:] if k[:2] in ("d_", "e_") else k
        gr = "corpo" if q in CORPO else "peito" if q in PEITO else "cabeca" if q in CABECA else "rabo" if q in RABO else "pe" if q in PE or q == "solto" else "asa"
        val[k] = curva(k, A[gr])
    for k, v in val.items():
        q = k[2:] if k[:2] in ("d_", "e_") else k; lado = k[0]
        if q in PE: c.p[lado][PE[q]] = c.p[lado][PE[q]] + v
        elif q == "solto": c.solto[lado] = np.clip(c.solto[lado] + v, 0, 1)
        elif k[:2] in ("d_", "e_") and q in ASA: c.a[lado][ASA[q]] = c.a[lado][ASA[q]] + v * peso
        elif q == "est": c.est = c.est * (1 + (v - 1) * peso)
        elif q in CORPO | PEITO | CABECA | RABO: setattr(c, q, getattr(c, q) + v * peso)
        else: raise KeyError(k)
    if passo:                                                # o pé que muda de lugar levanta no caminho
        for lado in "de":
            nz, nx, nw = (val.get(f"{lado}_{q}") for q in ("pz", "px", "pyw"))
            for (h0, d0, _), (h1, d1, j) in zip(lista, lista[1:]):
                m = (t >= h0) & (t <= h1); u = (t[m] - h0) / (h1 - h0); dist = 0
                for v in (nz, nx):
                    if v is not None: dist = np.hypot(dist, abs(np.interp(h1, t, v) - np.interp(h0, t, v)))
                if nw is not None: dist = np.hypot(dist, abs(np.interp(h1, t, nw) - np.interp(h0, t, nw)) / 90)
                if dist < .03 or val.get(f"{lado}_solto") is not None and np.interp((h0 + h1) / 2, t, val[f"{lado}_solto"]) > .5: continue
                g = JEITOS[j](u) if j not in ("volta", "mola", "recua", "fica") else u
                a = min(passo, .08 + dist * .45); c.p[lado]["y"][m] += a * np.sin(np.pi * np.clip(g, 0, 1)) ** .9; c.p[lado]["pit"][m] += 26 * min(1, dist * 2) * np.sin(np.pi * np.clip(g, 0, 1)) * np.where(g < .5, 1, .35)

def cabeca_no_chao(e, antes, pose, altura=0.0, maximo=1.25):
    """Quanto da pose (somada a 'antes') é preciso para o ponto mais baixo da cabeça chegar à altura pedida (em L), sem entrar no chão."""
    pecas = [n for n in e.ordem if n in ("cabeca", e.boca, "bico", "mandibula", "maxila") and n and len(e.cantos(n))]
    loc = [(n, (e.cantos(n) - e.Nb[n]) @ np.linalg.inv(e.NR[n]).T) for n in pecas]
    fs = np.linspace(0, maximo, 26); c = e.cena("medida", 1.0, fps=25); c.molas = 0; c.solta_fim = 0; c.firme[:] = 0; c.firme_y[:] = 0
    for k, v in _abre(antes).items(): _poe(c, k, np.full(c.n, float(v)))
    for k, v in _abre(pose).items(): _poe(c, k, 1 + (v - 1) * fs if k == "est" else v * fs)
    c._assa(); baixo = np.min([(np.einsum("tij,pj->tpi", c.WR[n], q) + c.Wb[n][:, None, :])[..., 1].min(1) for n, q in loc], 0) - e.chao
    alvo = altura * e.L; ok = np.nonzero(baixo <= alvo)[0]
    if not len(ok): return maximo
    i = ok[0]
    return float(fs[i]) if i == 0 else float(np.interp(alvo, [baixo[i], baixo[i - 1]], [fs[i], fs[i - 1]]))

def bicada_no_chao(e, antes, altura=0.0):
    """A pose de bicar o chão: primeiro os joelhos dobram o que a barriga deixa, e só depois o corpo e o pescoço se dobram o que falta
    (nunca além de uns 85 graus: daí em diante o que se vê é o topo da cabeça)."""
    q = [e.cantos(n) for n in ("corpo", e.peito) if n and len(e.cantos(n))]
    folga = max(0.0, (np.concatenate(q)[:, 1].min() - e.chao) / e.L) if q else .3
    desce = dict(y=-min(.42, .55 * folga), cz=.1, cy=-.1); dobra = dict(pit=32, ppit=17, cpit=42)
    ja = sum(antes.get(k, 0) for k in ("pit", "ppit", "cpit")); cabecudo = np.clip((e.cab_h / e.H - .3) / .25, 0, 1)
    f = cabeca_no_chao(e, mais(antes, desce), dobra, altura, (84 - 16 * cabecudo - ja) / 91)
    return mais(desce, vezes(dobra, f), dict(cauda=12))

def _poe(c, k, v):
    q = k[2:] if k[:2] in ("d_", "e_") else k; lado = k[0]
    if q in PE: c.p[lado][PE[q]] = c.p[lado][PE[q]] + v
    elif q == "solto": c.solto[lado] = np.clip(c.solto[lado] + v, 0, 1)
    elif k[:2] in ("d_", "e_") and q in ASA: c.a[lado][ASA[q]] = c.a[lado][ASA[q]] + v
    elif q == "est": c.est = c.est * v
    else: setattr(c, q, getattr(c, q) + v)
