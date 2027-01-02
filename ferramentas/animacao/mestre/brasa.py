"""Pirococó V10, o mestre da brasa: a entrada em cena, os golpes que só ele tem e o jeito dele de morrer e voltar.

As asas dele são uma capa. Fechada, ela esconde; jogada para trás, ameaça; aberta inteira, é a fênix. Tudo aqui nasce dessas três
imagens e de uma quarta, que junta as outras: o OVO. Ele se ajoelha embrulhado na própria capa, o coração bate lá dentro... e o ovo se abre.

Regras que valem em todos: o ombro manda e as camadas de penas chegam depois, uma por uma; a asa que sobe vem fechada e a que desce vem
aberta; depois de toda batida a capa ainda cai sozinha, e o corpo espera por ela."""
import numpy as np
from curvas import K, pulso, treme
from poses import poses, mais
from palco import de as entra
from truques import de as golpe
from viver import TAU

MANTO = dict(frente=.34, abre=-10, lequea=4)                                       # as duas asas fechadas na frente, cobrindo o corpo
JOGADA = dict(frente=-.55, abre=36, lequea=10)                                     # a capa inteira atirada para trás
SOL = dict(frente=.0, abre=112, lequea=4)                                          # aberta: a fênix
OVO = dict(y=-.38, pit=-6, ppit=11, cpit=44, cy=-.14, cz=-.1, frente=.17, abre=-4, lequea=-4, est=.9, olhos=1, cauda=-22, leque=-10, d_pz=-.1, e_pz=.1)
def capa(a): a.inteira = True; return a                                           # as poses dizem onde a capa está, não quanto ela sai da guarda
def so(d, k): return {f"{k}_{n}": v for n, v in d.items()}

def voa(a, *chaves, encolhe=.16):
    """Sai do chão e fica lá em cima o tempo que a cena pedir. Chaves (tempo, altura em pernas[, jeito])."""
    c, t = a.c, a.t; v = K(t, [(0, 0), *chaves]); w = np.clip(v / .12, 0, 1); c.y += v
    for k, s in (("d", 1), ("e", -1)): c.solto[k] = np.maximum(c.solto[k], w); c.p[k]["y"] += encolhe * w * (1.5 if k == "d" else .7); c.p[k]["pit"] += 26 * w; c.p[k]["z"] += -.1 * w * (1 if k == "d" else -.3)
    return a
def pulsa(a, *batidas, forca=.05):
    """O coração batendo dentro do ovo: tum-tum. O peito cresce, as penas se afastam e deixam ver a brasa, o emblema do cinto acende."""
    b = np.zeros_like(a.t)
    for h in batidas:
        for d, q in ((0, 1), (.13, .6)): p = q * pulso(a.t, h + d, .05); b += p; a.c.est *= 1 + forca * p; a.c.crol += 2 * p; a.c.a["d"]["leque"] += 11 * p; a.c.a["e"]["leque"] += 11 * p
    a.c.tam["chama_brilho"] = a.c.tam.get("chama_brilho", 1.0) * (1 + .3 * b); return a
def penas(a, canal, *chaves, lados="de", atraso=.045, peso=(1.0, .9, .6, -.6, -.9)):
    """Um arrepio que corre pelas cinco camadas da capa, da de cima para a de baixo: + abre o leque, - junta."""
    for k in lados:
        for n, i in enumerate((1, 2, 4, 3, 0)): a.c.mais(f"penas_{k}{i}", **{canal: peso[n] * np.interp(a.t - n * atraso, a.t, K(a.t, [(0, 0), *chaves]))})
    return a
def caudas(a, canal, *chaves, atraso=.06):
    """As três caudas de chama, cada uma com a ponta atrasada."""
    for n, s in (("m", 0), ("d", 1), ("e", -1)): a.corrente([f"cauda_{n}0_brilho", f"cauda_{n}1_brilho"], canal, *[(h[0], h[1] * (s if canal != "pit" else 1), *h[2:]) for h in chaves], atraso=atraso, peso=[1, 1.3])
    return a
def gola(a, *chaves):
    """A gola de penas se arrepia (o galo que se faz maior)."""
    a.c.cristaa += K(a.t, [(0, 0), *chaves]); return a
def brisa(a, *chaves): a.c.sopro = a.c.sopro + K(a.t, [(0, 0), *chaves]); return a

@entra("pirococo", 5.2)
def _(a):   # de costas, embrulhado na capa, imóvel. Olha por cima do ombro; a capa roda com ele e revela o peito; uma asa, outra asa... e a fênix num pé só
    capa(a); a.c.yaw += K(a.t, [(0, 162), (1.35, 162), (1.98, 0, "suave")]); a.c.gira_pes[a.t < 2.0] = 1; brisa(a, (.1, 1.2), (1.3, 1.2), (1.9, 2.6), (2.6, .6), (4.3, 1.2), (5.0, 0))
    a.p(.02, pit=6, ppit=5, cpit=24, olhos=1, y=-.08, **MANTO).p(.45, pit=7, cpit=26, est=.99, **MANTO).p(.85, pit=1, ppit=-2, cpit=2, cyaw=46, crol=-5, olhos=.35, est=1.02, **MANTO).p(1.2, cyaw=48, cpit=2, olhos=.2, y=-.07, **MANTO).p(1.42, y=-.2, cyaw=18, pit=8, est=.95, yaw=-8, **MANTO)
    a.p(1.72, y=-.02, cyaw=0, crol=0, pit=-3, yaw=10, d_abre=62, d_frente=-.1, d_lequea=10, e_frente=.2, e_abre=8, est=1.04, olhos=0, jeito="sai").p(2.02, y=-.12, pit=3, ppit=0, cpit=4, yaw=0, **JOGADA, est=.97).p(2.22, y=-.06, est=1)
    a.p(2.5, y=-.14, yaw=-14, pyaw=-6, cyaw=10, d_abre=22, d_frente=.36, d_mao=10, e_abre=26, e_frente=-.45, e_lequea=8).p(2.66, yaw=20, pyaw=9, cyaw=-18, d_abre=92, d_frente=.1, d_lequea=8, y=-.08, rol=-4, bico=10, est=1.02, jeito="tiro").p(2.94, yaw=17, d_abre=86, bico=0)
    a.p(3.1, yaw=14, d_abre=40, d_frente=-.3, d_lequea=6, e_abre=20, e_frente=.36, rol=0, y=-.15).p(3.26, yaw=-20, pyaw=-9, cyaw=18, e_abre=92, e_frente=.1, e_lequea=8, y=-.08, rol=4, bico=10, est=1.02, jeito="tiro").p(3.52, yaw=-17, e_abre=86, bico=0)
    a.p(3.84, y=-.3, yaw=0, pyaw=0, cyaw=0, rol=0, pit=13, ppit=8, cpit=20, est=.93, olhos=1, cauda=-14, **{**MANTO, "frente": .42}).p(4.06, y=.05, pit=-8, ppit=-10, cpit=-20, cauda=30, leque=22, bico=34, est=1.07, olhos=0, x=.1, d_py=.52, d_pz=.03, d_ppe=20, abre=124, frente=-.02, lequea=8, jeito="volta").canta(4.1, 4.62)
    a.p(4.62, y=.04, abre=116, cpit=-18, bico=26, x=.1, d_py=.52, est=1.04).p(4.98, y=-.04, abre=24, frente=-.15, lequea=4, d_py=0, d_pz=0, d_ppe=0, x=0, cpit=2, pit=2, ppit=0, bico=0, cauda=0, leque=0, est=1)
    gola(a, (1.4, 0), (1.75, 34, "volta"), (2.3, 8), (3.9, 0), (4.1, 52, "volta"), (4.6, 40), (5.0, 0)); caudas(a, "pit", (1.4, -6), (1.9, 20, "volta"), (2.5, 2), (3.84, -16), (4.1, 38, "volta"), (4.7, 24), (5.1, 0)); caudas(a, "yaw", (3.84, 0), (4.1, 26, "volta"), (4.7, 20), (5.1, 0)); penas(a, "pit", (4.0, 0), (4.16, 9, "volta"), (4.6, 5), (5.0, 0))

@golpe("pirococo", "fenix", 5.0)
def _(a):   # Ave Fênix: a capa varre e se fecha num ovo de brasa; o coração acelera; o ovo estoura, duas batidas de asa o levam para o alto... e ele manda a ave
    capa(a); a.p(.24, y=-.04, pit=-5, ppit=-6, cpit=-10, abre=96, frente=-.04, lequea=6, est=1.03, jeito="sai").p(.6, y=-.4, pit=14, ppit=10, cpit=26, abre=10, frente=.5, est=.95, olhos=.7).p(.76, **OVO).p(1.42, **{**OVO, "est": .85, "y": -.42}); pulsa(a, .84, 1.08, 1.27, 1.4, forca=.07); a.treme(1.1, 1.5, 2.0, 21)
    a.p(1.56, y=0, pit=-20, ppit=-14, cpit=-32, cy=.06, cz=0, abre=126, frente=-.06, lequea=8, est=1.14, olhos=0, bico=42, cauda=36, leque=26, d_pz=0, e_pz=0, jeito="tiro")
    voa(a, (1.46, 0), (1.78, .62, "sai"), (1.98, .56), (2.26, 1.1, "sai"), (2.44, 1.05), (2.72, 1.5, "sai"), (3.0, 1.56), (3.3, 1.42), (3.72, 0, "entra"), (5.0, 0), encolhe=.24)
    a.p(1.84, abre=134, frente=-.1, pit=-10, bico=20, est=1.02, cpit=-16, lequea=-6).p(2.14, abre=18, frente=.12, pit=3, ppit=-4, lequea=14, est=1.06, bico=4, cpit=-4, jeito="sai").p(2.36, abre=130, frente=-.12, pit=-7, lequea=-8, est=.98).p(2.64, abre=16, frente=.12, pit=4, lequea=14, est=1.06, jeito="sai")
    a.p(2.92, abre=128, frente=-.3, pit=-26, ppit=-14, cpit=-24, lequea=10, est=1.03, olhos=.5, cauda=42, leque=26, z=-.16).p(3.06, abre=34, frente=1.02, pit=26, ppit=14, cpit=-24, cz=.16, bico=46, olhos=0, est=1.06, z=.18, cauda=12, lequea=14, jeito="tiro").treme(3.06, 3.4, 2.2, 17).p(3.34, abre=70, frente=.5, pit=14, ppit=6, cpit=-12, z=-.06, bico=22, lequea=10)
    # desce com a capa cheia de ar; ela só termina de cair quando ele já pousou
    a.p(3.56, abre=112, frente=.05, pit=6, ppit=2, cpit=6, lequea=6, bico=6, est=1.03).p(3.76, y=-.46, pit=18, ppit=12, cpit=18, cy=-.05, cz=0, abre=86, frente=.05, lequea=10, est=.9, cauda=26, leque=10, d_pz=-.3, e_pz=.2, z=0, bico=8, jeito="tiro").p(4.04, **{**OVO, "est": .97, "y": -.36, "cpit": 26, "abre": 14, "olhos": .8, "cauda": 0, "leque": 0}, bico=0)
    a.p(4.3, y=-.3, pit=8, ppit=2, cpit=4, cy=0, abre=20, frente=.3, olhos=0, est=1, lequea=2, cauda=2).p(4.52, y=-.04, pit=-5, ppit=-6, cpit=-8, abre=64, frente=-.35, lequea=10, est=1.03, d_pz=0, e_pz=0, cauda=8, jeito="sai").p(4.8, pit=1, ppit=0, cpit=3, abre=14, frente=-.1, lequea=2, est=1, y=-.02, cauda=0)
    caudas(a, "pit", (.6, -14), (1.45, -18), (1.66, 40, "volta"), (2.1, 8), (2.5, 24), (2.95, 36), (3.15, -14, "tiro"), (3.76, 30), (4.1, 4), (4.55, 14), (4.9, 0)); caudas(a, "yaw", (1.45, 0), (1.66, 22, "volta"), (3.0, 26), (3.3, 4), (4.5, 0))
    penas(a, "pit", (1.45, 0), (1.62, 14, "volta"), (1.95, -4), (2.9, 8), (3.1, 12, "tiro"), (3.5, 0)); gola(a, (.6, -10), (1.45, -14), (1.6, 60, "volta"), (3.0, 40), (3.7, 10), (4.5, 20), (4.9, 0)); brisa(a, (.5, .4), (1.6, 2.4), (3.6, 2.4), (4.6, 1), (5.0, 0))

@golpe("pirococo", "fornalha", 3.6)
def _(a):   # Coração de Fornalha: cada asa varre uma meia-lua de fogo; a roda inteira é puxada para dentro do peito, debaixo da capa... e sai pelas duas palmas
    capa(a); a.p(.3, y=-.1, pit=-3, cpit=-4, frente=-.2, abre=34, est=1.02, d_px=-.06, e_px=.06).p(.52, y=-.3, pit=4, cpit=4, d_px=-.24, e_px=.24, frente=.15, abre=14, est=.96)
    a.p(.74, yaw=-20, pyaw=-8, x=-.1, rol=-5, d_abre=108, d_frente=-.05, d_lequea=8, e_frente=.34, e_abre=-8, cyaw=14, crol=-5, jeito="sai").p(1.0, yaw=16, pyaw=8, x=.1, rol=4, d_abre=16, d_frente=.5, d_lequea=8, cyaw=-10, crol=4)
    a.p(1.24, yaw=20, x=.1, d_abre=-10, d_frente=.34, d_lequea=2, e_abre=108, e_frente=-.05, e_lequea=8, rol=5, jeito="sai").p(1.52, yaw=-12, pyaw=-6, x=-.06, rol=-3, e_abre=16, e_frente=.5)
    a.p(1.78, yaw=0, pyaw=0, x=0, rol=0, crol=0, cyaw=0, y=-.38, pit=-6, ppit=8, cpit=26, est=.92, olhos=1, z=-.14, cauda=-12, **MANTO).p(2.08, y=-.43, pit=-10, ppit=10, cpit=32, est=.88, z=-.22, olhos=1, **{**MANTO, "lequea": 10}); pulsa(a, 1.74, 1.96, forca=.06); a.treme(1.7, 2.1, 1.8, 20)
    a.p(2.2, y=-.24, pit=17, ppit=8, cpit=-18, frente=.98, abre=8, lequea=16, mao=-30, est=1.08, olhos=0, bico=38, z=.32, e_pz=.42, d_pz=-.26, cauda=28, leque=16, jeito="tiro").treme(2.22, 2.72, 2.4, 18).p(2.74, pit=13, frente=.92, bico=18, z=.2, est=1.01, cauda=14)
    a.p(3.02, y=-.04, pit=-4, ppit=-5, cpit=-6, abre=70, frente=-.3, lequea=8, mao=0, z=0, e_pz=0, d_pz=0, d_px=0, e_px=0, bico=6, cauda=4, leque=0, jeito="sai").p(3.38, y=-.05, pit=3, ppit=0, cpit=7, frente=-.1, abre=10, lequea=0, bico=0, olhos=.5)
    caudas(a, "yaw", (.6, 0), (.95, 14), (1.5, -8), (2.0, -6), (2.28, 26, "volta"), (3.0, 0)); caudas(a, "pit", (1.7, 0), (2.05, -16), (2.3, 32, "volta"), (3.1, 0)); penas(a, "pit", (2.1, 0), (2.25, 15, "tiro"), (2.8, 6), (3.1, 0)); gola(a, (1.7, -12), (2.1, -16), (2.25, 48, "volta"), (3.2, 0)); brisa(a, (.5, 1), (1.7, .6), (2.2, 3), (2.8, 2), (3.4, 0))

@golpe("pirococo", "magma", 3.8)
def _(a):   # Estouro de Magma: some girando dentro da capa, crava o punho; a capa cai em volta dele como sino; a terra prende a respiração... e ele sobe com o magma num gancho
    capa(a); a.p(.32, y=-.38, pit=14, ppit=8, cpit=6, est=.9, yaw=-20, **MANTO).pulo(.44, 1.08, .72, .34, gira=-1).p(.64, y=0, pit=-6, ppit=-6, cpit=8, yaw=0, d_frente=.05, d_abre=120, e_frente=-.1, e_abre=80, lequea=10, est=1.06, jeito="sai").p(.9, pit=18, d_frente=.1, d_abre=134, d_lequea=-6, e_abre=112, e_frente=-.1, cauda=30, est=1.02)
    a.p(1.1, y=-.54, pit=34, ppit=16, cpit=-10, d_frente=.68, d_abre=2, d_lequea=-6, e_abre=118, e_frente=-.2, e_lequea=6, est=.87, d_pz=-.3, e_pz=.26, cauda=36, bico=20, jeito="tiro").treme(1.1, 1.42, 2.8, 17).p(1.36, y=-.48, est=.96, e_abre=84, bico=0, cauda=12).p(1.66, e_abre=34, e_frente=-.1, e_lequea=10, pit=33, cpit=4).p(1.9, y=-.57, pit=37, ppit=18, cpit=16, d_frente=.68, e_abre=24, est=.86, olhos=1, cauda=-8).treme(1.5, 2.02, 1.9, 22)
    a.p(2.02, y=-.58, est=.84, yaw=-12).p(2.14, y=.05, pit=-22, ppit=-12, cpit=-28, yaw=26, d_frente=1.55, d_abre=6, d_varre=-10, d_lequea=16, e_abre=60, e_frente=-.4, e_lequea=10, est=1.13, olhos=0, bico=44, d_pz=.1, e_pz=-.06, cauda=-6, jeito="tiro").pulo(2.1, 2.9, .8, .26).treme(2.14, 2.5, 1.6, 18).p(2.48, d_frente=1.62, yaw=44, pit=-18, bico=26, est=1.05, cauda=26)
    a.p(2.74, d_frente=.9, d_abre=70, d_varre=0, e_abre=104, e_frente=0, lequea=8, pit=0, cpit=4).p(2.94, y=-.36, pit=13, ppit=6, cpit=8, yaw=12, d_frente=.2, d_abre=84, e_abre=92, e_frente=0, est=.9, bico=0, d_pz=-.16, e_pz=.18, cauda=26, jeito="tiro").p(3.2, y=-.2, est=.99, abre=26, frente=.1, cauda=6).p(3.56, y=-.03, pit=-2, ppit=-2, cpit=-4, yaw=0, frente=-.1, abre=10, lequea=0, d_pz=0, e_pz=0, est=1, cauda=0)
    caudas(a, "pit", (.5, 0), (.75, -16), (1.0, 34), (1.3, 6), (2.0, -12), (2.16, -38, "tiro"), (2.7, 36), (3.0, 12), (3.5, 0)); caudas(a, "yaw", (1.0, 0), (1.2, 26, "volta"), (1.7, 4), (2.2, 6), (2.6, 24), (3.2, 0)); penas(a, "pit", (1.0, 0), (1.15, 13, "tiro"), (1.8, -2), (2.2, 15, "tiro"), (2.9, 0)); gola(a, (1.0, 0), (1.14, 40, "volta"), (1.9, -14), (2.16, 56, "volta"), (3.2, 0)); brisa(a, (.5, 2), (1.3, 1), (2.0, .2), (2.2, 3), (3.0, 1), (3.6, 0))

@golpe("pirococo", "meio_dia", 3.6)
def _(a):   # Chamado do Meio-Dia: o sol nasce de dentro da capa. Num pé só, ele abre as asas palmo a palmo, leva o sol até o alto, e o solta
    capa(a); a.p(.38, y=-.16, pit=12, ppit=10, cpit=26, olhos=1, est=.95, **MANTO).p(.78, y=-.04, pit=5, ppit=4, cpit=14, x=.1, d_py=.44, d_pz=.04, d_ppe=26, olhos=1, **{**MANTO, "lequea": 9})
    a.p(1.3, y=.02, pit=-3, ppit=-4, cpit=-6, frente=.05, abre=84, lequea=2, x=.1, d_py=.54, est=1.02, olhos=.6).p(1.82, y=.04, pit=-8, ppit=-9, cpit=-30, frente=.06, abre=156, lequea=-4, mao=-20, x=.1, d_py=.57, est=1.07, olhos=.2, cauda=14).p(1.94, abre=161, est=1.085, cpit=-32)
    a.p(2.06, y=-.02, pit=-13, ppit=-10, cpit=-26, abre=108, frente=-.06, lequea=14, mao=0, est=1.0, bico=42, olhos=0, leque=26, cauda=34, jeito="volta").canta(2.06, 2.78, 1.2).p(2.78, abre=102, bico=28, x=.1, d_py=.52, cpit=-24, pit=-10).p(3.1, abre=34, frente=.1, d_py=0, d_pz=0, d_ppe=0, x=0, y=-.07, pit=5, ppit=2, cpit=6, bico=0, lequea=2, leque=0, cauda=2).p(3.38, abre=6, frente=-.05, y=0, pit=0)
    penas(a, "pit", (.8, 0), (1.3, 5), (1.9, -7), (2.1, 14, "volta"), (2.8, 8), (3.2, 0), atraso=.07); caudas(a, "pit", (.5, -8), (1.9, 12), (2.14, 42, "volta"), (2.8, 30), (3.2, 0)); caudas(a, "yaw", (.5, 0), (1.9, 8), (2.14, 30, "volta"), (2.8, 22), (3.2, 0)); gola(a, (.4, -10), (1.9, 18), (2.1, 60, "volta"), (2.8, 46), (3.3, 0)); pulsa(a, .5, .9, 1.3, 1.62, forca=.025); brisa(a, (.6, .6), (1.9, 1.2), (2.1, 3), (2.8, 2), (3.4, 0))

@golpe("pirococo", "estalo", 2.8)
def _(a):   # Cocócombustão: a capa se abre só o bastante para a mão sair. Ele ergue a asa devagar, estala... e vira as costas: nem precisa olhar
    capa(a); a.p(.32, y=-.06, pit=-2, cpit=-4, est=1.01, **MANTO).p(.78, yaw=-14, pyaw=-6, cyaw=10, pit=-4, d_frente=.8, d_abre=18, d_lequea=-4, d_mao=-24, olhos=.5, est=1.02, **so(MANTO, "e")).p(1.22, yaw=-18, d_frente=.9, d_abre=22, d_mao=-34, olhos=.6, cpit=3, est=1.03).treme(.95, 1.24, .8, 22)
    a.p(1.3, yaw=-10, d_frente=.74, d_abre=10, d_torce=30, d_lequea=16, d_mao=30, olhos=1, est=.95, y=-.12, cpit=10, cauda=20, leque=14, jeito="tiro").p(1.46, d_frente=.8, est=1.01, y=-.04)
    a.p(1.74, yaw=34, pyaw=10, cyaw=30, cpit=-10, crol=6, d_frente=.1, d_abre=74, d_torce=0, d_lequea=8, d_mao=0, olhos=1, cauda=6, jeito="sai").p(2.02, yaw=38, cyaw=34, d_abre=16, d_frente=.3, d_lequea=4).p(2.28, yaw=36, cyaw=34, cpit=-10, olhos=1, **MANTO).p(2.6, yaw=0, pyaw=0, cyaw=0, crol=0, cpit=2, frente=-.05, abre=8, lequea=0, olhos=0)
    penas(a, "pit", (1.2, 0), (1.34, 18, "tiro"), (1.7, 0), lados="d"); caudas(a, "pit", (1.24, 0), (1.4, 30, "volta"), (2.1, 0)); gola(a, (1.24, 0), (1.34, 34, "volta"), (1.9, 6), (2.5, 0)); brisa(a, (1.2, .2), (1.4, 2), (2.2, 1), (2.7, 0))

@golpe("pirococo", "penas", 3.0)
def _(a):   # Penas de Brasa: a capa é o leque. Uma asa corta de baixo para cima, a outra de lado, e num salto as duas se sacodem e disparam tudo
    capa(a); a.p(.26, y=-.22, yaw=30, pyaw=10, cyaw=-28, d_frente=-.4, d_abre=24, e_frente=.3, e_abre=-8, est=.95, d_pz=-.2, e_pz=.18).p(.46, y=-.08, yaw=-30, pyaw=-12, cyaw=32, d_frente=.95, d_abre=30, d_lequea=16, e_abre=34, e_frente=-.35, bico=18, est=1.04, jeito="tiro").p(.64, yaw=-38, d_frente=1.15, d_abre=44, bico=4)
    a.p(.92, y=-.22, yaw=-42, cyaw=36, e_frente=-.05, e_abre=96, e_lequea=-4, d_frente=.4, d_abre=10, d_lequea=2, est=.95, d_pz=.16, e_pz=-.18).p(1.1, y=-.1, yaw=34, pyaw=12, cyaw=-34, e_frente=.9, e_abre=6, e_lequea=16, d_frente=-.35, d_abre=34, bico=18, est=1.03, jeito="tiro").p(1.3, yaw=42, e_frente=.62, e_abre=-10, bico=4)
    a.p(1.62, y=-.4, yaw=0, pyaw=0, cyaw=0, pit=14, ppit=8, cpit=4, est=.89, d_pz=0, e_pz=0, **MANTO).pulo(1.7, 2.34, .52, .28).p(1.86, y=0, pit=-18, ppit=-10, cpit=2, frente=-.25, abre=124, lequea=2, est=1.07, jeito="sai").p(2.02, pit=20, ppit=12, cpit=-20, frente=1.0, abre=30, lequea=18, bico=36, est=1.04, cauda=26, jeito="tiro")
    a.p(2.2, frente=.4, abre=84, lequea=8, pit=8, cpit=-6, bico=10).p(2.38, y=-.32, pit=14, ppit=6, cpit=-2, frente=.1, abre=76, bico=4, est=.92, lequea=8, jeito="tiro").p(2.58, y=-.16, abre=28, frente=.05, est=1).p(2.8, y=-.02, pit=-1, ppit=0, cpit=-2, frente=-.05, abre=8, lequea=0, bico=0, est=1, cauda=0)
    penas(a, "pit", (.3, 0), (.5, 20, "tiro"), (.85, 0), lados="d", atraso=.03); penas(a, "pit", (.95, 0), (1.14, 20, "tiro"), (1.5, 0), lados="e", atraso=.03); penas(a, "pit", (1.8, -8), (2.05, 22, "tiro"), (2.5, 0), atraso=.03); caudas(a, "pit", (1.7, 0), (1.9, -18), (2.34, 32), (2.8, 0)); gola(a, (1.8, 0), (2.04, 44, "volta"), (2.7, 0)); brisa(a, (.4, 1.6), (1.5, 1.2), (2.0, 3), (2.5, 1.4), (2.95, 0))

# ------------------------------------------------------------------ a Chama Reencarnada: desaba em cinza e volta do ovo
@golpe("pirococo", "cinzas", 1.7)
def _(a):   # as pernas falham, tenta se erguer uma última vez, a capa desaba por cima dele... e a brasa apaga
    capa(a); a.p(.14, pit=-10, cpit=-20, bico=30, crol=-9, abre=58, frente=-.1, y=-.04, jeito="tiro").p(.42, y=-.3, pit=12, cpit=16, crol=8, abre=20, frente=.1, bico=6, olhos=.5, d_pz=-.24, e_pz=.1).p(.68, y=-.2, pit=0, ppit=-4, cpit=-14, crol=-3, abre=66, frente=0, lequea=6, olhos=.2).p(1.04, **{**OVO, "crol": 0}).p(1.3, **{**OVO, "est": .84, "y": -.42}).p(1.68, **{**OVO, "est": .82, "y": -.43})
    caudas(a, "pit", (.6, 0), (1.1, -18), (1.69, -22)); gola(a, (.5, 0), (.7, 20), (1.1, -18), (1.69, -20)); a.c.obriga_final = True; a.c.solta_fim = 0; a.fica = True
@golpe("pirococo", "renascer", 3.2)
def _(a):   # silêncio; o coração bate uma vez, duas; a capa se levanta um dedo de cada vez; e o corpo sobe primeiro, as asas abrem depois, a cauda por último
    capa(a); a.comeca = True; a.p(.02, **{**OVO, "est": .82, "y": -.43}); pulsa(a, .2, .52, .74, .88, forca=.09); a.treme(.6, 1.0, 2.4, 21).p(.94, **{**OVO, "est": .8, "y": -.45, "lequea": 9})
    a.p(1.06, y=0, pit=-16, ppit=-10, cpit=-18, cy=.06, cz=0, abre=30, frente=.3, est=1.16, olhos=.8, d_pz=0, e_pz=0, jeito="tiro").p(1.22, pit=-24, ppit=-16, cpit=-36, abre=132, frente=-.08, lequea=10, est=1.1, olhos=.5, bico=46, cauda=42, leque=28, jeito="volta"); voa(a, (1.0, 0), (1.34, .66, "sai"), (1.9, .8), (2.1, .74), (2.46, 0, "entra"), (3.2, 0), encolhe=.12); a.canta(1.2, 1.9, 1.3)
    a.p(1.9, abre=118, pit=-18, cpit=-32, bico=30, olhos=.3, est=1.05).p(2.24, abre=124, frente=.02, pit=3, ppit=0, cpit=8, olhos=0, bico=0, lequea=2).p(2.5, y=-.38, pit=14, ppit=6, cpit=-6, abre=92, frente=.05, lequea=8, est=.9, d_pz=-.14, e_pz=.16, cauda=24, leque=0, jeito="tiro").p(2.74, y=-.18, est=1.0, abre=36, frente=.05).p(3.02, y=-.02, pit=0, ppit=0, cpit=0, cy=0, abre=8, frente=-.05, lequea=0, d_pz=0, e_pz=0, cauda=0)
    caudas(a, "pit", (.01, -22, "fica"), (1.0, -26), (1.3, 46, "volta"), (1.9, 30), (2.4, 34), (3.0, 0)); caudas(a, "yaw", (1.0, 0), (1.3, 32, "volta"), (2.0, 24), (2.9, 0)); penas(a, "pit", (1.1, 0), (1.3, 15, "volta"), (1.9, 7), (2.5, 0)); gola(a, (.01, -20, "fica"), (.95, -20), (1.16, 64, "volta"), (1.9, 44), (2.6, 10), (3.0, 0)); brisa(a, (1.0, 0), (1.3, 3), (2.4, 2), (3.1, 0))
