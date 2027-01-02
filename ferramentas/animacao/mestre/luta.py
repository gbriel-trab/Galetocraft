"""A luta. Todo gesto sai da guarda e volta para ela, com quatro tempos que dão para ler de longe:
  preparo (carrega para o lado contrário e segura) -> bote (estoura) -> batida (a pose mais forte, segurada) -> volta (assenta).
O jogo leva o galeto até o alvo entre IDA e BATE e o traz de volta logo depois; os pés acompanham com um pulo.
"""
import numpy as np
from curvas import K, onda, pulso, treme, mole
from poses import poses, mais, vezes, espelha, _abre
from viver import sorte, bate_asas, TAU, paira, pisada
import mar

BATE = 1.10        # segundos: a hora em que o golpe de perto acerta (22 ticks, igual ao servidor)
IDA = .72          # sai do lugar
SOLTA = .80        # o golpe de longe sai do corpo
APOIO = .82        # o efeito dos golpes de ajuda
D_GOLPE = 1.9; D_APOIO = 1.7

# ------------------------------------------------------------------ a guarda
def guarda(e, j):
    """A pose de briga: baixa, um pé na frente, asas prontas, cara fechada."""
    q = 1 if e.L > .28 * e.H else 1.5
    g = dict(y=-.12, pit=9, ppit=4, cpit=1, abre=11, frente=4, cauda=7, leque=4, d_pz=-.17 * q, e_pz=.19 * q, px=.05, olhos=0, cristaa=4)
    g = _abre(g); g.update(_abre(j.guarda)); g["olhos"] = 0
    if e.quatro: g.update(d_pz=-.1, e_pz=.1, d_abre=0, e_abre=0, d_frente=0, e_frente=0)
    if e.id == "libeloco": g = {k: v for k, v in g.items() if k[2:] not in ("px", "pz")}; g["y"] = 0
    return mais(j.pose, g)

def briga(e, j):
    """Laço da guarda: quica como boxeador, mede o rival com a cabeça parada e as asas nervosas."""
    n = 2 if j.t_pulo < 1 else 1; D = j.t_pulo * 2 * n if n == 2 else j.t_pulo * 2; c = e.cena("briga", D, laco=True); t = c.t; G = guarda(e, j)
    if e.id == "libeloco":
        paira(c, e, j); poses(c, [(0, G)], passo=0); return c
    if j.anda in mar.ESTILOS: poses(c, [(0, G)], passo=0); return mar.nadar(c, e, j, "briga")
    v = int(round(D / j.t_pulo)); f = v * t / D; u = f % 1.0; u[-1] = u[0]; h = e.H / e.L
    poses(c, [(0, G)], passo=0)
    alto = .035 * j.pulo * h if j.pulo >= .8 else 0
    ar = np.clip(np.sin(np.pi * np.clip((u - .3) / .5, 0, 1)), 0, 1)
    agacha = np.cos(TAU * (u - .12)); c.y += alto * ar - .045 * min(1, j.pulo + .25) * agacha; c.est *= 1 - .012 * (1 + j.peso) * agacha * min(1, j.pulo + .3)
    if alto:                                                    # no quique os pés saem do chão um pouco depois do corpo e trocam o peso
        for k, s in (("d", 1), ("e", -1)): c.p[k]["y"] += alto * .92 * ar; c.p[k]["pit"] += 10 * pulso(u, .32, .16)
    meio = TAU * t / D
    c.x += .05 * np.sin(meio) * (1 + .5 * j.ginga); c.rol += 1.6 * j.ginga * np.sin(meio); c.yaw += 4 * np.sin(meio - .5); c.pit += 1.6 * np.sin(TAU * f - .8)
    c.cpit += 2.5 * np.sin(TAU * f - 1.2); c.crol += 3 * np.sin(meio - .9) * (1 - j.nobre); c.cz += .05 * np.sin(meio + .6)
    for k, s in (("d", 1), ("e", -1)):
        c.a[k]["abre"] += 4.5 * np.sin(TAU * f - 1.1) + 2.5 * np.sin(meio + s); c.a[k]["leque"] += 3 * np.sin(TAU * f - 1.7); c.a[k]["frente"] += 3 * np.sin(TAU * f - .6 + .5 * s)
    c.cauda += 4 * np.sin(TAU * f - 1.5); c.cauday += 8 * np.sin(meio - 1.1); c.ppit += 1.8 * np.sin(TAU * f - .4)
    c.firme[:] = .92; c.firme_y[:] = .75; c.copiar("briga" if "briga" in e.base else "idle", e.efeitos)
    return c

# ------------------------------------------------------------------ ajudantes dos golpes
class _G:
    """Uma cena de golpe: soma as poses por cima da guarda, fecha na guarda e cuida dos pulos."""
    def __init__(self, e, j, nome, dur):
        self.e, self.j, self.G = e, j, guarda(e, j); self.c = c = e.cena(nome, dur); self.h = e.H / e.L; self.t = c.t; self.dur = dur
        self.s = sorte(e, "lado").choice((1, -1)) if j.guarda.get("yaw", 0) == 0 else (1 if j.guarda["yaw"] < 0 else -1)      # o lado forte: o que a guarda guarda atrás
        self.f = 1 - .22 * j.peso; self.q = 1 if e.L > .28 * e.H else 1.6
        self.leve = float(np.clip(1.35 - 1.15 * e.cab_h / e.H, .55, 1))      # cabeçudo dobra menos: a cara tem de aparecer
        c.firme[:] = .55; c.firme_y[:] = 0; self.a = {k: e.aponta(k) for k in "de"}; self.r = self.a["d" if self.s > 0 else "e"] - self.G.get("d_frente" if self.s > 0 else "e_frente", 0)      # quanto falta para a asa forte apontar o rival
    def poses(self, lista, **k):
        """Poses escritas para o lado direito forte; quem é canhoto recebe o espelho."""
        L = []; usados = {}
        for p in lista:
            d = _abre(p[1]); d = espelha(d) if self.s < 0 else d
            if self.e.quatro: d = {a: v * (.35 if a[2:] == "abre" else 1) for a, v in d.items()}
            usados.update(d); L.append((p[0], d) + tuple(p[2:]))
        zera = {a: (1.0 if a == "est" else 0.0) for a in usados}; G = self.G
        def soma(d): return {a: (v * 1.0 if a == "est" else v + G.get(a, 0)) for a, v in d.items()}
        ini = {a: G.get(a, 1.0 if a == "est" else 0.0) for a in set(G) | set(zera)}
        poses(self.c, [(0, ini)] + [(p[0], soma(p[1])) + tuple(p[2:]) for p in L] + [(self.dur, ini)], passo=k.pop("passo", .1), **k)
        return self
    def pulo(self, de, ate, alto, encolhe=.0, pico=.5):
        """Sai do chão entre de e ate: arco do corpo (em alturas do bicho), pés que vão junto e se encolhem."""
        c, t = self.c, self.t; u = np.clip((t - de) / (ate - de), 0, 1); m = np.where(u < pico, u / pico, (1 - u) / (1 - pico)); arco = 1 - (1 - m) ** 2
        c.y += alto * self.h * self.f * arco; w = np.clip((t - de) / .05, 0, 1) * np.clip((ate - t) / .05, 0, 1)
        for k in "de": c.solto[k] = np.maximum(c.solto[k], w); c.p[k]["y"] += encolhe * self.q * arco; c.p[k]["pit"] += 26 * pulso(t, de + .06, .1) - 16 * pulso(t, ate - .05, .09)
        return self
    def assenta(self, quando, forca=1.0):
        """O peso da chegada: afunda e volta."""
        c = self.c; u = np.maximum(0, self.t - quando); m = np.exp(-u * 10) * np.sin(np.minimum(u * 21, np.pi * 2)) * forca * (.6 + .8 * self.j.peso)
        c.y -= .13 * m; c.est *= 1 - .045 * m; c.ppit += 5 * m; return self
    def treme(self, de, ate, amp=1.0, f=17):
        c = self.c; m = treme(self.t, f, de, ate, amp, some=.15); c.x += .018 * m; c.crol += 1.3 * m; c.rol += .5 * m
        for k, s in (("d", 1), ("e", -1)): c.a[k]["abre"] += 1.8 * m * s
        return self
    def ida_e_volta(self, alto=.13, volta=.1, encolhe=.25):
        """O pulo que acompanha o avanço e o pulinho de costas que traz para o lugar."""
        self.pulo(IDA, BATE - .02, alto, encolhe, pico=.55); self.pulo(1.27, 1.62, volta, encolhe * .7); self.assenta(1.62, .8); return self

VOLTA = 1.24        # daqui em diante ele já está voltando

# ------------------------------------------------------------------ golpes de perto (o corpo vai até o rival)
def golpe_bico(e, j):
    """Bicada: arma o pescoço como mola, estica o corpo inteiro numa linha e crava; a cabeça ricocheteia."""
    g = _G(e, j, "golpe_bico", D_GOLPE); c = g.c
    g.poses([(.3, dict(y=-.12, pit=-7, ppit=-10, cpit=-16, cz=-.3, cy=.1, abre=8, frente=-10, cauda=-8, est=.98)), (IDA, dict(y=-.2, pit=-12, ppit=-14, cpit=-24, cz=-.42, cy=.14, abre=12, frente=-16, cauda=-12, est=.965, bico=0, cristaa=8)),
        (.96, dict(y=-.02, pit=14 * g.leve, ppit=6, cpit=-14, cz=.05, cy=0, abre=26, frente=-26, cauda=4, est=1.03, bico=26), "io"), (BATE, dict(y=-.06, pit=27 * g.leve, ppit=17 * g.leve, cpit=-14, cz=.42, cy=-.04, abre=34, frente=-34, cauda=16, est=1.05, bico=4), "tiro"),
        (1.2, dict(cz=.36, bico=0)), (1.34, dict(y=.02, pit=4, ppit=-4, cpit=-13, cz=-.08, abre=20, frente=-8, est=1), "sai"), (1.62, dict(y=-.04, pit=0, ppit=0, cpit=2, cz=0, abre=4, frente=0))])
    g.ida_e_volta(.09, .09); c.firme[:] = K(g.t, [(0, .6), (IDA, .3), (.9, 0), (1.25, 0), (1.6, .6)]); return c

def golpe_espora(e, j):
    """A voadora do galo: agacha, sobe batendo as asas, joga o corpo para trás e as duas esporas para a frente, uma depois da outra."""
    g = _G(e, j, "golpe_espora", D_GOLPE); c = g.c
    if j.anda in mar.RABO: return mar.rabada_de_cima(g, j)
    q = g.q; p = -34 if q == 1 else -56
    g.poses([(.3, dict(y=-.24, pit=9, ppit=5, cpit=2, abre=16, frente=-6, cauda=-6, est=.97)), (IDA - .04, dict(y=-.4, pit=16, ppit=8, cpit=-4, abre=50, frente=-14, lequea=8, cauda=-10, est=.94, cristaa=9, d_pz=.1, e_pz=-.1)),
        (.9, dict(y=0, pit=-10, ppit=-4, cpit=8, abre=6, lequea=-10, frente=14, cauda=14, est=1.05, d_pz=.25, e_pz=.2, d_py=.34, e_py=.4), "sai"),
        (BATE, dict(pit=p, ppit=-8, cpit=16, abre=66, lequea=12, frente=-10, cauda=28, leque=12, est=1.03, bico=20, d_pz=.95 * q, d_py=.5, d_ppe=-52, e_pz=.4 * q, e_py=.2, e_ppe=-20), "tiro"),
        (1.18, dict(pit=p - 3, abre=34, e_pz=.95 * q, e_py=.46, e_ppe=-52, d_pz=.5 * q, d_py=.26, d_ppe=-20), "sai"),
        (1.38, dict(pit=6, ppit=2, cpit=0, abre=46, cauda=8, leque=2, bico=0, est=1, d_pz=0, e_pz=0, d_py=.2, e_py=.2, d_ppe=10, e_ppe=10)), (1.62, dict(y=-.12, pit=6, abre=10, d_py=0, e_py=0, d_ppe=0, e_ppe=0, cauda=2))], passo=0)
    g.pulo(IDA, 1.58, .3 if q == 1 else .24, 0, pico=.42).assenta(1.58, 1.1); c.firme[:] = .75; return c

def golpe_asa(e, j):
    """Asada: torce o corpo com a asa lá atrás e descarrega girando do pé até a ponta das penas."""
    g = _G(e, j, "golpe_asa", D_GOLPE); c = g.c
    g.poses([(.3, dict(y=-.1, yaw=24, pyaw=9, cyaw=0, pit=3, d_abre=40, d_frente=-34, d_lequea=6, e_abre=4, e_frente=22, cauda=-2, x=.04)), (IDA, dict(y=-.17, yaw=40, pyaw=17, pit=5, rol=5, d_abre=66, d_frente=-58, d_lequea=12, d_dobra=-8, e_abre=6, e_frente=34, est=.97, cauday=-10)),
        (.98, dict(yaw=16, pyaw=2, rol=0, d_abre=74, d_frente=-34, d_lequea=-8, est=1.03), "io"), (BATE, dict(y=-.08, yaw=-30, pyaw=-15, pit=11, rol=-8, crol=-6, d_abre=62, d_frente=52, d_lequea=14, d_dobra=10, e_abre=34, e_frente=-26, est=1.02, cauday=14, bico=16), "tiro"),
        (1.22, dict(yaw=-42, pyaw=-19, d_frente=70, d_lequea=6, rol=-9), "sai"), (1.42, dict(yaw=-14, pyaw=-5, pit=2, rol=0, crol=0, d_abre=30, d_frente=22, e_abre=12, e_frente=0, bico=0, est=1)), (1.66, dict(yaw=0, pyaw=0, y=-.03, d_abre=3, d_frente=0, d_lequea=0, d_dobra=0, e_abre=0, cauday=0))])
    g.ida_e_volta(.09, .08); c.firme[:] = .8; return c

def golpe_garra(e, j):
    """Patada: apoia num pé só, a garra sobe de trás, corta o ar de baixo para cima e pisa."""
    g = _G(e, j, "golpe_garra", D_GOLPE); c = g.c
    if j.anda in mar.RABO: return mar.rabada_de_baixo(g, j)
    q = g.q; p = -20 if q == 1 else -38
    g.poses([(.34, dict(y=-.08, x=-.12, pit=9, rol=-5, yaw=10, abre=20, d_pz=-.3 * q, d_py=.28, d_ppe=40, cauda=4)), (IDA, dict(y=-.14, x=-.14, pit=15, rol=-7, yaw=17, abre=30, frente=-8, d_pz=-.5 * q, d_py=.46, d_ppe=62, est=.97, cauda=0)),
        (.96, dict(pit=2, yaw=2, d_pz=.1 * q, d_py=.3, d_ppe=10, est=1.02)), (BATE, dict(y=.02, pit=p, ppit=4, rol=-9, yaw=-14, cpit=12, x=-.1, abre=48, frente=6, lequea=9, d_pz=.95 * q, d_py=.72, d_ppe=-46, est=1.05, cauda=20, bico=14), "tiro"),
        (1.2, dict(pit=p - 4, d_py=.9, yaw=-20), "sai"), (1.4, dict(y=-.06, pit=9, ppit=0, rol=0, yaw=0, x=0, cpit=0, abre=16, frente=0, d_pz=.2, d_py=.1, d_ppe=0, est=.98, cauda=0, bico=0)), (1.62, dict(d_pz=0, d_py=0, pit=2, abre=2, est=1, y=-.02, lequea=0))], passo=0)
    g.ida_e_volta(.06, .07, .08); c.firme[:] = .75; return c

def golpe_corpo(e, j):
    """Investida: risca o chão, baixa a cabeça e vira projétil; bate, achata e é jogado para trás."""
    g = _G(e, j, "golpe_corpo", D_GOLPE); c = g.c; z = .12 * g.h
    g.poses([(.2, dict(y=-.12, pit=10, cpit=6, z=-.05, abre=2, frente=-10, d_pz=.1, d_py=.12)), (.34, dict(y=-.16, pit=14, cpit=12, d_pz=-.42, d_py=.0, d_ppe=30), "sai"), (.46, dict(d_pz=.1, d_py=.12, d_ppe=-10)), (.6, dict(d_pz=-.42, d_py=0, d_ppe=30), "sai"),
        (IDA, dict(y=-.3, pit=22, ppit=8, cpit=26, cz=-.12, z=-z, abre=6, frente=-24, est=.93, cauda=12, d_pz=-.3, olhos=.35, d_ppe=30)), (.92, dict(y=0, pit=30, ppit=8, cpit=30, z=0, frente=-34, abre=14, est=1.09, cauda=4, d_ppe=40, e_ppe=40, d_pz=-.4, e_pz=-.4), "sai"),
        (BATE, dict(y=0, pit=34, ppit=10, cpit=36, z=z * .9, est=1.05, frente=-30), "lin"), (1.14, dict(est=.88, z=z * 1.2, abre=24, frente=10), "tiro"), (1.3, dict(pit=-10, ppit=-6, cpit=-8, z=.0, cz=0, est=1.03, abre=30, frente=6, cauda=-6, d_pz=0, e_pz=0, d_ppe=0, e_ppe=0, olhos=.5), "sai"),
        (1.62, dict(y=-.1, pit=4, ppit=0, cpit=0, abre=6, frente=0, est=.98, cauda=0, olhos=0)), (1.74, dict(y=0, pit=0, est=1, abre=0))], passo=.0)
    g.ida_e_volta(.07, .12, .15); c.firme[:] = .2; return c

def golpe_cauda(e, j):
    """Rabada: torce para um lado, gira o corpo todo e a cauda chega como chicote."""
    g = _G(e, j, "golpe_cauda", D_GOLPE); c = g.c; t = g.t; s = g.s
    g.poses([(.34, dict(y=-.14, pit=8, abre=14, cauday=12, cpit=0)), (IDA, dict(y=-.24, pit=12, abre=20, est=.96, cauday=22, cauda=4)), (BATE, dict(y=0, pit=22, ppit=8, abre=44, lequea=8, est=1.03, cauday=-34, cauda=-20, leque=12, bico=12), "tiro"),
        (1.24, dict(pit=18, cauday=-42, abre=40)), (1.5, dict(y=-.12, pit=4, ppit=0, abre=16, cauday=10, cauda=0, leque=0, bico=0, est=.98)), (1.72, dict(y=0, pit=0, abre=0, cauday=0, lequea=0, est=1))])
    giro = K(t, [(0, 0), (.34, 20), (IDA, 34, "io"), (BATE, -180, "entra"), (1.2, -205, "sai"), (1.56, -360, "io")]) * s
    c.yaw += giro; c.gira_pes[:] = np.where((t > IDA) & (t < 1.58), 1, 0); c.rol += -9 * s * pulso(t, BATE, .3)
    olha = K(t, [(0, 0), (IDA, -30), (.92, 0)]) * s; c.cyaw += olha; c.pyaw += .25 * olha
    g.pulo(IDA, BATE, .1, .15).pulo(1.22, 1.56, .11, .15).assenta(1.56); c.firme[:] = 0; return c

def golpe_pisao(e, j):
    """Pisão: agacha tremendo, sobe com os joelhos no peito e cai com o peso inteiro."""
    g = _G(e, j, "golpe_pisao", D_GOLPE); c = g.c
    g.poses([(.3, dict(y=-.26, pit=8, ppit=4, abre=20, est=.95)), (.6, dict(y=-.4, pit=13, ppit=6, cpit=6, abre=30, frente=-10, est=.92, cauda=-8, olhos=.3)), (.82, dict(y=0, pit=-8, ppit=-8, cpit=-10, abre=78, lequea=10, est=1.08, cauda=16, d_py=.3, e_py=.3, olhos=0, bico=18), "sai"),
        (1.0, dict(pit=2, cpit=8, abre=88, est=1.05, d_py=.42, e_py=.42, d_ppe=-14, e_ppe=-14)), (BATE, dict(y=-.34, pit=20, ppit=10, cpit=8, abre=20, lequea=-12, est=.86, cauda=26, px=.14, d_py=0, e_py=0, d_ppe=0, e_ppe=0, bico=4), "entra"),
        (1.2, dict(y=-.38, est=.9, abre=30, cauda=18)), (1.44, dict(y=.03, pit=-2, ppit=-2, cpit=-3, est=1.03, abre=14, cauda=2, bico=0)), (1.7, dict(y=0, pit=0, ppit=0, cpit=0, est=1, abre=0, px=0, cauda=0))], passo=0)
    g.treme(.36, .62, 1.0).pulo(.62, BATE, .42, .1, pico=.5); g.treme(BATE, 1.3, 1.6, 20); c.firme[:] = .6; return c

def golpe_marreta(e, j):
    """Pancada de cima: ergue as duas asas acima da cabeça, arqueia para trás e desaba o corpo no chão da frente."""
    g = _G(e, j, "golpe_marreta", D_GOLPE); c = g.c; b = 1 if not e.braco["d"] else .9
    g.poses([(.34, dict(y=-.16, pit=8, abre=30, frente=20, cpit=4, est=.97)), (.62, dict(y=.05, pit=-14, ppit=-10, cpit=-12, abre=98 * b, frente=16, lequea=8, est=1.05, cauda=-10, ppe=14), "sai"), (.9, dict(y=.05, pit=-24, ppit=-14, cpit=-18, abre=112 * b, frente=6, lequea=12, est=1.07, cauda=-14, ppe=18, bico=16)),
        (BATE, dict(y=-.34, pit=36, ppit=18, cpit=16, abre=40, frente=74, lequea=-8, est=.93, cauda=30, leque=8, ppe=0, bico=4), "entra"), (1.16, dict(y=-.38, frente=80, est=.9), "tiro"), (1.3, dict(y=-.32, pit=32, est=.97)), (1.56, dict(y=-.02, pit=2, ppit=0, cpit=-2, abre=18, frente=14, est=1.02, cauda=4, bico=0)), (1.76, dict(y=0, abre=0, frente=0, est=1, cauda=0, leque=0))])
    g.treme(.66, .92, .9).ida_e_volta(.07, .06, .1); g.treme(BATE, 1.32, 1.5, 20); c.firme[:] = .35; return c

def golpe_estocada(e, j):
    """Estocada: recolhe a asa como espada e se atira num passo enorme, tudo numa reta só."""
    g = _G(e, j, "golpe_estocada", D_GOLPE); c = g.c; q = min(1.3, g.q)
    g.poses([(.32, dict(y=-.12, yaw=26, pyaw=8, pit=-3, d_abre=26, d_frente=-34, d_dobra=30, e_abre=10, e_frente=40, x=.02)), (IDA, dict(y=-.2, yaw=38, pyaw=12, pit=-7, z=-.08, d_abre=34, d_frente=-56, d_dobra=46, e_abre=14, e_frente=60, est=.97)),
        (BATE, dict(y=-.3, yaw=-20, pyaw=-12, pit=22, ppit=8, cpit=2, z=.1 * g.h, d_abre=20, d_frente=g.r + 22, d_dobra=0, d_lequea=-6, e_abre=40, e_frente=-50, est=1.04, d_pz=.95 * q, e_pz=-.95 * q, e_ppe=34, cauda=12, bico=12), "tiro"),
        (1.24, dict(z=.12 * g.h, d_frente=g.r + 28), "sai"), (1.48, dict(y=-.04, yaw=0, pyaw=0, pit=0, ppit=0, z=0, d_abre=14, d_frente=16, e_abre=8, e_frente=0, est=1, d_pz=0, e_pz=0, e_ppe=0, bico=0, cauda=0)), (1.7, dict(y=0, d_abre=0, d_frente=0, e_abre=0, d_lequea=0))], passo=0)
    g.ida_e_volta(.05, .07, .05); c.firme[:] = .85; return c

def golpe_giro(e, j):
    """Pião: torce, salta de asas abertas e dá duas voltas com tudo girando junto."""
    g = _G(e, j, "golpe_giro", D_GOLPE); c = g.c; t = g.t
    g.poses([(.32, dict(y=-.18, pit=7, abre=10, frente=14)), (IDA, dict(y=-.34, pit=10, abre=16, frente=26, est=.94)), (.92, dict(y=0, pit=4, ppit=-4, abre=74, frente=0, lequea=14, est=1.07, cauda=14, leque=14, bico=16), "sai"), (1.3, dict(abre=80, pit=6)), (1.56, dict(y=-.16, pit=8, abre=26, frente=0, est=.95, cauda=2, leque=0, bico=0)), (1.76, dict(y=0, pit=0, ppit=0, abre=0, est=1, lequea=0, cauda=0))], passo=0)
    c.yaw += g.s * K(t, [(0, 0), (IDA, 44), (1.5, -720, "io")]); c.gira_pes[:] = np.where((t > IDA) & (t < 1.52), 1, 0); g.pulo(IDA, 1.5, .24, .22, pico=.45).assenta(1.5); c.firme[:] = 0; return c

def golpe_queda(e, j):
    """Queda do falcão: some para o alto batendo as asas, para um instante no céu, fecha tudo e despenca."""
    g = _G(e, j, "golpe_queda", D_GOLPE); c = g.c; t = g.t
    g.poses([(.2, dict(y=-.36, pit=10, abre=60, est=.92, cauda=-8), "sai"), (.4, dict(y=0, pit=-22, ppit=-8, cpit=-14, abre=-4, lequea=-12, est=1.1, cauda=-6, ppe=40), "sai"), (.62, dict(pit=-10, ppit=-4, cpit=14, abre=84, lequea=14, est=1.02, cauda=18, leque=12, ppe=20)), (.8, dict(pit=14, cpit=24, abre=92, bico=14)),
        (.94, dict(pit=48, ppit=8, cpit=8, abre=20, frente=-46, lequea=-6, est=1.1, cauda=-8, leque=0, ppe=30), "sai"), (BATE, dict(y=-.3, pit=20, ppit=12, cpit=10, abre=54, frente=-10, est=.87, cauda=28, ppe=0, px=.12, bico=4), "entra"), (1.22, dict(y=-.36, est=.92, abre=60, lequea=8)), (1.5, dict(y=.02, pit=-3, ppit=0, cpit=-3, abre=18, frente=0, lequea=0, est=1.02, cauda=2, bico=0)), (1.74, dict(y=0, pit=0, cpit=0, abre=0, est=1, cauda=0, px=0))], passo=0)
    alto = K(t, [(0, 0), (.2, 0), (.58, 1, "sai"), (.86, 1.04), (BATE, 0, "entra")]); c.y += .85 * g.h * (1 - .45 * j.peso) * alto; b = treme(t, 5.5, .42, .86, 1, some=.2)
    for k in "de": c.a[k]["abre"] += 34 * b; c.a[k]["leque"] += 12 * mole(t, b, .03); c.solto[k] = np.maximum(c.solto[k], np.clip((t - .2) / .05, 0, 1) * np.clip((BATE - t) / .04, 0, 1)); c.p[k]["y"] += .2 * alto
    g.treme(BATE, 1.3, 1.6, 20); c.firme[:] = .35; return c

def golpe_pinca(e, j):
    """Pinça: abre os dois braços ao máximo e fecha com estalo, puxando o rival para o peito."""
    g = _G(e, j, "golpe_pinca", D_GOLPE); c = g.c
    g.poses([(.34, dict(y=-.12, pit=-3, abre=46, frente=-18)), (IDA, dict(y=-.18, pit=-9, ppit=-7, cpit=-6, abre=74, frente=-36, lequea=10, est=.98, cauda=-6)), (.98, dict(pit=6, abre=80, frente=-10, est=1.03)), (BATE, dict(y=-.12, pit=24, ppit=9, cpit=14, abre=26, frente=g.r * .85, lequea=-10, est=1.0, cauda=14, bico=20), "tiro"),
        (1.18, dict(abre=8, frente=g.r + 14, bico=0), "tiro"), (1.36, dict(pit=8, ppit=-4, cpit=4, frente=g.r * .8)), (1.6, dict(y=-.02, pit=0, ppit=0, cpit=0, abre=10, frente=10, cauda=0)), (1.76, dict(y=0, abre=0, frente=0, lequea=0))])
    g.ida_e_volta(.08, .07); g.treme(1.12, 1.34, 1.1); c.firme[:] = .55; return c

# ------------------------------------------------------------------ golpes de longe (o corpo fica, a força sai)
def golpe_sopro(e, j):
    """Sopro: enche o papo até quase cair para trás e despeja, com o corpo inteiro empurrando."""
    g = _G(e, j, "golpe_sopro", D_GOLPE); c = g.c; t = g.t
    g.poses([(.24, dict(y=-.06, pit=5, ppit=6, cpit=10, est=.98)), (.64, dict(y=.03, pit=-13, ppit=-15, cpit=-26, cz=-.14, cy=.08, abre=20, frente=-14, est=1.055, cauda=-8, olhos=.6, bico=8)), (SOLTA, dict(y=-.12, pit=14, ppit=12, cpit=0, cz=.3, cy=-.02, abre=30, frente=-30, est=.97, cauda=14, olhos=0, bico=38), "tiro"),
        (1.36, dict(y=-.15, pit=17, ppit=14, cpit=-4, cz=.33, abre=33, bico=36), "lin"), (1.54, dict(y=-.05, pit=4, ppit=3, cpit=9, cz=0, cy=0, abre=6, frente=0, bico=4, est=.99, cauda=0)), (1.78, dict(y=0, pit=0, ppit=0, cpit=0, abre=0, bico=0, est=1))])
    m = treme(t, 18, SOLTA, 1.4, some=.2); c.cpit += 1.6 * m; c.ppit += 1.0 * m; c.cyaw += K(t, [(SOLTA, -5), (1.36, 5, "suave"), (1.6, 0)]) * np.clip((t - SOLTA) * 20, 0, 1); c.firme[:] = K(t, [(0, .25), (.64, .25), (SOLTA, .85), (1.5, .85)]); return c

def golpe_arremesso(e, j):
    """Arremesso: recolhe a força na asa, gira o quadril e solta; a asa fica apontando o alvo."""
    g = _G(e, j, "golpe_arremesso", D_GOLPE); c = g.c
    g.poses([(.28, dict(y=-.1, yaw=22, pyaw=9, pit=-2, d_abre=52, d_frente=-30, d_lequea=6, e_abre=8, e_frente=30, x=.05)), (.6, dict(y=-.14, yaw=36, pyaw=16, pit=-8, rol=5, d_abre=84, d_frente=-52, d_lequea=12, d_dobra=20, e_frente=44, est=.98)),
        (SOLTA, dict(y=-.08, yaw=-22, pyaw=-14, pit=14, rol=-5, cpit=2, d_abre=50, d_frente=g.r * .8, d_lequea=-6, d_dobra=0, e_abre=26, e_frente=-22, est=1.03, cauda=8, bico=16), "tiro"), (.92, dict(yaw=-32, pyaw=-18, d_frente=g.r + 6, d_abre=34), "sai"), (1.24, dict(yaw=-28, d_frente=g.r, bico=4)),
        (1.5, dict(y=-.02, yaw=0, pyaw=0, pit=0, rol=0, cpit=0, d_abre=16, d_frente=14, e_abre=2, e_frente=0, est=1, cauda=0, bico=0)), (1.74, dict(y=0, d_abre=0, d_frente=0, d_lequea=0, e_abre=0))])
    c.firme[:] = .85; return c

def golpe_rajada(e, j):
    """Rajada: três batidas de asa para a frente, cada uma mais forte, o corpo recuando com o tranco."""
    g = _G(e, j, "golpe_rajada", D_GOLPE); c = g.c; t = g.t
    g.poses([(.3, dict(y=-.1, pit=-4, abre=40, frente=-24)), (.62, dict(y=.0, pit=-14, ppit=-10, cpit=2, abre=86, frente=-44, lequea=14, est=1.03, cauda=-6)), (SOLTA, dict(y=-.12, pit=12, ppit=8, abre=50, frente=58, lequea=-10, est=.98, cauda=14, bico=20), "tiro"), (.92, dict(pit=-6, abre=80, frente=-30, lequea=12)), (1.03, dict(pit=12, abre=48, frente=62, lequea=-10), "tiro"),
        (1.15, dict(pit=-8, abre=84, frente=-36, lequea=14)), (1.27, dict(y=-.16, pit=17, ppit=11, abre=44, frente=72, lequea=-12, bico=26), "tiro"), (1.42, dict(pit=14)), (1.62, dict(y=-.02, pit=0, ppit=0, abre=12, frente=6, bico=0, est=1, cauda=2)), (1.8, dict(y=0, abre=0, frente=0, lequea=0, cauda=0))])
    c.z += -.05 * g.h * K(t, [(SOLTA, 0), (.9, .35, "sai"), (1.03, .3), (1.12, .7, "sai"), (1.27, .6), (1.36, 1, "sai"), (1.75, 0)]); c.firme[:] = .8; return c

def golpe_raio(e, j):
    """Descarga: fecha as asas em volta da força, treme com ela e abre o peito num estouro que empurra o próprio corpo."""
    g = _G(e, j, "golpe_raio", D_GOLPE); c = g.c; t = g.t
    g.poses([(.3, dict(y=-.18, pit=12, ppit=10, cpit=16, abre=16, frente=46, est=.95)), (.66, dict(y=-.28, pit=17, ppit=15, cpit=25, cz=-.1, abre=10, frente=66, est=.91, cauda=-10, olhos=.8)), (SOLTA, dict(y=.0, pit=-6, ppit=-13, cpit=3, cz=.12, abre=70, frente=-50, lequea=12, est=1.06, cauda=18, leque=10, olhos=0, bico=32), "tiro"),
        (1.32, dict(y=-.05, pit=-3, ppit=-11, cpit=2, abre=64, frente=-46, bico=30), "lin"), (1.52, dict(y=-.08, pit=6, ppit=2, cpit=5, cz=0, abre=12, frente=0, bico=4, est=.98, cauda=2, leque=0)), (1.76, dict(y=0, pit=0, ppit=0, cpit=0, abre=0, lequea=0, bico=0, est=1, cauda=0))])
    g.treme(.36, .74, 1.0, 19).treme(SOLTA, 1.38, 1.5, 22); c.z += -.07 * g.h * K(t, [(SOLTA, 0), (.95, 1, "sai"), (1.35, 1.1), (1.7, 0)]); c.firme[:] = .5; return c

def golpe_invoca(e, j):
    """Chamado: as asas sobem devagar puxando a força do céu, na ponta dos pés, e descem de uma vez apontando o alvo."""
    g = _G(e, j, "golpe_invoca", D_GOLPE); c = g.c
    g.poses([(.26, dict(y=-.12, pit=8, ppit=5, cpit=10, abre=14, frente=20)), (.62, dict(y=.08, pit=-9, ppit=-10, cpit=-30, cy=.08, abre=84, frente=8, lequea=10, est=1.04, ppe=20, cauda=10, leque=8, bico=14)), (.94, dict(y=.12, pit=-12, ppit=-12, cpit=-36, cy=.12, abre=100, lequea=14, est=1.06, ppe=26, cauda=14, leque=13, bico=26)),
        (BATE, dict(y=-.16, pit=20, ppit=12, cpit=8, cy=0, abre=52, frente=66, lequea=-8, est=.96, ppe=0, cauda=18, bico=10), "tiro"), (1.34, dict(y=-.18, pit=22, frente=70, bico=4)), (1.58, dict(y=-.02, pit=0, ppit=0, cpit=0, abre=12, frente=8, est=1.01, cauda=2, leque=0, bico=0)), (1.78, dict(y=0, abre=0, frente=0, lequea=0, est=1, cauda=0))])
    g.treme(.66, .98, .8, 15); c.firme[:] = .5; return c

def golpe_chao(e, j):
    """Do chão: sobe um pé e as asas, bate tudo na terra e segura, empurrando a força por baixo."""
    g = _G(e, j, "golpe_chao", D_GOLPE); c = g.c
    g.poses([(.28, dict(y=-.08, pit=-4, abre=44, frente=20, d_py=.2, d_pz=.1)), (.62, dict(y=.05, pit=-15, ppit=-8, cpit=-12, abre=86, frente=26, lequea=8, est=1.05, d_py=.62, d_pz=.3, d_ppe=-14, rol=-5, x=-.08, cauda=-8, bico=14)), (SOLTA, dict(y=-.36, pit=26, ppit=14, cpit=16, abre=54, frente=48, lequea=-12, est=.88, d_py=0, d_pz=.3, d_ppe=0, rol=0, x=0, cauda=26, bico=2), "entra"),
        (1.3, dict(y=-.4, pit=29, ppit=15, est=.92, abre=58, frente=52), "lin"), (1.54, dict(y=.0, pit=-2, ppit=-2, cpit=-4, abre=18, frente=8, est=1.03, cauda=2, d_pz=0)), (1.76, dict(y=0, pit=0, ppit=0, cpit=0, abre=0, frente=0, lequea=0, est=1, cauda=0, bico=0))], passo=0)
    g.treme(SOLTA, 1.36, 1.5, 20); c.firme[:] = .45; return c

def golpe_voz(e, j):
    """Grito: o canto virado arma. Enche, estica o pescoço para o rival e sustenta tremendo."""
    g = _G(e, j, "golpe_voz", D_GOLPE); c = g.c; t = g.t
    g.poses([(.24, dict(y=-.05, ppit=6, cpit=10, est=.98)), (.62, dict(y=.03, pit=-9, ppit=-13, cpit=-34, cy=.1, cz=-.1, abre=26, frente=-10, est=1.05, cauda=4)), (SOLTA, dict(y=-.04, pit=4, ppit=-4, cpit=-6, cz=.24, cy=.06, abre=48, frente=-24, lequea=10, est=1.02, cauda=20, leque=16, bico=42, cristaa=13), "tiro"), (1.42, dict(pit=5, ppit=-5, cpit=-10, cz=.26, cy=.09, abre=52, bico=40, est=1.025), "lin"),
        (1.6, dict(y=-.05, pit=4, ppit=4, cpit=8, cz=0, cy=0, abre=8, frente=0, bico=4, est=.985, cauda=2, leque=0, cristaa=0)), (1.8, dict(y=0, pit=0, ppit=0, cpit=0, abre=0, lequea=0, bico=0, est=1, cauda=0))])
    m = treme(t, 16, SOLTA, 1.46, some=.2); c.cpit += 2 * m; c.bico += 4 * m; c.crol += 1.5 * treme(t, 7, SOLTA, 1.46)
    for k in "de": c.a[k]["abre"] += 2.5 * m
    c.firme[:] = .4; return c

# ------------------------------------------------------------------ golpes de ajuda (o efeito acende em APOIO)
def apoio_guarda(e, j):
    """Fecha a guarda: finca os pés, cruza as asas na frente como escudo e afunda a cabeça atrás delas."""
    g = _G(e, j, "apoio_guarda", D_APOIO); c = g.c; r = max(40, min(g.r, 95))
    g.poses([(.3, dict(y=.02, pit=-6, ppit=-5, cpit=-4, abre=52, frente=-16, est=1.02)), (.52, dict(y=.05, pit=-8, abre=66, frente=-22, est=1.04, d_py=.25)), (.7, dict(y=-.24, pit=13, ppit=9, cpit=13, cy=-.1, abre=20, frente=r, lequea=10, est=.93, px=.1, d_py=0, cauda=12), "tiro"),
        (1.24, dict(y=-.26, pit=14, abre=18, frente=r + 3, cpit=10), "lin"), (1.5, dict(y=0, pit=0, ppit=0, cpit=0, cy=0, abre=6, frente=4, lequea=0, est=1.01, px=0, cauda=0))], passo=0)
    g.assenta(.7, 1).treme(.7, .95, .8, 20); c.firme[:] = .7; return c

def apoio_forca(e, j):
    """Junta força: encolhe tremendo e estoura para cima, peito aberto, de asas em arco."""
    g = _G(e, j, "apoio_forca", D_APOIO); c = g.c
    g.poses([(.32, dict(y=-.26, pit=15, ppit=9, cpit=15, abre=4, frente=22, est=.94, cauda=-8)), (.66, dict(y=-.33, pit=18, ppit=11, cpit=20, frente=28, est=.91, olhos=.9)), (APOIO, dict(y=.05, pit=-11, ppit=-14, cpit=-18, abre=68, frente=-12, lequea=14, est=1.07, cauda=22, leque=16, bico=32, olhos=0, cristaa=14), "volta"),
        (1.22, dict(y=.03, pit=-10, abre=64, bico=28), "lin"), (1.44, dict(y=-.08, pit=4, ppit=2, cpit=3, abre=10, frente=0, lequea=0, est=.98, cauda=2, leque=0, bico=0, cristaa=0)), (1.62, dict(y=0, pit=0, ppit=0, cpit=0, abre=0, est=1))])
    g.treme(.3, .74, 1.1, 18).treme(APOIO, 1.26, .9, 16); c.firme[:] = .45; return c

def apoio_cura(e, j):
    """Acolhe: abraça o próprio corpo, embala de olhos fechados e abre as asas devagar, na ponta dos pés."""
    g = _G(e, j, "apoio_cura", D_APOIO); c = g.c; t = g.t; r = max(36, min(g.r, 85))
    g.poses([(.4, dict(y=-.12, pit=6, ppit=6, cpit=18, abre=14, frente=r, olhos=1, est=.975, cauda=-4)), (.64, dict(y=-.13, cpit=20, frente=r + 4)), (.96, dict(y=.08, pit=-6, ppit=-8, cpit=-17, cy=.05, abre=62, frente=10, lequea=12, est=1.035, ppe=16, cauda=12, leque=10, bico=10, olhos=1)), (1.2, dict(y=.09, cpit=-19, abre=68, frente=0)), (1.5, dict(y=-.02, pit=0, ppit=0, cpit=0, cy=0, abre=6, frente=0, lequea=0, est=1, ppe=0, cauda=0, leque=0, bico=0, olhos=0))])
    c.rol += 4 * treme(t, 1.7, .2, 1.1, some=.4); c.crol += 5 * treme(t, 1.7, .26, 1.16, some=.4); c.firme[:] = .4; return c

def apoio_canto(e, j):
    """Canta em cena: três notas com o corpo de lado a lado, a última para o céu."""
    g = _G(e, j, "apoio_canto", D_APOIO); c = g.c; t = g.t; m = np.zeros_like(t)
    g.poses([(.2, dict(y=-.07, ppit=5, cpit=9)), (.34, dict(y=.02, x=.06, rol=5, ppit=-8, cpit=-16, crol=10, abre=22, bico=26, est=1.02), "volta"), (.5, dict(y=-.06, bico=4, est=.985)), (.62, dict(y=.02, x=-.06, rol=-5, cpit=-18, crol=-10, abre=28, bico=28, est=1.02), "volta"), (.74, dict(y=-.08, bico=6, est=.98, x=0, rol=0, crol=0, cpit=4)),
        (.88, dict(y=.05, pit=-7, ppit=-14, cpit=-36, cy=.14, abre=54, lequea=12, bico=38, est=1.05, cauda=18, leque=12, cristaa=12), "volta"), (1.3, dict(cpit=-39, abre=60, bico=36), "lin"), (1.5, dict(y=-.03, pit=2, ppit=2, cpit=5, cy=0, abre=6, lequea=0, bico=0, est=.99, cauda=0, leque=0, cristaa=0)), (1.62, dict(y=0, pit=0, ppit=0, cpit=0, abre=0, est=1))])
    m = treme(t, 14, .9, 1.34, some=.3); c.cpit += 1.8 * m; c.bico += 3 * m; c.firme[:] = .3; return c

def apoio_praga(e, j):
    """Provoca: de lado, asa baixa arrastando no chão, passinhos em volta e um bote de cabeça que não acerta ninguém."""
    g = _G(e, j, "apoio_praga", D_APOIO); c = g.c; r = min(g.r, 120)
    g.poses([(.24, dict(y=-.12, yaw=28, pit=6, rol=6, cyaw=0, crol=9, d_abre=34, d_frente=-10, d_lequea=16, e_abre=2, cauda=12, leque=12, x=.06, d_px=.08)), (.4, dict(y=-.07, x=.12, rol=3, e_px=-.08)), (.56, dict(y=-.13, x=.08, rol=8, crol=14, d_abre=40)), (.68, dict(y=-.16, pit=-4, cpit=-9, cz=-.14)),
        (APOIO, dict(y=-.06, yaw=-8, pit=15, ppit=9, cpit=4, cz=.34, rol=-3, crol=-8, d_abre=30, d_frente=r, d_lequea=6, bico=30, x=0, px=0), "tiro"), (1.18, dict(pit=16, crol=9, bico=22, cz=.3)), (1.44, dict(y=-.02, yaw=0, pit=0, ppit=0, cpit=-3, cz=0, rol=0, crol=0, d_abre=8, d_frente=6, d_lequea=0, bico=0, cauda=2, leque=0))])
    c.crol += 7 * treme(g.t, 5, APOIO + .04, 1.3); c.bico += 8 * treme(g.t, 9, APOIO, 1.2); c.firme[:] = .85; return c

def apoio_danca(e, j):
    """Volta de roda: impulso, uma volta inteira de asas abertas na ponta do pé e um pouso com floreio."""
    g = _G(e, j, "apoio_danca", D_APOIO); c = g.c; t = g.t
    g.poses([(.26, dict(y=-.17, pit=7, abre=12, frente=18, est=.96)), (.5, dict(y=.03, pit=-3, ppit=-5, abre=66, frente=0, lequea=12, est=1.045, cauda=14, leque=12, cpit=-7)), (.84, dict(y=.02, abre=74)), (1.0, dict(y=-.16, pit=11, ppit=4, cpit=5, d_abre=78, e_abre=26, e_frente=40, est=.96, bico=20), "sai"), (1.24, dict(y=-.14, d_abre=82, bico=12)), (1.48, dict(y=0, pit=0, ppit=0, cpit=0, abre=6, frente=0, lequea=0, est=1.01, cauda=0, leque=0, bico=0))], passo=0)
    c.yaw += g.s * K(t, [(0, 0), (.26, 26), (.92, -360, "io")]); c.gira_pes[:] = np.where((t > .27) & (t < .93), 1, 0); g.pulo(.32, .92, .13, .18).assenta(.92, .8); c.firme[:] = K(t, [(0, .3), (.27, 0), (.92, 0), (1.1, .5)]); return c

def apoio_foco(e, j):
    """Concentra: recolhe um pé, como garça, fecha os olhos, respira fundo e crava o pé de volta de olhos bem abertos."""
    g = _G(e, j, "apoio_foco", D_APOIO); c = g.c; q = 1 if e.L > .28 * e.H else 1.7; r = min(g.r, 60) * .5
    g.poses([(.16, dict(y=-.1, x=.02, rol=-3, est=.98)), (.38, dict(y=.05, x=.13 * g.h, rol=6, pit=-9, ppit=-6, cpit=9, abre=22, frente=r, est=1.02, d_py=.62 * q, d_pz=.16, d_ppit=0, d_ppe=34, olhos=1, cauda=-4)), (.7, dict(y=.09, pit=-12, ppit=-10, cpit=3, abre=34, frente=r * .6, lequea=9, est=1.05, d_py=.72 * q, cauda=8, leque=8)), (.94, dict(y=.09, rol=7, est=1.055, abre=36)),
        (1.12, dict(y=-.17, x=0, rol=0, pit=9, ppit=5, cpit=-4, abre=10, frente=0, lequea=0, est=.95, d_py=0, d_pz=.05, d_ppe=0, olhos=0, cristaa=12, cauda=6, leque=0), "entra"), (1.3, dict(y=-.13, pit=7, est=.985)), (1.52, dict(y=0, pit=0, ppit=0, cpit=0, abre=0, est=1, cauda=0, cristaa=0, d_pz=0))], passo=0)
    c.firme[:] = .8; return c

# ------------------------------------------------------------------ apanhar, escapar, vencer
def dor(e, j):
    """Apanhou: a cabeça chicoteia, o corpo é empurrado e volta para a guarda com um passo de reação."""
    g = _G(e, j, "dor", 1.0); c = g.c; k = 1.15 - .45 * j.peso
    g.poses([(.07, dict(y=-.05, z=-.05 * g.h, pit=-14 * k, ppit=-10 * k, cpit=-22 * k, crol=13 * k, cz=-.16, abre=26 * k, frente=16, est=.95, olhos=1, bico=26, cauda=-12, cristaa=-12), "tiro"), (.2, dict(y=-.17, z=-.085 * g.h, pit=-9 * k, ppit=-3, cpit=-6, crol=5, est=.955, d_pz=-.16, bico=14)),
        (.42, dict(y=-.13, z=-.07 * g.h, pit=9, ppit=6, cpit=13, crol=-5, cz=0, abre=7, frente=0, est=.985, olhos=.7, bico=0, cauda=2, cristaa=0)), (.72, dict(y=.01, z=-.01 * g.h, pit=0, ppit=0, cpit=-2, crol=0, abre=2, est=1.005, olhos=0, d_pz=0))])
    c.crol += 5 * treme(g.t, 9, .1, .5); c.firme[:] = .35; return c

def dor_forte(e, j):
    """Golpe que pega em cheio: sai do chão, tomba para trás batendo asa, aterrissa cambaleando e sacode a cabeça."""
    g = _G(e, j, "dor_forte", 1.5); c = g.c; k = 1.15 - .5 * j.peso
    g.poses([(.07, dict(y=0, pit=-24 * k, ppit=-14 * k, cpit=-28 * k, crol=17 * k, cz=-.2, abre=54 * k, frente=24, est=.9, olhos=1, bico=36, cauda=-20, cristaa=-16, z=-.06 * g.h), "tiro"), (.26, dict(pit=-32 * k, rol=13 * k, yaw=20 * k, cpit=-15, abre=76 * k, frente=-10, est=1.04, z=-.17 * g.h, d_pz=.4, e_pz=.3, d_py=.15, e_py=.25)),
        (.46, dict(y=-.3, pit=15, rol=-7, yaw=9, ppit=9, cpit=21, crol=-8, cz=0, abre=32, frente=0, est=.9, z=-.19 * g.h, bico=10, d_pz=0, e_pz=0, d_py=0, e_py=0, cauda=6), "entra"), (.72, dict(y=-.14, pit=11, rol=7, yaw=-4, cpit=15, crol=8, abre=17, est=.98, z=-.14 * g.h, x=.07, bico=0)),
        (.95, dict(y=-.1, pit=6, rol=0, yaw=0, x=0, cpit=9, crol=0, abre=6, est=.985, z=-.07 * g.h, olhos=1, cristaa=0)), (1.24, dict(y=0, pit=0, ppit=0, cpit=0, abre=2, est=1, z=0, olhos=0, cauda=0))], passo=.1)
    g.pulo(.05, .45, .15).assenta(.45, .9); c.crol += 15 * treme(g.t, 5.5, .82, 1.3); c.cyaw += 9 * treme(g.t, 5.5, .82, 1.3, fase=.15); c.firme[:] = .4; return c

def esquiva(e, j):
    """Escapa: some de lado num estalo, o golpe passa raspando, e volta num pulinho, de cara feia."""
    g = _G(e, j, "esquiva", 1.1); c = g.c; w = .34 * g.h * (1.1 - .4 * j.peso)
    g.poses([(.06, dict(y=-.2, rol=-5, est=.94, abre=8), "sai"), (.22, dict(y=0, x=w, z=-.08 * g.h, rol=25, yaw=-15, pit=-9, cpit=2, crol=-7, abre=46, lequea=10, est=1.04, cauday=-20, cauda=12), "sai"), (.42, dict(y=-.24, x=w * 1.06, rol=9, yaw=-19, pit=9, crol=0, abre=22, est=.94, cauday=10)),
        (.6, dict(y=-.17, yaw=-16, rol=4, bico=12, est=.98)), (.86, dict(x=0, z=0, y=-.1, rol=-7, yaw=0, pit=3, abre=13, est=.985, bico=0, cauday=0)), (1.0, dict(y=0, rol=0, pit=0, abre=0, est=1, lequea=0, cauda=0))], passo=0)
    for de, ate, a in ((.06, .4, .12), (.62, .86, .08)): g.pulo(de, ate, a, .15)
    f = np.clip((g.t - .4) / .02, 0, 1) * np.clip((.64 - g.t) / .02, 0, 1) * g.s      # entre os dois pulos os pés estão no lugar novo
    for k, s in (("d", 1), ("e", -1)): c.p[k]["x"] += s * w * 1.06 * f; c.p[k]["z"] += -.08 * g.h * f
    c.firme[:] = .9; return c

def vitoria(e, j):
    """Venceu: comemora do jeito dele. Leve pula duas vezes de asas abertas, pesado bate o pé e infla, nobre gira e se curva; todos fecham cantando."""
    if e.id == "vesperon": import truques; return truques.vitoria_do_cavaleiro(e, j)
    if e.id == "abissario": import capitao; return capitao.vitoria(e, j)
    D = 2.8; c = e.cena("vitoria", D); t = c.t; P = j.pose; h = e.H / e.L; f = 1 - .4 * j.peso
    fim = [(1.5, mais(P, dict(y=-.16, pit=9, ppit=6, cpit=12, abre=8, est=.96, olhos=.4, x=0, rol=0, yaw=0, frente=0, cauda=-3))), (1.7, mais(P, dict(y=.07, pit=-9, ppit=-14, cpit=-35, cy=.15, abre=62, lequea=14, est=1.05, bico=36, cauda=24, leque=18, cristaa=14, olhos=.7, ppe=14)), "volta"), (2.3, mais(P, dict(y=.06, pit=-10, ppit=-15, cpit=-38, cy=.17, abre=70, lequea=16, est=1.055, bico=36, cauda=25, leque=18, cristaa=14, olhos=.8, ppe=16)), "lin"),
        (2.54, mais(P, dict(y=-.05, pit=3, ppit=2, cpit=5, cy=0, abre=6, lequea=0, est=.985, bico=2, cauda=2, leque=0, cristaa=0, olhos=.2, ppe=0))), (D, mais(P, dict(y=0, pit=0, ppit=0, cpit=0, abre=0, est=1, bico=0, cauda=0, olhos=0)))]
    if e.capa:                                                  # acaba na fênix: capa inteira aberta, num pé só
        for i, x in ((1, 1.0), (2, 1.06)): fim[i][1].update(d_abre=112 * x, e_abre=112 * x, d_lequea=6, e_lequea=6, d_py=.5, d_pz=.03, d_ppe=20, e_ppe=0, x=.1, cristaa=44)
        for i in (0, 3): fim[i][1].update(d_py=0, d_pz=0)
    s = sorte(e, "vitoria").choice((-1, 1)); solto = np.zeros(c.n)
    if j.peso >= .75:                                           # pesado: três pisadas que tremem o chão, inflando
        L = [(0, P)]; A, B = ("d_", "e_") if s > 0 else ("e_", "d_")
        for i, (h0, a) in enumerate(((.12, A), (.52, B), (.92, A))):
            z = 1 if a == "d_" else -1; L += [(h0 + .2, mais(P, dict(y=.03, x=-.12 * z, rol=-11 * z, abre=26 + 9 * i, cpit=-6, est=1.02)) | {a + "py": .5}, "io"), (h0 + .32, mais(P, dict(y=-.2, x=0, rol=0, abre=20 + 9 * i, cpit=9, est=.93)) | {a + "py": 0}, "entra")]
        poses(c, L + fim, passo=0); c.y -= .05 * sum(treme(t, 13, q, q + .24) for q in (.44, .84, 1.24))
    elif j.nobre >= .7:                                         # nobre: uma volta inteira devagar, asa aberta, e a reverência
        poses(c, [(0, P), (.3, mais(P, dict(y=-.08, pit=4, abre=16, est=.98))), (.6, mais(P, dict(y=.05, pit=-5, ppit=-6, cpit=-6, abre=50, lequea=10, est=1.03, cauda=14, leque=12, ppe=14))), (1.02, mais(P, dict(y=.04, abre=54))), (1.26, mais(P, dict(y=-.18, pit=22, ppit=12, cpit=20, abre=62, frente=16, est=.98, ppe=0, cauda=18, olhos=1)))] + fim, passo=0)
        c.yaw += s * K(t, [(0, 0), (.3, -16), (1.1, 360, "io")]); c.gira_pes[:] = np.where((t > .31) & (t < 1.09), 1, 0); c.firme[:] = 0
        for k, z in (("d", 1), ("e", -1)): c.p[k]["y"] += .16 * np.maximum(0, np.sin(TAU * 2.5 * np.clip((t - .3) / .8, 0, 1) + (0 if z > 0 else np.pi))) * ((t > .3) & (t < 1.1))
    else:                                                       # leve: dois pulos, o segundo mais alto e com giro de quadril
        poses(c, [(0, P), (.16, mais(P, dict(y=-.26, pit=8, abre=4, est=.94, cpit=4))), (.34, mais(P, dict(y=0, pit=-6, abre=66, lequea=10, est=1.05, cpit=-9, bico=24, rol=5 * s))), (.6, mais(P, dict(y=-.24, pit=9, abre=12, est=.93, cpit=6, bico=4, rol=0)), "entra"), (.84, mais(P, dict(y=0, pit=-9, abre=80, lequea=14, est=1.07, cpit=-14, bico=30, rol=-7 * s, cauda=16, leque=12))), (1.18, mais(P, dict(y=-.26, pit=10, abre=14, lequea=0, est=.92, cpit=9, bico=0, rol=0, leque=0)), "entra")] + fim, passo=0)
        for de, ate, a in ((.18, .58, .13), (.64, 1.16, .22)):
            u = np.clip((t - de) / (ate - de), 0, 1); c.y += a * h * f * 4 * u * (1 - u); w = np.clip((t - de) / .05, 0, 1) * np.clip((ate - t) / .05, 0, 1); solto = np.maximum(solto, w)
            for k in "de": c.p[k]["y"] += .2 * 4 * u * (1 - u); c.p[k]["pit"] += 24 * pulso(t, de + .06, .1)
        b = treme(t, 5, .2, 1.14)
        for k in "de": c.solto[k] = np.maximum(c.solto[k], solto); c.a[k]["abre"] += 22 * b
        c.firme[:] = .5
    m = treme(t, 15, 1.72, 2.34, some=.3); c.cpit += 1.6 * m; c.bico += 3 * m; c.firme_y[:] = 0
    return c

# ------------------------------------------------------------------ os golpes rápidos do mundo e os que somam andando
def ataque(e, j):
    """Bicada de defesa no mundo: curta, sem sair do lugar (pega em 0,4 s)."""
    g = _G(e, j, "ataque", 1.0); c = g.c
    g.poses([(.2, dict(y=-.14, pit=-7, ppit=-9, cpit=-14, cz=-.28, cy=.08, abre=14, frente=-12, cauda=-8, est=.97)), (.4, dict(y=-.06, pit=22 * g.leve, ppit=14 * g.leve, cpit=-8, cz=.38, cy=-.03, abre=36, frente=-30, cauda=14, est=1.04, bico=22), "entra"), (.48, dict(bico=0, cz=.34), "tiro"), (.66, dict(y=0, pit=2, ppit=-3, cpit=-8, cz=-.05, cy=0, abre=12, frente=0, est=1, cauda=0), "sai"), (.86, dict(pit=0, ppit=0, cpit=0, cz=0, abre=0))])
    return c
def ataque_investida(e, j): c = golpe_corpo(e, j); c.nome = "ataque_investida"; return c

def ataque_somado(e, j):
    """A mesma bicada para somar por cima da corrida: só pescoço, bico e asas."""
    c = e.cena("ataque_somado", .8); c.soma = True
    poses(c, [(0, {}), (.16, dict(ppit=-8, cpit=-15, cz=-.22, cy=.08, abre=14, frente=-10)), (.32, dict(ppit=13, cpit=5, cz=.36, abre=30, frente=-24, bico=22), "entra"), (.4, dict(bico=0), "tiro"), (.56, dict(ppit=-3, cpit=-7, cz=-.04, cy=0, abre=9, frente=0), "sai"), (.78, dict(ppit=0, cpit=0, cz=0, abre=0))])
    c.firme[:] = .4; return c
def dor_somado(e, j):
    """O tranco de quem apanha andando ou voando."""
    c = e.cena("dor_somado", .8); c.soma = True; k = 1.15 - .45 * j.peso
    poses(c, [(0, {}), (.07, dict(ppit=-12 * k, pit=-6 * k, cpit=-20 * k, crol=13 * k, cz=-.14, abre=24 * k, olhos=1, bico=24, cauda=-9, cristaa=-10), "tiro"), (.3, dict(ppit=7, pit=2, cpit=10, crol=-5, cz=0, abre=5, olhos=.7, bico=0, cauda=2, cristaa=0)), (.78, dict(ppit=0, pit=0, cpit=0, crol=0, abre=0, olhos=0, cauda=0))])
    c.crol += 5 * treme(c.t, 9, .1, .5); c.firme[:] = .3; return c

PERTO = ["golpe_bico", "golpe_espora", "golpe_asa", "golpe_garra", "golpe_corpo", "golpe_cauda", "golpe_pisao", "golpe_marreta", "golpe_estocada", "golpe_giro", "golpe_queda", "golpe_pinca"]
LONGE = ["golpe_sopro", "golpe_arremesso", "golpe_rajada", "golpe_raio", "golpe_invoca", "golpe_chao", "golpe_voz"]
AJUDA = ["apoio_guarda", "apoio_forca", "apoio_cura", "apoio_canto", "apoio_praga", "apoio_danca", "apoio_foco"]
OUTROS = ["briga", "dor", "dor_forte", "esquiva", "vitoria", "ataque", "ataque_investida", "ataque_somado", "dor_somado"]
