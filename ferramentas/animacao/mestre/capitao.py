"""O capitão dos naufrágios. Três coisas mandam nele: a pinça, que faz as vezes de mão e de espada (abre na viagem, estala na chegada); a maré que
ele leva nas costas, que recua antes de bater, como o mar antes da onda grande; e o convés que só ele sente balançar."""
import numpy as np
from curvas import K
from palco import Palco, de as entra
from truques import de as golpe
from viver import TAU
from manias import mania

@entra("abissario", 4.8)
def _(a):   # encolhido embaixo da própria onda; só a cabeça se mexe, procurando. Ergue-se escorrendo, estala a pinça duas vezes no alto e aponta o rival: à abordagem
    a.comeca = True; a.inteira = True; a.mar((0, 1.45, .1), (.9, 1.5, .2), (1.75, 1.3, .9), (2.5, 1.0, .3), (3.3, 1.05, .3), (3.5, 1.4, 1), (4.1, 1.2, .5), (4.7, 1, 0)).garra((1.2, 0), (2.55, .5), (2.68, -.3, "tiro"), (2.88, .6), (3.0, -.3, "tiro"), (3.3, .5), (3.52, .9, "tiro"), (4.1, .2), (4.5, 0))
    a.pano((.3, -3), (1.3, -4), (1.72, 38, "volta"), (2.3, 6), (3.25, -2), (3.5, 46, "tiro"), (4.0, 22), (4.6, 0))
    a.p(0, y=-.44, pit=19, ppit=9, cpit=27, olhos=1, e_frente=.62, e_abre=2, d_frente=.5, d_abre=4, est=.91, cauda=-6).p(.55, y=-.45, cpit=28, olhos=1).p(.85, cpit=5, olhos=0, cyaw=0).p(1.02, cyaw=26, cpit=3, jeito="sai").p(1.22, cyaw=26).p(1.4, cyaw=-20, y=-.46, est=.9)
    a.p(1.74, y=.05, pit=-9, ppit=-8, cpit=-10, cyaw=0, e_frente=.25, e_abre=46, d_frente=-.15, d_abre=72, d_lequea=14, est=1.055, cauda=14, bico=18, jeito="volta").vaivem("rol", 1.7, 2.35, 3, 5).p(2.2, y=0, pit=-3, ppit=-3, cpit=0, d_abre=34, e_abre=20, e_frente=.6, bico=0, est=1)
    a.p(2.55, y=.03, pit=-6, ppit=-5, cpit=-12, e_frente=.2, e_abre=146, e_ay=.5, e_ax=.12, d_abre=26, yaw=-8, crol=3, est=1.03).p(3.08, e_abre=150, cpit=-14).p(3.3, y=.05, pit=-9, e_abre=154, e_ay=.55, d_abre=18, yaw=-14)
    a.pisa(3.5, "e", .4, 1.3).p(3.5, y=-.17, pit=13, ppit=7, cpit=-2, yaw=12, crol=0, e_frente=1.0, e_abre=3, e_ay=.04, e_ax=0, d_abre=78, d_frente=-.2, d_lequea=16, e_pz=.32, d_pz=-.24, est=.97, bico=34, cauda=20, jeito="tiro").p(4.02, pit=12, bico=28, e_frente=1.02).canta(3.5, 4.0, 1.1).p(4.45, y=-.03, pit=2, ppit=0, cpit=3, yaw=0, e_frente=.4, e_ay=0, d_abre=10, d_frente=0, d_lequea=0, e_pz=0, d_pz=0, bico=0, est=1, cauda=2)

@golpe("abissario", "pinca", 3.4)
def _(a):   # esconde a pinça aberta atrás do corpo; um passo e ela fecha no rival. Sacode, ergue do chão e bate: só então larga
    a.inteira = True; a.garra((.3, .5), (.9, 1.0), (1.1, 1.1), (1.16, -.3, "tiro"), (2.38, -.3), (2.55, .9, "tiro"), (2.75, .7), (2.84, -.3, "tiro"), (3.1, 0)).mar((.9, .85, 0), (1.15, 1.15, .7), (2.1, 1.05, .3), (2.38, 1.3, 1), (3.2, 1, 0))
    a.pano((.5, -5), (.95, -7), (1.16, 44, "tiro"), (1.7, 8), (2.12, -5), (2.38, 46, "tiro"), (2.8, 8), (3.3, 0))
    a.p(.42, y=-.24, pit=6, ppit=2, cpit=-2, yaw=-38, pyaw=-10, cyaw=0, e_frente=-.45, e_abre=26, d_frente=.55, d_abre=16, est=.95, z=-.14, d_pz=.2, e_pz=-.3).p(.95, y=-.29, yaw=-44, e_frente=-.55, e_abre=30, z=-.18, est=.935)
    a.p(1.15, y=-.34, pit=20, ppit=8, cpit=-8, yaw=26, pyaw=12, e_frente=1.0, e_abre=2, d_frente=-.5, d_abre=46, z=.34, est=1.05, e_pz=.95, d_pz=-.9, cauda=22, bico=10, jeito="tiro").p(1.3, z=.38, y=-.35, bico=0).vaivem("yaw", 1.22, 1.72, 8, 6).vaivem("crol", 1.22, 1.72, 6, 6, .2).p(1.72, y=-.33, pit=18, e_frente=.98)
    a.p(2.06, y=.05, pit=-13, ppit=-8, cpit=-12, yaw=6, pyaw=4, z=.2, e_frente=1.4, e_abre=6, e_ay=.26, d_frente=.1, d_abre=60, est=1.055, e_pz=.3, d_pz=-.3, cauda=14, bico=16).p(2.2, y=.07, pit=-15, e_frente=1.5, e_ay=.34)
    a.p(2.38, y=-.38, pit=27, ppit=12, cpit=4, yaw=14, e_frente=.66, e_abre=3, e_ay=0, d_frente=-.35, d_abre=66, d_lequea=10, est=.915, z=.26, e_pz=.5, d_pz=-.45, cauda=26, bico=24, jeito="tiro").treme(2.38, 2.74, 2.3, 17).p(2.72, y=-.33, pit=24, est=.97, bico=4)
    a.p(3.05, y=-.06, pit=3, ppit=0, cpit=2, yaw=0, pyaw=0, z=0, e_frente=.5, e_abre=12, d_frente=-.05, d_abre=22, d_lequea=0, est=.99, e_pz=0, d_pz=0, cauda=3, bico=0)

@golpe("abissario", "abordagem", 3.8)
def _(a):   # leva a pinça à aba do chapéu, ergue devagar para o céu, dois estalos que calam o convés... e a ordem
    a.inteira = True; a.garra((.5, -.1), (1.1, .5), (1.24, -.3, "tiro"), (1.42, .6), (1.54, -.3, "tiro"), (2.0, .3), (2.2, 1, "tiro"), (2.9, .5), (3.4, 0)).mar((.8, .9, .1), (1.9, 1.15, .5), (2.2, 1.5, 1), (2.9, 1.3, .7), (3.7, 1, 0))
    a.pano((.6, -3), (1.9, 12), (2.05, 4), (2.24, 50, "tiro"), (2.9, 30), (3.6, 0))
    a.p(.42, y=-.12, pit=6, ppit=4, cpit=15, e_frente=.12, e_abre=116, e_ay=.06, d_frente=.1, d_abre=8, olhos=.7, est=.975).p(.66, cpit=17).p(1.08, y=.03, pit=-5, ppit=-5, cpit=-8, e_frente=.2, e_abre=146, e_ay=.48, e_ax=.12, olhos=0, est=1.03, d_abre=16).p(1.6, e_abre=149, e_ay=.5, cpit=-10)
    a.p(1.98, y=.08, pit=-13, ppit=-9, cpit=-16, yaw=-16, e_frente=.3, e_abre=156, e_ay=.56, d_frente=.25, d_abre=14, est=1.06, bico=8, ppe=12)
    a.pisa(2.2, "e", .42, 1.5).p(2.2, y=-.2, pit=15, ppit=8, cpit=-4, yaw=10, e_frente=1.0, e_abre=2, e_ay=.04, e_ax=0, d_frente=-.25, d_abre=86, d_lequea=18, z=.12, est=.955, e_pz=.42, d_pz=-.34, bico=38, cauda=24, ppe=0, jeito="tiro").treme(2.2, 2.55, 1.6, 17).p(2.95, pit=13, bico=32, e_frente=1.03, d_abre=78).canta(2.2, 2.9, 1.3)
    a.p(3.4, y=-.04, pit=2, ppit=0, cpit=2, yaw=0, z=0, e_frente=.5, e_ay=0, d_frente=-.05, d_abre=22, d_lequea=0, e_pz=0, d_pz=0, bico=0, est=1, cauda=2)

@golpe("abissario", "mare_abissal", 5.4)
def _(a):   # o mar recua primeiro. Silêncio. Depois a onda cresce embaixo dele, leva o capitão para o alto num redemoinho, e desaba com tudo
    c, t = a.c, a.t; a.inteira = True; a.mar((.6, .85, .2), (1.25, .5, 0), (1.5, .48, .2), (2.5, 1.5, 1), (3.1, 1.65, 1), (3.3, 1.8, 1, "tiro"), (3.8, 1.5, .9), (5.0, 1, 0)); a.garra((1.4, 0), (2.3, 1), (3.2, 1), (3.3, -.3, "tiro"), (4.4, -.1), (4.55, .5), (4.66, -.3, "tiro"), (5.0, 0))
    a.pano((.6, -6), (1.5, -8), (2.1, 26), (3.05, 40), (3.3, 62, "tiro"), (4.1, 22), (4.75, 14), (5.3, 0)); sobe = K(t, [(0, 0), (1.62, 0), (2.5, 1, "io"), (2.98, 1.12), (3.3, 0, "entra")]); c.y += .78 * sobe; w = np.clip(sobe * 9, 0, 1)
    for k, s in (("d", 1), ("e", -1)): c.solto[k] = np.maximum(c.solto[k], w); c.p[k]["y"] += .12 * sobe; c.p[k]["z"] += .1 * s * sobe; c.p[k]["pit"] += 22 * sobe
    c.yaw += K(t, [(0, 0), (1.75, 0), (3.14, 360, "io")]); c.rol += 9 * np.sin(TAU * 1.1 * (t - 1.7)) * np.clip(sobe, 0, 1)
    a.p(.55, y=-.26, pit=15, ppit=7, cpit=18, e_frente=.66, e_abre=0, d_frente=.55, d_abre=2, olhos=.6, est=.95).p(1.2, y=-.4, pit=20, ppit=10, cpit=26, olhos=1, est=.9).p(1.52, y=-.43, cpit=27, est=.89).p(1.66, cpit=-2, olhos=0, jeito="sai")
    a.p(2.2, y=0, pit=-6, ppit=-8, cpit=-10, e_frente=.55, e_abre=62, d_frente=0, d_abre=92, d_lequea=16, est=1.05, bico=14, cauda=18).p(2.95, pit=-14, ppit=-10, cpit=-14, e_frente=.1, e_abre=140, e_ay=.3, d_frente=.3, d_abre=104, d_lequea=20, est=1.07, bico=28)
    a.p(3.3, y=-.43, pit=30, ppit=13, cpit=-6, e_frente=.78, e_abre=6, e_ay=0, d_frente=.72, d_abre=34, d_lequea=-4, est=.885, e_pz=.46, d_pz=-.5, px=.12, cauda=32, bico=20, jeito="tiro").treme(3.3, 3.85, 2.7, 16).p(3.85, y=-.38, pit=26, est=.97, bico=4).p(4.2, y=-.36, pit=24, cpit=6)
    a.p(4.72, y=-.06, pit=2, ppit=-2, cpit=-2, e_frente=.5, e_abre=16, d_frente=0, d_abre=34, d_lequea=6, est=1.01, e_pz=0, d_pz=0, px=0, cauda=4, bico=0).vaivem("rol", 4.5, 5.0, 3.5, 6).vaivem("crol", 4.5, 5.0, 6, 6, .2)
    a.osso("onda", "pit", (1.5, 6), (2.6, -6), (3.1, -14), (3.32, 26, "tiro"), (3.9, 12), (5.0, 0)).osso("onda", "y", (2.5, 1.0), (3.1, 3.0), (3.34, 0, "tiro")).osso("onda", "z", (2.6, .5), (3.1, 1.0), (3.34, 4.5, "tiro"), (4.0, 2), (5.0, 0))

def vitoria(e, j):
    """Tira o chapéu: a pinça pega na aba, leva para o alto, acena para o porto inteiro, faz a mesura com ele no peito e o põe de volta na cabeça."""
    D = 3.6; a = Palco(e, j, D, "vitoria"); a.inteira = True; c, t = a.c, a.t
    a.garra((.3, .7), (.5, .8), (.6, 0), (3.0, 0), (3.12, .7), (3.26, -.3, "tiro"), (3.4, 0)).mar((.8, 1.05, .3), (1.1, 1.25, .8), (2.2, 1.1, .3), (3.3, 1, 0)).pano((.5, -4), (.95, 26, "volta"), (1.6, 12), (2.3, 20), (2.8, 2), (3.4, 0))
    a.p(.36, y=-.14, pit=6, ppit=4, cpit=12, e_frente=.1, e_abre=114, e_ay=.06, d_abre=10, est=.965).p(.62, y=-.16, cpit=14, e_abre=118)
    a.p(.98, y=.06, pit=-9, ppit=-9, cpit=-20, e_frente=0, e_abre=146, e_ay=.4, d_abre=76, d_frente=-.1, d_lequea=14, est=1.055, bico=30, cauda=20, ppe=12, jeito="volta").vaivem("e_abre", 1.0, 1.95, 13, 2.4).vaivem("rol", 1.0, 1.95, 4, 1.3).canta(1.0, 1.9, 1.1).p(1.95, e_abre=142, d_abre=70, cpit=-18, bico=24)
    a.p(2.3, y=-.15, pit=22, ppit=10, cpit=20, e_frente=.72, e_abre=-6, e_ay=0, d_abre=84, d_frente=-.35, est=.975, bico=0, olhos=1, cauda=12, ppe=0, d_pz=-.34, e_pz=.16).p(2.62, pit=23, cpit=21).p(2.95, y=-.03, pit=-1, ppit=-2, cpit=4, e_frente=.1, e_abre=118, e_ay=.06, d_abre=16, d_frente=0, olhos=0, est=1.01, d_pz=0, e_pz=0).p(3.2, e_abre=112, cpit=1)
    c.pega("tricornio", "e", (-5.0, 25.4, -4.2), (-5.0, 25.4, -12.0), K(t, [(0, 0), (.58, 0), (.74, 1), (2.9, 1), (3.1, 0)]), pit=K(t, [(0, 0), (.9, 14), (2.0, 10), (2.3, -46), (2.65, -46), (2.95, 0)]), rol=K(t, [(0, 0), (1.0, -10), (2.0, 10), (2.3, 0)]), arco_y=1.5)
    return a.feito()

@mania("abissario", 10.6, .08)      # cumprimenta quem passa com a pinça na aba do chapéu. Mais tarde faz de vigia: pinça na testa, varre o horizonte de ponta a ponta e estala, satisfeito
def _(a):
    a.p(.5, e_frente=.05, e_abre=108, cpit=4, pit=1, crol=-4).p(.78, cpit=12, pit=3, ppit=2).p(1.3, cpit=12).p(1.55, cpit=0, pit=0, ppit=0, crol=0).p(1.72, e_abre=112).p(2.4, e_frente=0, e_abre=0).garra((1.66, 0), (1.8, .5), (1.9, -.25, "tiro"), (2.0, .5), (2.1, -.25, "tiro"), (2.3, 0))
    a.p(4.5, e_frente=0, e_abre=0, y=0).p(5.1, e_frente=.2, e_abre=106, y=.03, pit=-2, ppit=-4, cpit=3, d_abre=10, olhos=.35, est=1.012).p(5.5, cyaw=-38, pyaw=-6, yaw=-5).p(6.3, cyaw=-40).p(7.7, cyaw=36, pyaw=6, yaw=5, cpit=4).p(8.4, cyaw=38).p(8.8, cyaw=0, yaw=0, pyaw=0, olhos=0, cpit=0).p(9.2, e_frente=.2, e_abre=72, y=0, pit=0, ppit=0, est=1, d_abre=3).p(10.2, e_frente=0, e_abre=0, d_abre=0).garra((8.9, 0), (9.05, .7), (9.16, -.25, "tiro"), (9.3, .6), (9.4, -.25, "tiro"), (9.7, 0))
    a.pano((.1, 0), (4.6, 0), (5.2, 6), (6.5, 3), (7.6, 8), (8.8, 2), (9.6, 0))

def nado(e, j):
    """Na água: peito de capitão, braçada larga e sem pressa. A pinça abre na frente, morde a água e puxa; o impulso ergue o peito, a capa boia atrás e o chapéu não molha."""
    c = e.cena("nado", 1.9, laco=True); f = c.t / c.dur; F = TAU * f
    puxa = K(f, [(0, 1), (.1, 1), (.44, -1, "sai"), (.56, -1), (.94, 1, "io"), (1, 1)])                 # 1 = asas esticadas à frente, -1 = coladas atrás
    larga = K(f, [(0, 0), (.1, .1), (.27, 1), (.46, .15), (.6, 0), (.8, .12), (1, 0)])                  # a braçada abre por fora e volta junto do corpo
    vai = np.sin(F - .9)                                                                               # o impulso chega depois da puxada
    c.pit += 46 - 7 * vai; c.ppit += -12 - 3 * vai; c.cpit += -8; c.y += .07 * np.sin(F - 1.5); c.cz += .05 + .03 * vai; c.rol += 3.5 * np.sin(F); c.est *= 1 + .025 * vai
    for k, s in (("d", 1), ("e", -1)):
        a = c.a[k]; a["frente"] += .42 + 1.0 * puxa + (.14 if k == "e" else 0); a["abre"] += 20 + 72 * larga; a["torce"] += -16 * puxa; a["leque"] += 12 * larga - 4
        b = np.sin(2 * F + (0 if s > 0 else np.pi)); c.solto[k][:] = 1                                    # as pernas batem curto, uma de cada vez
        c.p[k]["y"] += .1 + .07 * b; c.p[k]["z"] += -.56 - .06 * b; c.p[k]["pit"] += 74 + 16 * np.sin(2 * F + (0 if s > 0 else np.pi) - .8)
    c.firme[:] = .95; c.firme_y[:] = .55; c.tenaz = c.tenaz + K(f, [(0, .9), (.12, 1), (.18, -.2, "tiro"), (.5, 0), (.8, .5), (1, .9)])
    c.cauda += 16 + 6 * np.sin(F - 2.0); c.cauday += 7 * np.sin(F - 1.2); c.vento = 7
    for i, n in enumerate(("capa", "franjas", "barra")):
        if n in e.ossos: c.mais(n, pit=(4, 5, 6)[i] + (7, 9, 10)[i] * np.sin(F - 1.4 - .8 * i), rol=3 * np.sin(F - 1.0 - .6 * i))
    c.copiar("nado" if "nado" in e.base else "idle", e.efeitos)
    return c
