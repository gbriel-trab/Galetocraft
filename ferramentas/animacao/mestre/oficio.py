"""O trabalho com alma: a Pancada de Mestre, a obra-prima, os gestos de quem trabalha do seu jeito e as palmas de quem viu.

Todos tocam uma vez, com o corpo inteiro, entre um serviço e outro. A pancada bate aos 18 ticks (0,9 s); a obra-prima tem oito batidas, uma a
cada 8 ticks a partir de 0,8 s, e a figura aparece aos 4,6 s. Os números estão também em trabalho/Embalo.java e trabalho/ObraPrima.java."""
import numpy as np
from palco import Palco
from servico import _posto
from curvas import K, pulso, treme
from viver import sorte, TAU

PANCADA, BATIDAS, MOSTRA = .9, [.8 + .4 * i for i in range(8)], 4.6

def trabalho_mestre(e, j):
    """Agacha e junta força, salta de asas abertas, para um instante lá em cima e desce com o corpo todo em cima do bico."""
    a = Palco(e, j, 1.7, "trabalho_mestre", _posto(j)); alto = .34 * (1.15 - .45 * j.peso)
    a.p(.2, y=-.2, pit=10, ppit=7, cpit=14, abre=-3, est=.93, cauda=-9, olhos=.5).p(.3, y=-.22, est=.92).pulo(.34, PANCADA, alto, .2)
    a.p(.46, y=.05, pit=-14, ppit=-12, cpit=-24, cz=-.16, cy=.1, abre=92, lequea=16, est=1.07, cauda=20, leque=18, cristaa=12, bico=18, olhos=0, jeito="sai")
    a.p(.72, pit=-19, ppit=-14, cpit=-29, abre=98, est=1.05, jeito="lin")
    a.p(PANCADA, y=-.2, pit=25, ppit=17, cpit=10, cz=.4, cy=-.02, abre=36, frente=-.18, lequea=0, est=.91, cauda=24, leque=4, cristaa=-8, bico=0, jeito="entra")
    a.p(1.0, est=.95, cz=.36, cristaa=14, abre=42).treme(PANCADA, 1.14, 1.5, 21).p(1.18, y=-.14, pit=19, ppit=12, cpit=8).p(1.46, y=.01, pit=-2, ppit=-3, cpit=-7, cz=0, cy=0, abre=8, frente=0, est=1.015, cauda=4, leque=0, cristaa=0)
    c = a.feito(); c.firme[:] = .25; return c

def jeito_enxuga(e, j):
    """Endireita as costas, passa a asa na testa e sacode o suor fora."""
    a = Palco(e, j, 2.0, "jeito_enxuga"); s = sorte(e, "lado").choice("de"); o = "e" if s == "d" else "d"; z = 1 if s == "d" else -1
    a.p(.28, y=.02, pit=-5, ppit=-5, cpit=-7, est=1.015, bico=10).p(.55, **{s + "_abre": 46, s + "_frente": .92, o + "_abre": 6}, crol=10 * z, cpit=4, cyaw=8 * z, olhos=.9, bico=14)
    a.p(1.02, **{s + "_abre": 66, s + "_frente": .7}, crol=-10 * z, cyaw=-10 * z, olhos=.9).p(1.2, **{s + "_abre": 74, s + "_frente": .05}, crol=0, cyaw=0, yaw=-7 * z, olhos=0, bico=0, jeito="tiro")
    a.p(1.5, y=-.06, pit=4, ppit=3, cpit=5, yaw=0, est=.985, **{s + "_abre": 8, s + "_frente": 0}).p(1.75, y=0, pit=0, ppit=0, cpit=0, est=1)
    a.vaivem(s + "_abre", 1.2, 1.5, 9, 9); return a.feito()

def jeito_admira(e, j):
    """Dá um passo atrás, tomba a cabeça para um lado e para o outro, e faz que sim."""
    a = Palco(e, j, 2.6, "jeito_admira"); z = a.s
    a.p(.35, z=-.2, pit=-5, ppit=-4, cpit=3, y=-.02, pz=-.2, abre=6).p(.62, crol=19 * z, cpit=5, olhos=.35).p(1.0, crol=20 * z).p(1.18, crol=-17 * z, cz=.06, olhos=.1, jeito="sai").p(1.5, crol=-18 * z)
    a.p(1.64, crol=0, cz=0, cpit=-6, ppit=-7, est=1.02, d_frente=.5, e_frente=.5, abre=10, olhos=.6, cristaa=10).p(1.8, cpit=16).p(1.94, cpit=-5).p(2.08, cpit=14).p(2.24, cpit=0, olhos=0, cristaa=0, frente=.1, abre=4)
    return a.feito(.2)

def jeito_chapeu(e, j):
    """As duas asas vão à aba do chapéu: um puxão para a frente, um tapinha em cima e o peito cheio."""
    a = Palco(e, j, 1.9, "jeito_chapeu")
    a.p(.38, frente=.82, abre=34, cpit=12, ppit=4, y=-.04, olhos=.4).p(.6, cpit=18, frente=.86, abre=30, cy=-.05, jeito="tiro").p(.82, cpit=5, cy=0, frente=.8, abre=40)
    a.p(.98, d_abre=60, d_frente=.55, e_abre=8, e_frente=.1, cpit=3).p(1.1, d_abre=42, cpit=10, cy=-.07, est=.985, jeito="tiro").p(1.34, abre=14, frente=-.05, pit=-6, ppit=-8, cpit=-9, cy=0, est=1.03, cauda=12, leque=8, olhos=0, jeito="volta").p(1.6, pit=-4, ppit=-5, cpit=-6, est=1.02)
    return a.feito()

def jeito_barriga(e, j):
    """Olha para a barriga, faz um carinho redondo nela com as duas asas e lambe o bico."""
    a = Palco(e, j, 2.2, "jeito_barriga"); z = a.s
    a.p(.34, cpit=24, ppit=7, pit=-4, frente=.62, abre=2, y=-.04, est=1.02).p(1.25, cpit=24, rol=0).vaivem("d_abre", .34, 1.25, 9, 3.2).vaivem("e_abre", .34, 1.25, 9, 3.2, .5).vaivem("rol", .34, 1.25, 3.5, 1.6)
    a.p(1.45, cpit=-10, crol=12 * z, ppit=-4, bico=24, olhos=.9, frente=.5).p(1.58, bico=4).p(1.7, bico=22).p(1.85, bico=0, olhos=.4, frente=.2)
    return a.feito()

def jeito_espia(e, j):
    """Viu alguma coisa: estica o pescoço, abaixa até quase deitar e espia por baixo, de um lado e do outro."""
    a = Palco(e, j, 2.4, "jeito_espia"); z = a.s
    a.p(.16, cpit=-9, cy=.1, est=1.03, abre=12, cristaa=14, olhos=0, jeito="tiro").p(.5, y=-.3, pit=20, ppit=12, cpit=2, cz=.24, cy=-.1, crol=20 * z, abre=8, frente=-.15, cauda=20, est=.96, cristaa=4, d_pz=.16, e_pz=-.16)
    a.p(.95, crol=22 * z, x=.05 * z).p(1.12, crol=-20 * z, x=-.06 * z, jeito="sai").p(1.55, crol=-21 * z, x=-.06 * z).p(1.74, y=.03, pit=-4, ppit=-5, cpit=-9, cz=0, cy=.06, crol=0, x=0, abre=20, frente=0, est=1.03, cauda=6, bico=18, d_pz=0, e_pz=0, jeito="volta").p(2.05, y=0, pit=0, ppit=0, cpit=0, cy=0, abre=4, bico=0, est=1)
    a.vaivem("cauday", .5, 1.6, 12, 3); return a.feito(.15)

def jeito_estica(e, j):
    """Estica uma asa e a perna do mesmo lado, depois as do outro, depois as duas asas para o alto."""
    a = Palco(e, j, 2.8, "jeito_estica"); s = "d" if a.s > 0 else "e"; o = "e" if s == "d" else "d"; z = a.s
    a.p(.3, x=-.08 * z, rol=-4 * z, y=-.04).p(.72, **{s + "_abre": 72, s + "_lequea": 20, s + "_frente": -.25, s + "_pz": -.4, s + "_py": .12, s + "_ppe": 30, o + "_abre": 2}, x=-.1 * z, rol=-9 * z, cyaw=14 * z, leque=10, olhos=.8)
    a.p(1.0, **{s + "_abre": 76}).p(1.24, **{s + "_abre": 4, s + "_lequea": 0, s + "_frente": 0, s + "_pz": 0, s + "_py": 0, s + "_ppe": 0}, x=.08 * z, rol=4 * z, cyaw=0, leque=0)
    a.p(1.56, **{o + "_abre": 72, o + "_lequea": 20, o + "_frente": -.25, o + "_pz": -.4, o + "_py": .12, o + "_ppe": 30}, x=.1 * z, rol=9 * z, cyaw=-14 * z, leque=10)
    a.p(1.9, **{o + "_abre": 6, o + "_lequea": 0, o + "_frente": 0, o + "_pz": 0, o + "_py": 0, o + "_ppe": 0}, x=0, rol=0, cyaw=0, y=-.07, est=.97).p(2.2, abre=96, lequea=14, y=.05, est=1.055, pit=-6, ppit=-8, cpit=-18, bico=26, olhos=1, cauda=14, leque=12).p(2.36, abre=100).p(2.6, abre=8, lequea=0, y=-.04, est=.985, pit=2, ppit=0, cpit=4, bico=0, olhos=.2, cauda=0, leque=0)
    return a.feito()

def obra_prima(e, j):
    """A inspiração: a ideia chega como um susto; ele trabalha num fôlego só, um lado e o outro, cada vez mais depressa; para, dá o último toque,
    bem de leve, e abre as asas para mostrar."""
    a = Palco(e, j, 6.2, "obra_prima"); P = _posto(j); z = a.s
    a.p(.16, y=.03, cpit=-14, cy=.14, ppit=-6, est=1.045, abre=34, cristaa=20, cauda=12, leque=10, bico=16, jeito="tiro").p(.42, abre=22, cristaa=14).p(.62, y=-.12, pit=10, ppit=6, cpit=4, cz=-.1, abre=14, cristaa=0, est=.985, bico=0, frente=-.1, cauda=0, leque=0)
    for i, t in enumerate(BATIDAS):                                # oito batidas: bico, asa, bico, asa... o corpo troca de lado a cada uma
        s = z * (1 if i % 2 == 0 else -1); q = "d" if s > 0 else "e"; w = "e" if q == "d" else "d"
        a.p(t - .17, y=-.02, yaw=15 * s, x=.05 * s, pit=0, ppit=-7, cpit=-15, cz=-.2, est=1.02, cauday=14 * s, **{q + "_abre": 74, q + "_frente": -.1, w + "_abre": 16, w + "_frente": .15}, jeito="sai")
        a.p(t, y=-.16, yaw=-13 * s, x=-.05 * s, pit=15, ppit=12, cpit=9, cz=.3, est=.95, cauday=-12 * s, **{q + "_abre": 34, q + "_frente": .7, w + "_abre": 26, w + "_frente": -.15}, jeito="entra")
    a.p(3.92, y=-.02, z=-.14, yaw=0, x=0, pit=-3, ppit=-4, cpit=3, cz=0, est=1.0, cauday=0, abre=10, d_frente=.1, e_frente=.1, crol=17 * z, olhos=.3).p(4.18, crol=17 * z)
    a.p(4.4, z=0, y=-.12, pit=13, ppit=8, cpit=10, cz=.16, crol=0, olhos=0).p(MOSTRA, cz=.3, cpit=16, jeito="sai")               # o último toque, de leve
    a.p(4.72, cz=.22).p(5.02, y=.05, pit=-9, ppit=-11, cpit=-20, cz=0, cy=.1, abre=88, frente=0, lequea=16, est=1.06, cauda=22, leque=18, cristaa=16, bico=28, jeito="volta").p(5.7, abre=80, bico=20, est=1.045, cpit=-17, y=.03).canta(5.05, 5.65)
    c = a.feito(.18); c.firme[:] = .35; return c

def aplaudir(e, j):
    """Bate uma asa na outra, na frente do peito, com pulinhos."""
    a = Palco(e, j, 2.4, "aplaudir"); q = .07 * a.h
    a.p(.28, frente=.78, abre=26, pit=-4, ppit=-5, cpit=-8, bico=14, cauda=8, leque=6, est=1.015).p(2.0, frente=.78, abre=26, cpit=-10, bico=18)
    bat = np.clip((a.t - .3) / .1, 0, 1) * np.clip((2.0 - a.t) / .12, 0, 1) * np.cos(TAU * 4.2 * (a.t - .3))
    for k in "de": a.c.a[k]["abre"] += 17 * bat
    for t in (.5, .98, 1.46): a.pulo(t, t + .3, .07 * (1.3 - .7 * j.peso), .1)
    a.vaivem("crol", .3, 2.0, 8, 1.05); return a.feito()

GESTOS = ("trabalho_mestre", "jeito_enxuga", "jeito_admira", "jeito_chapeu", "jeito_barriga", "jeito_espia", "jeito_estica", "obra_prima", "aplaudir")
