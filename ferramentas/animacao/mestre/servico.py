"""Trabalho e festa. As bicadas de serviço duram 14 ticks e batem no 7º, o mesmo compasso do jogo: uma emenda na outra sem voltar a
ficar de pé. Os serviços de cuidado levam 24 ticks e acontecem na metade."""
import numpy as np
from curvas import K, onda, pulso, treme
from poses import poses, mais, bicada_no_chao
from viver import sorte, TAU

BICA, BATE, CALMO = .7, .35, 1.2

def _posto(j): return mais(j.pose, dict(y=-.1, pit=7, ppit=4, cpit=7, abre=5, frente=-4, d_pz=-.08, e_pz=.08))

def _golpe(e, j, nome, lista, dur=BICA, passo=.0, firme=.5):
    """Sai do posto de trabalho e volta para ele."""
    c = e.cena("trabalho_" + nome, dur); P = _posto(j); usados = {}
    for p in lista:
        for k in mais(p[1]): usados.setdefault(k, P.get(k, 1.0 if k == "est" else 0.0))
    poses(c, [(0, P | usados)] + [(p[0], {k: (v if k == "est" else v + P.get(k, 0)) for k, v in mais(p[1]).items()}) + tuple(p[2:]) for p in lista] + [(dur, P | usados)], passo=passo, atraso=.6)
    c.firme[:] = firme; c.firme_y[:] = 0; c.solta_fim = .12; c.ciclo = True; return c

def trabalho_mina(e, j):
    """Picareta: arma o pescoço e crava o bico para a frente com o peso do corpo; ricocheteia na pedra."""
    return _golpe(e, j, "mina", [(.19, dict(y=.02, pit=-15, ppit=-12, cpit=-20, cz=-.3, cy=.12, abre=14, frente=-10, cauda=-8, est=1.02)), (BATE, dict(y=-.08, pit=17, ppit=13, cpit=2, cz=.42, cy=0, abre=24, frente=-26, cauda=14, est=1.0), "entra"), (.4, dict(est=.955, cz=.36), "tiro"), (.52, dict(y=0, pit=3, ppit=0, cpit=-6, cz=0, abre=8, frente=0, cauda=2, est=1.01), "sai")], firme=.3)

def trabalho_lenha(e, j):
    """Machado: a asa sobe por trás e desce em diagonal com o quadril; a cabeça olha o corte."""
    s = sorte(e, "lado").choice(("d", "e")); o = "e" if s == "d" else "d"; z = 1 if s == "d" else -1; r = e.aponta(s) * .75
    return _golpe(e, j, "lenha", [(.19, {"y": .02, "yaw": 24 * z, "pyaw": 11 * z, "pit": -7, "cpit": 2, s + "_abre": 86, s + "_frente": -24, s + "_lequea": 9, o + "_abre": 8, o + "_frente": 16, "est": 1.025, "cauda": -6}), (BATE, {"y": -.13, "yaw": -18 * z, "pyaw": -10 * z, "pit": 15, "cpit": 9, "rol": -5 * z, s + "_abre": 40, s + "_frente": r, s + "_lequea": -6, o + "_abre": 24, o + "_frente": -14, "est": .97, "cauda": 12}, "entra"),
        (.41, {"yaw": -23 * z, s + "_frente": r + 8}, "sai"), (.56, {"y": 0, "yaw": 0, "pyaw": 0, "pit": 2, "rol": 0, "cpit": 0, s + "_abre": 12, s + "_frente": 8, s + "_lequea": 0, o + "_abre": 0, o + "_frente": 0, "est": 1, "cauda": 0})], firme=.85)

def trabalho_obra(e, j):
    """Martelo: uma batidinha para acertar o prego e a que vale, de cima para baixo."""
    return _golpe(e, j, "obra", [(.07, dict(cpit=10, ppit=4, y=-.02)), (.12, dict(cpit=17, ppit=7, y=-.05), "tiro"), (.24, dict(y=.05, pit=-8, ppit=-10, cpit=-27, cy=.14, abre=16, est=1.03, cauda=-6)), (BATE, dict(y=-.16, pit=13, ppit=12, cpit=25, cy=-.06, cz=.16, abre=20, est=.955, cauda=13), "entra"), (.4, dict(y=-.13, cpit=20)), (.54, dict(y=0, pit=0, ppit=0, cpit=-4, cy=0, cz=0, abre=0, est=1.01, cauda=0), "sai")], firme=.35)

def trabalho_plantio(e, j):
    """Cova: um pé estica e puxa a terra, a cabeça baixa acompanha a semente."""
    s = sorte(e, "lado").choice(("d", "e")); z = 1 if s == "d" else -1; q = 1 if e.L > .28 * e.H else 1.8
    return _golpe(e, j, "plantio", [(.2, {"y": -.02, "x": -.08 * z, "rol": -5 * z, "pit": 6, "cpit": 16, "abre": 12, s + "_py": .3 * q, s + "_pz": .42 * q, s + "_ppe": -22}), (.28, {"y": -.08, s + "_py": .02, s + "_pz": .2 * q, s + "_ppe": 0}, "entra"), (BATE + .03, {"y": -.03, "pit": 1, "cpit": 13, "abre": 16, s + "_py": .1 * q, s + "_pz": -.55 * q, s + "_ppe": 58}, "tiro"), (.52, {"y": -.03, "pit": 3, "x": 0, "rol": 0, "abre": 4, s + "_py": .1, s + "_pz": -.1, s + "_ppe": 10}), (.6, {s + "_py": 0, s + "_pz": 0, s + "_ppe": 0, "cpit": 4, "y": 0, "pit": 0})], firme=.9)

def _mergulho(e, j, alto=0.0): return bicada_no_chao(e, _posto(j), alto)
def trabalho_pesca(e, j):
    """Pescada: mira, mergulha o bico e levanta jogando a cabeça."""
    p = _mergulho(e, j); return _golpe(e, j, "pesca", [(.17, dict(y=.03, pit=-7, ppit=-6, cpit=9, cz=-.14, cy=.08, abre=18, est=1.02, bico=0)), (.31, mais(p, dict(abre=30, bico=24)) | dict(est=1), "entra"), (BATE + .02, dict(bico=0), "tiro"), (.53, dict(y=.05, pit=-9, ppit=-9, cpit=-26, cz=0, cy=.12, abre=16, cauda=0, est=1.03), "sai"), (.62, dict(y=0, pit=0, ppit=0, cpit=-6, cy=.02, abre=4, est=1))], firme=.1)
def trabalho_carga(e, j):
    """Apanha e ergue: abaixa, prende no bico, levanta com as pernas e joga para o alto da cabeça."""
    p = _mergulho(e, j, .12); return _golpe(e, j, "carga", [(.2, mais(p, dict(bico=20)), "io"), (BATE - .06, dict(bico=0, est=.94), "tiro"), (BATE + .1, dict(y=.09, pit=-9, ppit=-10, cpit=-24, cz=0, cy=.1, abre=22, cauda=6, est=1.045), "sai"), (.58, dict(y=-.03, pit=0, ppit=0, cpit=-3, cy=0, abre=4, cauda=0, est=.985))], firme=.1)

def trabalho_rega(e, j):
    """Regador: enche o papo e varre um leque de água da esquerda para a direita."""
    c = _golpe(e, j, "rega", [(.38, dict(y=.03, pit=-8, ppit=-10, cpit=-20, cz=-.1, abre=16, est=1.04)), (.5, dict(y=-.05, pit=7, ppit=6, cpit=5, cz=.22, bico=28, abre=22, frente=-12, est=.985, cauda=8), "tiro"), (.94, dict(bico=26, est=.975), "lin"), (1.06, dict(y=0, pit=0, ppit=0, cpit=0, cz=0, bico=0, abre=0, frente=0, est=1, cauda=0))], CALMO, firme=.6)
    g = K(c.t, [(.38, 0), (.5, -24), (.92, 24, "suave"), (1.12, 0)]); c.cyaw += g; c.pyaw += .35 * g; c.cpit += 1.5 * treme(c.t, 16, .5, .98); return c
def trabalho_fogo(e, j):
    """Fole: dois sopros curtos e um comprido na brasa."""
    c = _golpe(e, j, "fogo", [(.16, dict(ppit=-7, cpit=-9, est=1.025)), (.24, dict(ppit=7, cpit=9, cz=.16, bico=24, est=.985), "tiro"), (.44, dict(ppit=-11, cpit=-17, cz=-.08, bico=0, est=1.045, abre=14)), (.56, dict(y=-.08, pit=8, ppit=11, cpit=7, cz=.3, bico=34, est=.97, abre=26, frente=-20, cauda=10), "tiro"), (.94, dict(bico=30, cz=.33), "lin"), (1.08, dict(y=0, pit=0, ppit=0, cpit=0, cz=0, bico=0, est=1, abre=0, frente=0, cauda=0))], CALMO, firme=.5)
    c.cpit += 1.6 * treme(c.t, 17, .56, .96); return c
def trabalho_energia(e, j):
    """Dínamo: esfrega as asas no corpo cada vez mais depressa e solta a carga de peito aberto."""
    c = _golpe(e, j, "energia", [(.16, dict(y=-.12, pit=6, ppit=6, cpit=12, abre=12, frente=16, est=.965)), (.52, dict(y=-.17, est=.945, cpit=15, olhos=.7)), (.62, dict(y=.05, pit=-9, ppit=-12, cpit=-14, abre=56, frente=-12, lequea=12, est=1.05, bico=24, olhos=0, cauda=16, leque=12, cristaa=14), "volta"), (.88, dict(abre=52, bico=18), "lin"), (1.06, dict(y=0, pit=0, ppit=0, cpit=0, abre=0, frente=0, lequea=0, est=1, bico=0, cauda=0, leque=0, cristaa=0))], CALMO, firme=.5)
    m = treme(c.t, 13, .14, .56); m2 = treme(c.t, 20, .62, .92)
    for k, s in (("d", 1), ("e", -1)): c.a[k]["frente"] += 11 * m * s; c.a[k]["abre"] += 3 * m2 * s
    c.crol += 1.6 * m2; c.x += .012 * m2; return c
def trabalho_cuidado(e, j):
    """Carinho: chega perto, tomba a cabeça e dá dois afagos com a ponta da asa."""
    s = sorte(e, "lado").choice(("d", "e")); z = 1 if s == "d" else -1; r = min(120, e.aponta(s)) * .8
    c = _golpe(e, j, "cuidado", [(.34, {"y": -.1, "pit": 10, "ppit": 6, "cpit": 10, "crol": 13 * z, "yaw": -9 * z, "olhos": .4, s + "_abre": 24, s + "_frente": r}), (.88, {"y": -.09, "crol": 15 * z}), (1.08, {"y": 0, "pit": 0, "ppit": 0, "cpit": 0, "crol": 0, "yaw": 0, "olhos": 0, s + "_abre": 0, s + "_frente": 0})], CALMO, firme=.9)
    m = treme(c.t, 3.6, .36, .92, some=.2); c.a[s]["abre"] += 9 * m; c.a[s]["frente"] += 6 * m; c.rol += 1.6 * m; return c

# ------------------------------------------------------------------ o arrasta-pé
def dancar(e, j, par=False):
    """12 batidas de meio segundo, iguais para todos: dois passos para lá, dois para cá, uma volta inteira na ponta do pé e um pulo de asas
    abertas. O par faz o espelho e troca as duas últimas partes. O quadril puxa, o peito responde, a cabeça marca o contratempo."""
    c = e.cena("dancar_par" if par else "dancar", 6.0, laco=True); t = c.t; b = t * 2; s = -1 if par else 1; volta, asa = (10, 8) if par else (8, 10); h = e.H / e.L
    S = min(.75, .16 * h) if h < 5 else .115 * h; lv = 1.1 - .55 * j.peso; Q = 1 if e.L > .28 * e.H else 1.5
    su = lambda u: np.clip(u, 0, 1) ** 2 * (3 - 2 * np.clip(u, 0, 1))
    anda = S * (su((b - .1) / 1) + su((b - 2.1) / 1) - su((b - 4.1) / 1) - su((b - 6.1) / 1))
    passo = lambda a=0.0: su(((b - a) % 12) / .4) * (1 - su(((b - a) % 12 - 7.7) / .5))                # marca o passo nas oito primeiras batidas; entra e sai sem tranco
    k = lambda a=0.0: passo(a) * (.5 + .5 * np.cos(TAU * (((b - a) % 1) - .62)))     # 1 = pisada (0,62 da batida)
    pisa, pis2, pis3 = k(), k(.12), k(.3)
    # o peso: em que pé está em cada batida
    peso = np.interp((b - .0) % 12, [0, .35, 1.35, 2.35, 3.4, 4.35, 5.35, 6.35, 7.4, 8, 12], [0, -1, 1, -1, 1, 1, -1, 1, -.8, 0, 0]); w = np.convolve(np.concatenate([peso[-13:-1], peso, peso[1:13]]), np.hanning(25) / np.hanning(25).sum(), "valid"); w[-1] = w[0]
    at = lambda v, q: np.interp((t - q) % 6, t, v)
    c.x += s * anda + s * .2 * S * w
    c.y += (-.05 - .16 * pisa * lv + .05 * (1 - pisa)) * passo() - .06; c.est *= 1 - .03 * pisa
    c.rol += -s * 7.5 * w; c.yaw += s * 10 * at(w, .06); c.pyaw += -s * 7 * at(w, .1); c.prol += s * 4 * at(w, .08); c.ppit += 4 * pis2 - 2
    c.cpit += 9 * pis2 - 5; c.crol += s * 9 * at(w, .16); c.cyaw += -s * 7 * at(w, .12); c.cz += .1 * pis2
    c.cauday += s * 22 * at(w, .18); c.cauda += 8 * pis3 + 3; c.leque += 6 * pis3; c.cristaa += 6 * pis3
    for q, z in (("d", 1), ("e", -1)):
        lado = z * s; c.a[q]["abre"] += 12 + 11 * pis2 + 11 * np.maximum(0, lado * at(w, .1)); c.a[q]["frente"] += 9 * lado * at(w, .1); c.a[q]["leque"] += 5 * pis3
        guia = lado > 0; onde = np.zeros(c.n); alto = np.zeros(c.n)
        for ini, r in (((0, 1), (2, 1), (5, -1), (7, -1)) if guia else ((1, 1), (3, 1), (4, -1), (6, -1))):
            u = (b - ini - .06) / .58; onde += r * S * su(u); alto = np.maximum(alto, np.where((u > 0) & (u < 1), np.sin(np.pi * np.clip(u, 0, 1)) ** .8, 0))
        c.p[q]["x"] += lado * onde; c.p[q]["y"] += .3 * Q * lv * alto; c.p[q]["pit"] += 16 * alto
    # a volta: torce contra, gira na ponta do pé de asa aberta, assenta
    u = (b - volta) / 2; m = (u >= 0) & (u <= 1); arco = np.where(m, np.sin(np.pi * np.clip(u, 0, 1)) ** .7, 0)
    c.yaw += -s * (K(u, [(0, 0), (.13, -22), (.86, 372, "io"), (1, 360)]) if True else 0) * np.where(u >= 0, 1, 0); c.gira_pes[:] = np.where((u > .02) & (u < .98), 1, 0)
    c.y += K(u, [(0, 0), (.13, -.14), (.35, .09), (.75, .08), (.9, -.16), (1, 0)]); c.est *= 1 + K(u, [(0, 0), (.13, -.03), (.4, .04), (.75, .03), (.9, -.04), (1, 0)]); c.ppit += -6 * arco; c.cpit += -5 * arco
    for q, z in (("d", 1), ("e", -1)):
        guia = z * s > 0; c.a[q]["abre"] += 48 * arco; c.a[q]["leque"] += 12 * arco; c.p[q]["y"] += (.42 * Q if guia else .05) * arco; c.p[q]["pit"] += (30 if guia else 20) * arco; c.p[q]["z"] += (-.12 if guia else 0) * arco
    c.cauda += 10 * arco; c.leque += 10 * arco
    # o pulo de asas abertas
    v = (b - asa) / 2; salto = np.clip((v - .24) / .32, 0, 1); ar = 4 * salto * (1 - salto)
    P = [(0, {}), (.2, dict(y=-.24, pit=8, abre=-4, cpit=6, est=.94, cauda=-6)), (.4, dict(y=0, pit=-8, ppit=-8, cpit=-14, abre=70, lequea=14, est=1.055, bico=28, cauda=16, leque=14)), (.57, dict(y=-.2, pit=8, ppit=4, cpit=6, abre=26, lequea=0, est=.93, bico=6, cauda=6, leque=4)), (.74, dict(y=.02, pit=-2, ppit=-2, cpit=-5, abre=40, est=1.02, bico=16)), (.98, dict(y=0, pit=0, ppit=0, cpit=0, abre=0, est=1, bico=0, cauda=0, leque=0))]
    poses(c, [(asa / 2 + q * 1.0, d) for q, d in P], passo=0); c.y += .1 * h * lv * ar
    for q in "de": c.solto[q] = np.maximum(c.solto[q], np.clip(ar * 6, 0, 1)); c.p[q]["y"] += .2 * ar; c.p[q]["pit"] += 18 * ar; c.a[q]["abre"] += 16 * treme(v, 6, .3, .62)
    c.firme[:] = np.where(m, 0, .45); c.firme = np.convolve(np.concatenate([c.firme[-13:-1], c.firme, c.firme[1:13]]), np.ones(25) / 25, "valid"); c.firme[m] = np.minimum(c.firme[m], .02); c.firme_y[:] = .1; c.copiar("dancar_par" if par else "dancar", e.efeitos)
    return c
def dancar_par(e, j): return dancar(e, j, True)
TRABALHOS = ["obra", "lenha", "mina", "plantio", "rega", "fogo", "energia", "carga", "pesca", "cuidado"]
