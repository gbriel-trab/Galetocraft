"""Pirococó V8, o mestre da brasa: a entrada em cena, os golpes que só ele tem e o jeito dele de morrer e voltar.

Tudo gira em torno de uma imagem só: o ovo de brasa. Ele se ajoelha embrulhado nas próprias asas, o coração bate lá dentro... e o ovo se abre."""
import numpy as np
from curvas import K, pulso, treme
from poses import poses, mais
from palco import de as entra
from truques import de as golpe
from viver import TAU

# ajoelhado, as duas asas fechadas na frente do corpo, a cabeça enfiada entre elas
OVO = dict(y=-.5, pit=20, ppit=14, cpit=34, cy=-.12, cz=-.1, frente=.5, abre=-16, est=.9, olhos=1, cauda=-26, leque=-10, d_pz=-.3, e_pz=.16)
def voa(a, *chaves, encolhe=.16):
    """Sai do chão e fica lá em cima o tempo que a cena pedir. Chaves (tempo, altura em pernas[, jeito])."""
    c, t = a.c, a.t; v = K(t, [(0, 0), *chaves]); w = np.clip(v / .12, 0, 1); c.y += v
    for k, s in (("d", 1), ("e", -1)): c.solto[k] = np.maximum(c.solto[k], w); c.p[k]["y"] += encolhe * w * (1.5 if k == "d" else .7); c.p[k]["pit"] += 26 * w; c.p[k]["z"] += -.1 * w * (1 if k == "d" else -.3)
    return a
def pulsa(a, *batidas, forca=.05):
    """O coração batendo dentro do ovo: tum-tum."""
    for h in batidas:
        for d, q in ((0, 1), (.13, .6)): p = pulso(a.t, h + d, .05); a.c.est *= 1 + forca * q * p; a.c.crol += 2 * q * p; a.c.a["d"]["abre"] += 7 * q * p; a.c.a["e"]["abre"] += 7 * q * p
    return a
def penas(a, canal, *chaves, lados="de", atraso=.05):
    """As três penas grandes de cada asa, uma depois da outra."""
    for k in lados:
        for i in range(3): a.c.mais(f"penas_{k}{i}", **{canal: (1 if k == "d" else -1) * (1 if canal in ("rol", "yaw") else (1 if k == "d" else -1)) * np.interp(a.t - i * atraso, a.t, K(a.t, [(0, 0), *chaves]))})
    return a
def caudas(a, canal, *chaves, atraso=.06):
    """As três caudas de chama, cada uma com a ponta atrasada."""
    for n, s in (("m", 0), ("d", 1), ("e", -1)): a.corrente([f"cauda_{n}0_brilho", f"cauda_{n}1_brilho"], canal, *[(h[0], h[1] * (s if canal != "pit" else 1), *h[2:]) for h in chaves], atraso=atraso, peso=[1, 1.3])
    return a

@entra("pirococo", 4.8)
def _(a):   # de costas para o mundo, olhos fechados; acende uma asa, acende a outra, três golpes, o chute alto... e a pose da fênix num pé só
    a.c.yaw += K(a.t, [(0, 155), (.95, 155), (1.5, 0, "suave")]); a.c.gira_pes[a.t < 1.52] = 1
    a.p(.02, pit=4, cpit=20, abre=4, frente=-.1, olhos=1, y=-.05).p(.5, pit=-2, cpit=-4, est=1.02, olhos=1).p(.9, pit=5, cpit=10, est=.98, y=-.1, yaw=-10)
    a.p(1.24, yaw=8, abre=58, frente=.1, lequea=12, y=-.08, est=1.03, olhos=0, jeito="sai").p(1.56, yaw=0, y=-.1, abre=12, frente=.62, cpit=6, lequea=0, est=1).p(1.78, frente=.72, abre=-4, pit=12, ppit=6, cpit=16).p(2.02, frente=.72, pit=12, cpit=16)
    a.p(2.16, y=-.2, pit=2, ppit=0, cpit=-4, yaw=20, d_frente=-.15, e_frente=.4, d_abre=20, d_pz=-.2, e_pz=.24).p(2.28, yaw=-26, pyaw=-10, cyaw=24, d_frente=.78, d_abre=4, e_frente=.1, bico=18, jeito="tiro").p(2.46, yaw=-22, d_frente=.68, bico=2).p(2.56, yaw=26, pyaw=10, cyaw=-24, e_frente=.78, e_abre=4, d_frente=.1, bico=18, jeito="tiro").p(2.74, yaw=20, e_frente=.68, bico=2)
    a.p(2.9, yaw=-14, pyaw=0, cyaw=8, frente=.1, abre=34, y=-.16, pit=-4, e_pz=-.06, d_pz=-.24, d_py=0).p(3.06, yaw=-34, cyaw=26, pit=-20, rol=-7, y=.06, d_py=.95, d_pz=.95, d_ppe=-54, abre=52, bico=24, est=1.04, jeito="tiro").p(3.24, yaw=-30, pit=-18, d_py=.86, d_pz=.9).p(3.5, yaw=-6, cyaw=0, pit=-2, rol=0, d_py=.42, d_pz=.06, d_ppe=24, abre=20, bico=0, e_pz=0, x=.06)
    a.p(3.78, yaw=0, y=.04, pit=-7, ppit=-8, cpit=-16, abre=112, frente=.06, lequea=16, cauda=26, leque=20, bico=34, est=1.06, d_py=.5, d_pz=.02, x=.1, jeito="volta").canta(3.82, 4.3).p(4.34, abre=106, cpit=-14, bico=28, x=.1, d_py=.5).p(4.6, abre=24, d_py=0, d_pz=0, d_ppe=0, x=0, cpit=2, bico=0)
    penas(a, "rol", (3.6, 0), (3.85, 14, "volta"), (4.35, 10), (4.6, 0)); caudas(a, "pit", (2.95, 0), (3.1, 24, "tiro"), (3.5, -6), (3.85, 30, "volta"), (4.5, 0))

@golpe("pirococo", "fenix", 5.0)
def _(a):   # Ave Fênix: vira ovo de brasa, o coração bate cada vez mais depressa, o ovo se abre, ele sobe em duas batidas de asa... e manda a ave
    a.p(.22, y=-.05, abre=30, frente=.1, cpit=-8, est=1.03, pit=-5).p(.62, **OVO).p(1.42, **{**OVO, "est": .86, "y": -.53}); pulsa(a, .78, 1.06, 1.27, 1.4, forca=.06); a.treme(1.1, 1.5, 1.8, 21)
    a.p(1.56, y=0, pit=-18, ppit=-10, cpit=-26, cy=.05, cz=0, abre=112, frente=-.04, lequea=18, est=1.12, olhos=0, bico=40, cauda=34, leque=24, d_pz=0, e_pz=0, jeito="tiro")
    voa(a, (1.46, 0), (1.78, .6, "sai"), (1.98, .56), (2.26, 1.06, "sai"), (2.44, 1.02), (2.72, 1.42, "sai"), (3.0, 1.46), (3.3, 1.36), (3.72, 0, "entra"), (5.0, 0), encolhe=.22)
    a.p(1.86, abre=100, pit=-10, bico=20, est=1.03, cpit=-16).p(2.16, abre=-6, frente=.3, pit=2, lequea=-6, est=1.05, bico=4, cpit=-4, jeito="sai").p(2.36, abre=108, frente=-.02, pit=-6, lequea=12, est=.99).p(2.62, abre=-8, frente=.3, pit=4, lequea=-6, est=1.05, jeito="sai")
    a.p(2.9, abre=104, frente=-.42, pit=-24, ppit=-12, cpit=-20, lequea=18, est=1.02, olhos=.5, cauda=40, z=-.14).p(3.05, abre=40, frente=1.0, pit=24, ppit=12, cpit=-22, cz=.16, bico=44, olhos=0, est=1.05, z=.16, cauda=14, lequea=10, jeito="tiro").treme(3.05, 3.4, 2.0, 17).p(3.36, abre=44, frente=.94, pit=18, ppit=8, cpit=-14, z=-.1, bico=26)
    a.p(3.74, **{**OVO, "frente": .05, "abre": 34, "est": .92, "cpit": 20, "ppit": 10, "olhos": .9, "cauda": 20, "leque": 8, "bico": 10, "z": 0, "lequea": 0, "d_frente": .42, "d_abre": 2}).p(4.05, **{**OVO, "frente": .05, "abre": 26, "est": .97, "cpit": 24, "ppit": 10, "cauda": 0, "leque": 0, "bico": 0, "d_frente": .4, "d_abre": 0})
    a.p(4.5, y=-.04, pit=-4, ppit=-4, cpit=-8, cy=0, cz=0, frente=.12, abre=26, olhos=0, est=1.02, d_pz=0, e_pz=0, cauda=4).p(4.76, pit=1, ppit=0, cpit=3, abre=6, frente=.05, est=1)
    caudas(a, "pit", (.6, -14), (1.45, -16), (1.66, 34, "volta"), (2.1, 8), (2.5, 20), (2.9, 30), (3.15, -12, "tiro"), (3.8, 22), (4.5, 0)); caudas(a, "yaw", (1.45, 0), (1.66, 16, "volta"), (3.0, 18), (3.3, 4), (4.5, 0)); penas(a, "rol", (1.45, 0), (1.6, 16, "volta"), (2.9, 12), (3.1, 20, "tiro"), (3.7, 0))

@golpe("pirococo", "fornalha", 3.6)
def _(a):   # Coração de Fornalha: base baixa, uma asa desenha meia roda, a outra fecha a roda, tudo isso vai para o peito... e sai pelas duas palmas
    a.p(.3, y=-.12, pit=-3, cpit=-4, frente=.05, abre=30, est=1.02, d_px=-.06, e_px=.06).p(.55, y=-.3, pit=4, cpit=4, d_px=-.24, e_px=.24, frente=.2, abre=14, est=.96)
    a.p(.72, yaw=-16, x=-.1, rol=-4, d_abre=70, d_frente=.1, e_frente=.3, e_abre=-6, cyaw=12, crol=-4).p(.98, yaw=14, x=.1, rol=4, d_abre=20, d_frente=1.05, e_frente=.25, cyaw=-8, crol=4).p(1.22, yaw=16, x=.1, d_abre=-12, d_frente=.5, e_abre=70, e_frente=.1).p(1.5, yaw=-12, x=-.06, rol=-3, e_abre=20, e_frente=1.05, d_frente=.35, d_abre=-8)
    a.p(1.78, yaw=0, x=0, rol=0, crol=0, cyaw=0, y=-.38, pit=-8, ppit=6, cpit=24, abre=-10, frente=.42, est=.92, olhos=1, z=-.14, cauda=-10).p(2.08, y=-.42, pit=-12, ppit=8, cpit=28, frente=.34, abre=-8, est=.89, z=-.2, olhos=1); pulsa(a, 1.72, 1.94, forca=.045); a.treme(1.7, 2.1, 1.6, 20)
    a.p(2.2, y=-.26, pit=17, ppit=8, cpit=-16, frente=.74, abre=6, lequea=14, est=1.07, olhos=0, bico=36, z=.3, e_pz=.42, d_pz=-.26, cauda=26, leque=14, jeito="tiro").treme(2.22, 2.7, 2.2, 18).p(2.72, pit=13, frente=.7, bico=18, z=.2, est=1.01, cauda=14)
    a.p(3.05, y=-.06, pit=-2, ppit=-3, cpit=-4, frente=.3, abre=30, lequea=0, z=0, e_pz=0, d_pz=0, d_px=0, e_px=0, bico=8, cauda=2, leque=0).p(3.35, y=-.05, pit=3, ppit=0, cpit=7, frente=.1, abre=4, bico=0, olhos=.6)
    caudas(a, "yaw", (.6, 0), (.95, 14), (1.5, -6), (2.0, -4), (2.28, 20, "volta"), (3.0, 0)); caudas(a, "pit", (1.7, 0), (2.05, -14), (2.3, 26, "volta"), (3.1, 0)); penas(a, "rol", (2.1, 0), (2.25, 18, "tiro"), (2.8, 10), (3.1, 0))

@golpe("pirococo", "magma", 3.8)
def _(a):   # Estouro de Magma: salta girando, crava o punho no chão, a terra segura a respiração... e ele sobe junto com o magma num gancho
    a.p(.34, y=-.36, pit=16, ppit=6, cpit=-10, frente=-.2, abre=18, est=.9, yaw=-18).pulo(.44, 1.08, .62, .3, gira=-1).p(.62, y=0, pit=-8, ppit=-6, cpit=10, yaw=0, d_frente=.1, d_abre=104, e_frente=.2, e_abre=24, est=1.06, jeito="sai").p(.9, pit=18, d_frente=.2, d_abre=116, e_abre=40, cauda=30, est=1.02)
    a.p(1.1, y=-.5, pit=34, ppit=16, cpit=-8, d_frente=.66, d_abre=0, e_abre=74, e_frente=-.2, est=.88, d_pz=-.3, e_pz=.26, cauda=34, bico=20, jeito="tiro").treme(1.1, 1.4, 2.6, 17).p(1.3, y=-.46, est=.95, bico=0, cauda=12).p(1.9, y=-.54, pit=37, ppit=18, cpit=14, d_frente=.66, e_abre=52, est=.87, olhos=1, cauda=-6).treme(1.5, 2.0, 1.7, 22)
    a.p(2.02, y=-.56, est=.85, yaw=-10).p(2.14, y=.05, pit=-20, ppit=-12, cpit=-26, yaw=24, d_frente=1.5, d_abre=10, d_varre=-10, e_abre=20, e_frente=-.2, est=1.12, olhos=0, bico=42, d_pz=.1, e_pz=-.06, cauda=-4, jeito="tiro").pulo(2.1, 2.86, .66, .24).treme(2.14, 2.5, 1.6, 18).p(2.5, d_frente=1.56, yaw=40, pit=-16, bico=26, est=1.05, cauda=24)
    a.p(2.9, y=-.34, pit=12, ppit=6, cpit=8, yaw=12, d_frente=.5, d_abre=24, d_varre=0, e_abre=34, e_frente=.1, est=.91, bico=0, d_pz=-.16, e_pz=.18, cauda=24, jeito="tiro").p(3.08, y=-.24, est=.98, cauda=6).p(3.5, y=-.03, pit=-2, ppit=-2, cpit=-4, yaw=0, frente=.05, abre=10, d_pz=0, e_pz=0, est=1, cauda=0)
    caudas(a, "pit", (.5, 0), (.75, -14), (1.0, 30), (1.3, 6), (2.0, -10), (2.16, -34, "tiro"), (2.7, 32), (3.0, 10), (3.5, 0)); caudas(a, "yaw", (1.0, 0), (1.2, 20, "volta"), (1.7, 4), (2.2, 6), (2.6, 20), (3.2, 0)); penas(a, "rol", (1.0, 0), (1.15, 16, "tiro"), (1.8, 2), (2.2, 18, "tiro"), (2.9, 0))

@golpe("pirococo", "meio_dia", 3.6)
def _(a):   # Chamado do Meio-Dia: num pé só, as asas desenham o sol nascendo dos dois lados; as pontas se encontram lá no alto e ele o solta
    a.p(.35, y=-.1, pit=12, ppit=8, cpit=22, frente=.4, abre=-10, olhos=1, est=.96).p(.75, y=-.02, pit=4, ppit=2, cpit=12, frente=.3, abre=10, x=.1, d_py=.42, d_pz=.04, d_ppe=26, olhos=1)
    a.p(1.3, y=.02, pit=-3, ppit=-3, cpit=-6, frente=.08, abre=88, lequea=8, x=.1, d_py=.52, est=1.02, olhos=.6).p(1.82, y=.03, pit=-7, ppit=-7, cpit=-26, frente=.04, abre=158, lequea=-8, x=.1, d_py=.55, est=1.06, olhos=.2, cauda=12).p(1.94, abre=162, est=1.07, cpit=-28)
    a.p(2.06, y=-.02, pit=-12, ppit=-8, cpit=-24, abre=100, frente=-.02, lequea=20, est=1.0, bico=40, olhos=0, leque=24, cauda=30, jeito="volta").canta(2.06, 2.75, 1.2).p(2.75, abre=96, bico=28, x=.1, d_py=.5, cpit=-22, pit=-9).p(3.1, abre=30, frente=.1, d_py=0, d_pz=0, d_ppe=0, x=0, y=-.07, pit=5, ppit=2, cpit=6, bico=0, lequea=0, leque=0, cauda=2).p(3.35, abre=4, y=0, pit=0)
    penas(a, "rol", (.8, 0), (1.3, 10), (1.9, -6), (2.1, 18, "volta"), (2.8, 12), (3.2, 0), atraso=.07); caudas(a, "pit", (.5, 0), (1.9, 8), (2.14, 34, "volta"), (2.8, 24), (3.2, 0)); caudas(a, "yaw", (.5, 0), (1.9, 6), (2.14, 22, "volta"), (2.8, 16), (3.2, 0))

@golpe("pirococo", "estalo", 2.8)
def _(a):   # Cocócombustão: fecha os olhos, ergue uma asa devagar, estala... e vira o rosto: nem precisa olhar
    a.p(.3, y=-.04, pit=-3, cpit=-6, e_frente=.3, e_abre=-8, est=1.01).p(.75, yaw=-16, pyaw=-6, cyaw=10, pit=-4, d_frente=.74, d_abre=14, e_frente=.34, e_abre=-10, olhos=.5, est=1.02).p(1.22, yaw=-20, d_frente=.8, d_abre=18, olhos=.6, cpit=3, est=1.03).treme(.95, 1.24, .7, 22)
    a.p(1.3, yaw=-14, d_frente=.68, d_torce=46, d_abre=8, olhos=1, est=.96, y=-.1, cpit=9, cauda=18, leque=12, jeito="tiro").p(1.46, d_frente=.72, est=1.01, y=-.04).p(1.72, yaw=12, pyaw=4, cyaw=36, cpit=-9, crol=5, d_frente=.5, d_torce=20, olhos=1, cauda=4).p(2.2, yaw=12, cyaw=36, cpit=-9, d_frente=.34, d_torce=0, olhos=1).p(2.5, yaw=0, pyaw=0, cyaw=0, crol=0, cpit=2, d_frente=.1, d_abre=4, e_frente=.05, e_abre=0, olhos=0)
    penas(a, "rol", (1.2, 0), (1.34, 20, "tiro"), (1.7, 0), lados="d"); caudas(a, "pit", (1.24, 0), (1.4, 26, "volta"), (2.1, 0))

@golpe("pirococo", "penas", 3.0)
def _(a):   # Penas de Brasa: uma asa arremessa de baixo para cima, a outra cruza de lado, e as duas juntas num salto
    a.p(.26, y=-.2, yaw=30, pyaw=10, cyaw=-28, d_frente=-.3, d_abre=26, e_frente=.3, est=.95, d_pz=-.2, e_pz=.18).p(.46, y=-.08, yaw=-30, pyaw=-12, cyaw=32, d_frente=.86, d_abre=14, e_abre=20, e_frente=0, bico=18, est=1.04, jeito="tiro").p(.62, yaw=-36, d_frente=.96, bico=4)
    a.p(.92, y=-.2, yaw=-40, cyaw=36, e_frente=.1, e_abre=66, d_frente=.5, d_abre=10, est=.95, d_pz=.16, e_pz=-.18).p(1.1, y=-.1, yaw=34, pyaw=12, cyaw=-34, e_frente=.78, e_abre=-14, d_frente=0, d_abre=22, bico=18, est=1.03, jeito="tiro").p(1.28, yaw=40, e_frente=.7, e_abre=-20, bico=4)
    a.p(1.62, y=-.36, yaw=0, pyaw=0, cyaw=0, pit=14, ppit=6, cpit=-6, frente=-.3, abre=50, est=.9, d_pz=0, e_pz=0).pulo(1.7, 2.3, .44, .26).p(1.86, y=0, pit=-16, ppit=-8, cpit=4, frente=-.2, abre=110, lequea=14, est=1.06, jeito="sai").p(2.02, pit=20, ppit=10, cpit=-18, frente=.96, abre=24, lequea=16, bico=34, est=1.03, cauda=24, jeito="tiro").p(2.34, y=-.28, pit=14, cpit=-4, frente=.7, abre=30, bico=6, est=.93, lequea=0, jeito="tiro").p(2.66, y=-.03, pit=-1, ppit=0, cpit=-2, frente=.08, abre=10, bico=0, est=1.01, cauda=0)
    penas(a, "rol", (.3, 0), (.5, 24, "tiro"), (.85, 0), lados="d"); penas(a, "rol", (.95, 0), (1.14, 24, "tiro"), (1.5, 0), lados="e"); penas(a, "rol", (1.8, -6), (2.05, 26, "tiro"), (2.6, 0)); caudas(a, "pit", (1.7, 0), (1.9, -16), (2.3, 28), (2.8, 0))

# ------------------------------------------------------------------ a Chama Reencarnada: desaba em cinza e volta do ovo
@golpe("pirococo", "cinzas", 1.7)
def _(a):   # as pernas falham, tenta se erguer uma última vez, se fecha nas asas... e a brasa apaga
    a.p(.14, pit=-10, cpit=-20, bico=30, crol=-9, abre=26, y=-.04, jeito="tiro").p(.42, y=-.3, pit=12, cpit=16, crol=8, abre=10, bico=6, olhos=.5, d_pz=-.24, e_pz=.1).p(.66, y=-.22, pit=2, cpit=-12, crol=-3, abre=22, olhos=.2).p(1.02, **{**OVO, "crol": 0}).p(1.3, **{**OVO, "est": .84, "y": -.55}).p(1.68, **{**OVO, "est": .82, "y": -.56})
    caudas(a, "pit", (.6, 0), (1.1, -18), (1.69, -22)); a.c.obriga_final = True; a.c.solta_fim = 0; a.fica = True
@golpe("pirococo", "renascer", 3.2)
def _(a):   # silêncio; o coração bate uma vez, duas; racha; e ele se abre inteiro, no ar, de peito para o céu
    a.comeca = True; a.p(.02, **{**OVO, "est": .82, "y": -.56}); pulsa(a, .2, .52, .74, .88, forca=.08); a.treme(.6, 1.0, 2.2, 21).p(.94, **{**OVO, "est": .8, "y": -.58})
    a.p(1.1, y=0, pit=-22, ppit=-14, cpit=-32, cy=.06, cz=0, abre=118, frente=-.05, lequea=20, est=1.15, olhos=.6, bico=44, cauda=40, leque=26, d_pz=0, e_pz=0, jeito="tiro"); voa(a, (1.0, 0), (1.34, .62, "sai"), (1.9, .74), (2.1, .7), (2.44, 0, "entra"), (3.2, 0), encolhe=.1); a.canta(1.14, 1.9, 1.3)
    a.p(1.9, abre=104, pit=-18, cpit=-30, bico=30, olhos=.3, est=1.05).p(2.2, abre=60, frente=.1, pit=4, ppit=0, cpit=8, olhos=0, bico=0, lequea=4).p(2.48, y=-.34, pit=14, ppit=6, cpit=-8, abre=40, frente=.1, est=.91, d_pz=-.14, e_pz=.16, cauda=20, lequea=0, leque=0, jeito="tiro").p(2.72, y=-.16, est=1.0, abre=30).p(3.0, y=-.02, pit=0, ppit=0, cpit=0, cy=0, abre=6, frente=.02, d_pz=0, e_pz=0, cauda=0)
    caudas(a, "pit", (.01, -22, "fica"), (1.0, -24), (1.2, 40, "volta"), (1.9, 26), (2.4, 30), (3.0, 0)); caudas(a, "yaw", (1.0, 0), (1.2, 24, "volta"), (2.0, 18), (2.9, 0)); penas(a, "rol", (1.0, 0), (1.16, 22, "volta"), (1.9, 14), (2.4, 0))
