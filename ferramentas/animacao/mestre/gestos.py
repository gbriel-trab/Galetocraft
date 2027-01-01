"""Gestos de uma vez só da vida no terreiro. Os que podem tocar com o galeto andando, no poleiro ou no colo são SOMADOS (só a
diferença); os outros mandam no corpo inteiro."""
import numpy as np
import mar
from curvas import K, F, onda, pulso, treme
from poses import poses, mais, vezes, cabeca_no_chao, bicada_no_chao
from viver import sorte, bate_asas, altura_da_barriga, TAU, sentado, assina

# ------------------------------------------------------------------ somados
def cantar(e, j):
    """O canto do galo: enche o peito, estica o pescoço para o céu, abre o bico e segura tremendo; esvazia e assenta."""
    c = e.cena("cantar", 2.0); c.soma = True; t = c.t
    poses(c, [(0, {}),
        (.34, dict(ppit=9, cpit=16, cz=-.05, cy=-.05, abre=4, est=.975, cauda=-4, cristaa=-6), "io"),
        (.56, dict(ppit=-13, pit=-5, cpit=-30, cz=.10, cy=.14, abre=15, est=1.035, bico=30, cauda=13, leque=9, cristaa=12, olhos=.75), "volta"),
        (1.32, dict(ppit=-15, pit=-6, cpit=-34, cz=.13, cy=.17, abre=20, est=1.04, bico=34, cauda=16, leque=12, cristaa=14, olhos=.85), "lin"),
        (1.58, dict(ppit=5, pit=1, cpit=9, cz=.02, cy=-.04, abre=3, est=.985, bico=6, cauda=-2, leque=0, cristaa=-4, olhos=.3), "io"),
        (1.98, dict(ppit=0, pit=0, cpit=0, cz=0, cy=0, abre=0, est=1, bico=0, cauda=0, leque=0, cristaa=0, olhos=0), "io")])
    m = treme(t, 15, .58, 1.4, some=.3); c.cpit += 1.6 * m; c.bico += 3 * m; c.ppit += .8 * m
    for k in "de": c.a[k]["abre"] += 1.4 * treme(t, 15, .6, 1.4, fase=.1)
    c.firme[:] = .2; c.firme_y[:] = 0
    return c

def olhar(e, j):
    """Curiosidade: três olhadas de ave, com a cabeça tombando para ver melhor com um olho só."""
    c = e.cena("olhar", 3.0); c.soma = True; r = sorte(e, "olhar"); s = r.choice((-1, 1)); n = .5 * j.nobre; jt = "sai" if j.nobre < .5 else "io"; d = .11 + n
    poses(c, [(0, {}), (.2, {}), (.2 + d, dict(cyaw=34 * s, cpit=-3, pyaw=5 * s), jt), (.95, dict(cyaw=36 * s, cpit=-3, pyaw=5 * s)), (.95 + d, dict(cyaw=30 * s, cpit=4, crol=20 * s, cz=.04), jt),
        (1.55, dict(cyaw=30 * s, cpit=4, crol=21 * s)), (1.55 + d * 1.2, dict(cyaw=-30 * s, cpit=2, crol=-3 * s, pyaw=-5 * s, cz=0), jt), (2.35, dict(cyaw=-32 * s, cpit=2, crol=-3 * s, pyaw=-5 * s)), (2.35 + max(d, .14), dict(cyaw=0, cpit=0, crol=0, pyaw=0), jt), (2.98, dict(cyaw=0))])
    c.cristaa += 6 * pulso(c.t, 1.15, .35)
    return c

def bocejar(e, j):
    c = e.cena("bocejar", 2.2); c.soma = True; t = c.t
    poses(c, [(0, {}), (.5, dict(cpit=-8, cy=.05, ppit=-3, bico=12, olhos=.5, abre=2)), (.95, dict(cpit=-24, crol=7, cy=.1, ppit=-9, bico=40, olhos=1, abre=9, est=1.02, cauda=6)),
        (1.4, dict(cpit=-20, crol=9, cy=.08, ppit=-8, bico=36, olhos=1, abre=8, est=1.02, cauda=6)), (1.72, dict(cpit=11, crol=2, cy=-.05, ppit=4, bico=0, olhos=.9, abre=0, est=.99, cauda=-3)), (2.18, dict(cpit=0, crol=0, cy=0, ppit=0, olhos=0, est=1, cauda=0))])
    c.cyaw += 5 * treme(t, 7, 1.74, 2.12); c.firme[:] = .3
    return c

def nota(e, j):
    """Uma nota da bandinha: balança com o corpo todo e solta a voz."""
    c = e.cena("nota", 1.2); c.soma = True; s = sorte(e, "nota").choice((-1, 1))
    poses(c, [(0, {}), (.16, dict(cpit=9, ppit=4, y=-.05, est=.98, rol=-2 * s)), (.34, dict(cpit=-19, crol=8 * s, ppit=-7, y=.02, est=1.025, bico=26, abre=10, cauda=9, rol=4 * s, olhos=.7), "volta"),
        (.82, dict(cpit=-17, crol=10 * s, ppit=-7, est=1.02, bico=22, abre=11, cauda=9, rol=4 * s, olhos=.8), "lin"), (1.18, dict(cpit=0, crol=0, ppit=0, y=0, est=1, bico=0, abre=0, cauda=0, rol=0, olhos=0))])
    c.cpit += 1.2 * treme(c.t, 13, .36, .9); c.firme[:] = .2; c.firme_y[:] = 0
    return c

def desafina(e, j):
    """Errou a nota: engasga, percebe, encolhe e olha para os lados disfarçando."""
    c = e.cena("desafina", 2.0); c.soma = True
    poses(c, [(0, {}), (.18, dict(cpit=-20, bico=30, ppit=-6, cy=.08), "volta"), (.34, dict(cpit=-6, crol=17, bico=8, ppit=2, cy=.02), "tiro"), (.46, dict(cpit=-16, crol=-14, bico=34, abre=14), "tiro"), (.62, dict(cpit=2, crol=6, bico=0, abre=3), "tiro"),
        (.86, dict(cpit=17, crol=0, cy=-.14, ppit=7, y=-.05, abre=-3, cristaa=-14, cauda=-9, est=.97)), (1.1, dict(cyaw=26, cpit=13), "sai"), (1.32, dict(cyaw=26)), (1.44, dict(cyaw=-26), "sai"), (1.66, dict(cyaw=-26)), (1.98, dict(cyaw=0, cpit=0, crol=0, cy=0, ppit=0, y=0, abre=0, cristaa=0, cauda=0, est=1))])
    c.firme[:] = .3
    return c

# ------------------------------------------------------------------ corpo inteiro
def sacudir(e, j):
    """Sacode as penas: arrepia inteiro, a sacudida nasce na cabeça e desce até o rabo, assenta com um tranco."""
    D = 1.5; c = e.cena("sacudir", D); t = c.t
    poses(c, [(0, j.pose), (.28, mais(j.pose, dict(y=-.07, est=.965, abre=11, cristaa=9, cauda=5, leque=7, cpit=8, olhos=.8))), (.98, mais(j.pose, dict(y=-.04, est=.985, abre=16, cristaa=11, cauda=7, leque=10, cpit=5, olhos=1))),
        (1.16, mais(j.pose, dict(y=.03, est=1.03, abre=2, cristaa=2, cauda=4, leque=0, cpit=-5, olhos=.2)), "sai"), (D, mais(j.pose, dict(y=0, est=1, abre=0, cristaa=0, cauda=0, leque=0, cpit=0, olhos=0)))])
    f = 6.4 - 1.6 * j.peso
    c.crol += 17 * treme(t, f, .24, .92); c.cyaw += 9 * treme(t, f, .24, .92, fase=.12); c.prol += 6 * treme(t, f, .34, 1.02, fase=.05); c.pyaw += 5 * treme(t, f, .34, 1.02, fase=.2)
    c.rol += 4.5 * treme(t, f, .42, 1.08); c.cauday += 24 * treme(t, f, .5, 1.24); c.caudar += 14 * treme(t, f, .5, 1.24, fase=.2)
    for k, s in (("d", 1), ("e", -1)): c.a[k]["abre"] += 10 * treme(t, f * 1.0, .32, 1.06, fase=.1 * s); c.a[k]["leque"] += 8 * treme(t, f, .36, 1.1, fase=.2)
    c.firme[:] = .4; c.firme_y[:] = 0
    return c

def ciscar(e, j):
    """Cisca de verdade: olha o chão, raspa com um pé, raspa com o outro, dá um passinho atrás com os olhos e bica o que achou."""
    D = 2.8; c = e.cena("ciscar", D); t = c.t; A, B = "d_", "e_"
    q = 1 if e.L > .28 * e.H else 1.9
    P = [(0, j.pose), (.22, mais(j.pose, dict(pit=12, ppit=7, cpit=26, cyaw=9, y=-.05)))]
    def passo(h, l, o, s):                                     # raspada: o pé sobe, estica para a frente e puxa a terra para trás com força
        return [(h + .13, mais(j.pose, dict(pit=9, ppit=5, cpit=20, cyaw=-6 * s, y=-.03, x=-.09 * s, rol=-5 * s, abre=9)) | {l + "py": .3 * q, l + "pz": .34 * q, l + "ppe": -22, o + "py": 0, o + "pz": 0, o + "ppe": 0}),
                (h + .24, mais(j.pose, dict(pit=5, ppit=2, cpit=16, cyaw=-6 * s, y=-.07, x=-.09 * s, rol=-5 * s, abre=13)) | {l + "py": .0, l + "pz": .1 * q, l + "ppe": 0, o + "py": 0, o + "pz": 0, o + "ppe": 0}, "entra"),
                (h + .34, mais(j.pose, dict(pit=2, ppit=0, cpit=13, cyaw=-6 * s, y=-.02, x=-.09 * s, rol=-5 * s, abre=9)) | {l + "py": .1 * q, l + "pz": -.62 * q, l + "ppe": 62, o + "py": 0, o + "pz": 0, o + "ppe": 0}, "tiro")]
    P += passo(.28, A, B, 1) + passo(.62, A, B, 1)
    P += [(1.12, mais(j.pose, dict(pit=8, ppit=4, cpit=20, x=0, rol=0, y=-.05)) | {"d_py": 0, "d_pz": 0, "d_ppe": 0, "e_py": 0, "e_pz": 0, "e_ppe": 0})]
    P += passo(1.12, B, A, -1)
    P += [(1.66, mais(j.pose, dict(pit=10, ppit=5, cpit=24, crol=15, cyaw=8, x=0, rol=0, y=-.05)) | {"d_py": 0, "d_pz": 0, "d_ppe": 0, "e_py": 0, "e_pz": 0, "e_ppe": 0}),
          (1.86, mais(j.pose, dict(pit=6, ppit=2, cpit=14, crol=8, y=-.04)), "sai")]
    chao = mais(bicada_no_chao(e, j.pose), dict(crol=0, cyaw=0))
    P += [(1.97, mais(j.pose, chao, dict(bico=16)), "entra"), (2.03, mais(j.pose, chao, dict(bico=0)), "tiro"), (2.16, mais(j.pose, vezes(chao, .72)), "io"), (2.24, mais(j.pose, chao, dict(bico=14)), "entra"), (2.3, mais(j.pose, chao, dict(bico=0)), "tiro"),
          (2.52, mais(j.pose, dict(pit=-2, ppit=-3, cpit=-14, cy=.03, bico=8, y=0, cauda=0)), "sai"), (2.62, mais(j.pose, dict(cpit=-10, bico=0)), "tiro"), (D, mais(j.pose, dict(pit=0, ppit=0, cpit=0, cz=0, cy=0, cyaw=0, crol=0, y=0)))]
    poses(c, P, passo=.12, atraso=.7); c.firme[:] = .9; c.firme_y[:] = 0
    c.firme[(t > 1.86) & (t < 2.5)] = .0
    c.firme = np.convolve(np.pad(c.firme, 6, "edge"), np.ones(13) / 13, "valid"); return c

def exibir(e, j):
    """Mostra o que tem para a plateia inteira: encolhe torcido, estoura de asas abertas para um lado e varre o peito até o outro, batendo as asas e cantando curto."""
    D = 1.8; c = e.cena("exibir", D); t = c.t; pes = .55 + .45 * (1 - j.peso); a = 74 if not e.braco["d"] else 62; s = sorte(e, "exibir").choice((-1, 1)); v = 38 - 10 * j.peso
    aberto = dict(pit=-6, ppit=-9, cpit=-11, est=1.05, abre=a, lequea=16, frente=-4, cauda=24, leque=18, bico=26, cristaa=13, olhos=0, ppe=10)
    poses(c, [(0, j.pose), (.3, mais(j.pose, dict(y=-.24, pit=15, ppit=8, cpit=16, est=.95, abre=-3, frente=6, cauda=-8, olhos=.4, yaw=.6 * v * s, cyaw=.2 * v * s))),
        (.48, mais(j.pose, aberto | dict(y=.12 * pes, yaw=-v * s, cyaw=-1.15 * v * s)), "volta"), (.7, mais(j.pose, aberto | dict(y=.06 * pes, yaw=-v * s, cyaw=-1.1 * v * s))),
        (1.12, mais(j.pose, aberto | dict(y=.06 * pes, yaw=v * s, cyaw=1.2 * v * s, abre=a * .94)), "io"), (1.24, mais(j.pose, aberto | dict(y=.05 * pes, yaw=1.05 * v * s, cyaw=1.15 * v * s, abre=a * .9, bico=20))),
        (1.48, mais(j.pose, dict(y=-.09, pit=5, ppit=3, cpit=5, est=.975, abre=8, lequea=0, frente=0, cauda=4, leque=2, bico=0, cristaa=0, ppe=0, yaw=0, cyaw=0))), (D, mais(j.pose, dict(y=0, pit=0, ppit=0, cpit=0, est=1, abre=0, cauda=0, leque=0, yaw=0, cyaw=0)))])
    b = treme(t, 4.6, .54, 1.26, some=.2); c.y += .04 * pes * -b; c.rol += 4 * s * K(t, [(.48, 0), (.6, -1), (.9, 0), (1.12, 1), (1.4, 0)])
    for k in "de": c.a[k]["abre"] += -26 * b; c.a[k]["leque"] += -10 * np.interp(t - .04, t, b)
    c.crol += 2.2 * treme(t, 13, .55, 1.2); c.firme[:] = .3; c.firme_y[:] = 0
    return c

# ------------------------------------------------------------------ cair e levantar
def caido(e, j, lado):
    """A pose de quem apagou: de lado no chão, pernas moles, cabeça largada."""
    return dict(rol=84 * lado, yaw=10 * lado, pit=4, ppit=6, prol=4 * lado, cpit=8, crol=16 * lado, cyaw=10 * lado, olhos=1, bico=9, cristaa=-9, cauda=-12, d_abre=26 if lado < 0 else 4, e_abre=26 if lado > 0 else 4,
                solto=1, d_pz=.18, e_pz=-.12, d_ppe=26, e_ppe=40, py=.12)

# ------------------------------------------------------------------ quem anda de quatro cai diferente
def _estatelado(e, s):
    """Salambrasa apagada: de barriga no chão, as quatro patas escorridas para os lados, queixo no chão e o fogo do rabo caído."""
    return dict(y=-altura_da_barriga(e) * .97, pit=2, rol=3 * s, ppit=7, cpit=15, crol=15 * s, cyaw=8 * s, cy=-.16, cz=.05, olhos=1, bico=9, cristaa=-9, cauda=-34, cauday=24 * s, d_px=.2, e_px=.2, d_pz=.2, e_pz=.12, d_ppe=24, e_ppe=30)
def _patas(c, w, treme_em=()):
    for q, z in (("d", .06), ("e", -.08)): c.a[q]["x"] += .34 * w; c.a[q]["z"] += (-.3 + z) * w; c.a[q]["y"] += .02 * w
def _desmaio_de_quatro(e, j):
    D = 2.0; c = e.cena("desmaio", D); c.solta_fim = 0; t = c.t; s = sorte(e, "queda").choice((-1, 1)); k = _estatelado(e, s); fundo = k["y"]
    poses(c, [(0, {}), (.16, dict(y=-.1, pit=-7, cpit=-14, crol=-14 * s, est=.96, olhos=.2, bico=16, cauda=8), "tiro"), (.42, dict(y=-.06, pit=3, rol=9 * s, crol=18 * s, cpit=6, est=1, olhos=.6, bico=8, x=.08 * s, cauda=-4)),
        (.7, dict(y=-.12, rol=-8 * s, crol=-18 * s, cpit=9, olhos=.8, x=-.07 * s)), (.95, dict(y=-.02, pit=-5, rol=4 * s, crol=9 * s, cpit=-11, olhos=1, bico=12, x=0, est=1.03)),
        (1.24, k | dict(est=.95), "entra"), (1.34, k | dict(y=fundo + .09, est=1.01, cpit=4, cy=-.06, cauda=-8)), (1.5, k | dict(est=.975)), (1.66, k), (D, k)], passo=0)
    _patas(c, K(t, [(0, 0), (.98, 0), (1.26, 1, "entra"), (D, 1)])); c.crol += 3 * s * pulso(t, 1.62, .12); c.a["d"]["z"] += .05 * pulso(t, 1.74, .08); c.firme[:] = .3; c.firme_y[:] = 0; c.caiu = s; return c
def _levantar_de_quatro(e, j):
    D = 3.2; c = e.cena("levantar", D); t = c.t; s = sorte(e, "queda").choice((-1, 1)); k = _estatelado(e, s); f0 = k["y"]; pe = dict(d_px=0, e_px=0, d_pz=0, e_pz=0, d_ppe=0, e_ppe=0)
    poses(c, [(0, k), (.24, k | dict(cauda=-20, cauday=-10 * s)), (.46, k | dict(cpit=-4, crol=-9 * s, cy=0, olhos=.5, bico=0)), (.7, k | dict(cpit=12, crol=5 * s, cy=-.1, olhos=.85)), (.92, k | dict(cpit=-9, crol=-6 * s, cy=0, olhos=.25, pit=-7, cauda=-6)),
        (1.3, pe | dict(y=.5 * f0, pit=-13, rol=0, ppit=-4, cpit=-6, crol=0, cyaw=0, cy=0, cz=0, cauda=2, cauday=0, olhos=.5, est=1.02)), (1.62, pe | dict(y=-.12, pit=5, ppit=3, cpit=8, est=.97, olhos=.9, cauda=6)),
        (1.76, dict(y=-.08, pit=0, est=.965, cristaa=9, cauda=8, cpit=8, olhos=1)), (2.5, dict(y=-.05, cristaa=11, cauda=9, est=.985)), (2.7, dict(y=.04, pit=-4, est=1.03, cristaa=4, cpit=-9, olhos=0, cauda=12), "sai"),
        (D, mais(j.pose, dict(y=0, pit=0, ppit=0, est=1, cristaa=0, cauda=0, cpit=0)))], passo=0)
    _patas(c, K(t, [(0, 1), (.92, 1), (1.12, .4), (1.3, 0), (D, 0)]))
    for q, a in (("d", 1.0), ("e", 1.14)): c.a[q]["y"] += .16 * pulso(t, a, .13)
    f, de = 5.0, 1.72; c.crol += 15 * treme(t, f, de, de + .7); c.cyaw += 9 * treme(t, f, de, de + .7, fase=.12); c.rol += 5 * treme(t, f, de + .14, de + .84); c.cauday += 30 * treme(t, f, de + .2, de + .96); c.caudar += 14 * treme(t, f, de + .2, de + .96, fase=.2)
    c.firme = K(t, [(0, .3), (1.0, .4), (1.6, .5), (D, .8)]); c.firme_y[:] = 0; return c

# ------------------------------------------------------------------ quem tem uma espada cai em cima dela
def _espada(e, poses_):
    """d_frente aqui é uma fração: 1 = a espada reta para a frente."""
    return [(p[0], {k: v * e.aponta("d") if k == "d_frente" else v for k, v in p[1].items()}, *p[2:]) for p in poses_]
def _de_joelhos(e): return dict(y=-altura_da_barriga(e) * .72, pit=18, ppit=9, cpit=14, d_frente=.86, d_varre=22, d_abre=0, d_pz=.3, e_pz=-.34, est=.96)
def _tombado(e):
    """Vésperon apagado: de bruços, a espada largada na frente, a asa caída por cima do chão e o elmo na terra."""
    return dict(y=-altura_da_barriga(e) * .98, z=.1, pit=13, rol=6, ppit=13, prol=3, cpit=15, crol=-19, cyaw=-16, cy=-.17, cz=.06, olhos=1, bico=8, cristaa=-12, cauda=-30, cauday=-16, leque=-6, d_frente=.79, d_varre=-26, d_abre=0, e_abre=16, e_frente=-.05,
                d_pz=-.3, e_pz=-.46, d_ppe=30, e_ppe=44, est=.985)
def _desmaio_do_cavaleiro(e, j):
    """Não cai de uma vez: crava a espada, aguenta de joelhos tremendo, a lâmina escorrega e ele desaba de bruços."""
    D = 2.0; c = e.cena("desmaio", D); c.solta_fim = 0; c.crava = {"d"}; t = c.t; k = _tombado(e); a = _de_joelhos(e); fundo = k["y"]
    poses(c, _espada(e, [(0, {}), (.14, dict(y=-.08, pit=-9, ppit=-4, cpit=-16, crol=-12, est=.96, olhos=.2, bico=14, d_frente=.6, d_varre=14, e_abre=10), "tiro"), (.26, dict(y=.02, pit=-3, cpit=-6, d_frente=1.4, d_varre=20, est=1.02, bico=4), "sai"),
        (.4, a, "tiro"), (.72, a | dict(y=a["y"] * 1.12, pit=22, cpit=24, olhos=.6, e_abre=4)), (.96, a | dict(y=a["y"] * .94, pit=15, cpit=4, olhos=.35, crol=6)),                      # tenta mais uma vez
        (1.08, a | dict(y=a["y"] * 1.05, pit=20, rol=-3, cpit=16, olhos=.9, d_frente=.83, d_varre=-4)), (1.3, k | dict(est=.95, cpit=9), "entra"), (1.4, k | dict(y=fundo + .07, est=1.01, cpit=2, crol=-10, cauda=-6, e_abre=34)),
        (1.55, k | dict(est=.97)), (1.72, k), (D, k)]), passo=0)
    c.rol += 1.3 * treme(t, 15, .44, 1.06); c.y += .015 * treme(t, 17, .5, 1.06); c.a["d"]["abre"] += 1.6 * treme(t, 16, .44, 1.06); c.crol += -4 * pulso(t, 1.7, .12); c.a["e"]["abre"] += 5 * pulso(t, 1.62, .12)
    c.firme = K(t, [(0, .3), (.4, .7), (1.0, .7), (1.3, .2), (D, .2)]); c.firme_y[:] = 0; c.caiu = -1; c.obriga_final = True; return c
def _levantar_do_cavaleiro(e, j):
    """Uma pata mexe, o elmo ergue, a espada volta para a frente e crava: ele sobe apoiado nela, sacode as penas e assenta."""
    D = 3.2; c = e.cena("levantar", D); c.crava = {"d"}; t = c.t; k = _tombado(e); a = _de_joelhos(e); f0 = k["y"]; pe = dict(d_ppe=0, e_ppe=0)
    poses(c, _espada(e, [(0, k), (.2, k | dict(d_ppe=46)), (.42, k | dict(cpit=-6, crol=-8, cyaw=-6, cy=0, olhos=.5, bico=0)), (.64, k | dict(cpit=12, crol=-14, cy=-.1, olhos=.85)),
        (.86, k | dict(y=f0 * .86, cpit=-8, crol=-4, cyaw=0, cy=0, olhos=.3, pit=0, d_frente=1.35, d_varre=4, d_abre=10)), (1.0, pe | a | dict(z=.06, rol=0, prol=0, cpit=12, crol=0, cyaw=0, cz=0, cauda=6, cauday=0, leque=0, cristaa=-4, olhos=.7, e_abre=8, e_frente=0), "tiro"),
        (1.26, a | dict(y=a["y"] * 1.08, pit=22, cpit=18, olhos=.8)), (1.56, dict(y=-.12, z=0, pit=5, ppit=2, cpit=4, d_frente=.72, d_varre=16, d_pz=.1, e_pz=-.12, est=1.0, olhos=.6)),
        (1.76, dict(y=-.08, pit=2, ppit=0, d_frente=.06, d_varre=0, d_abre=14, d_pz=0, e_pz=0, e_abre=8, est=.965, cristaa=9, cauda=8, leque=8, cpit=8, olhos=1)), (2.5, dict(y=-.05, d_frente=0, d_abre=16, e_abre=10, cristaa=11, cauda=9, leque=10, est=.985)),
        (2.7, dict(y=.03, pit=-5, ppit=-6, est=1.03, d_abre=4, e_abre=2, cristaa=4, cauda=11, leque=2, cpit=-10, olhos=0), "sai"), (D, mais(j.pose, dict(y=0, z=0, pit=0, ppit=0, est=1, d_abre=0, e_abre=0, d_frente=0, d_varre=0, cristaa=0, cauda=0, leque=0, cpit=0)))]), passo=0)
    f, de = 6.0 - 1.5 * j.peso, 1.72; c.crol += 16 * treme(t, f, de, de + .7); c.cyaw += 9 * treme(t, f, de, de + .7, fase=.12); c.prol += 6 * treme(t, f, de + .08, de + .78); c.rol += 4 * treme(t, f, de + .14, de + .84) + 1.2 * treme(t, 15, 1.0, 1.5)
    c.cauday += 22 * treme(t, f, de + .2, de + .96); c.caudar += 12 * treme(t, f, de + .2, de + .96, fase=.2)
    for q, z in (("d", 1), ("e", -1)): c.a[q]["abre"] += 8 * treme(t, f, de + .05, de + .8, fase=.1 * z)
    c.firme = K(t, [(0, .2), (.86, .3), (1.0, .7), (1.6, .7), (D, .8)]); c.firme_y[:] = 0; return c
CAVALEIRO = {"vesperon"}

def desmaio(e, j):
    """Nocaute: fica bambo, dá dois passos de bêbado, apaga e tomba de lado; quica, a perna treme e a cabeça assenta (1,3 s)."""
    if e.quatro: return _desmaio_de_quatro(e, j)
    if e.mar: return mar.desmaio(e, j)
    if e.id == "nidharok": import profundezas; return profundezas.tomba(e, j)
    if e.id in CAVALEIRO: return _desmaio_do_cavaleiro(e, j)
    D = 2.0; c = e.cena("desmaio", D); c.solta_fim = 0; t = c.t; s = sorte(e, "queda").choice((-1, 1)); L, O = ("d_", "e_") if s > 0 else ("e_", "d_"); k = caido(e, j, s)
    zero = dict(d_pz=0, e_pz=0, d_ppe=0, e_ppe=0, py=0, solto=0)
    poses(c, [(0, zero), (.16, dict(y=-.12, pit=-8, cpit=-14, crol=-14 * s, est=.96, abre=16, olhos=.2, bico=16), "tiro"), (.42, dict(y=-.08, pit=4, rol=11 * s, crol=20 * s, cpit=6, est=1, abre=10, olhos=.6, bico=8, x=.1 * s) | {L + "px": .16}),
        (.7, dict(y=-.12, pit=2, rol=-9 * s, crol=-20 * s, cpit=10, olhos=.8, x=-.08 * s) | {O + "px": .14}), (.92, dict(y=-.16, pit=-3, rol=13 * s, crol=14 * s, cpit=-4, olhos=1, bico=12, abre=14, x=.12 * s)),
        (1.3, k | dict(x=.34 * s, y=0, est=1), "entra"), (1.4, k | dict(rol=77 * s, x=.36 * s, crol=6 * s, d_ppe=44, e_ppe=20)), (1.54, k | dict(x=.36 * s, est=.985)), (1.68, k | dict(d_ppe=36, est=1)), (D, k)], passo=.16)
    c.assenta = K(t, [(0, 0), (.95, 0), (1.3, 1, "entra"), (D, 1)]); c.y += .07 * pulso(t, 1.41, .1)
    c.firme[:] = 0; c.firme_y[:] = 0; c.caiu = s
    c.obriga_final = True
    return c

def levantar(e, j):
    """Volta a si: uma perna mexe, a cabeça ergue e tomba, empurra o chão com a asa, fica de pé bambo, sacode as penas (1,7 a 2,7 s) e assenta."""
    if e.quatro: return _levantar_de_quatro(e, j)
    if e.mar: return mar.levantar(e, j)
    if e.id == "nidharok": import profundezas; return profundezas.ergue(e, j)
    if e.id in CAVALEIRO: return _levantar_do_cavaleiro(e, j)
    D = 3.2; c = e.cena("levantar", D); t = c.t; s = sorte(e, "queda").choice((-1, 1)); k = caido(e, j, s); L, O = ("d_", "e_") if s > 0 else ("e_", "d_")
    de_pe = dict(d_pz=0, e_pz=0, d_ppe=0, e_ppe=0, py=0)
    poses(c, [(0, k | dict(x=.36 * s)), (.2, k | dict(d_ppe=44)), (.4, k | dict(crol=-12 * s, cpit=-8, olhos=.5, bico=0)), (.62, k | dict(crol=6 * s, cpit=6, olhos=.8)), (.8, k | dict(crol=-24 * s, cpit=-6, olhos=.3, rol=70 * s) | {L + "abre": 30}),
        (1.24, de_pe | dict(solto=0, rol=16 * s, yaw=0, pit=16, ppit=10, prol=0, x=.1 * s, y=-.3, cpit=16, crol=6 * s, cyaw=0, abre=22, cauda=2, cristaa=-6, olhos=.6, est=.96)),
        (1.56, de_pe | dict(rol=-5 * s, pit=4, ppit=3, x=-.04 * s, y=-.09, cpit=8, crol=-6 * s, abre=12, cauda=5, olhos=.9, est=.97)),
        (1.76, dict(rol=0, x=0, y=-.07, est=.965, abre=12, cristaa=9, cauda=6, leque=8, cpit=8, crol=0, olhos=1)), (2.5, dict(y=-.04, abre=16, cristaa=11, cauda=7, leque=10, est=.985)),
        (2.7, dict(y=.04, pit=-4, ppit=-5, est=1.035, abre=3, cristaa=4, cauda=9, leque=2, cpit=-8, olhos=0), "sai"), (D, mais(j.pose, dict(y=0, pit=0, ppit=0, est=1, abre=0, cristaa=0, cauda=0, leque=0, cpit=0)))], passo=.12)
    f = 6.0 - 1.5 * j.peso; de = 1.72
    c.crol += 17 * treme(t, f, de, de + .7); c.cyaw += 9 * treme(t, f, de, de + .7, fase=.12); c.prol += 6 * treme(t, f, de + .08, de + .78); c.rol += 4 * treme(t, f, de + .14, de + .84); c.cauday += 24 * treme(t, f, de + .2, de + .96); c.caudar += 14 * treme(t, f, de + .2, de + .96, fase=.2)
    for q, z in (("d", 1), ("e", -1)): c.a[q]["abre"] += 10 * treme(t, f, de + .05, de + .8, fase=.1 * z)
    c.assenta = K(t, [(0, 1), (.8, 1), (1.24, 0)]); c.firme = K(t, [(0, 0), (1.0, 0), (1.6, .5), (D, .8)]); c.firme_y[:] = 0
    return c
