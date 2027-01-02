"""Os movimentos do dia a dia que ficam em laço: parado, andar, correr, voar, dormir, deitado."""
import random, zlib
import numpy as np
from esqueleto import MULETA
import mar
from curvas import K, F, onda, pulso, pulso_laco, treme
from poses import poses, mais, vezes

TAU = 2 * np.pi

def sorte(e, nome): return random.Random(zlib.crc32(f"{e.id}/{nome}".encode()))

# ------------------------------------------------------------------ os pés
def passada(c, j, S, T, beta, alto, puxa=62, fora=0.0, cruza=None, voltas=1):
    """Os dois pés de um ciclo: apoio em velocidade constante (não patina), pé que sobe dobrado e pousa aberto."""
    for k, fase in (("d", 0.0), ("e", .5)):
        f = (voltas * c.t / c.dur + fase) % 1.0; f[-1] = f[0]
        z, y, pit, u, ap = pe_que_anda(f, S, beta, alto, puxa)
        c.p[k]["z"] += z + c.e.adiante[k] / c.e.L; c.p[k]["y"] += y; c.p[k]["pit"] += pit
        c.p[k]["x"] += fora * np.where(ap, 0, np.sin(np.pi * u)) - (j.junta if cruza is None else cruza)
    if c.e.id in MULETA:                                       # três apoios: a asa pousa com o pé do outro lado, um nada antes dele
        q, k = MULETA[c.e.id]; f = (voltas * c.t / c.dur + {"d": .06, "e": .56}[k]) % 1.0; f[-1] = f[0]; z, y, _, _, _ = pe_que_anda(f, S, beta, alto * 1.1, 0); c.q[q]["z"] += z; c.q[q]["y"] += y
    return S / beta / T                                        # velocidade do chão, em L por segundo

def pe_que_anda(f, S, beta, alto, puxa):
    ap = f < beta; u = np.clip((f - beta) / (1 - beta), 0, 1); m = -S / beta * (1 - beta)
    vai = (2 * u**3 - 3 * u**2 + 1) * (-S / 2) + (u**3 - 2 * u**2 + u) * m + (-2 * u**3 + 3 * u**2) * (S / 2) + (u**3 - u**2) * m
    z = np.where(ap, S / 2 - S * f / beta, vai); y = np.where(ap, 0, alto * np.sin(np.pi * u ** .82) ** 1.15)
    b, w = beta, 1 - beta
    pit = F(f, [(0, -13), (.05 * b, -5), (.12 * b, 0), (.5 * b, 0), (.76 * b, 2), (.92 * b, 20), (b, 38), (b + .2 * w, puxa), (b + .52 * w, puxa * .42), (b + .8 * w, -10), (b + .95 * w, -15)], laco=1.0)
    return z, y, pit, u, ap

def pisada(c, j, forca, atraso=.0, voltas=1, f0=(0.0, .5)):
    """O peso que chega: o corpo cede quando cada pé pousa e volta."""
    f = voltas * c.t / c.dur; r = np.zeros(c.n)
    for h in f0:
        u = (f - h - atraso) % 1.0; u[-1] = u[0]; r += np.exp(-u * 11) * np.sin(np.minimum(u * 26, np.pi * 3)) * (u < .75)
    c.y -= forca * .07 * r; c.est *= 1 - forca * .035 * r

def bate_asas(c, voltas, amp, meio=0.0, fase=0.0, desce=.42):
    """Bater de asas: desce com força, sobe mais devagar, a ponta atrasa."""
    f = (voltas * c.t / c.dur + fase) % 1.0; f[-1] = f[0]
    onda_ = np.where(f < desce, np.cos(np.pi * f / desce), -np.cos(np.pi * (f - desce) / (1 - desce)))
    g = (f - .1) % 1.0; ponta = np.where(g < desce, np.cos(np.pi * g / desce), -np.cos(np.pi * (g - desce) / (1 - desce)))
    c.asas(abre=meio + amp * onda_, lequea=0) if False else None
    for k in "de":
        c.a[k]["abre"] += meio + amp * onda_; c.a[k]["leque"] += amp * .34 * (ponta - onda_ * .2); c.a[k]["torce"] += amp * .14 * np.gradient(onda_, c.t) / (np.abs(np.gradient(onda_, c.t)).max() + 1e-9)
        c.a[k]["varre"] += amp * .1 * ponta
    return onda_

# ------------------------------------------------------------------ andar
def andar(e, j):
    T = j.t_andar; c = e.cena("walk", T, laco=True)
    if j.anda == "paira": return paira(c, e, j, frente=1.0)
    if j.anda in mar.ESTILOS: poses(c, [(0, j.pose)]); return mar.nadar(c, e, j)
    f = c.t / T; S = j.passo; beta = j.apoio; poses(c, [(0, j.pose)])
    v = passada(c, j, S, T, beta, j.alto, fora=.05); q = j.quica
    c.y += -.05 - .015 * j.peso + .045 * q * np.cos(4 * np.pi * (f - .335)) + .008 * q * np.cos(8 * np.pi * (f - .1))
    pisada(c, j, max(0, j.peso - .35) * .9)
    c.x += .085 * j.ginga * np.sin(TAU * (f - .05))
    c.rol += 4.2 * j.ginga * np.sin(TAU * (f - .03))
    c.yaw += -5.0 * j.reb * np.cos(TAU * f)
    c.pit += j.tronco + 1.8 * q * np.cos(4 * np.pi * (f - .1))
    c.pyaw += 6.5 * j.reb * np.cos(TAU * (f - .03)); c.prol += -2.4 * j.ginga * np.sin(TAU * (f - .07)); c.ppit += -1.5 * q * np.cos(4 * np.pi * (f - .16))
    # cabeça de galinha: empurra para a frente no duplo apoio e fica parada no ar enquanto o corpo passa por baixo
    amp = min(S / beta * .27 * e.L / e.cab_h, .2 * j.cabeceio); g = (2 * f) % 1; g[-1] = g[0]
    vai = F(g, [(.02, -.55), (.12, .25), (.22, .84), (.30, 1.0), (.36, .90), (.62, -.05), (.84, -.84), (.90, -1.0), (.96, -.88)], laco=1.0)
    c.cz += amp * vai; c.ppit += 2.6 * j.cabeceio * vai      # o peito leva parte: o pescoço não abre vão
    c.cy += -.05 * j.cabeceio * F(g, [(.0, .3), (.1, 1), (.26, 0), (.6, .1), (.9, 0)], laco=1.0)
    c.cpit += j.queixo + 5 * j.cabeceio * F(g, [(.0, .6), (.12, 1), (.3, -.6), (.6, 0), (.9, -.2)], laco=1.0)
    c.crol += 1.6 * j.ginga * np.sin(TAU * (f - .1))
    c.firme[:] = .93; c.firme_y[:] = .85
    for k, s in (("d", 1), ("e", -1)):
        c.a[k]["frente"] += j.braco * 9 * -s * np.cos(TAU * (f - .04)) - j.asa_tras * 14
        c.a[k]["abre"] += 2.5 + 2.2 * q * np.cos(4 * np.pi * (f - .22))
        c.a[k]["leque"] += 1.8 * q * np.cos(4 * np.pi * (f - .30))
    c.cauda += 2 + 3.2 * q * np.cos(4 * np.pi * (f - .20)); c.cauday += 7 * j.reb * np.cos(TAU * (f - .10)); c.caudar += 3 * j.ginga * np.sin(TAU * (f - .16))
    if e.quatro: patas_da_frente(c, S, beta, j.alto * .8)
    if e.capa: toga(c, f, 1.0)
    if e.caida: manca(c, f)
    if j.anda == "conves": conves(c, f)
    if j.anda == "duro":                                     # anda de braço esticado, perna que não dobra e tranco em cada passo
        for k, s in (("d", 1), ("e", -1)): c.a[k]["frente"] += 58 + 5 * np.sin(TAU * f + s); c.p[k]["pit"] *= .35
        c.crol += 7 * np.sin(TAU * (f - .12)); c.firme[:] = .4
    c.vento = 6 if j.corre in ("ninja", "desliza") else 3
    c.velocidade = v; c.copiar("walk", e.efeitos)
    return c

def toga(c, f, forca):
    """A capa de quem anda: uma ponta vem presa na frente do corpo, como toga; a outra balança ao contrário da perna e chega depois dela."""
    a, b = c.a["d"], c.a["e"]; c.sopro = 1.1 * forca
    a["frente"] += -7 - 8 * forca * np.cos(TAU * (f - .17)); a["abre"] += 7 + 4 * np.cos(4 * np.pi * (f - .3)); a["leque"] += 3.5 * np.cos(4 * np.pi * (f - .42)); a["varre"] += 3 * np.cos(TAU * (f - .22))
    b["frente"] += 27 + 4.5 * forca * np.cos(TAU * (f - .2)); b["abre"] += -7 + 2.5 * np.cos(4 * np.pi * (f - .33)); b["leque"] += 3 * np.cos(4 * np.pi * (f - .45)); b["mao"] += 24

def manca(c, f):
    """Quem arrasta uma asa morta: o corpo cai para o lado dela, aquele passo pesa mais, e a espada do outro lado risca o chão no tempo contrário."""
    g = (f - .5) % 1.0; g[-1] = g[0]; p = np.exp(-g * 7) * np.sin(np.minimum(g * 16, np.pi)); c.rol += -2.6 - 3.0 * p; c.y -= .05 * p; c.crol += 2.2 + 1.5 * p; c.cpit += 4 * p; c.est *= 1 - .02 * p
    c.a["d"]["frente"] += 9 * np.cos(TAU * (f - .1)); c.a["d"]["abre"] += 3 + 3 * np.cos(TAU * (f - .3)); c.mais("capa", pit=5 + 5 * np.cos(4 * np.pi * (f - .25)), yaw=4 * np.sin(TAU * (f - .2))); c.mais("franjas", pit=6 * np.cos(4 * np.pi * (f - .38)), yaw=6 * np.sin(TAU * (f - .32)))

def conves(c, f, forca=1.0):
    """Pernas de mar: o corpo balança como num convés e a capa chega depois dele. A pinça vai na frente, abrindo e fechando no compasso do passo, e a barbatana rema ao contrário."""
    d, p = c.a["d"], c.a["e"]; p["frente"] += 20 + 8 * forca * np.cos(TAU * (f - .58)); p["abre"] += 5 + 2.5 * np.cos(4 * np.pi * (f - .3)); p["dobra"] += 6 * np.cos(TAU * (f - .7)); c.tenaz += .15 + .15 * np.cos(4 * np.pi * (f - .2))
    d["frente"] += -5 - 12 * forca * np.cos(TAU * (f - .08)); d["abre"] += 7 + 4 * np.cos(4 * np.pi * (f - .28)); d["leque"] += 7 * np.cos(4 * np.pi * (f - .42)); c.bravo += .15
    c.mais("capa", pit=6 + 4 * np.cos(4 * np.pi * (f - .28)), yaw=5 * np.sin(TAU * (f - .2))); c.mais("barra", pit=3 + 7 * np.cos(4 * np.pi * (f - .42)), yaw=7 * np.sin(TAU * (f - .34)))

def patas_da_frente(c, S, beta, alto, fase=(.5, 0.0)):
    """Salambrasa: cada pata da frente anda com o pé de trás do outro lado, como lagarto."""
    f0 = c.t / c.dur
    for k, fa in zip("de", fase):
        f = (f0 + fa) % 1.0; f[-1] = f[0]; z, y, _, _, _ = pe_que_anda(f, S, beta, alto, 0)
        c.a[k]["z"] += z; c.a[k]["y"] += y

def paira(c, e, j, frente=0.0, correndo=0.0):
    """Quem não pisa: libélula parada no ar, que avança deitando o corpo. As asas batem depressa demais para contar."""
    f = c.t / c.dur; n = max(1, round(c.dur * 11)); s = np.sin(TAU * (n * f)); s2 = np.sin(TAU * (n * f - .2)); lento = max(1, round(c.dur / 1.6))
    for k in "de": c.a[k]["abre"] += 4 + 22 * s; c.a[k]["torce"] += 9 * s2; c.a[k]["varre"] += 5 * s2 - 8 * frente
    c.y += .035 * np.sin(TAU * lento * f) + .02 * np.sin(TAU * 2 * lento * f + 1); c.x += .03 * np.sin(TAU * lento * f + .7); c.rol += 3 * np.sin(TAU * lento * f + 1.2)
    c.pit += j.tronco * frente + 24 * correndo + 2.5 * np.sin(TAU * lento * f - .6); c.cpit += 3 * frente; c.firme[:] = .9; c.firme_y[:] = .5
    c.cauda += -6 - 6 * np.sin(TAU * lento * f - 1.2) + 10 * correndo; c.cauday += 5 * np.sin(TAU * lento * f - .8); c.vento = 10 * frente + 16 * correndo
    c.velocidade = 1.5 + 2.4 * correndo
    c.copiar(c.nome if c.nome in e.base else "idle", e.efeitos)
    return c

# ------------------------------------------------------------------ virar e trotar: o que fica entre o parado, o andar e a corrida
def virar(e, j):
    """Virou o corpo sem sair do lugar: passinhos de marcar passo, um pé de cada vez, em vez de rodar como estátua no prato."""
    T = float(np.clip(j.t_andar * .8, .5, .84)); c = e.cena("virar", T, laco=True)
    if j.anda == "paira": return paira(c, e, j)
    if j.anda in mar.ESTILOS: c = e.cena("virar", j.t_andar, laco=True); poses(c, [(0, j.pose)]); return mar.nadar(c, e, j)
    f = c.t / T; poses(c, [(0, j.pose)])
    passada(c, j, .1, T, .62, max(.24, j.alto * .8), puxa=30, fora=.07); q = j.quica
    if e.quatro: patas_da_frente(c, .1, .62, .2)
    c.y += -.05 + .03 * q * np.cos(4 * np.pi * (f - .335)); pisada(c, j, max(0, j.peso - .35) * .7)
    c.x += .1 * j.ginga * np.sin(TAU * (f - .05)); c.rol += 4.5 * j.ginga * np.sin(TAU * (f - .03)); c.prol += -2.4 * j.ginga * np.sin(TAU * (f - .07))
    c.yaw += -3 * j.reb * np.cos(TAU * f); c.pyaw += 3.5 * j.reb * np.cos(TAU * (f - .03)); c.pit += j.tronco * .5
    c.cpit += j.queixo; c.firme[:] = .95; c.firme_y[:] = .85
    for k in "de": c.a[k]["abre"] += 4 + 2.5 * q * np.cos(4 * np.pi * (f - .22))
    if e.capa: toga(c, f, .6)
    if j.anda == "conves": conves(c, f, .5)
    c.cauda += 2 + 2 * q * np.cos(4 * np.pi * (f - .20)); c.cauday += 6 * j.reb * np.cos(TAU * (f - .10))
    if j.anda == "duro":
        for k in "de": c.a[k]["frente"] += 58; c.p[k]["pit"] *= .35
    c.copiar("walk", e.efeitos)
    return c

def trotar(e, j):
    """O passo do meio: mais depressa que o andar e sem se atirar como na corrida. A velocidade dele fica no meio das outras duas."""
    if j.anda == "paira": return paira(e.cena("trote", j.t_corre, laco=True), e, j, frente=1.0, correndo=.45)
    if j.anda in mar.ESTILOS: c = e.cena("trote", (j.t_andar * j.t_corre) ** .5, laco=True); poses(c, [(0, j.pose)]); return mar.nadar(c, e, j)
    w = .55; T = float(np.clip(j.t_andar * .68, .42, .74)); beta = .5; alvo = (j.passo / j.apoio / j.t_andar * v_corrida(e, j)) ** .5
    S = alvo * beta * T
    S = min(S, 1.7)
    if S < 1.0: T = float(np.clip(T * S, .36, T)); S = max(.8, alvo * beta * T)
    if j.corre == "muleta": S, beta, T = .92, .54, 1.05
    c = e.cena("trote", T, laco=True); f = c.t / T; tipo = j.corre; poses(c, [(0, j.pose)]); q = .5 * j.quica + .5; curto = e.L < .28 * e.H
    alto = (.75 if curto else .46) if tipo == "pulinho" else .34 if j.anda in ("desliza", "duro") else .42
    v = passada(c, j, S, T, beta, alto, puxa=70, fora=.03)
    c.y += -.05 + .06 * q * (1.7 if curto else 1) * np.cos(4 * np.pi * (f - .5)); pisada(c, j, .2 + .9 * j.peso)
    c.pit += j.tronco * .6 + w * {"ninja": 26, "duro": 9, "desliza": 15, "arrasta": 20, "pulinho": 7, "quatro": 0, "capa": 18, "carga": 15}.get(tipo, 12) + 2.4 * q * np.cos(4 * np.pi * (f - .18))
    c.x += .07 * j.ginga * np.sin(TAU * (f - .05)); c.rol += 4 * j.ginga * np.sin(TAU * (f - .03)); c.prol += -2 * j.ginga * np.sin(TAU * (f - .07))
    c.yaw += -6 * j.reb * np.cos(TAU * f); c.pyaw += 8 * j.reb * np.cos(TAU * (f - .03)); c.ppit += -3 - 2 * q * np.cos(4 * np.pi * (f - .22))
    c.cz += .05 + .07 * j.cabeceio * np.cos(4 * np.pi * (f - .2)); c.cpit += j.queixo * .5 + 2.2 * np.cos(4 * np.pi * (f - .14)); c.crol += 1.4 * j.ginga * np.sin(TAU * (f - .1))
    c.firme[:] = .92; c.firme_y[:] = .8
    for k, s in (("d", 1), ("e", -1)):
        a = c.a[k]
        if j.anda == "duro": a["frente"] += 66 + 7 * np.sin(4 * np.pi * f + s); a["abre"] += 3; c.p[k]["pit"] *= .5
        elif tipo == "arrasta": a["frente"] += -10 + 6 * np.sin(TAU * (f - .1)); a["abre"] += 9 + 3 * np.cos(4 * np.pi * (f - .3))      # a espada vem atrás, riscando o chão
        elif tipo == "ninja": a["frente"] += -36 + 4 * np.sin(4 * np.pi * f + s); a["abre"] += 8 + 3 * np.cos(4 * np.pi * (f - .26)); a["leque"] += 5 * np.cos(4 * np.pi * (f - .36))
        elif tipo == "capa": a["frente"] += -24 + 5 * np.sin(4 * np.pi * (f - .1) + .5 * s); a["abre"] += 24 + 5 * np.cos(4 * np.pi * (f - .3)); a["leque"] += 3 + 5 * np.cos(4 * np.pi * (f - .42)); c.sopro = 1.8
        elif tipo == "carga": na_carga(c, a, k, f, .55)
        elif tipo == "pulinho": a["abre"] += 20 + 15 * np.cos(4 * np.pi * (f - .4)); a["leque"] += 7 * np.cos(4 * np.pi * (f - .5))
        else: a["frente"] += -8 - 16 * j.braco * s * np.cos(TAU * (f - .04)); a["abre"] += 8 + 5 * q * np.cos(4 * np.pi * (f - .34)); a["leque"] += 3 + 4 * q * np.cos(4 * np.pi * (f - .44))
    if e.quatro: patas_da_frente(c, S, beta, .42)
    c.cauda += 5 + 4.5 * q * np.cos(4 * np.pi * (f - .30)); c.cauday += 8 * j.reb * np.cos(TAU * (f - .11)); c.caudar += 3 * j.ginga * np.sin(TAU * (f - .16)); c.cristaa += -3
    c.vento = {"ninja": 14, "desliza": 13, "capa": 12}.get(tipo, 9); c.velocidade = v; c.copiar("walk", e.efeitos)
    return c

# ------------------------------------------------------------------ correr
def ritmo_da_corrida(e, j):
    """(passada, parte no chão, segundos) da corrida deste galeto."""
    T = j.t_corre; tipo = j.corre; curto = e.L < .28 * e.H     # perna de primeira forma
    S = {"ave": 1.75, "capa": 1.9, "ninja": 1.9, "duro": 1.3, "desliza": 1.5, "pulinho": 2.3 if curto else 1.7, "arrasta": 1.6, "carga": 1.55}[tipo]; beta = {"ave": .42, "capa": .38, "ninja": .38, "duro": .52, "desliza": .46, "pulinho": .42, "arrasta": .46, "carga": .46}[tipo]
    if e.bloco:                                                # galeto alto não precisa de passada de avestruz: a corrida natural fica perto da que o jogo pede
        v = S / beta / T * e.L * e.bloco; alvo = 5.4
        if v > alvo: S = max(1.3, S * (alvo / v) ** .55); v = S / beta / T * e.L * e.bloco
        if v > alvo: T = min(.62, T * (v / alvo) ** .8)
    return S, beta, T

def v_corrida(e, j):
    """A velocidade da corrida, em alturas de perna por segundo."""
    if j.corre == "quatro": return 2.0 / .36 / j.t_corre
    if j.corre == "muleta": return 1.1 / .44 / j.t_corre
    if j.corre == "bola": return TAU * raio_da_bola(e)[0] / e.L / j.t_corre
    S, beta, T = ritmo_da_corrida(e, j); return S / beta / T

def correr(e, j):
    T = j.t_corre; tipo = j.corre
    if j.anda in mar.ESTILOS: c = e.cena("corrida", T, laco=True); poses(c, [(0, j.pose)]); return mar.nadar(c, e, j)
    if tipo in ("paira", "bola", "quatro"):
        c = e.cena("corrida", T, laco=True)
        return paira(c, e, j, frente=1.0, correndo=1.0) if tipo == "paira" else bola(c, e, j) if tipo == "bola" else galope(c, e, j)
    if tipo == "muleta": return galope_de_tres(e, j)
    curto = e.L < .28 * e.H; S, beta, T = ritmo_da_corrida(e, j); c = e.cena("corrida", T, laco=True); f = c.t / T
    alto = {"ave": .56, "capa": .54, "ninja": .5, "duro": .4, "desliza": .4, "arrasta": .42, "carga": .46, "pulinho": 1.0 if curto else .6}[tipo]; q = {"ave": 1.0, "capa": .8, "ninja": .55, "duro": .9, "desliza": .35, "arrasta": .8, "carga": .85, "pulinho": 2.4 if curto else 1.3}[tipo] * (.7 + .3 * j.quica)
    v = passada(c, j, S, T, beta, alto, puxa=78)
    poses(c, [(0, j.pose)])
    c.y += {"ninja": -.2, "desliza": -.1}.get(tipo, -.06) + .075 * q * np.cos(4 * np.pi * (f - .46)); pisada(c, j, .35 + .9 * j.peso)
    c.pit += {"ave": 15, "capa": 27, "ninja": 40, "duro": 12, "desliza": 20, "arrasta": 30, "carga": 25, "pulinho": 9}[tipo] + 3 * q * np.cos(4 * np.pi * (f - .16))
    c.x += .05 * j.ginga * np.sin(TAU * (f - .05)); c.rol += (3.2 + (4 if tipo == "pulinho" else 0)) * j.ginga * np.sin(TAU * (f - .03)); c.yaw += -7 * j.reb * np.cos(TAU * f); c.pyaw += 9 * j.reb * np.cos(TAU * (f - .03))
    c.ppit += {"ninja": -8, "capa": -7, "desliza": -4, "arrasta": -6, "carga": -6}.get(tipo, -3) - 2.4 * q * np.cos(4 * np.pi * (f - .2))
    c.cz += (.1 if tipo != "duro" else 0) + .05 * j.cabeceio * np.cos(4 * np.pi * (f - .2)); c.cy += -.04; c.cpit += {"ninja": 5, "duro": 4}.get(tipo, 1) + 2.4 * np.cos(4 * np.pi * (f - .12)); c.firme[:] = .92; c.firme_y[:] = .75
    for k, s in (("d", 1), ("e", -1)):
        a = c.a[k]
        if tipo == "ninja": a["frente"] += -74 + 4 * np.sin(4 * np.pi * f + s); a["abre"] += 12 + 3 * np.cos(4 * np.pi * (f - .2)); a["dobra"] += -4; a["leque"] += 8 + 5 * np.sin(4 * np.pi * (f - .1))
        elif tipo == "capa": a["frente"] += -46 + 7 * np.sin(4 * np.pi * (f - .08) + .6 * s); a["abre"] += 30 + 7 * np.cos(4 * np.pi * (f - .3)); a["leque"] += 6 + 7 * np.cos(4 * np.pi * (f - .44)); a["varre"] += -6 + 4 * np.cos(4 * np.pi * (f - .36)); c.sopro = 2.6
        elif tipo == "arrasta": a["frente"] += -16 + 8 * np.sin(TAU * (f - .08)); a["abre"] += 16 + 4 * q * np.cos(4 * np.pi * (f - .3))
        elif tipo == "carga": na_carga(c, a, k, f, 1.0)
        elif tipo == "pulinho": a["abre"] += 34 + 24 * np.cos(4 * np.pi * (f - .36)); a["frente"] += -8; a["leque"] += 10 * np.cos(4 * np.pi * (f - .46))
        elif tipo == "duro" and j.anda == "duro": a["frente"] += 74 + 8 * np.sin(4 * np.pi * f + s); a["abre"] += 4
        elif tipo == "desliza": a["frente"] += -34 + 3 * np.sin(4 * np.pi * f); a["abre"] += 16 + 3 * np.cos(4 * np.pi * (f - .2)); a["leque"] += 8 + 4 * np.cos(4 * np.pi * (f - .3))
        else: a["frente"] += -16 - 20 * j.braco * s * np.cos(TAU * (f - .04)); a["abre"] += 13 + 7 * q * np.cos(4 * np.pi * (f - .3)); a["leque"] += 6 + 6 * q * np.cos(4 * np.pi * (f - .4))
    c.cauda += {"ninja": 6, "duro": 4}.get(tipo, 9) + 5 * q * np.cos(4 * np.pi * (f - .28)); c.cauday += 9 * j.reb * np.cos(TAU * (f - .12)); c.cristaa += -7
    c.olhos += .12; c.vento = {"ninja": 26, "desliza": 22, "capa": 20, "arrasta": 24, "carga": 20, "duro": 10}.get(tipo, 16)
    c.velocidade = v; c.copiar("corrida", e.efeitos)
    return c

def galope_de_tres(e, j):
    """Nidhárok: atira a asa de apoio para a frente, puxa o corpo por cima dela e empurra com as duas pernas; a asa erguida rema no alto."""
    T = j.t_corre; c = e.cena("corrida", T, laco=True); f = c.t / T; S = 1.1; beta = .44; poses(c, [(0, j.pose)]); q = MULETA[e.id][0]
    for k, fa in (("d", 0.0), ("e", .13)):
        g = (f + fa) % 1.0; g[-1] = g[0]; z, y, pit, _, _ = pe_que_anda(g, S, beta, .42, 58); c.p[k]["z"] += z + e.adiante[k] / e.L; c.p[k]["y"] += y; c.p[k]["pit"] += pit * .8
    g = (f + .52) % 1.0; g[-1] = g[0]; z, y, _, _, _ = pe_que_anda(g, S, beta, .6, 0); c.q[q]["z"] += z + .12; c.q[q]["y"] += y
    c.y += -.06 + .11 * np.cos(TAU * (f - .66)); c.pit += 7 - 6.5 * np.cos(TAU * (f - .2)); c.ppit += 4 * np.cos(TAU * (f - .34)); c.rol += 4 * np.sin(TAU * (f - .1)); c.est *= 1 + .025 * np.cos(TAU * (f - .66)); c.yaw += 3 * np.sin(TAU * (f - .3))
    c.cz += .12 + .1 * np.cos(TAU * (f - .4)); c.cy += -.12 + .07 * np.cos(TAU * (f - .2)); c.cpit += 5 + 4 * np.cos(TAU * (f - .3)); c.bico += 7 + 5 * np.cos(TAU * (f - .45)); c.firme[:] = .85; c.firme_y[:] = .55
    o = "e" if q[0] == "d" else "d"; c.a[o]["abre"] += 8 + 15 * np.cos(TAU * (f - .62)); c.a[o]["frente"] += -6 - 11 * np.cos(TAU * (f - .5)); c.a[o]["leque"] += 6 * np.cos(TAU * (f - .74))
    c.cauda += 7 + 9 * np.cos(TAU * (f - .46)); c.cauday += 7 * np.sin(TAU * (f - .15)); c.cristaa += -6; c.vento = 14; c.velocidade = S / beta / T; c.copiar("corrida", e.efeitos); return c

def galope(c, e, j):
    """Salambrasa: galope de lagarto, a espinha dobra e estica; as patas de trás empurram juntas, as da frente recebem."""
    T = c.dur; f = c.t / T; S = 2.0; beta = .36
    for k, fa in (("d", 0.0), ("e", .12)):
        g = (f + fa) % 1.0; g[-1] = g[0]; z, y, pit, _, _ = pe_que_anda(g, S, beta, .6, 60); c.p[k]["z"] += z; c.p[k]["y"] += y; c.p[k]["pit"] += pit * .7
    patas_da_frente(c, S, beta, .5, fase=(.5, .62))
    c.y += .05 + .16 * np.cos(TAU * (f - .62)); c.pit += -9 * np.cos(TAU * (f - .16)); c.ppit += 6 * np.cos(TAU * (f - .3)); c.est *= 1 + .05 * np.cos(TAU * (f - .62))
    c.cpit += 4 * np.cos(TAU * (f - .22)); c.cz += .04 * np.cos(TAU * (f - .3)); c.firme[:] = .8; c.firme_y[:] = .5; c.yaw += 4 * np.sin(TAU * f)
    c.cauda += 10 + 13 * np.cos(TAU * (f - .4)); c.cauday += 10 * np.sin(TAU * (f - .1)); c.cristaa += -6; c.vento = 18
    c.velocidade = S / beta / T; return c

def na_carga(c, a, k, f, forca):
    """O capitão em carga: a pinça aberta na frente como proa de navio, a barbatana deitada para trás e a capa inteira no vento."""
    if k == "e": a["frente"] += forca * 66 + 6 * forca * np.sin(4 * np.pi * (f - .1)); a["abre"] += 8 + 3 * np.cos(4 * np.pi * (f - .3)); a["dobra"] += -6 * forca; c.tenaz += .35 * forca + .25 * forca * np.cos(4 * np.pi * (f - .2)); return
    a["frente"] += -40 * forca + 6 * forca * np.sin(4 * np.pi * (f - .08)); a["abre"] += 10 + 20 * forca + 6 * forca * np.cos(4 * np.pi * (f - .3)); a["leque"] += 5 + 8 * forca * np.cos(4 * np.pi * (f - .44)); c.bravo += .7 * forca
    c.mais("capa", pit=27 * forca + 7 * forca * np.cos(4 * np.pi * (f - .24)), yaw=4 * np.sin(TAU * (f - .2))); c.mais("barra", pit=10 * forca + 13 * forca * np.cos(4 * np.pi * (f - .4)), yaw=6 * np.sin(TAU * (f - .32)))

def raio_da_bola(e):
    q = np.concatenate([e.cantos("corpo"), e.cantos("peito") if e.peito else np.zeros((0, 3))]); lo, hi = q.min(0), q.max(0)
    return max(hi[1] - lo[1], hi[2] - lo[2]) / 2 * 1.06, (lo + hi) / 2

def bola(c, e, j):
    """Taturicó vira bola e rola: a cabeça, as pernas e o rabo entram no casco, e o casco gira no chão sem patinar."""
    T = c.dur; f = c.t / T; c.molas = 0
    raio, meio = raio_da_bola(e); c.centro = meio
    c.pit += 360 * f; c.y += (raio + e.chao - meio[1]) / e.L + .05 * np.abs(np.sin(TAU * f))
    for k in "de": c.solto[k][:] = 1; c.p[k]["y"] += .5; c.p[k]["z"] += .1; c.p[k]["pit"] += -40; c.a[k]["abre"] += -4
    c.firme[:] = 0; c.firme_y[:] = 0; c.cz += -.8; c.cy += -.55; c.cpit += 40; c.cauda += 20; c.olhos += 1
    for n in [x for k in "de" for x in e.perna[k] if x] + [x for x in (e.crista, e.cauda) if x]: c.tam[n] = .3
    c.velocidade = TAU * raio / e.L / T
    return c

# ------------------------------------------------------------------ parado
def olhares(c, e, j, nome="idle", amp=1.0, de=.3, ate=None, mexe=None):
    """Cabeça de ave: fica imóvel, muda num tranco curto, fica imóvel de novo. O nobre vira devagar."""
    r = sorte(e, nome); ate = c.dur - .3 if ate is None else ate; t = de + r.random() * .5; y, p, l = [(0, 0)], [(0, 0)], [(0, 0)]; n = .35 + .65 * j.nervo
    passo_t = lambda: .1 + .5 * j.nobre + .05 * r.random(); lado = r.choice((-1, 1)); jt = "sai" if j.nobre < .5 else "io"
    while True:
        d = passo_t(); espera = (.4 + 1.5 * r.random()) / n
        if t + d > ate - .5: break
        lado = -lado if r.random() < .72 else lado
        vy = lado * r.uniform(7, 27) * amp; vp = r.uniform(-7, 9) * amp; vl = (r.uniform(-13, 13) if r.random() < .55 else 0) * amp * (1 - .5 * j.nobre)
        for ch, v in ((y, vy), (p, vp), (l, vl)): ch += [(t, ch[-1][1]), (t + d, v, jt)]
        t += d + espera
    d = passo_t()
    for ch in (y, p, l): ch += [(ate - d, ch[-1][1]), (ate, 0, jt)]
    Y, P, R = K(c.t, y), K(c.t, p), K(c.t, l); c.cyaw += Y * .8; c.cpit += P; c.crol += R
    c.pyaw += np.interp(c.t - .06, c.t, Y) * .16; c.cy += -.02 * (np.abs(R) / 13)
    return Y

def respiro(c, j, forca=1.0, voltas=None):
    n = voltas or max(1, round(c.dur / j.t_resp)); s = np.sin(TAU * (n * c.t / c.dur)); s2 = np.sin(TAU * (n * c.t / c.dur - .09)); a = j.respira * forca
    c.est *= 1 + .011 * a * s; c.ppit += -1.5 * a * s; c.y += .008 * a * s; c.cauda += 1.4 * a * s2
    for k in "de": c.a[k]["abre"] += 1.7 * a * (s2 + .6); c.a[k]["leque"] += 1.0 * a * s2

def parado(e, j, nome="idle"):
    base = e.base[nome if nome in e.base else "idle"].duracao; D = j.t_parado or base * (2 if base < 5.2 else 1); c = e.cena(nome, D, laco=True); t = c.t
    if j.anda == "paira": paira(c, e, j); olhares(c, e, j); return assina(c, e, j)
    if j.anda in mar.ESTILOS: poses(c, [(0, j.pose)]); respiro(c, j, .8); mar.nadar(c, e, j, "idle"); olhares(c, e, j); return assina(c, e, j)
    poses(c, [(0, j.pose)]); respiro(c, j); olhares(c, e, j)
    # troca o peso de uma perna para a outra no meio da volta; o pé livre se ajeita
    tr = j.troca; w = K(t, [(0, 0), (.06 * D, 1), (.46 * D, 1), (.54 * D, -1), (.94 * D, -1), (D, 0)])
    c.x += .055 * tr * w; c.rol += 1.9 * tr * w; c.yaw += -2.2 * tr * w; c.prol += -1.4 * tr * w; c.y += -.012 * tr * np.abs(w); c.caudar += 2 * tr * w; c.cauday += 3 * tr * w
    for k, h in (("e", .30 * D), ("d", .77 * D)):
        u = np.clip((t - h) / .42, 0, 1); m = np.sin(np.pi * u) ** 1.2 * (.3 + .7 * j.nervo) * tr
        c.p[k]["y"] += .13 * m; c.p[k]["pit"] += 24 * m; c.y += .006 * m
    if j.anda == "conves":                                   # de pé no porto, o corpo dele ainda está no mar: balança devagar, e o horizonte (a cabeça) fica reto
        m = max(1, round(D / 4)); s, s2 = np.sin(TAU * m * t / D), np.sin(TAU * (m * t / D - .14)); c.rol += 2.3 * s; c.x += .05 * s; c.prol += .9 * s2; c.pit += .9 * np.sin(TAU * (m * t / D - .25)); c.mais("capa", yaw=3.5 * s2, pit=1.5 + 1.5 * s2); c.mais("barra", yaw=5 * np.sin(TAU * (m * t / D - .24)), pit=2 * s)
        c.a["e"]["frente"] += 9 + 2.5 * s2; c.a["e"]["abre"] += 3; c.a["d"]["leque"] += 2.5 * s2
    # o rabo dá uma sacudida de vez em quando
    r = sorte(e, "rabo"); h = D * r.uniform(.6, .8); c.cauday += (5 + 9 * j.nervo) * treme(t, 4.2, h, h + .7); c.cristaa += 5 * pulso(t, h, .3)
    c.firme[:] = .95; c.firme_y[:] = .9; c.copiar(nome if nome in e.base else "idle", e.efeitos)
    return assina(c, e, j)

ASSINA = {}
def assina(c, e, j):
    if not ASSINA: import manias
    if e.id in ASSINA: ASSINA[e.id](c, e, j)
    return c

# ------------------------------------------------------------------ deitar e dormir
def altura_da_barriga(e):
    """Quanto o corpo pode descer até a barriga encostar no chão (em L)."""
    q = [e.cantos(n) for n in ("corpo", e.peito) if n and len(e.cantos(n))]
    y = np.concatenate(q)[:, 1].min() if q else e.C[1]
    return max(0.0, (y - e.chao) / e.L)

def sentado(c, e, j, w=1.0):
    d = altura_da_barriga(e) * .97; c.y += -d * w; g = max(0, d - .3)
    c.pes(z=.12 * g * w); c.est *= 1 - .03 * w
    return d

def dormir(e, j, nome="dormir", acordado=False):
    D = 6.4 if j.t_resp < 2.5 else 7.2; c = e.cena(nome, D, laco=True); t = c.t; n = 2
    s = np.sin(TAU * n * t / D); s2 = np.sin(TAU * (n * t / D - .1)); sentado(c, e, j)
    c.est *= 1 + .022 * j.respira * s; c.pit += 1.0 * s; c.ppit += -2.0 * s
    for k in "de": c.a[k]["abre"] += -2 + 2.4 * s2; c.a[k]["leque"] += 1.4 * s2
    c.cauda += -7 + 2.4 * s2; c.cristaa += -5
    if e.capa: c.asas(frente=18 if not acordado else 0, abre=-4, leque=-4 if not acordado else 0); c.sopro = .5      # dorme embrulhado na capa
    grande = e.cab_h > .4 * e.H
    if acordado:
        c.firme[:] = .95; c.firme_y[:] = .75; olhares(c, e, replace_nervo(j, .6), nome="deitado", amp=.9); c.cpit += 2; c.y += 0
    else:
        c.olhos[:] = 1; c.firme[:] = .45; c.firme_y[:] = 0
        lado = 1 if sorte(e, "dormir").random() < .5 else -1                                      # a cabeça descansa no ombro, um pouco virada
        c.cpit += (14 if grande else 24) + 2.6 * s2; c.cyaw += lado * (12 if grande else 30); c.crol += lado * (6 if grande else 12); c.cy += (-.04 if grande else -.1) - .02 * s2; c.cz += -.03
        h = D * .62; c.crol += lado * 5 * pulso(t, h, .5); c.cy += -.03 * pulso(t, h, .5)            # cochilo que escorrega
        c.a["d" if lado > 0 else "e"]["abre"] += 4
    if j.anda == "conves": c.a["e"]["frente"] += 26; c.a["e"]["abre"] += -3; c.tenaz += .07 * (1 + s2); c.mais("tricornio", pit=0 if acordado else 13, z=0 if acordado else .5); c.mais("capa", pit=4 + 2 * s2); c.cheia *= .86      # abraçado na pinça, de chapéu na cara, com a maré baixa
    if j.anda == "paira": c.y[:] = -altura_da_barriga(e) * 1.0; c.asas(abre=-26, varre=-16); c.cauda += 14
    c.copiar("dormir", e.efeitos)
    return c
def replace_nervo(j, f):
    from dataclasses import replace
    return replace(j, nervo=j.nervo * f)
def deitado(e, j): return dormir(e, j, "deitado", True)

# ------------------------------------------------------------------ no ar
def esvoacar(e, j, nome="esvoacar"):
    """Voo curto de galinha: asa que bate de verdade, corpo que sobe em cada batida, pernas penduradas."""
    if j.anda in mar.ESTILOS: return mar.no_ar(e, j, nome)
    T = .32 + .1 * j.peso if nome == "esvoacar" else round(.5 + .2 * j.peso, 2); c = e.cena(nome, T, laco=True); f = c.t / T
    o = bate_asas(c, 1, 46 if not e.braco["d"] else 34, meio=44 if not e.braco["d"] else 50); sobe = -np.sin(TAU * (f - .02))
    c.y += (.1 + .05 * j.quica) * -np.cos(TAU * (f - .42)); c.pit += 8 - 5 * np.cos(TAU * (f - .2)); c.est *= 1 + .02 * np.cos(TAU * (f - .42))
    for k, s in (("d", 1), ("e", -1)):
        c.solto[k][:] = 1; c.p[k]["y"] += -.06 + .05 * np.sin(TAU * (f - .1 * s)); c.p[k]["z"] += -.22 + .05 * np.sin(TAU * f + s); c.p[k]["pit"] += 38 + 6 * np.sin(TAU * (f - .3))
    c.cpit += 2; c.cz += .05; c.firme[:] = .92; c.firme_y[:] = .8; c.cauda += -6 + 8 * np.cos(TAU * (f - .3)); c.leque += 10; c.vento = 6
    c.copiar(nome if nome in e.base else "idle", e.efeitos)
    return c
def voo(e, j):
    if j.anda == "paira": c = e.cena("voo", 1.6, laco=True); return paira(c, e, j, frente=.6, correndo=.4)
    return esvoacar(e, j, "voo")
