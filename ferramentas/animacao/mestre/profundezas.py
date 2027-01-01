"""A turma do mar: a entrada em cena, a mania e o golpe que só cada um tem. (Como nadam, quicam e se arrastam está em mar.py.)"""
import numpy as np
from curvas import K, pulso, treme
from poses import poses, mais
from palco import de as entra
from manias import mania
from truques import de as golpe
from viver import TAU

BRACOS = [(k, i) for k in "de" for i in (1, 2, 3, 4)]
def bracos(a, canal, *chaves, onde=None, atraso=0.0, espelha=False):
    """Manda nos tentáculos do Polvocó (ou nas nadadeiras de quem as tem no chão), um depois do outro."""
    c = a.c
    for n, q in enumerate(onde or c.q):
        if canal == "ergue": c.ergue[q] = np.clip(c.ergue[q] + np.interp(a.t - n * atraso, a.t, K(a.t, [(0, 0), *chaves])), 0, 1); continue
        s = -1 if espelha and q[1] in "34" else 1; c.q[q][canal] = c.q[q][canal] + s * np.interp(a.t - n * atraso, a.t, K(a.t, [(0, 0), *chaves]))
    return a
def fitas(a, canal, *chaves, fora=False, atraso=.07):
    """Os seis tentáculos da Medusíria; fora = abre em roda."""
    for k, s in (("d", 1), ("e", -1)):
        for i, w in ((1, 1.0), (2, .8), (3, .6)):
            ch = [(h[0], h[1] * (-s * w if fora else 1), *h[2:]) for h in chaves]; a.corrente([f"fita_{k}_{i}", f"fita_{k}_{i}_meio", f"fita_{k}_{i}_ponta"], canal, *ch, atraso=atraso, peso=[1, 1.2, 1.4])
    return a
def incha(a, *chaves):
    """O Baiacó cheio de ar: a bola cresce e os espinhos saltam para fora. 1 = cheio como no clipe aprovado."""
    c, e = a.c, a.e; v = K(a.t, [(0, 0), *chaves]); c.tam["peito"] = c.tam.get("peito", 1.0) * (1 + .42 * v); esp = np.clip((v - .25) / .5, 0, 1)
    for k in "de":
        for i in range(6):
            n = f"defesa_{k}{i}"
            if n not in e.ossos: continue
            q = np.array(e.ossos[n]["pivo"], float) - np.array([0, 6.4, 0]); q = q / np.linalg.norm(q) * 2.5; c.mais(n, x=q[0] * esp, y=q[1] * esp, z=-q[2] * esp)
    return a

# ------------------------------------------------------------------ Tartugalo, o Navegante
@entra("tartugalo", 3.6)
def _(a):   # chega rodando dentro do casco, para, põe a cabeça para fora, olha para os dois lados e cumprimenta com a nadadeira
    casco(a, (.01, 1, "fica"), (1.25, 1), (1.6, 0, "volta")); a.c.yaw += K(a.t, [(0, 0), (1.3, 1080, "sai")]); a.c.gira_pes[a.t < 1.3] = 1; a.c.z += K(a.t, [(0, 0), (.02, -1.3, "fica"), (1.2, 0, "sai")])
    a.p(1.3, rol=0).p(1.42, rol=9, est=.97).p(1.62, rol=-5, est=1.03, cpit=-6, cz=.1).p(1.8, rol=0, est=1).p(2.05, cyaw=34, crol=7).p(2.3, cyaw=34, crol=7).p(2.5, cyaw=-28, crol=-5).p(2.66, cyaw=0, crol=0, pit=-10, y=.06, d_abre=66, d_frente=.25, bico=16).vaivem("d_frente", 2.66, 3.25, 15, 3.4).p(3.25, d_abre=62, pit=-9, bico=8)
def casco(a, *chaves):
    """Cabeça, nadadeiras e rabo somem dentro do casco."""
    v = K(a.t, [(0, 0), *chaves]); c = a.c; c.cz += -.95 * v; c.cy += -.2 * v; c.olhos = np.maximum(c.olhos, v); c.tam["pescoco"] = 1 - .45 * v; c.mais("pescoco", z=-4 * v); c.y += -.2 * v
    for n in ("asa_d", "asa_e", "leme_d", "leme_e", "cauda"): c.tam[n] = 1 - .62 * v
    for q in c.q: c.ergue[q] = np.maximum(c.ergue[q], v)
    for k in "de": c.a[k]["x"] += -.16 * v; c.a[k]["y"] += .1 * v; c.a[k]["abre"] += 26 * v
    c.firme *= 1 - v; return a
@mania("tartugalo", 2.2)          # recolhe a cabeça devagarinho, pensa melhor, e põe de novo para fora com um bocejo
def _(a): a.p(.5, cz=-.34, cpit=8, olhos=1, y=-.02).p(1.0, cz=-.34, olhos=1).p(1.45, cz=.1, cy=.05, cpit=-12, olhos=.5, bico=26, est=1.01).p(1.8, bico=0, cz=.02, cpit=-2, olhos=0)
@golpe("tartugalo", "giro_do_casco", 3.0)
def _(a):   # recolhe tudo, balança para pegar embalo, e vai girando de casco até bater; ricocheteia e sai tonto
    a.p(.3, y=-.02, pit=9, cpit=6, z=-.06, est=.97).p(.48, pit=-3, rol=7).p(.62, rol=-8, pit=2).p(.8, rol=0, z=-.14, est=.95); casco(a, (.22, 0), (.46, 1, "tiro"), (1.95, 1), (2.25, 0, "volta"))
    a.c.yaw += K(a.t, [(0, 0), (.62, 0), (1.2, 620, "entra"), (1.95, 1440, "sai")]); a.c.gira_pes[(a.t > .5) & (a.t < 2.0)] = 1
    a.pulo(.86, 1.18, .1).p(1.16, pit=8, z=.1, est=1.05, rol=0, jeito="tiro").p(1.24, pit=-16, rol=14, z=0, est=.93, jeito="tiro").pulo(1.24, 1.68, .26).p(1.68, pit=5, rol=-10, est=.95).p(1.9, rol=6, pit=0, est=1).treme(1.2, 1.5, 1.5, 19)
    a.p(2.25, rol=0, cpit=-4, est=1.02).vaivem("crol", 2.2, 2.85, 13, 2.6).vaivem("cyaw", 2.2, 2.85, 9, 2.6, .2).p(2.7, est=1, cpit=3)

# ------------------------------------------------------------------ Polvocó, o Mestre do Disfarce
@entra("polvoco", 3.6)
def _(a):   # finge que é pedra no chão, um tentáculo espia, outro espia, e ele estica de uma vez: era eu!
    a.p(.02, y=-.16, est=.72, cpit=8, olhos=1).p(.9, y=-.16, est=.71, olhos=1); bracos(a, "x", (.02, -.14), (1.5, -.14), (1.75, .12, "volta"), (3.2, 0)); bracos(a, "y", (.9, 0), (1.05, .85, "sai"), (1.3, .8), (1.42, 0), onde=["d1"]); bracos(a, "y", (1.15, 0), (1.3, .9, "sai"), (1.5, .85), (1.6, 0), onde=["e1"])
    a.p(1.2, est=.75, cyaw=16, olhos=.4).p(1.5, est=.73, cyaw=-14).p(1.62, y=-.2, est=.66, cyaw=0, olhos=1, jeito="tiro").p(1.86, y=.3, est=1.16, olhos=0, bico=26, cpit=-12, jeito="volta").pulo(1.7, 2.15, .22, .1).p(2.2, y=-.06, est=.9, bico=8).p(2.42, y=.02, est=1.04, crol=12, cpit=-4)
    bracos(a, "pit", (1.7, 0), (1.9, -40), (2.3, 0), espelha=True); bracos(a, "y", (2.35, 0), (2.55, .9, "sai"), (3.1, .8), (3.35, 0), onde=["d1", "e1"]); a.p(3.1, crol=-10, est=1.02).vaivem("crol", 2.5, 3.2, 8, 3)
@mania("polvoco", 1.9)            # conta nos tentáculos: um, dois, três... e perde a conta
def _(a): bracos(a, "y", (.1, 0), (.25, .55, "sai"), (.5, .5), (.65, 0), onde=["d1", "e1", "d2"], atraso=.28); bracos(a, "pit", (.1, 0), (.25, -44), (.5, -40), (.65, 0), onde=["d1", "e1", "d2"], atraso=.28); a.p(.3, cyaw=14, cpit=8).p(.6, cyaw=-14, cpit=8).p(.95, cyaw=18, cpit=6).p(1.25, cyaw=0, cpit=-4, crol=14, olhos=.5, est=.98).p(1.6, crol=14, est=1)
@golpe("polvoco", "camuflagem", 3.0)
def _(a):   # se espreme, estica feito alga e balança com a corrente, os oito tentáculos para cima; quando ninguém mais está olhando... bu!
    a.p(.3, y=-.18, est=.78, cpit=8, olhos=1, jeito="sai").p(.55, y=.0, est=1.14, cpit=-3, olhos=1, jeito="volta").p(2.1, y=.0, est=1.12, olhos=.8)
    a.vaivem("rol", .5, 2.3, 9, .95).vaivem("prol", .5, 2.3, 8, .95, -.16).vaivem("crol", .5, 2.3, 9, .95, -.3)
    alto = ["d1", "e1", "d4", "e4"]; bracos(a, "y", (.3, 0), (.62, 1.25, "volta"), (2.1, 1.2), (2.32, 0, "tiro"), atraso=.03, onde=alto); bracos(a, "pit", (.3, 0), (.62, -70), (2.1, -66), (2.32, 0), espelha=True, atraso=.03, onde=alto); bracos(a, "x", (.3, 0), (.6, -.05), (2.1, -.05), (2.4, 0))
    for n, (k, i) in enumerate(BRACOS): a.c.q[f"{k}{i}"]["yaw"] += 20 * treme(a.t, 1.3, .5, 2.2, 1, some=.2, fase=n * .13); a.c.q[f"{k}{i}"]["x"] += .07 * treme(a.t, .95, .5, 2.2, 1, some=.2, fase=n * .2)
    a.p(2.26, y=-.16, est=.8, olhos=1, jeito="tiro").p(2.44, y=.2, est=1.12, olhos=0, bico=30, cpit=-14, jeito="volta").p(2.7, y=-.03, est=.97, bico=4, cpit=2)

# ------------------------------------------------------------------ Baiacó, o Balão Espinhoso
@entra("baiaco", 3.4)
def _(a):   # vem quicando, prende o ar até quase estourar... e solta, voando em parafuso como bexiga
    for de, ate, h in ((.05, .4, .22), (.46, .82, .3), (.88, 1.2, .18)): a.pulo(de, ate, h)
    a.p(.42, est=.84).p(.5, est=1.06).p(.84, est=.82).p(.94, est=1.05).p(1.22, est=.86).p(1.36, est=1, cpit=-6, bico=14); incha(a, (1.3, 0), (1.5, .35), (1.62, .3), (1.84, .7), (1.94, .64), (2.15, 1.05), (2.3, 1.0), (2.72, 0, "lin"))
    a.treme(1.95, 2.3, 1.5, 20).p(2.2, y=.12, rol=0, olhos=.5).p(2.32, bico=34, pit=-14).pulo(2.3, 2.85, .5); a.c.yaw += K(a.t, [(0, 0), (2.3, 0), (2.85, 720, "sai")]); a.c.rol += 26 * treme(a.t, 3.4, 2.3, 2.85, 1, some=.1); a.p(2.84, pit=10, est=.84, bico=6, jeito="tiro").p(3.0, pit=0, est=1.06, bico=18).p(3.2, est=1, bico=0)
@mania("baiaco", 1.5)             # soluço: incha um pouquinho de susto, e disfarça
def _(a): a.p(.1, est=.98).p(.2, y=.14, est=1.07, olhos=1, bico=14, jeito="tiro").p(.36, y=0, est=.95, bico=0).p(.5, est=1, olhos=0, cyaw=12).p(.84, cyaw=-12).p(.92, y=.17, est=1.09, olhos=1, bico=16, cyaw=0, jeito="tiro").p(1.1, y=0, est=.95, bico=0).p(1.25, est=1, olhos=0)
@golpe("baiaco", "inflar", 3.2)
def _(a):   # puxa o ar em três goles, cada um maior, e os espinhos saltam; fica boiando redondo, de cara brava; o ar escapa num assovio
    incha(a, (.1, 0), (.26, .22, "sai"), (.36, .15), (.5, .5, "sai"), (.6, .42), (.78, 1.12, "volta"), (1.0, 1.0), (2.2, 1.0), (2.62, 0, "lin"))
    a.p(.22, pit=-10, bico=24, est=.96).p(.34, pit=2, bico=6).p(.46, pit=-12, bico=28).p(.58, pit=2, bico=6).p(.7, pit=-16, bico=34, est=.94).p(.82, pit=6, bico=0, est=1.05, y=.24, jeito="tiro").treme(.8, 1.1, 2.0, 21).p(1.1, y=.34, est=1, pit=3).p(2.2, y=.3, pit=3, cpit=4)
    a.vaivem("rol", 1.0, 2.3, 8, .8).vaivem("y", 1.0, 2.3, .06, 1.1).p(2.34, pit=-12, bico=30, y=.3).treme(2.3, 2.64, 2.2, 15).p(2.66, pit=8, y=-.02, bico=10, est=.9).p(2.84, pit=-2, est=1.04, bico=0).p(3.0, est=1, pit=0)

# ------------------------------------------------------------------ Martélion, o Gladiador Oceânico
@entra("martelion", 3.8)
def _(a):   # entra rondando como tubarão, mede o público de ponta a ponta do martelo e bate duas vezes no próprio escudo
    a.c.yaw += K(a.t, [(0, 0), (.02, -150, "fica"), (1.1, 0, "io")]); a.c.x += K(a.t, [(0, 0), (.02, -.7, "fica"), (.55, .5), (1.1, 0)]); a.c.rol += K(a.t, [(0, 0), (.3, 16), (.9, 12), (1.2, 0)]); a.c.gira_pes[a.t < 1.1] = 1
    a.p(1.3, cyaw=34, cpit=6, y=-.04).p(1.6, cyaw=34, crol=-8).p(1.95, cyaw=-34, crol=8).p(2.2, cyaw=-34).p(2.36, cyaw=0, crol=0, pit=-10, ppit=-6, cpit=-16, abre=50, frente=.3, est=1.03).p(2.5, pit=14, ppit=8, cpit=18, frente=.75, abre=16, est=.95, jeito="tiro").p(2.68, pit=-9, ppit=-6, cpit=-14, abre=52, frente=.3, est=1.03)
    a.p(2.82, pit=15, ppit=9, cpit=20, frente=.78, abre=16, est=.94, jeito="tiro").treme(2.5, 2.64, 1.6, 20).treme(2.82, 3.0, 2, 20).p(3.1, pit=-12, ppit=-8, cpit=-22, y=.12, abre=74, frente=0, lequea=14, est=1.05, bico=28, cauda=10, jeito="volta").p(3.45, pit=-11, abre=70, bico=22)
@mania("martelion", 2.0)          # passa o martelo de um lado para o outro, procurando quem está escondido na areia
def _(a): a.p(.4, cyaw=30, cpit=14, crol=-10, pit=5).p(.75, cyaw=32, cpit=15, crol=-10).p(1.25, cyaw=-30, cpit=15, crol=10).p(1.6, cyaw=-31, cpit=14, crol=10)
@golpe("martelion", "golpe_martelo", 3.0)
def _(a):   # duas voltas de arremesso de martelo, cada uma mais depressa, e a cabeçada que desce do alto
    a.p(.3, y=-.06, yaw=30, pyaw=14, cyaw=20, pit=6, abre=20, est=.97, cauday=-16).p(.46, yaw=36, cyaw=26); a.c.yaw += K(a.t, [(0, 0), (.46, 0), (1.12, -720, "entra")]); a.c.gira_pes[(a.t > .46) & (a.t < 1.14)] = 1
    a.p(.62, yaw=0, pyaw=0, cyaw=0, rol=-12, abre=44, pit=10).p(1.0, rol=-16, abre=58, y=.04).pulo(1.0, 1.36, .34).p(1.16, rol=0, pit=-26, ppit=-12, cpit=-28, abre=64, y=.05, est=1.07, cauda=-14, bico=16)
    a.p(1.35, pit=34, ppit=16, cpit=30, y=-.1, cy=-.05, cz=.14, abre=30, frente=-.15, est=.92, cauda=34, cauday=0, bico=0, jeito="tiro").treme(1.34, 1.75, 2.6, 18).p(1.6, pit=32, cpit=28, est=.96).p(1.95, pit=-4, ppit=-4, cpit=-8, y=.04, cz=0, cy=0, abre=36, frente=0, est=1.03, cauda=0).vaivem("cyaw", 1.95, 2.6, 11, 3).p(2.5, pit=2, ppit=0, cpit=3, abre=12, est=1, y=0)

# ------------------------------------------------------------------ Morsgard, o Guardião dos Fiordes
@entra("morsgard", 4.0)
def _(a):   # o velho do gelo: respira fundo, se ergue até onde der, olha de cima e deixa o peso cair; o mundo que se ajeite
    a.p(.6, y=0, pit=3, ppit=4, cpit=12, est=.98, olhos=1).p(.85, cpit=13, olhos=1).p(1.5, pit=-24, ppit=-10, cpit=-10, y=.08, abre=36, frente=.15, est=1.04, olhos=.2).p(1.95, pit=-26, cpit=4, abre=40, cyaw=14).p(2.2, pit=-27, cpit=4, cyaw=-12).p(2.44, pit=6, ppit=5, cpit=10, y=-.03, abre=6, frente=0, est=.93, cyaw=0, jeito="tiro")
    a.treme(2.43, 2.85, 2.2, 15).p(2.7, est=.97, cpit=4).p(3.0, ppit=-8, cpit=-16, bico=28, est=1.03, cy=.05).canta(3.0, 3.5, 1.1).p(3.5, cpit=-15, bico=22).p(3.75, ppit=0, cpit=3, bico=0, est=1, cy=0)
    for k in "de": a.osso(f"leme_{k}", "pit", (1.2, 10), (2.2, 14), (2.44, -18, "tiro"), (2.8, 0))
@mania("morsgard", 2.3)           # alisa a barba com uma nadadeira, cheio de paciência
def _(a): a.p(.5, d_abre=8, d_frente=.8, d_varre=18, cpit=10, crol=-8, olhos=.5, ppit=3).vaivem("d_frente", .5, 1.7, 9, 1.8).p(1.6, d_abre=8, d_frente=.8, d_varre=18, cpit=8, crol=-8, olhos=.8).p(1.95, d_abre=0, d_frente=.1, d_varre=0, crol=0, cpit=-3)
@golpe("morsgard", "impacto_glacial", 3.4)
def _(a):   # se empina inteiro, as nadadeiras no céu, segura... e desaba de barriga: o chão vira gelo
    a.p(.35, y=0, pit=6, ppit=5, cpit=10, est=.96, abre=4).p(.95, y=.14, pit=-38, ppit=-10, cpit=-4, abre=92, frente=.1, est=1.07, bico=14).p(1.3, y=.18, pit=-42, abre=100, cpit=2, bico=24).treme(.95, 1.32, 1.1, 14)
    a.p(1.5, y=-.05, pit=9, ppit=6, cpit=8, abre=58, frente=.55, est=.86, bico=0, jeito="tiro").treme(1.5, 2.1, 3.0, 16).p(1.66, y=.05, est=1.02).p(1.82, y=-.03, est=.95).p(2.2, est=.99, abre=40, frente=.4).p(2.6, pit=-5, ppit=-3, cpit=-8, abre=8, frente=0, est=1.01).vaivem("crol", 2.35, 3.0, 12, 3.2).vaivem("prol", 2.4, 3.05, 5, 3.2, .1).p(3.1, pit=0, ppit=0, cpit=0, abre=0, est=1)
    for k in "de": a.osso(f"leme_{k}", "pit", (.9, 20), (1.3, 24), (1.5, -40, "tiro"), (1.9, -10), (2.4, 0))

# ------------------------------------------------------------------ Medusíria, a Bailarina das Marés
@entra("medusiria", 4.0)
def _(a):   # desce do alto como quem desce do lustre, gira abrindo a saia de tentáculos, e faz a reverência com o chapéu
    a.c.y += K(a.t, [(0, 0), (.02, 1.5, "fica"), (1.5, 0, "suave")]); a.c.yaw += K(a.t, [(0, 0), (.02, -360, "fica"), (1.5, 0, "io")]) + K(a.t, [(0, 0), (1.7, 0), (2.5, 360, "io")]); a.c.gira_pes[a.t < 2.5] = 1
    a.p(.1, abre=60, cpit=10, olhos=1).p(1.3, abre=40, cpit=8, olhos=.8).p(1.6, abre=10, frente=.3, olhos=0, cpit=0, est=.98).p(2.0, abre=70, frente=0, lequea=16, y=.14, est=1.05, cpit=-10, ppit=-6).p(2.5, abre=64, y=.06)
    fitas(a, "rol", (.1, 14), (1.5, 8), (1.7, -6), (2.1, 34), (2.5, 26), (2.9, -4), (3.4, 0), fora=True); a.p(2.95, pit=24, ppit=14, cpit=22, abre=46, frente=.2, lequea=4, y=-.05, est=.98, olhos=1).p(3.35, pit=25, cpit=23, olhos=1).osso("campanula", "pit", (2.9, 10), (3.35, 12), (3.7, 0))
@mania("medusiria", 2.3)          # ajeita o chapéu e dá meia pirueta para conferir a saia
def _(a): a.p(.4, d_abre=78, d_frente=.25, crol=-8, cpit=5).p(.75, d_abre=80, d_frente=.25, crol=-9).p(1.2, d_abre=20, d_frente=0, yaw=34, pyaw=10, cyaw=-10, crol=6, cpit=9, e_abre=22).p(1.65, yaw=34, cyaw=-10, cpit=10)
@golpe("medusiria", "danca_voltaica", 3.6)
def _(a):   # três piruetas subindo, a saia de tentáculos aberta em roda e carregando; para no alto, de braços abertos, e a faísca desce
    a.p(.34, y=-.14, pit=6, ppit=5, cpit=12, abre=8, frente=.35, est=.95, olhos=1); a.c.yaw += K(a.t, [(0, 0), (.34, 0), (.5, -24), (1.8, 1080, "suave")]); a.c.gira_pes[(a.t > .34) & (a.t < 1.82)] = 1
    a.p(.8, y=.18, pit=0, ppit=-4, cpit=-8, abre=52, frente=0, lequea=10, est=1.04, olhos=.6).p(1.6, y=.5, abre=86, lequea=16, est=1.07).p(1.84, y=.54, abre=96, cpit=-26, ppit=-10, olhos=0, bico=20).treme(1.5, 1.95, 1.6, 20)
    fitas(a, "rol", (.34, -10), (.7, 26), (1.3, 52), (1.8, 62), (2.0, -16, "tiro"), (2.5, 6), (3.0, 0), fora=True)
    a.p(2.0, y=.3, pit=16, ppit=10, cpit=4, abre=50, frente=.75, lequea=-4, est=.96, bico=26, jeito="tiro").treme(2.0, 2.5, 2.2, 22).p(2.45, y=.24, pit=14, frente=.7, bico=14).p(2.9, y=.04, pit=0, ppit=0, cpit=0, abre=30, frente=0, lequea=8, est=1.01, bico=0).p(3.2, y=-.03, abre=8, lequea=0, est=.99, cpit=6)

# ------------------------------------------------------------------ Abissolume, a Luz do Abismo
@entra("abissolume", 4.0)
def _(a):   # no escuro, só a lanterna balança; ele se vira devagar, a boca aparece atrás da luz... e abre
    a.p(.02, yaw=140, cpit=6, olhos=1).p(.7, yaw=140, olhos=1).osso("isca", "yaw", (.2, 16), (.6, -18), (1.0, 14), (1.5, 0)).p(1.7, yaw=0, cpit=4, pit=6, olhos=.4, z=-.1).p(2.1, z=-.06, pit=7, olhos=.2, bico=4).p(2.5, z=.1, bico=30, cpit=-8, olhos=0).p(2.72, z=.26, pit=4, cpit=-14, bico=48, abre=60, lequea=12, est=1.05, jeito="tiro")
    a.treme(2.72, 3.2, 2.2, 16).p(3.1, bico=46, abre=54).p(3.3, bico=0, cpit=6, z=.1, est=.97, abre=12, jeito="tiro").osso("isca", "pit", (2.4, 10), (2.72, -30, "tiro"), (3.2, -20), (3.6, 0))
@mania("abissolume", 2.2)         # a própria luz passa na frente do nariz, e ele não resiste
def _(a): a.osso("isca", "yaw", (a.t0 + .3, 20), (a.t0 + .8, -20), (a.t0 + 1.2, 6), (a.t0 + 1.7, 0)).p(.35, cyaw=-10, cpit=-4, bico=6).p(.85, cyaw=12, cpit=-6, bico=14).p(1.12, cyaw=0, cpit=-8, bico=30).p(1.24, cz=.22, cpit=2, bico=0, jeito="tiro").p(1.6, cz=0, crol=10, bico=4)
@golpe("abissolume", "mordida_abissal", 3.2)
def _(a):   # a lanterna hipnotiza: lá, cá, lá... a boca se abre atrás da luz até não caber mais, e fecha
    a.osso("isca", "yaw", (.25, 18), (.6, -20), (.95, 16), (1.25, 0)).osso("isca", "pit", (.5, 8), (1.25, 14), (1.52, -46, "tiro"), (2.1, -20), (2.6, 0)).p(.4, y=-.04, pit=4, z=-.1, cpit=3, abre=6, bico=4).p(1.2, z=-.34, pit=-4, cpit=-10, bico=26, abre=20, est=.97).p(1.5, z=-.42, pit=-10, cpit=-20, bico=52, abre=44, frente=-.2, est=.95, cauda=10)
    a.p(1.72, z=.34, pit=14, ppit=6, cpit=-12, bico=54, est=1.1, abre=20, frente=-.35, cauda=-8, jeito="tiro").p(1.77, z=.4, cpit=12, bico=0, est=.95, jeito="tiro").treme(1.76, 2.0, 2.4, 20).vaivem("cyaw", 1.85, 2.35, 24, 4).vaivem("yaw", 1.85, 2.35, 9, 4, -.1).p(2.3, z=.22, cpit=8).p(2.48, pit=-10, ppit=-8, cpit=-26, bico=22, z=.06, est=1.03, jeito="sai").p(2.64, bico=0, cpit=-20).p(2.9, pit=0, ppit=0, cpit=2, z=0, abre=6, frente=0, est=1)

# ------------------------------------------------------------------ Glacibala, a Ilha Errante
def rabo_baleia(a, *chaves): return a.corrente(["cauda", "curva", "leque"], "pit", *[(t, -v, *r) for t, v, *r in chaves], atraso=.09, peso=[1, 1.2, 1.5])
@entra("glacibala", 4.6)
def _(a):   # emerge: a ilha vem primeiro, depois o resto; suspira pelo alto da cabeça e bate o rabo na água
    a.c.y += K(a.t, [(0, 0), (.02, -1.25, "fica"), (.35, -1.25), (1.9, .16, "suave"), (2.4, 0)]); a.c.desvia = False; a.p(.1, pit=10, cpit=6, olhos=1).p(1.3, pit=-16, cpit=-10, olhos=.6, abre=20).p(1.9, pit=-10, abre=34, est=1.02).p(2.4, pit=3, cpit=4, abre=4, est=.985, olhos=0)
    a.p(2.75, ppit=-4, cpit=-9, est=1.025, bico=18).p(3.1, ppit=0, cpit=2, est=.99, bico=0); rabo_baleia(a, (1.6, 20), (2.4, -14), (3.0, 62), (3.4, 66), (3.6, -40, "tiro"), (4.0, 0)); a.p(3.4, pit=9, cpit=-6).p(3.62, pit=-4, y=.05, jeito="tiro").treme(3.6, 3.95, 1.6, 14).p(4.1, pit=0, y=0)
@mania("glacibala", 2.6)          # respira pelo alto da cabeça e a ilha inteira sobe e desce
def _(a): a.p(.7, est=.985, y=-.03, olhos=.7, cpit=4).p(1.15, est=1.03, y=.05, cpit=-9, bico=14, olhos=0, abre=8).p(1.9, est=1, y=0, cpit=2, bico=0, abre=0)
@golpe("glacibala", "mare_glacial", 4.0)
def _(a):   # mergulha, toma distância e salta como baleia: a ilha inteira no ar, meia torção, e a queda que levanta o mar
    rabo_baleia(a, (.5, -30), (.9, 44), (1.3, -36), (1.7, 20), (2.1, -52, "tiro"), (2.8, 0)); a.p(.5, y=-.1, pit=14, cpit=8, abre=10, est=.98).p(.85, y=-.16, pit=18, z=-.2, frente=-.15, abre=4, est=.95).p(1.14, pit=-30, z=.0, abre=40, frente=.1, est=1.06, jeito="sai").p(1.6, pit=-38, rol=24, abre=86, lequea=10, cpit=-6, bico=20, est=1.05).p(1.86, pit=-8, rol=30, abre=92, est=1.02)
    a.pulo(1.0, 2.1, .62).p(2.1, pit=12, rol=0, y=-.08, abre=54, est=.9, cpit=8, bico=0, lequea=0, jeito="tiro").treme(2.1, 2.9, 3.2, 14).p(2.3, y=.03, est=1.02, pit=4).p(2.5, y=-.04, est=.96).p(2.9, abre=26, pit=-5, cpit=-6, est=1.01, y=0).p(3.5, abre=4, pit=0, cpit=0, est=1)

# ------------------------------------------------------------------ Orcarrasco, o Executor dos Mares
def vapor(a, *chaves):
    """O vapor aprovado da coroa, que cresce quando a pressão sobe."""
    c = a.c; b = a.e.base["briga" if "briga" in a.e.base else "idle"]; g = K(a.t, [(0, 1), *chaves]); am = [b.amostrar(h % b.duracao) for h in a.t]
    for n in a.e.efeitos:
        if n in b.ossos: c.cru[n] = [np.array([q[n][0] for q in am], float), np.array([q[n][1] for q in am], float), np.array([q[n][2] for q in am], float) * g[:, None]]
    return a
def rabo_orca(a, canal, *chaves): return a.corrente(["cauda", "curva", "leque"], canal, *chaves, atraso=.06, peso=[1, 1.1, .9])
@entra("orcarrasco", 4.4)
def _(a):   # o carrasco sobe no palco: de costas, solta o vapor, vira só a cabeça, depois o corpo, e bate a cauda como machado no cepo
    a.p(.02, yaw=170, cyaw=0, cpit=8).p(.7, yaw=170, cpit=10, y=-.05).p(.95, yaw=168, abre=40, frente=-.1, lequea=14, cpit=-8, est=1.03).p(1.4, yaw=150, abre=36, cyaw=40).p(2.0, yaw=0, cyaw=0, abre=18, lequea=0, est=1, cpit=6).p(2.3, y=-.05, pit=8, cpit=10, abre=12)
    a.p(2.62, y=.1, pit=-14, ppit=-6, cpit=-6, abre=52, est=1.04).p(2.86, y=-.14, pit=16, ppit=8, cpit=4, abre=26, frente=.3, est=.93, bico=10, jeito="tiro").treme(2.85, 3.2, 2.4, 16).p(3.2, pit=14, cpit=2).p(3.5, pit=-5, ppit=-6, cpit=-12, abre=64, frente=0, lequea=12, bico=28, est=1.03).canta(3.5, 3.9, 1).p(3.9, abre=58, bico=16)
    rabo_orca(a, "pit", (2.3, 10), (2.62, 54), (2.86, -24, "tiro"), (3.3, 0)); vapor(a, (.6, 1), (.95, 1.9), (1.7, 1.1), (2.86, 1), (3.1, 1.6), (4.0, 1))
@mania("orcarrasco", 2.0)         # estala as asas de basalto, uma e outra, e bufa
def _(a): a.p(.3, d_abre=24, d_frente=.2, rol=3, crol=6).p(.44, d_abre=6, jeito="tiro").p(.8, e_abre=24, e_frente=.2, d_frente=0, rol=-3, crol=-6).p(.94, e_abre=6, e_frente=0, jeito="tiro").p(1.25, rol=0, crol=0, cpit=10, ppit=4, est=.98).p(1.4, cpit=-4, ppit=-3, bico=18, est=1.02, jeito="sai").p(1.65, bico=0)
@golpe("orcarrasco", "erupcao_de_vapor", 4.0)
def _(a):   # se enrola no próprio rabo, a pressão sobe, tudo treme... gira abrindo as asas de basalto e estoura em vapor
    a.p(.5, y=-.16, pit=18, ppit=12, cpit=18, abre=-4, frente=.5, est=.93, olhos=.6).p(1.3, y=-.22, pit=22, cpit=24, frente=.56, est=.88, olhos=1).treme(.5, 1.0, .8, 15).treme(.95, 1.5, 2.2, 20); rabo_orca(a, "pit", (.5, 26), (1.3, 40), (1.5, 34), (2.0, -30, "tiro"), (2.7, 0))
    a.c.yaw += K(a.t, [(0, 0), (1.36, 0), (1.5, 30), (2.0, -360, "suave"), (2.01, -360)]); a.c.gira_pes[(a.t > 1.36) & (a.t < 2.0)] = 1; a.p(1.52, y=-.1, est=.96, abre=20, frente=.2).p(2.0, y=.26, pit=-16, ppit=-14, cpit=-26, abre=92, frente=-.1, lequea=18, est=1.1, olhos=0, bico=38, jeito="volta").treme(2.0, 2.9, 2.6, 18).p(2.8, y=.16, abre=86, bico=30, est=1.05)
    vapor(a, (.5, .6), (1.4, .35), (1.96, .5), (2.1, 3.0, "tiro"), (2.8, 2.5), (3.6, 1)); a.p(3.2, y=-.06, pit=8, ppit=6, cpit=12, abre=14, frente=.1, lequea=0, est=.97, bico=8).p(3.6, pit=0, ppit=0, cpit=0, y=0, abre=4, frente=0, est=1, bico=0)
@golpe("orcarrasco", "execucao", 3.4)
def _(a):   # a cauda vermelha é o machado: recolhe, sobe girando de ponta-cabeça e ela desce na frente, cravada
    a.p(.4, y=-.14, pit=14, ppit=8, cpit=-4, abre=24, frente=-.1, est=.94).p(.62, y=-.2, pit=18, est=.91); a.pulo(.66, 1.5, .8, .1); a.c.pit += K(a.t, [(0, 0), (.66, 0), (1.0, 80, "lin"), (1.22, 150), (1.5, 258, "entra"), (1.58, 250), (2.0, 254), (2.45, 360, "io")]); a.c.firme[:] = 0; a.c.assenta = K(a.t, [(0, 0), (1.44, 0), (1.5, 1), (2.0, 1), (2.2, 0)])
    a.p(.9, pit=0, ppit=0, abre=70, est=1.06, bico=14).p(1.24, abre=84).p(1.5, abre=40, frente=.2, est=.95, bico=0, jeito="tiro").treme(1.5, 1.95, 2.6, 17).p(2.1, abre=46).pulo(2.1, 2.55, .3).p(2.55, y=-.1, pit=6, abre=18, frente=0, est=.95, cpit=4).p(2.85, y=0, pit=-4, ppit=-4, cpit=-8, abre=34, est=1.02).p(3.15, pit=0, ppit=0, cpit=0, abre=2, est=1)
    a.c.sem_mola |= {"cauda", "curva", "leque"}; rabo_orca(a, "pit", (.62, 30), (1.0, 20), (1.24, -30), (1.44, 62, "tiro"), (2.0, 66), (2.5, 10), (2.9, 0))

# ------------------------------------------------------------------ Nidhárok, o Devorador do Abismo
RABO = ["cauda", "cauda_1", "cauda_2", "cauda_3", "cauda_4"]
def goela(a, t0, forca=.16, dura=.9):
    """Alguma coisa desce pelo pescoço: o caroço passa do arco para a base e some no peito."""
    for i, n in enumerate(("arco_cervical", "pescoco", "peito")): a.c.tam[n] = a.c.tam.get(n, 1.0) * (1 + forca * (1, .9, .45)[i] * pulso(a.t, t0 + i * dura * .36, dura * .3))
    return a
def mao(a, canal, *chaves): return bracos(a, canal, *chaves, onde=["d1"])
def solta_mao(a, *chaves): return bracos(a, "ergue", *chaves, onde=["d1"])
@entra("nidharok", 6.0)
def _(a):   # o chão treme; uma mão rasga a terra, procura apoio e puxa o resto do abismo para cima, em dois trancos. Ele abre a asa, e só então ruge
    c = a.c; c.desvia = False; c.agarra = {"d1"}; c.y += K(a.t, [(0, 0), (.02, -2.75, "fica"), (1.15, -2.7), (1.3, -2.9), (1.75, -1.75, "suave"), (2.15, -1.9), (2.35, -2.02), (2.95, .06, "suave"), (3.2, 0)])
    for k in "de": c.solto[k] = np.maximum(c.solto[k], K(a.t, [(0, 0), (.02, 1, "fica"), (2.62, 1), (2.82, 0)]))
    mao(a, "y", (.02, -1.6, "fica"), (.5, -1.5), (.62, .5, "tiro"), (.74, .42), (.9, 0, "entra"), (2.95, 0), (3.1, .3), (3.28, 0, "entra")); mao(a, "z", (.02, .5, "fica"), (2.95, .5), (3.28, 0)); mao(a, "x", (.02, -.1, "fica"), (2.95, -.1), (3.28, 0))
    a.p(.02, e_frente=-.85, jeito="fica").p(.1, pit=-10, cpit=-10, cy=-.4, e_abre=-10, olhos=1).p(1.2, pit=-14, cpit=-16, cy=-.3, rol=-6, e_frente=-.85).p(1.72, e_frente=-.3, pit=10, ppit=4, cpit=-16, cy=.25, cz=.2, rol=8, bico=14, olhos=0, jeito="sai").p(2.12, pit=14, cpit=6, cy=-.1, bico=4, cyaw=-14).p(2.34, pit=17, cyaw=-10).p(2.9, pit=-8, ppit=-4, cpit=4, cy=.2, cz=0, rol=0, cyaw=0, e_abre=14, e_frente=0, est=1.02, jeito="suave").p(3.22, pit=6, y=-.1, cpit=10, cy=-.1, e_abre=-6, est=.975, bico=0)
    a.treme(.15, .62, .7, 21).treme(.9, 1.1, 1.4, 17).treme(2.95, 3.35, 1.8, 15); a.p(3.62, y=-.14, pit=9, cpit=16, cy=-.2, cz=-.2, e_abre=-12, est=.97, olhos=.7).p(3.95, y=.05, pit=-11, ppit=-7, cpit=-20, cy=.55, cz=.3, e_abre=30, e_frente=-.1, est=1.045, bico=42, olhos=0, cauda=14, jeito="volta")
    a.canta(3.95, 5.0, 1.2).treme(3.95, 4.9, 2.0, 17).p(5.0, y=.04, pit=-10, cpit=-17, cy=.5, e_abre=27, bico=36, est=1.035).p(5.3, y=-.05, pit=4, ppit=1, cpit=6, cy=0, cz=.05, bico=6, e_abre=0, e_frente=0, est=.99, cauda=0).p(5.5, bico=0)
    a.corrente(RABO, "yaw", (3.6, 0), (4.0, -46), (4.6, 30), (5.1, -14), (5.6, 0), atraso=.06); c.sem_mola |= {"d1"}
@mania("nidharok", 3.0)           # fareja o chão atrás de raiz, acha, mastiga, e a foice do rabo bate de contente
def _(a): a.p(.7, cpit=24, cy=-1.0, cz=.3, pit=7, ppit=5, bico=5).p(1.05, cpit=26, cy=-1.1, cyaw=9).p(1.35, cyaw=-6, cy=-1.15, bico=14).p(1.55, cyaw=0, cy=-1.2, bico=0).p(2.0, cpit=-4, cy=-.1, cz=0, pit=0, ppit=0, bico=9).vaivem("bico", 1.9, 2.7, 7, 4)
@golpe("nidharok", "ruina_abissal", 5.8)
def _(a):   # finca a mão, arqueia o pescoço e puxa o ar do mundo inteiro; solta varrendo o chão de um lado ao outro, e dá as costas antes de a terra explodir
    mao(a, "z", (.1, 0), (.42, .5, "sai"), (4.3, .5), (4.9, 0)); mao(a, "y", (.1, 0), (.28, .4), (.44, 0, "entra"), (4.3, 0), (4.6, .3), (4.9, 0)); a.treme(.44, .7, 1.6, 17)
    a.p(.42, y=-.2, pit=9, ppit=3, cpit=8, cy=-.2, rol=4, est=.975).p(.9, y=-.16, pit=-2, cpit=-6, cy=.5, cz=-.5, bico=16, e_abre=10, rol=0).p(1.72, y=-.2, pit=-9, ppit=-6, cpit=-15, cy=1.0, cz=-1.0, bico=34, e_abre=30, e_frente=-.14, est=.965, olhos=.45).treme(.7, 1.3, .7, 15).treme(1.2, 1.86, 1.8, 20)
    a.p(1.96, y=-.24, pit=14, ppit=7, cpit=17, cyaw=34, yaw=12, cy=-.25, cz=.75, bico=46, e_abre=20, e_frente=.05, est=1.035, olhos=0, cauda=18, jeito="tiro").p(3.25, y=-.22, pit=13, cpit=15, cyaw=-34, yaw=-12, cy=-.2, cz=.7, bico=44, e_abre=24, jeito="io").treme(1.94, 3.3, 1.9, 21)
    a.p(3.42, y=-.06, pit=-3, ppit=-4, cpit=-10, cyaw=-20, yaw=-5, cy=.5, cz=0, bico=0, e_abre=4, est=1.01, jeito="sai").p(3.85, y=-.03, pit=-2, cpit=3, cyaw=-62, crol=-5, yaw=-16, cy=.4, olhos=.55).treme(3.7, 4.35, 1.3, 15).p(4.35, cyaw=-62, yaw=-16, cy=.38, olhos=.55).p(4.95, y=-.03, pit=2, ppit=0, cpit=2, cyaw=0, crol=0, yaw=0, cy=0, cz=0, e_abre=0, e_frente=0, olhos=0, est=1, cauda=0)
    a.corrente(RABO, "yaw", (.9, 24), (1.8, 50), (2.1, -24, "tiro"), (3.3, 30), (4.2, -10), (5.0, 0), atraso=.05); a.efeitos = [n for n in a.efeitos if n.startswith("efeito")]
@golpe("nidharok", "devorador_de_trevas", 4.8)
def _(a):   # a boca vira um poço: a escuridão em volta escorre para dentro dela; fecha de uma vez, joga a cabeça para trás e engole. Dá para ver descendo
    a.p(.5, y=-.06, pit=-4, ppit=-3, cpit=-6, cy=.4, cz=-.4, est=.985, e_abre=8).p(.85, y=-.24, pit=14, ppit=7, cpit=6, cy=-.5, cz=.5, bico=40, e_abre=34, est=.98, jeito="sai").p(1.95, y=-.26, pit=15, cpit=4, cy=-.45, cz=.35, bico=46, e_abre=40, est=1.0, olhos=.3).treme(.85, 1.5, .8, 14).treme(1.4, 2.05, 2.0, 19).vaivem("crol", .9, 2.0, 7, 1.6)
    a.p(2.06, z=-.12, cz=.05, cy=-.3, cpit=-8, bico=50, pit=10).p(2.22, z=.38, y=-.2, pit=19, ppit=9, cpit=6, cy=-.3, cz=1.0, bico=52, est=1.04, e_abre=10, jeito="tiro").p(2.28, z=.42, cz=.95, bico=0, cpit=14, est=.975, jeito="tiro").treme(2.27, 2.6, 2.6, 18).vaivem("cyaw", 2.34, 2.8, 15, 3.6)
    a.p(2.8, z=.3, cpit=10, cz=.7).p(3.05, z=.1, y=-.03, pit=-8, ppit=-8, cpit=-46, cy=.9, cz=-.2, bico=12, e_abre=20, est=1.02, jeito="sai").p(3.7, cpit=-42, bico=0, olhos=.8).p(4.2, z=0, y=-.07, pit=5, ppit=2, cpit=10, cy=0, cz=0, olhos=.2, e_abre=0, est=.985).p(4.45, bico=12, cpit=6, est=1).p(4.65, bico=0)
    goela(a, 3.15, .2, 1.1); mao(a, "z", (1.95, 0), (2.2, .3, "tiro"), (3.0, .3), (3.5, 0)); mao(a, "y", (1.95, 0), (2.08, .3), (2.22, 0, "entra"), (3.0, 0), (3.25, .25), (3.5, 0)); a.corrente(RABO, "yaw", (.85, 30), (2.0, 40), (2.3, -36, "tiro"), (3.0, 12), (4.2, 0), atraso=.06); a.efeitos = [n for n in a.efeitos if n.startswith("efeito")]
@golpe("nidharok", "guilhotina", 4.2)
def _(a):   # a asa que vive erguida é a lâmina: ele pesa o corpo para trás, mede o pescoço do rival... ela desaba, e volta arrastando
    a.p(.55, yaw=24, pyaw=8, cyaw=-22, pit=-5, ppit=-4, rol=7, y=-.06, e_frente=-.05, e_abre=-6, e_dobra=-34, cy=.2, cz=-.2, est=.99).p(1.15, yaw=29, pyaw=10, cyaw=-27, pit=-9, rol=9, y=.0, e_frente=.06, e_abre=-10, e_dobra=-100, cy=.4, est=1.03).treme(.8, 1.2, .8, 18)
    a.p(1.22, yaw=30, e_frente=.0, e_dobra=-104, y=.02).p(1.38, yaw=-16, pyaw=-10, cyaw=10, pit=20, ppit=9, rol=-8, y=-.34, e_frente=1.2, e_abre=-14, e_dobra=-138, e_varre=42, cy=-.3, cz=.1, cpit=-6, est=.955, bico=18, cauda=24, jeito="tiro").treme(1.37, 1.95, 3.0, 16).p(1.95, yaw=-17, pit=21, e_frente=1.19, e_dobra=-136, e_varre=42, y=-.35, est=.985, bico=4)
    a.p(2.55, yaw=14, pyaw=8, cyaw=-10, pit=10, ppit=2, rol=3, y=-.24, e_frente=1.05, e_abre=6, e_dobra=-120, e_varre=-44, cpit=6, cz=-.1, jeito="suave").p(2.95, yaw=10, pit=-3, rol=2, y=-.03, e_frente=.4, e_abre=20, e_dobra=-50, e_varre=-16, cyaw=0, cpit=0, cy=.1).p(3.5, yaw=0, pyaw=0, pit=2, ppit=0, rol=0, y=-.05, e_frente=0, e_abre=0, e_dobra=0, e_varre=0, cy=0, cz=0, est=.99, cauda=0)
    a.c.crava = {"e"}; a.corrente(RABO, "yaw", (.55, -24), (1.2, -34), (1.42, 44, "tiro"), (2.5, -16), (3.4, 0), atraso=.06)
@golpe("nidharok", "foice", 4.6)
def _(a):   # o rabo de foice varre rente ao chão numa volta inteira; ele para abaixado, e a foice vem de novo, por cima das costas, como ferrão
    a.p(.5, y=-.2, yaw=-26, pyaw=-10, cyaw=22, pit=8, rol=-4, est=.975, cy=-.2).p(.66, yaw=-30, y=-.24); solta_mao(a, (.6, 0), (.74, 1), (1.5, 1), (1.66, 0)); a.giro(.66, 1.6, 1, "suave"); a.p(.9, yaw=0, pyaw=0, cyaw=0, y=-.16, pit=12, rol=7, e_abre=14, d_abre=8, est=1.01).p(1.5, rol=6, y=-.18).p(1.7, y=-.3, pit=16, rol=0, e_abre=0, d_abre=0, cpit=8, cy=-.5, est=.965)
    a.corrente(RABO, "yaw", (.6, -50), (1.1, 76, "sai"), (1.5, 50), (1.9, 0), atraso=.05); a.osso("cauda", "pit", (1.7, 0), (2.1, -12), (2.55, 104, "suave"), (2.72, 96), (2.86, 166, "tiro"), (3.25, 162), (3.95, 0)); a.corrente(RABO[1:], "pit", (.6, 6), (1.1, 16), (1.6, 0), (2.1, -40), (2.55, -112), (2.72, -120), (2.86, -80, "tiro"), (3.25, -82), (3.9, 0), atraso=.02); a.corrente(RABO[1:], "yaw", (1.95, 0), (2.55, 34), (2.86, 50), (3.25, 50), (3.9, 0), atraso=0); a.treme(1.0, 1.35, 1.4, 17)
    a.p(2.1, y=-.38, pit=20, ppit=5, cpit=-4, cy=-.7, bico=0, est=.95).p(2.7, y=-.3, pit=25, ppit=7, cy=-.9, cpit=-6, bico=10).p(2.84, y=-.4, pit=30, cy=-1.0, bico=24, est=.94, jeito="tiro").treme(2.84, 3.25, 2.6, 17).p(3.25, y=-.38, pit=28, bico=10).p(3.85, y=-.04, pit=0, ppit=0, cpit=0, cy=0, bico=0, est=1)
    a.c.sem_mola |= set(RABO)
@golpe("nidharok", "queda_do_abismo", 5.6)
def _(a):   # sobe em três batidas de asa até tapar o céu, para, fecha as duas... e cai
    c = a.c; c.y += K(a.t, [(0, 0), (.62, 0), (.95, .8, "sai"), (1.15, .75), (1.45, 1.65, "sai"), (1.65, 1.6), (1.95, 2.5, "sai"), (2.45, 2.62), (2.56, 2.55), (2.86, -.22, "entra"), (3.5, -.2), (4.3, 0)])
    for k in "de": c.solto[k] = np.maximum(c.solto[k], K(a.t, [(0, 0), (.62, 0), (.68, 1), (2.78, 1), (2.86, 0)]))
    solta_mao(a, (.56, 0), (.66, 1), (2.74, 1), (2.86, 0)); a.p(.5, y=-.3, pit=12, ppit=5, cpit=-4, est=.95, e_abre=-10, cy=-.3)
    for h in (.62, 1.14, 1.64): a.p(h, d_abre=96, e_abre=-20, d_frente=0, e_frente=0, e_dobra=-46, lequea=8, est=.985, pit=7).p(h + .28, d_abre=-4, e_abre=84, d_frente=.25, e_frente=.25, e_dobra=-70, lequea=-6, est=1.035, pit=-6, jeito="sai")
    a.p(2.2, d_abre=92, e_abre=-6, d_frente=-.05, e_frente=-.05, e_dobra=-96, pit=-14, ppit=-8, cpit=-14, cy=.6, cz=.1, bico=40, est=1.03, lequea=10).treme(2.1, 2.5, 1.6, 18).p(2.52, pit=18, cpit=20, cy=0, bico=0, d_abre=40, e_abre=8, e_dobra=-40, lequea=0).p(2.84, pit=54, ppit=10, cpit=16, cz=.5, d_abre=46, d_frente=-.3, e_abre=10, e_frente=-.5, e_dobra=-20, est=1.07, olhos=.4, jeito="entra")
    a.p(2.92, pit=24, ppit=10, cpit=4, y=-.3, cy=-.6, cz=.3, d_abre=0, d_frente=0, e_abre=-6, e_frente=1.12, e_dobra=-104, e_varre=34, est=.9, bico=20, olhos=0, cauda=34, jeito="tiro").treme(2.88, 3.6, 3.4, 14).p(3.5, pit=22, y=-.28, e_frente=1.1, e_dobra=-102, e_varre=34, est=.97, bico=4).p(4.3, pit=-3, ppit=-3, cpit=-4, y=-.02, cy=.2, cz=0, e_frente=.25, e_abre=14, e_dobra=-20, e_varre=0, cauda=4).p(4.9, pit=0, ppit=0, cpit=0, cy=0, e_frente=0, e_abre=0, e_dobra=0, cauda=0, est=1, y=0)
    c.crava = {"e"}; a.corrente(RABO, "pit", (.7, -20), (2.3, 26), (2.84, -34), (3.0, 30, "tiro"), (3.9, 0), atraso=.05)


DERRUBADO = dict(y=-.5, pit=3, rol=7, yaw=5, ppit=5, cpit=10, crol=22, cyaw=-10, cy=-1.75, cz=.55, olhos=1, bico=12, e_frente=104, e_abre=-6, e_dobra=-134, e_varre=24, cristaa=-9)
def _rabo_mole(c, w):
    for i, n in enumerate(RABO): c.mais(n, pit=(-8, -24, -26, -26, -20)[i] * w)
def tomba(e, j):
    """O Devorador cai: aguenta a pancada, as pernas falham uma de cada vez, um último bramido... e desaba em cima da própria mão, a asa erguida vem por último."""
    D = 3.0; c = e.cena("desmaio", D); c.solta_fim = 0; t = c.t; k = DERRUBADO
    poses(c, [(0, {a: 0.0 for a in k}), (.18, dict(pit=-9, cpit=-16, crol=-8, cy=.3, bico=30, e_abre=14, olhos=.2), "tiro"), (.55, dict(y=-.14, pit=6, rol=6, cpit=8, crol=8, cy=-.2, bico=8, olhos=.5)), (.85, dict(y=-.2, rol=-6, pit=4, crol=-10, cy=-.3, olhos=.7)),
        (1.3, dict(y=-.05, pit=-9, ppit=-5, rol=-2, cpit=-26, crol=0, cy=.6, bico=36, e_abre=20, olhos=.3)), (1.48, dict(y=-.06, bico=32)), (1.86, k | dict(e_frente=10, e_abre=20, e_dobra=-20, e_varre=0), "entra"), (1.98, dict(y=k["y"] + .05, cy=k["cy"] + .25)), (2.12, k | dict(e_frente=40, e_abre=10, e_dobra=-60), "entra"), (2.3, k, "entra"), (D, k)], passo=0)
    w = K(t, [(0, 0), (1.45, 0), (1.86, 1, "entra"), (D, 1)]); c.assenta = w; _rabo_mole(c, w); c.y += .05 * pulso(t, 2.34, .08); c.caiu = 1; c.obriga_final = True; c.crava = {"d", "e"}; c.firme[:] = .5; c.firme_y[:] = 0; return c
def ergue(e, j):
    """Volta a si: a mão procura o chão, a asa se arrasta e sobe, ele empurra o mundo para baixo e se sacode."""
    D = 4.0; c = e.cena("levantar", D); t = c.t; k = DERRUBADO
    poses(c, [(0, k), (.35, k | dict(bico=2, olhos=.7)), (.6, k | dict(bico=10, olhos=.95, cpit=14)), (1.0, k | dict(olhos=.2, cy=-1.2, cpit=2, crol=6, e_frente=70, e_abre=12)), (1.35, dict(y=-.42, pit=8, rol=3, cy=-.9, crol=0, cyaw=6, e_frente=50, e_abre=22, e_dobra=-70, olhos=0)), (1.5, dict(y=-.46, pit=10, cy=-1.0)),
        (2.1, dict(y=.03, pit=-7, ppit=-4, rol=0, yaw=0, cpit=-8, cyaw=0, cy=.3, cz=.1, bico=0, e_frente=0, e_abre=16, e_dobra=0, e_varre=0, cristaa=0), "suave"), (2.45, dict(y=-.1, pit=5, ppit=2, cpit=8, cy=-.2, cz=0, e_abre=-4)), (3.3, dict(y=-.04, pit=0, ppit=0, cpit=4, cy=0, e_abre=4, bico=8)), (D, mais(j.pose, dict(y=0, pit=0, ppit=0, cpit=0, cy=0, e_abre=0, bico=0)))], passo=0)
    w = K(t, [(0, 1), (.9, 1), (1.5, .6), (2.1, 0)]); c.assenta = w; _rabo_mole(c, K(t, [(0, 1), (1.0, 1), (2.0, 0)])); f = 3.6; c.rol += 4 * treme(t, f, 2.4, 3.3); c.crol += 10 * treme(t, f, 2.35, 3.2); c.a["e"]["abre"] += 8 * treme(t, f, 2.5, 3.4); c.cauday += 10 * treme(t, f, 2.6, 3.5)
    c.crava = {"d", "e"}; c.firme = K(t, [(0, .5), (2.1, .55), (D, .7)]); c.firme_y[:] = 0; return c
