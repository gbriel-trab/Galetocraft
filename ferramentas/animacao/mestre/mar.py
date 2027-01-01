"""Quem veio do mar: nadadeira, tentáculo e rabo de peixe no lugar das pernas. Cada um anda de um jeito só dele.

  nada       (Martélion)   tubarão: a onda nasce no ombro e cresce até a ponta do rabo; a cabeça varre de um lado para o outro
  espreita   (Abissolume)  peixe do fundo: quase parado, remando curtinho com as nadadeiras, a isca balançando na frente
  baleia     (Glacibala)   onda de cima para baixo, lenta, com o peso de uma ilha
  orca       (Orcarrasco)  de pé, gingando em cima do próprio rabo
  medusa     (Medusíria)   o sino fecha e ela sobe; o sino abre e ela desce, com as fitas atrasadas
  tartaruga  (Tartugalo)   quatro nadadeiras no chão, em diagonal
  polvo      (Polvocó)     oito tentáculos, um depois do outro
  baiacu     (Baiacó)      bola que quica
  foca       (Morsgard)    arrasta a barriga puxando com as nadadeiras; com pressa, galopa em ondas
"""
import numpy as np
from curvas import K, pulso, treme
from poses import poses, mais

TAU = 2 * np.pi
ESTILOS = {"nada", "espreita", "baleia", "orca", "medusa", "tartaruga", "polvo", "baiacu", "foca"}
RABO = {"nada", "espreita", "baleia", "orca", "medusa", "baiacu"}      # não têm nem pé nem nadadeira no chão: chutam com o rabo
FORCA = {"idle": .34, "virar": .6, "walk": 1.0, "trote": 1.3, "corrida": 1.65, "voo": 1.0, "esvoacar": 1.3, "nado": 1.25, "briga": .6}
FRENTE = {"walk": .6, "trote": 1.0, "corrida": 1.6, "voo": 1.0, "esvoacar": .5, "nado": 1.0}
RITMO = {"nada": 2.4, "espreita": 2.6, "baleia": 3.4, "orca": 2.6, "medusa": 2.2, "tartaruga": 2.8, "polvo": 2.6, "baiacu": 1.8, "foca": 3.0}      # segundos de uma onda, parado

def _volta(c, seg): return max(1, round(c.dur / seg))

def nadar(c, e, j, modo=None):
    """O laço inteiro: escolhe o estilo e a força, e devolve a cena."""
    modo = modo or c.nome; m = FORCA.get(modo, .5); fr = FRENTE.get(modo, 0.0); c.onda = 0
    n = _volta(c, RITMO[j.anda]) if modo in ("idle", "briga") else 1
    f = n * c.t / c.dur; globals()["_" + j.anda](c, e, j, f, m, fr, modo)
    c.copiar(modo if modo in e.base else "walk" if fr and "walk" in e.base else "idle", e.efeitos)
    return c

# ------------------------------------------------------------------ os que nadam um palmo acima do chão
def _nada(c, e, j, f, m, fr, modo):
    F = TAU * f
    c.yaw += 6 * m * np.sin(F); c.x += .05 * m * np.sin(F - .6); c.rol += 5 * m * np.sin(F - .5); c.y += .03 * np.sin(F * 2 - .4) * (1 + m)
    c.pit += 3 * fr + 1.6 * np.sin(F * 2); c.cyaw += -7 * m * np.sin(F + .5); c.crol += -3 * m * np.sin(F - .2); c.firme[:] = .82; c.firme_y[:] = .4
    c.cauday += 15 * m * np.sin(F - 1.2); c.mais("leque", yaw=24 * m * np.sin(F - 2.2)); c.caudar += 4 * m * np.sin(F - 1.2)
    for k, s in (("d", 1), ("e", -1)):
        c.a[k]["abre"] += 7 + 3 * np.sin(F - 1) + s * 7 * m * np.sin(F - .6); c.a[k]["frente"] += -8 * fr + 3 * np.sin(F - 1.4); c.a[k]["leque"] += 4 * np.sin(F - 2.0 + .4 * s); c.a[k]["torce"] += 5 * m * np.sin(F - 1.6) * s
    c.vento = 10 * fr

def _espreita(c, e, j, f, m, fr, modo):
    F = TAU * f
    c.yaw += 3.5 * m * np.sin(F); c.rol += 2.5 * m * np.sin(F - .8); c.y += .045 * np.sin(F - .3); c.pit += 2.5 * fr + 2 * np.sin(F - 1.0)
    c.cpit += 1.5 * np.sin(F - 1.5); c.firme[:] = .8; c.firme_y[:] = .35; c.cauday += 15 * m * np.sin(F - 1.0) + 4 * np.sin(F - 1); c.mais("leque", yaw=22 * m * np.sin(F - 2.0) + 5 * np.sin(F - 2))
    r = 2 * F if modo in ("idle", "briga") else F                                   # remadinhas: duas por onda quando está parado
    for k, s in (("d", 1), ("e", -1)):
        q = r + (0 if fr else .9 * s); c.a[k]["frente"] += (7 + 9 * m) * np.sin(q) - 10 * fr; c.a[k]["abre"] += 9 + (6 + 5 * m) * np.sin(q - 1.3); c.a[k]["torce"] += 9 * np.sin(q - .6); c.a[k]["leque"] += 5 * np.sin(q - 1.9)
    c.bico += 3 + 2.5 * np.sin(F - .5); c.mais("isca", pit=6 * np.sin(F - .9) - 6 * fr, yaw=7 * np.sin(F - .4)); c.vento = 9 * fr

def _baleia(c, e, j, f, m, fr, modo):
    F = TAU * f
    c.y += .05 * (.6 + m) * np.sin(F - 1.0); c.pit += (1.4 + 3.2 * m) * np.sin(F) + 1.5 * fr; c.rol += 1.8 * np.sin(F * .5) if modo == "idle" and round(c.dur / RITMO["baleia"]) % 2 == 0 else 1.2 * np.sin(F - .5)
    c.cpit += -(1 + 1.6 * m) * np.sin(F - .3); c.firme[:] = .72; c.firme_y[:] = .2
    c.cauda += (3 + 9 * m) * np.sin(F - 1.0); c.mais("curva", pit=-(3 + 10 * m) * np.sin(F - 1.7)); c.mais("leque", pit=-(5 + 15 * m) * np.sin(F - 2.4))
    for k, s in (("d", 1), ("e", -1)):
        c.a[k]["abre"] += 5 + (4 + 11 * m) * np.sin(F - .7 + .25 * s * (fr == 0)); c.a[k]["torce"] += (2 + 7 * m) * np.sin(F + .6); c.a[k]["leque"] += (3 + 5 * m) * np.sin(F - 1.6); c.a[k]["frente"] += -5 * fr + 3 * np.sin(F - 1.2)
    c.vento = 6 * fr

def _orca(c, e, j, f, m, fr, modo):
    F = TAU * f
    c.x += .05 * (.5 + m) * np.sin(F); c.rol += (1.5 + 4 * m) * np.sin(F + .3); c.yaw += 4.5 * m * np.sin(F - .4); c.y += .03 * (.6 + m) * np.sin(2 * F - .4); c.pit += 7 * fr + 1.5 * np.sin(2 * F)
    c.pyaw += -5 * m * np.sin(F - .4); c.prol += -2 * m * np.sin(F + .2); c.cpit += 1.5 * np.sin(F - 1); c.firme[:] = .9; c.firme_y[:] = .5
    c.caudar += -(3 + 8 * m) * np.sin(F - .7); c.cauday += (3 + 8 * m) * np.sin(F - .9); c.cauda += -9 * fr + 3 * np.sin(2 * F - 1)
    c.mais("curva", rol=-(3 + 9 * m) * np.sin(F - 1.5), pit=10 * fr); c.mais("leque", yaw=(4 + 13 * m) * np.sin(F - 2.1), pit=6 * fr + 4 * np.sin(2 * F - 1.6))
    for k, s in (("d", 1), ("e", -1)):
        c.a[k]["frente"] += -s * (2 + 11 * m) * np.sin(F - .3) - 8 * fr * (modo == "corrida"); c.a[k]["abre"] += 6 + 3 * np.sin(2 * F - 1.2) + 5 * fr; c.a[k]["leque"] += 3 * np.sin(2 * F - 1.9)
    c.vento = 9 * fr

def sino(f):
    """O pulso da água-viva: 1 = sino fechado (empurra), 0 = aberto. Fecha depressa, abre devagar."""
    u = f % 1.0; return np.where(u < .3, .5 - .5 * np.cos(np.pi * u / .3), .5 + .5 * np.cos(np.pi * (u - .3) / .7))

def _medusa(c, e, j, f, m, fr, modo):
    F = TAU * f; p, q, r = sino(f), sino(f - .1), sino(f - .2); a = .55 + .6 * m
    c.y += .13 * a * np.sin(F - .95) ; c.est *= 1 + .03 * a * (p - .4); c.tam["campanula"] = 1 + .05 * a * (.45 - p); c.mais("campanula", pit=2.5 * np.sin(F - .8))
    c.pit += 7 * fr + 2 * np.sin(F - .5); c.rol += 2.4 * np.sin(F * (.5 if round(f[-1]) % 2 == 0 else 1) + .6); c.cpit += -3 * fr + 2 * np.sin(F - 1.3); c.firme[:] = .8; c.firme_y[:] = .12
    fitas(c, e, abre=-9 * a * p + 5 * a, meio=-12 * a * q + 5 * a, ponta=-15 * a * r + 6 * a, pit=9 * fr)
    for i in (1, 2, 3):
        for k, s in (("d", 1), ("e", -1)):
            g = F - .5 * i - .9 * (s < 0); c.mais(f"fita_{k}_{i}", pit=3 * a * np.sin(g)); c.mais(f"fita_{k}_{i}_meio", pit=5 * a * np.sin(g - .9)); c.mais(f"fita_{k}_{i}_ponta", pit=7 * a * np.sin(g - 1.8))
    for k, s in (("d", 1), ("e", -1)): c.a[k]["abre"] += 4 + 13 * a * (.5 - q) ; c.a[k]["leque"] += 12 * a * (.5 - r); c.a[k]["torce"] += 5 * np.sin(F - 1.5 + .3 * s); c.a[k]["frente"] += -6 * fr + 3 * np.sin(F - .8 - .4 * s)
    c.vento = 12 * fr

def fitas(c, e, abre=0.0, meio=0.0, ponta=0.0, pit=0.0):
    """Os seis tentáculos da Medusíria juntos: + abre para fora; pit + leva para a frente/baixo."""
    for k, s in (("d", 1), ("e", -1)):
        for i, w in ((1, 1.0), (2, .8), (3, .55)):
            c.mais(f"fita_{k}_{i}", rol=-s * abre * w, pit=pit); c.mais(f"fita_{k}_{i}_meio", rol=-s * meio * w, pit=pit * .6); c.mais(f"fita_{k}_{i}_ponta", rol=-s * ponta * w, pit=pit * .5)

# ------------------------------------------------------------------ os que andam no chão
def _passo(f, S, beta, alto):
    from viver import pe_que_anda
    f = f % 1.0; f[-1] = f[0]; z, y, _, u, ap = pe_que_anda(f, S, beta, alto, 0); return z, y, np.where(ap, 0, np.sin(np.pi * u))

def _tartaruga(c, e, j, f, m, fr, modo):
    F = TAU * f
    if modo in ("idle", "briga"):
        c.y += .02 * np.sin(F); c.rol += 1.6 * m * np.sin(F); c.yaw += 2 * m * np.sin(F - .5); c.cauday += 9 * np.sin(2 * F); c.firme[:] = .9; c.firme_y[:] = .8
        for k, s in (("d", 1), ("e", -1)): u = np.maximum(0, np.sin(F + (0 if s > 0 else np.pi))) ** 6 * (modo == "idle"); c.q[k + "1"]["y"] += .16 * u; c.q[k + "1"]["z"] += .1 * u
        return
    corre = modo in ("corrida", "esvoacar", "voo"); S = {"walk": .78, "virar": .12, "trote": .95}.get(modo, 1.25); beta = .6 if not corre else .44
    fases = dict(d1=0.0, e2=.06, e1=.5, d2=.56) if not corre else dict(d1=0.0, e1=.05, d2=.48, e2=.53)
    for q, fa in fases.items():
        z, y, a = _passo(f + fa, S, beta, .26 if not corre else .36); tras = q[1] == "2"
        for o in ((c.p[q[0]] if tras else c.q[q]),): o["z"] += z * (.8 if tras else 1); o["y"] += y; o["x"] += .1 * a; o["rol"] += -16 * a
    if not corre:
        c.rol += 5.5 * j.ginga * np.sin(F + .5); c.yaw += 5 * np.cos(F + .4); c.y += .04 + .035 * np.cos(2 * F - 1.0); c.pit += 1.8 * np.cos(2 * F - .4); c.cauday += 12 * np.sin(F); c.cz += .06 * np.cos(2 * F - .8); c.crol += 2 * np.sin(F)
    else:
        c.y += .13 + .13 * np.cos(F - 2.4); c.pit += -6 * np.cos(F - 1.4); c.rol += 2.5 * np.sin(F); c.est *= 1 + .03 * np.cos(F - 2.4); c.cauda += 8 * np.cos(F - 2); c.cz += .16 + .05 * np.cos(F - 1.8); c.cpit += -2 + 3 * np.cos(F - 1)
    c.firme[:] = .88; c.firme_y[:] = .6; c.vento = 5 * fr; c.velocidade = S / beta / c.dur; c.pisa = modo in ("walk", "trote", "corrida")

def _polvo(c, e, j, f, m, fr, modo):
    F = TAU * f; B = [(k, i) for k in "de" for i in (1, 2, 3, 4)]
    if modo in ("idle", "briga"):                                                   # parado, as pontas enrolam e desenrolam, e uma ou outra muda de lugar
        c.y += .025 * np.sin(F); c.est *= 1 + .02 * np.sin(F); c.x += .02 * np.sin(F - .7); c.rol += 2 * m * np.sin(F - .7); c.firme[:] = .8; c.firme_y[:] = .5
        for n, (k, i) in enumerate(B):
            u = np.maximum(0, np.sin(F - TAU * n * 5 / 8)) ** 5; o = c.q[f"{k}{i}"]; o["y"] += .1 * u; o["pit"] += (-22 if i < 3 else 22) * u; o["yaw"] += 10 * np.sin(F - n)
        return
    S = {"walk": .5, "virar": .12, "trote": .62}.get(modo, .8); beta = .56 if modo in ("walk", "virar") else .46; alto = {"walk": .2, "virar": .16, "trote": .26}.get(modo, .34)
    for k, i in B:
        fa = .5 * (i % 2) + .5 * (k == "e") + .07 * i; z, y, a = _passo(f + fa, S, beta, alto); o = c.q[f"{k}{i}"]; o["z"] += z; o["y"] += y; o["x"] += .1 * a; o["pit"] += -26 * a if i < 3 else 26 * a - 30 * (modo == "corrida") * a
    q = 1 + .5 * fr; c.y += .05 + .06 * q * np.cos(2 * F - .6); c.est *= 1 + .025 * q * np.cos(2 * F - .6); c.rol += 4 * np.sin(F); c.yaw += 4 * np.cos(F); c.pit += 4 * fr + 2.5 * np.cos(2 * F)
    c.cpit += -2 * fr + 3.5 * q * np.cos(2 * F - 1.5); c.crol += -3 * np.sin(F - .8); c.cy += .05 * np.cos(2 * F - 1.6); c.firme[:] = .78; c.firme_y[:] = .3
    c.vento = 8 * fr; c.velocidade = S / beta / c.dur; c.pisa = modo in ("walk", "trote", "corrida")

def _baiacu(c, e, j, f, m, fr, modo):
    F = TAU * f
    if modo in ("idle", "briga"):                                                   # respira enchendo e esvaziando
        c.tam["peito"] = 1 + .03 * np.sin(F); c.rol += 2.5 * np.sin(F * (.5 if round(f[-1]) % 2 == 0 else 1)); c.y += .01 * np.sin(F); c.cauday += 14 * np.sin(2 * F)
        for k, s in (("d", 1), ("e", -1)): c.a[k]["abre"] += 12 + 18 * np.sin(3 * F + .4 * s); c.a[k]["varre"] += 9 * np.sin(3 * F - 1.2)
        return
    u = f % 1.0; u[-1] = u[0]; de, ate = (.2, .84) if modo != "corrida" else (.14, .88); h = {"walk": .42, "virar": .2, "trote": .6, "corrida": .8}.get(modo, .5)      # quica: amassa, estica no salto, amassa de novo
    w = np.clip((u - de) / (ate - de), 0, 1); ar = 4 * w * (1 - w); c.y += h * ar; chao = np.where(u < de, np.sin(np.pi * u / de), np.where(u > ate, np.sin(np.pi * (u - ate) / (1 - ate)) * .8, 0))
    c.est *= 1 - .17 * chao + .1 * np.sin(np.pi * w) * np.cos(np.pi * w) ** 2; c.pit += 6 * fr * ar - 7 * np.sin(TAU * w) * (w > 0) * (w < 1); c.rol += 5 * np.sin(F); c.yaw += 5 * np.cos(F)
    for k, s in (("d", 1), ("e", -1)): c.a[k]["abre"] += 10 + 46 * ar * np.sin(TAU * 4 * f + .2 * s) + 26 * ar; c.a[k]["varre"] += 12 * np.sin(TAU * 4 * f - 1)
    c.cauday += 20 * np.sin(2 * F); c.cauda += 12 * np.sin(F - 1); c.vento = 6 * fr

def _foca(c, e, j, f, m, fr, modo):
    F = TAU * f
    def lemes(a, g, pit=0.0):
        for k, s in (("d", 1), ("e", -1)): c.mais(f"leme_{k}", yaw=a * np.sin(g) + s * 4, rol=s * .5 * a * np.sin(g - .7), pit=pit)
    if modo in ("idle", "briga"):
        c.rol += 1.5 * m * np.sin(F); c.yaw += 2.5 * m * np.sin(F - .6); c.ppit += 1; c.cy += .01 * np.sin(F); c.firme[:] = .85; c.firme_y[:] = .7; lemes(7, F - .5)
        c.mais("pescoco", pit=1.6 * np.sin(F - .3)); return
    galopa = modo in ("trote", "corrida", "esvoacar", "voo"); S = {"walk": .5, "virar": .1, "trote": .85}.get(modo, 1.15); beta = .62 if not galopa else .5
    for k, fa in (("d", 0.0), ("e", .5 if not galopa else .04)):
        z, y, a = _passo(f + fa, S, beta, .16 if not galopa else .2); o = c.q[k + "1"]; o["z"] += z + .04; o["y"] += y; o["x"] += .07 * a; o["pit"] += 18 * a
    if not galopa:                                                                  # puxa um lado de cada vez, a barriga raspando
        c.rol += 4.5 * np.sin(F + .4); c.yaw += 5 * np.cos(F + .3); c.pit += -1.5 + 1.8 * np.cos(2 * F); c.y += .02 + .02 * np.cos(2 * F - .5); c.cz += .05 * np.cos(2 * F - 1); c.crol += -2 * np.sin(F); lemes(10, F - 1.0)
    else:                                                                           # galope de foca: o peito sobe, cai, e a onda passa até o rabo
        q = .7 if modo == "trote" else 1.0; c.pit += -4 - 11 * q * np.cos(F - 3.3); c.y += .05 + .12 * q * np.cos(F - 2.5); c.est *= 1 + .035 * q * np.cos(F - 2.5); c.mais("pescoco", pit=5 * q * np.cos(F - 3.9)); c.cpit += 2 * np.cos(F - 3.6); c.cz += .08 * np.cos(F - 2.9)
        lemes(5, F, 16 * q * np.cos(F - 4.4))
    c.firme[:] = .8; c.firme_y[:] = .45; c.vento = 5 * fr; c.velocidade = S / beta / c.dur; c.pisa = modo in ("walk", "trote", "corrida")

def no_ar(e, j, nome):
    """No ar (pulo, queda, passeio pelo céu): nada de verdade, com as nadadeiras batendo, e o que era apoio solto."""
    c = e.cena(nome, max(.5, j.t_corre) if nome == "esvoacar" else j.t_andar, laco=True); poses(c, [(0, j.pose)]); F = TAU * c.t / c.dur
    if j.anda in ("tartaruga", "polvo", "baiacu", "foca"):
        c.onda = 0
        for k in "de": c.solto[k][:] = 1
        for k, s in (("d", 1), ("e", -1)):
            c.a[k]["abre"] += 26 + 34 * np.sin(F); c.a[k]["torce"] += 10 * np.cos(F); c.a[k]["leque"] += 10 * np.sin(F - .9); c.a[k]["frente"] += -8 + 8 * np.sin(F - .5)
            if j.anda == "foca": c.mais(f"leme_{k}", pit=14 * np.sin(F - 2.2), yaw=s * 5)
        c.y += .1 * np.sin(F - 2.4) + .1; c.pit += 5 - 5 * np.sin(F - .4); c.cauda += 8 * np.sin(F - 1.6); c.cauday += 8 * np.sin(F); c.cpit += -3; c.firme[:] = .85; c.firme_y[:] = .5; c.vento = 8
        for q in c.q:                                                               # os tentáculos abrem e fecham juntos, como guarda-chuva
            if j.anda == "polvo": i = int(q[1]); c.q[q]["y"] += .1 * np.sin(F - 1.2); c.q[q]["x"] += .12 * np.sin(F - 1.2); c.q[q]["pit"] += (1 if i < 3 else -1) * 34 * np.sin(F - 1.8)
        if j.anda == "tartaruga":
            for k in "de": c.p[k]["rol"] += 16 * np.sin(F - 1.4); c.p[k]["y"] += .1 + .12 * np.sin(F - 1.4)
        c.copiar(nome if nome in e.base else "idle", e.efeitos); return c
    return nadar(c, e, j, nome)

def nado(e, j):
    """Na água de verdade: quem andava de pé deita o corpo, e o que era apoio vira remo."""
    c = no_ar(e, j, "nado"); F = TAU * c.t / c.dur
    if j.anda == "orca": c.pit += 52; c.firme[:] = .94; c.firme_y[:] = .2; c.mais("curva", pit=20); c.cauda += 34; c.mais("leque", pit=22)
    elif j.anda == "polvo":                                                         # a jato: fecha o guarda-chuva e dispara, com os tentáculos atrás
        p = sino(c.t / c.dur); c.pit += 44 + 6 * np.sin(F - .6); c.firme[:] = .5; c.est *= 1 + .05 * (p - .5)
        for q in c.q: i = int(q[1]); c.q[q]["pit"] += (1 if i < 3 else -1) * 16 * p
    elif j.anda == "tartaruga": c.pit += -3 + 3 * np.sin(F - 1.0)
    elif j.anda == "foca":                                                          # a onda desce do peito até os lemes
        c.pit += 7 * np.sin(F - .2); c.mais("pescoco", pit=-5 * np.sin(F + .5))
        for k, s in (("d", 1), ("e", -1)): c.mais(f"leme_{k}", pit=16 * np.sin(F - 2.0))
    elif j.anda == "baiacu": c.cauday += 16 * np.sin(2 * F); c.yaw += 4 * np.sin(2 * F - .8); c.rol += 4 * np.sin(F)
    return c

# ------------------------------------------------------------------ o resto da vida: em qualquer gesto, a água continua mexendo com ele
QUIETO = {"dormir": .3, "deitado": .45, "desmaio": 0, "levantar": 0}
def vida(c):
    """Uma onda pequena por baixo de todo gesto: o rabo, as fitas e os tentáculos soltos nunca congelam."""
    import jeitos
    e, t = c.e, c.t; w = getattr(c, "onda", 1.0) * QUIETO.get(c.nome, 1.0); j = jeitos.jeito(e.id); est = j.anda
    if not w or c.soma or est not in ESTILOS: return
    n = _volta(c, RITMO[est] * .8); F = TAU * n * t / c.dur
    if not c.laco: w = w * np.minimum(1, np.minimum(t, c.dur - t) / .35)
    if est == "nada": c.cauday = c.cauday + 9 * w * np.sin(F); c.mais("leque", yaw=14 * w * np.sin(F - 1.0))
    elif est == "espreita": c.cauday = c.cauday + 8 * w * np.sin(F); c.mais("leque", yaw=12 * w * np.sin(F - 1.0)); c.mais("isca", yaw=6 * w * np.sin(F - .5))
    elif est == "baleia": c.cauda = c.cauda + 5 * w * np.sin(F); c.mais("curva", pit=-5 * w * np.sin(F - .7)); c.mais("leque", pit=-8 * w * np.sin(F - 1.4))
    elif est == "orca": c.caudar = c.caudar - 5 * w * np.sin(F); c.mais("curva", rol=-5 * w * np.sin(F - .8)); c.mais("leque", yaw=8 * w * np.sin(F - 1.4))
    elif est == "medusa":
        for i in (1, 2, 3):
            for k, s in (("d", 1), ("e", -1)): g = F - .5 * i - .9 * (s < 0); c.mais(f"fita_{k}_{i}", pit=4 * w * np.sin(g)); c.mais(f"fita_{k}_{i}_meio", pit=6 * w * np.sin(g - .9)); c.mais(f"fita_{k}_{i}_ponta", pit=8 * w * np.sin(g - 1.8))
    elif est == "polvo":
        for a, (k, i) in enumerate((k, i) for k in "de" for i in (1, 2, 3, 4)): c.q[f"{k}{i}"]["yaw"] = c.q[f"{k}{i}"]["yaw"] + 8 * w * np.sin(F - a); c.q[f"{k}{i}"]["pit"] = c.q[f"{k}{i}"]["pit"] + (-5 if i < 3 else 5) * w * (1 + np.sin(F - 1.7 * a))
    elif est in ("tartaruga", "baiacu"): c.cauday = c.cauday + 8 * w * np.sin(2 * F)
    elif est == "foca":
        for k, s in (("d", 1), ("e", -1)): c.mais(f"leme_{k}", yaw=6 * w * np.sin(F), rol=3 * s * w * np.sin(F - .7))

# ------------------------------------------------------------------ brigar sem ter pé
def rabada_de_baixo(g, j):
    """No lugar da patada: enrola para trás e o rabo (ou as fitas) sobe de baixo, na cara do rival, numa cambalhota de costas."""
    c, t, e = g.c, g.t, g.e; anda = j.anda; fita = anda in ("medusa", "orca")
    if fita:                                                                        # quem já anda de pé chuta com o que tem embaixo
        g.poses([(.34, dict(y=-.08, pit=12, ppit=6, cpit=4, abre=16, frente=10)), (.72, dict(y=-.14, pit=20, ppit=8, cpit=-4, abre=34, frente=-12, est=.96, cauda=-16)), (1.1, dict(y=.12, pit=-58, ppit=-10, cpit=30, abre=70, frente=-20, lequea=12, est=1.05, cauda=52, bico=18), "tiro"),
            (1.24, dict(pit=-66, cauda=60, cpit=34)), (1.5, dict(y=0, pit=8, ppit=0, cpit=0, abre=24, frente=0, cauda=0, bico=0, est=.99)), (1.72, dict(pit=0, abre=0, lequea=0, est=1))], passo=0)
        k = K(t, [(0, 0), (.34, -12), (.72, -34), (1.1, 62, "tiro"), (1.24, 70), (1.5, -8), (1.75, 0)])
        if anda == "medusa": fitas(c, e, abre=-.25 * np.abs(k), pit=-k)
        else: c.mais("curva", pit=.5 * k); c.mais("leque", pit=.4 * k)
        g.pulo(.72, 1.1, .1).pulo(1.24, 1.6, .08)
    else:
        g.poses([(.34, dict(y=-.06, pit=10, cpit=8, abre=10, cauda=-10)), (.72, dict(y=-.12, pit=20, ppit=5, cpit=10, abre=18, frente=10, est=.95, cauda=-22)), (.95, dict(pit=0, ppit=-6, cpit=-16, abre=44, frente=-16, est=1.03)), (1.1, dict(cauda=26, abre=56, lequea=10, est=1.06, bico=18), "tiro"), (1.3, dict(cauda=10, abre=40)), (1.56, dict(y=-.06, pit=4, ppit=0, cpit=4, abre=10, frente=0, cauda=0, bico=0, est=.98)), (1.76, dict(y=0, pit=0, cpit=0, abre=0, lequea=0, est=1))], passo=0)
        c.pit += K(t, [(0, 0), (.72, 0), (1.1, -172, "entra"), (1.2, -196, "sai"), (1.56, -360, "io")]); g.pulo(.72, 1.56, .62 * (1 - .3 * j.peso), .1, pico=.5)
    c.firme[:] = 0; return c

def rabada_de_cima(g, j):
    """No lugar da espora: mergulha de cabeça e o rabo vem por cima, como machado."""
    c, t, e = g.c, g.t, g.e
    if j.anda == "medusa":                                                          # os seis tentáculos sobem e descem juntos, feito chicote
        g.poses([(.34, dict(y=.05, pit=-8, ppit=-6, cpit=-8, abre=30, est=1.02)), (.74, dict(y=.16, pit=-20, ppit=-10, cpit=-10, abre=70, lequea=12, est=1.05)), (1.1, dict(y=-.05, pit=30, ppit=12, cpit=-12, abre=26, frente=20, est=.96, bico=18), "tiro"), (1.26, dict(pit=34)), (1.54, dict(y=0, pit=0, ppit=0, cpit=0, abre=10, frente=0, bico=0, est=1)), (1.74, dict(abre=0, lequea=0))], passo=0)
        k = K(t, [(0, 0), (.34, 20), (.74, 46), (.92, -130), (1.1, -96, "tiro"), (1.3, -80), (1.6, 8), (1.8, 0)]); fitas(c, e, abre=.1 * k, meio=.14 * k, pit=k); c.firme[:] = .3; return c
    g.poses([(.34, dict(y=-.05, pit=-8, cpit=-8, abre=14, cauda=8)), (.72, dict(y=-.1, pit=-16, ppit=-6, cpit=-12, abre=30, frente=-14, est=.96, cauda=20)), (.95, dict(pit=0, abre=20, cpit=14, est=1.05, cauda=10)), (1.1, dict(cauda=-34, abre=50, lequea=10, est=.95, bico=14), "tiro"), (1.28, dict(cauda=-20)), (1.56, dict(y=-.08, pit=4, ppit=0, cpit=4, abre=10, frente=0, cauda=0, bico=0, est=.98)), (1.76, dict(y=0, pit=0, cpit=0, abre=0, lequea=0, est=1))], passo=0)
    c.pit += K(t, [(0, 0), (.72, 0), (1.1, 186, "entra"), (1.24, 200, "sai"), (1.56, 360, "io")]); g.pulo(.72, 1.56, .6 * (1 - .3 * j.peso), .1, pico=.5); g.treme(1.1, 1.3, 1.4, 20); c.firme[:] = 0; return c

# ------------------------------------------------------------------ apagar e voltar a si
def _caido(e, s, j):
    """Como cada um apaga. Peixe vira de barriga para cima; tartaruga também, e fica balançando; polvo escorre; água-viva murcha; foca e baleia encalham."""
    zero = dict(y=0, pit=0, yaw=0, rol=0, ppit=0, prol=0, cpit=0, crol=0, cyaw=0, olhos=1, bico=10, cristaa=-9, abre=0, frente=0, cauda=0)
    return zero | {
        "tartaruga": dict(rol=180 * s, yaw=16 * s, cpit=-22, crol=10 * s, cy=-.42, solto=1, abre=14, cauda=10), "baiacu": dict(rol=164 * s, yaw=10 * s, abre=34, est=.97), "nada": dict(rol=166 * s, yaw=-12 * s, pit=-3, cpit=-8, abre=-8, cauda=-10, cauday=14 * s),
        "espreita": dict(rol=160 * s, yaw=12 * s, abre=10, cpit=-6, bico=26, cauda=-8), "polvo": dict(y=-.1, pit=7, rol=5 * s, cpit=10, crol=12 * s, est=.84), "medusa": dict(pit=68, rol=10 * s, ppit=12, cpit=16, crol=10 * s, abre=18, frente=10, lequea=-8, est=.96),
        "baleia": dict(rol=26 * s, pit=4, cpit=8, crol=6 * s, abre=-6, cauda=-20), "orca": dict(rol=84 * s, pit=6, yaw=14 * s, cpit=10, crol=12 * s, abre=10, cauda=26), "foca": dict(rol=12 * s, pit=3, ppit=5, cpit=16, crol=14 * s, cy=-.16, cz=.08, abre=6)}[j.anda]
def desmaio(e, j):
    from viver import sorte
    D = 2.0; c = e.cena("desmaio", D); c.solta_fim = 0; c.onda = 0; t = c.t; s = sorte(e, "queda").choice((-1, 1)); k = _caido(e, s, j); deita = abs(k["rol"]) > 60 or abs(k["pit"]) > 60
    meio = {a: (v if a == "est" else .5 * v) for a, v in k.items() if a in ("rol", "yaw", "pit")}
    poses(c, [(0, {a: 1.0 if a == "est" else 0.0 for a in k}), (.16, dict(y=-.04, pit=-10, cpit=-14, crol=-14 * s, est=.96, abre=18, olhos=.2, bico=18), "tiro"), (.42, dict(pit=4, rol=12 * s, crol=18 * s, cpit=6, est=1, abre=6, olhos=.6, bico=8)), (.7, dict(rol=-10 * s, crol=-18 * s, cpit=10, olhos=.8, pit=2)),
        (.92, dict(y=.12 if deita else .04, pit=-6, rol=14 * s, crol=12 * s, cpit=-6, olhos=1, bico=14, est=1.03)), (1.28, k, "entra"), (1.4, k | dict(y=k["y"] + .05, est=k.get("est", 1) * .97)), (1.56, k), (D, k)], passo=0)
    w = K(t, [(0, 0), (.95, 0), (1.28, 1, "entra"), (D, 1)]); c.assenta = w; c.y += .1 * pulso(t, 1.4, .1); _mole(c, e, j, w, s)
    if j.anda == "tartaruga": c.rol += 9 * s * treme(t, 1.5, 1.3, 1.98, 1, some=.1) * (t < 1.99)
    c.firme[:] = 0; c.firme_y[:] = 0; c.caiu = s; c.obriga_final = True; return c
def _mole(c, e, j, w, s):
    """Nadadeiras, fitas e tentáculos sem dono."""
    if j.anda == "polvo":
        for q in c.q: i = int(q[1]); c.q[q]["x"] = c.q[q]["x"] + .34 * w; c.q[q]["z"] = c.q[q]["z"] + (.3 if i < 3 else -.3) * w; c.q[q]["pit"] = c.q[q]["pit"] + (-8 if i < 3 else 8) * w
    elif j.anda == "medusa": fitas(c, e, abre=10 * w, meio=-14 * w, ponta=-10 * w, pit=14 * w)
    elif j.anda == "orca": c.mais("leque", pit=-26 * w)
    elif j.anda == "foca":
        for k, z in (("d", 1), ("e", -1)): c.q[k + "1"]["x"] = c.q[k + "1"]["x"] + .2 * w; c.q[k + "1"]["z"] = c.q[k + "1"]["z"] + .12 * w; c.mais(f"leme_{k}", rol=z * 10 * w)
    elif j.anda == "baiacu": c.tam["peito"] = c.tam.get("peito", 1.0) * (1 - .1 * w)
def levantar(e, j):
    """Volta a si: pisca, se debate uma vez, desvira com um rabanaço, se sacode de água e assenta."""
    from viver import sorte
    D = 3.2; c = e.cena("levantar", D); c.onda = 0; t = c.t; s = sorte(e, "queda").choice((-1, 1)); k = _caido(e, s, j)
    poses(c, [(0, k), (.24, k | dict(cpit=k["cpit"] - 8, olhos=.5, bico=0)), (.46, k | dict(cpit=k["cpit"] + 4, olhos=.9)), (.78, k | dict(olhos=.3, rol=k["rol"] * 1.05, cauda=k["cauda"] + 16, abre=k["abre"] + 24)),
        (1.22, dict(y=.1, pit=-8, rol=-8 * s, yaw=0, ppit=-4, prol=0, cpit=-6, crol=0, cyaw=0, cy=0, cz=0, abre=34, frente=0, lequea=0, cauda=12, est=1.03, olhos=.5, cristaa=0, solto=0), "suave"), (1.56, dict(y=-.04, pit=5, rol=4 * s, cpit=8, abre=12, cauda=2, olhos=.9, est=.97)),
        (1.76, dict(rol=0, y=-.04, pit=2, est=.965, abre=12, cristaa=9, cauda=6, cpit=8, olhos=1)), (2.5, dict(y=-.02, abre=16, cristaa=11, cauda=7, est=.985)), (2.7, dict(y=.06, pit=-4, ppit=-4, est=1.035, abre=3, cristaa=4, cauda=9, cpit=-8, olhos=0), "sai"),
        (D, mais(j.pose, dict(y=0, pit=0, ppit=0, est=1, abre=0, cristaa=0, cauda=0, cpit=0)))], passo=0)
    f = 5.6 - 1.6 * j.peso; de = 1.72; c.rol += 9 * treme(t, f, de + .1, de + .84) + 12 * s * treme(t, 4, .5, .95); c.crol += 12 * treme(t, f, de, de + .7); c.cauday += 22 * treme(t, f, de + .2, de + .96); c.mais("leque", yaw=14 * treme(t, f, de + .3, de + 1.0))
    for q, z in (("d", 1), ("e", -1)): c.a[q]["abre"] += 10 * treme(t, f, de + .05, de + .8, fase=.1 * z) + 22 * treme(t, 4, .5, 1.0)
    w = K(t, [(0, 1), (.78, 1), (1.22, 0)]); c.assenta = w; _mole(c, e, j, w, s); c.firme = K(t, [(0, 0), (1.0, 0), (1.6, .4), (D, .7)]); c.firme_y[:] = 0; return c
