"""Os golpes que só um galeto tem. O efeito aprovado (fogo, corvos, coroa, cristais...) fica como estava, no tempo dele; a atuação do corpo é nova.
Cada função monta um Palco em cima da guarda; TRUQUES diz de quem é, o nome do clipe e quanto dura. O instante da batida é o do servidor (ClipesRinha)."""
import numpy as np
from curvas import K, pulso, treme
from palco import Palco
from luta import guarda
from viver import TAU

TRUQUES = {}
def de(id_, nome, dur):
    def f(fn): TRUQUES.setdefault(id_, {})[nome] = (dur, fn); return fn
    return f
def faz(e, j, nome):
    d, f = TRUQUES[e.id][nome]; a = Palco(e, j, d, nome, base=guarda(e, j)); a.efeitos = [n for n in e.efeitos if n != "galeto"]; k = f(a) or 1.0
    c = a.feito(); c.copiar(nome, a.efeitos, escala_tempo=k); return c

def avanca(a, de, ate, alto=.1, pe=.2): return a.pulo(de, ate, alto, pe)

# ---- iniciais ------------------------------------------------------------------------------------------------
@de("esporoco", "protecao", 2.6)
def _(a):   # se fecha em botão com as folhas na frente, aguenta, e desabrocha
    a.p(.32, y=.03, pit=-8, ppit=-6, cpit=-8, abre=62, frente=-.1, est=1.04, cauda=-6).p(.62, y=-.32, pit=16, ppit=10, cpit=20, abre=12, frente=.8, lequea=12, est=.9, olhos=1, cauda=24, px=.08, jeito="tiro").p(1.55, y=-.34, pit=17, cpit=21).treme(.62, .95, 1.2, 20).vaivem("rol", .95, 1.7, 3, 1.6)
    a.p(1.86, y=.04, pit=-10, ppit=-9, cpit=-16, abre=74, frente=0, lequea=16, est=1.05, olhos=0, cauda=14, leque=14, bico=16, px=0, jeito="volta").p(2.2, abre=60, y=.01, bico=4)
@de("cocorvolt", "trovoada", 3.03)
def _(a):   # chama o raio com as asas, deixa ele correr pelo corpo e dá a sentença para a frente
    a.p(.3, y=-.2, pit=10, ppit=6, cpit=20, abre=14, frente=.2, est=.95, olhos=.6).p(.68, y=.08, pit=-8, ppit=-8, cpit=-16, abre=98, frente=.05, lequea=14, est=1.06, olhos=0, cauda=12, ppe=16, bico=16, jeito="volta").p(1.28, y=.1, abre=104, cpit=-20, bico=26).treme(.7, 1.3, 2.6, 22)
    a.p(1.5, y=-.18, pit=17, ppit=10, cpit=2, abre=30, frente=.86, lequea=-8, est=.96, ppe=0, bico=30, cauda=20, jeito="tiro").p(2.0, pit=18, frente=.9, bico=20).treme(1.5, 1.95, 1.6, 19).p(2.4, y=.01, pit=0, ppit=-2, cpit=0, abre=22, frente=.15, est=1.01, bico=0, cauda=2, lequea=0)
@de("renacoco", "cura", 3.4)
def _(a):   # ajoelha, junta a luz nas asas em concha, e a solta para cima
    a.p(.5, y=.02, abre=54, frente=.15, cpit=-6, est=1.01).p(1.0, y=-.42, pit=14, ppit=12, cpit=24, abre=10, frente=.72, olhos=1, est=.96, d_pz=.22, e_pz=-.3).p(1.42, y=-.46, cpit=27, frente=.68).vaivem("crol", .9, 1.6, 3, 1.4).p(1.7, y=.06, pit=-8, ppit=-12, cpit=-26, cy=.1, abre=86, frente=.1, lequea=14, est=1.06, ppe=18, d_pz=0, e_pz=0, cauda=18, leque=12, bico=12, jeito="volta").p(2.45, y=.08, abre=94, cpit=-28, olhos=.9, bico=4).p(2.95, y=-.03, pit=2, ppit=0, cpit=2, cy=0, abre=14, frente=.1, ppe=0, olhos=.2, est=1, cauda=2)
@de("frankoco", "costura_tectonica", 3.0)
def _(a):   # ergue um braço, ergue o outro, desaba os dois no chão e puxa a terra como quem puxa linha
    a.p(.2, y=-.08, pit=6).p(.42, d_abre=60, d_frente=.75, rol=-6, cpit=-4, jeito="tiro").p(.62, d_abre=62).p(.8, e_abre=60, e_frente=.75, rol=5, jeito="tiro").p(1.0, rol=0, pit=-12, ppit=-8, cpit=-16, abre=84, frente=.8, y=.05, est=1.05, ppe=10, bico=16).p(1.28, pit=-15, abre=90)
    a.p(1.5, y=-.34, pit=27, ppit=12, cpit=14, abre=26, frente=.66, est=.88, ppe=0, bico=30, jeito="entra").p(1.78, y=-.33, bico=8).treme(1.5, 1.85, 2.4, 17).p(1.95, pit=22).p(2.2, y=-.05, pit=-13, ppit=-10, cpit=-10, abre=34, frente=.4, est=1.04, bico=24, jeito="tiro").treme(2.1, 2.45, 1.4, 14).p(2.55, pit=-9, bico=0).p(2.8, y=-.02, pit=2, ppit=0, cpit=0, abre=4, frente=0, est=1)
@de("cabacoco", "veredito_da_porta_fechada", 4.0)
def _(a):   # a casa se ergue nas pernas, range de um lado para o outro, e senta em cima do assunto
    a.p(.35, y=-.24, est=.97, cpit=6, abre=8).p(.85, y=.06, est=1.03, abre=26, cpit=-6).p(1.15, rol=6, x=.08, crol=-6, abre=34).p(1.5, rol=-6, x=-.08, crol=6).p(1.85, rol=0, x=0, crol=0, y=.13, est=1.05, abre=48, cpit=-16, bico=24, ppe=18, pit=-5).p(2.0, y=.14, pit=-6)
    a.p(2.2, y=-.62, est=.92, abre=60, cpit=16, bico=4, ppe=0, pit=4, jeito="entra").p(2.36, y=-.5, est=1.02, abre=30).p(2.52, y=-.58, est=.97, abre=22).treme(2.2, 2.7, 1.8, 17).p(3.05, y=-.56, cpit=8, olhos=.8).p(3.5, y=-.02, est=1.02, cpit=-4, olhos=0, abre=12).p(3.75, y=0, est=1, abre=2)
@de("sirenoco", "canto", 4.2)
def _(a):   # uma nota para cada lado e a grande para o céu, com vibrato; fecha numa mesura
    a.p(.35, y=-.1, ppit=6, cpit=10, abre=8, frente=.1, est=.975, olhos=.7).p(.75, y=.01, x=.09, rol=7, yaw=12, crol=-9, cpit=-14, cy=.05, bico=24, d_abre=46, e_abre=14, est=1.02, cauday=-14).p(1.05, bico=16, d_abre=50).p(1.35, x=-.09, rol=-7, yaw=-12, crol=9, cpit=-16, bico=28, e_abre=48, d_abre=16, cauday=14).p(1.65, x=0, rol=0, yaw=0, crol=0, y=-.16, pit=10, ppit=8, cpit=16, abre=8, bico=0, est=.955, olhos=1, cauday=0)
    a.p(2.0, y=.09, pit=-10, ppit=-13, cpit=-34, cy=.14, abre=56, lequea=14, est=1.06, ppe=18, bico=38, cauda=20, leque=14, jeito="volta").p(3.0, y=.08, abre=62, bico=34, cpit=-36).canta(2.0, 3.0, 1.3).vaivem("crol", 2.05, 3.0, 6, 1.5).vaivem("d_abre", 2.05, 3.0, 6, 3).vaivem("e_abre", 2.05, 3.0, 6, 3)
    a.p(3.45, y=-.12, pit=18, ppit=10, cpit=20, cy=0, abre=40, frente=-.05, est=.985, ppe=0, bico=0, cauda=12, leque=4, e_pz=-.3).p(3.72, pit=18).p(4.0, y=0, pit=1, ppit=0, cpit=0, abre=4, frente=0, est=1, olhos=0, cauda=0, e_pz=0)
@de("quetzalcoco", "tempestade", 3.4)
def _(a):   # sobe no próprio vento e bate as asas duas vezes: a primeira junta as folhas, a segunda manda
    a.p(.35, y=-.24, pit=12, ppit=6, cpit=8, abre=-6, frente=.15, est=.95, cauda=-8).pulo(.62, 2.75, .13, .12).p(.8, y=0, pit=-8, ppit=-8, cpit=-10, abre=48, lequea=10, est=1.05, cauda=18, leque=10, bico=16).p(1.05, abre=-8, frente=.3, pit=4, y=.07, lequea=-6).p(1.3, abre=54, frente=-.12, pit=-16, ppit=-10, cpit=-12, y=.02, lequea=12, bico=28)
    a.p(1.5, abre=2, frente=.6, pit=20, ppit=10, cpit=4, y=.1, lequea=-8, est=1.03, cauda=26, jeito="tiro").p(1.85, abre=6, frente=.55, bico=20).p(2.2, abre=40, frente=.05, pit=2, ppit=0, cpit=-2, cauda=10, bico=6).p(2.5, abre=6, frente=.1, y=.03).p(2.78, y=-.2, est=.95, abre=20, frente=0, cpit=4, bico=0, cauda=0, leque=0).p(3.1, y=0, est=1, abre=2, cpit=0, pit=0).vaivem("cauday", .4, 2.8, 14, 1.5)
@de("wukoco", "bastao", 2.2)
def _(a):   # molinete com o bastão, um giro inteiro do corpo e a pancada de cima para baixo
    a.p(.2, y=-.18, pit=6, yaw=-26, pyaw=-10, cyaw=0, d_abre=26, e_abre=30, est=.97).p(.5, y=-.1, yaw=16, pyaw=8, d_abre=40, bico=10).p(.7, y=-.26, yaw=0, pyaw=0, est=.94, abre=16).pulo(.72, 1.18, .22, .4, gira=1).p(.98, y=.02, pit=-14, ppit=-8, cpit=-10, d_abre=70, d_frente=.75, e_abre=60, est=1.06, bico=28).p(1.2, y=-.34, pit=26, ppit=12, cpit=0, d_abre=10, d_frente=.8, e_abre=52, e_frente=-.2, est=.92, d_pz=.3, e_pz=-.36, jeito="tiro").p(1.5, y=-.33).treme(1.2, 1.42, 1.6, 20).p(1.85, y=-.04, pit=0, ppit=0, cpit=-4, d_abre=14, d_frente=.1, e_abre=8, e_frente=0, est=1.01, bico=0, d_pz=0, e_pz=0)
@de("alvorante", "esgrima", 4.0)
def _(a):   # saúda com a lâmina, finta duas vezes, e a estocada de um passo só
    a.p(.35, yaw=-24, pyaw=-8, e_abre=12, e_frente=1.02, d_abre=10, d_frente=-.15, y=.02, pit=-3, cpit=-4).p(.62, e_frente=1.25, cpit=5, olhos=.6).p(.86, e_frente=.75, e_abre=54, olhos=0, y=-.1, jeito="tiro").p(1.06, e_abre=6, e_frente=.9, y=-.12, pit=8, e_pz=.2, jeito="tiro").p(1.3, e_abre=44, e_frente=.95, yaw=-14, jeito="tiro").p(1.48, e_abre=8, e_frente=.88, yaw=-24)
    a.p(1.82, y=-.24, yaw=-46, pyaw=-16, cyaw=0, pit=-8, z=-.1, e_abre=24, e_frente=-.4, d_abre=16, d_frente=.5, est=.965, e_pz=-.14, d_pz=.16).pulo(1.84, 2.08, .05, .06).p(2.1, y=-.36, yaw=20, pyaw=14, pit=24, ppit=8, cpit=0, z=.16, e_abre=8, e_frente=.74, d_abre=52, d_frente=-.5, est=1.05, e_pz=1.0, d_pz=-1.0, d_ppe=34, bico=16, cauda=14, leque=8, jeito="tiro").p(2.4, z=.18, bico=6)
    a.pulo(2.5, 2.86, .09, .1).p(2.88, y=-.08, yaw=-18, pyaw=-6, pit=2, ppit=0, z=0, e_abre=40, e_frente=.6, d_abre=8, d_frente=0, est=.985, e_pz=.1, d_pz=-.1, d_ppe=0, bico=0, cauda=2, leque=0).p(3.05, e_abre=76, e_frente=.75, jeito="tiro").p(3.4, yaw=-6, e_abre=10, e_frente=.95, cpit=8, olhos=.8, pit=8, y=-.04).p(3.7, e_frente=.2, e_abre=4, yaw=0, cpit=0, olhos=0, pit=1, y=0)
@de("alvorante", "voo", 3.4)
def _(a): return _mergulho(a, 1.0)
@de("cisnevao", "voo", 3.4)
def _(a): return _mergulho(a, .55)
@de("corveu", "voo", 3.4)
def _(a): return _mergulho(a, 1.2)
def _mergulho(a, brabo):
    """Levanta voo de verdade: três batidas subindo, para lá em cima um instante, e desce rasgando."""
    a.p(.32, y=-.4, pit=18, ppit=8, cpit=2, abre=56, frente=-.15, lequea=8, est=.93, cauda=-8).pulo(.4, 2.4, .52, .1); c, t = a.c, a.t
    a.p(.52, y=.02, pit=-12, ppit=-6, cpit=-12, abre=8, frente=.2, est=1.07, lequea=-8, ppe=34, cauda=16).p(.76, abre=88, frente=-.05, lequea=12, pit=-4).p(.96, abre=10, frente=.2, lequea=-8).p(1.2, abre=90, frente=-.05, lequea=12).p(1.38, abre=22, frente=.15).p(1.62, abre=98, frente=-.1, lequea=16, pit=-20, ppit=-10, cpit=-4, est=1.03, bico=26 * brabo, d_pz=.3, e_pz=.2, d_py=.3, e_py=.2, cauda=24, leque=16)
    a.p(1.9, pit=34, ppit=8, cpit=8, abre=44, frente=-.45, lequea=-8, est=1.08, d_pz=-.4, e_pz=-.4, d_py=0, e_py=0, cauda=6, leque=0, jeito="tiro").p(2.12, pit=30, abre=40).p(2.38, pit=-10, ppit=-6, cpit=0, abre=80, frente=.1, lequea=12, est=1.0, d_pz=.2, e_pz=.1, ppe=0, bico=0, cauda=20).p(2.58, y=-.3, pit=12, abre=46, est=.93, d_pz=0, e_pz=0, cauda=4, jeito="sai").p(2.95, y=.01, pit=0, ppit=0, abre=6, frente=0, lequea=0, est=1.01, cauda=0)
@de("cisnevao", "aurora", 5.0)
def _(a):   # recolhe a luz no peito, deixa crescer, e o cisne sai voando pela frente
    a.p(.5, y=-.14, pit=8, ppit=8, cpit=22, abre=16, frente=.7, olhos=.8, est=.975).p(1.1, y=-.16, cpit=24, abre=20, frente=.66).p(2.05, y=.04, pit=-6, ppit=-10, cpit=-2, abre=62, frente=.3, lequea=10, olhos=.2, est=1.03, ppe=10, cauda=14, leque=8).treme(1.6, 2.15, .9, 19)
    a.p(2.3, y=.08, pit=-10, ppit=-14, cpit=-16, abre=98, frente=0, lequea=18, est=1.05, ppe=20, bico=20, olhos=0, cauda=24, leque=16, jeito="volta").p(2.95, y=.09, pit=-12, abre=102, cpit=-18, bico=10).p(3.2, y=-.1, pit=16, ppit=8, cpit=0, abre=54, frente=.55, lequea=0, est=.985, ppe=0, bico=26, jeito="tiro").p(3.7, pit=16, frente=.6, bico=8).p(4.15, y=-.08, pit=14, ppit=8, cpit=18, abre=46, frente=0, olhos=1, cauda=10, leque=4, bico=0).p(4.65, y=0, pit=1, ppit=0, cpit=0, abre=5, olhos=0, est=1, cauda=0)
@de("corveu", "pressagio", 3.7)
def _(a):   # solta um corvo de cada asa e o terceiro do bico; acompanha com os olhos e ri
    a.p(.4, y=-.18, pit=12, ppit=7, cpit=14, abre=8, frente=.7, est=.96).p(.7, d_abre=78, d_frente=.1, yaw=12, cyaw=20, crol=-6, cpit=-6, y=-.08, d_lequea=10, jeito="tiro").p(.96, d_abre=66).p(1.12, d_abre=20, d_frente=.4, e_abre=78, e_frente=.1, e_lequea=10, yaw=-12, cyaw=-20, crol=6, jeito="tiro").p(1.36, e_abre=66).p(1.5, y=-.26, yaw=0, cyaw=0, crol=0, cpit=16, abre=14, frente=.4, est=.94)
    a.p(1.7, y=.05, pit=-8, ppit=-10, cpit=-22, cy=.08, abre=88, frente=0, lequea=16, est=1.06, bico=40, cauda=22, leque=16, jeito="volta").p(2.3, abre=80, cpit=-26, cyaw=14, bico=16).treme(1.7, 2.15, 1.2, 16).p(2.6, y=-.14, pit=12, ppit=6, cpit=8, cyaw=0, cy=0, abre=14, frente=.6, est=.98, bico=14, cauda=4, leque=0, lequea=0).vaivem("y", 2.6, 3.2, .04, 6).vaivem("cpit", 2.6, 3.2, 5, 6).p(3.2, bico=8, frente=.5)
@de("corveu", "revoada", 5.4)
def _(a):   # maestro da noite: chama o bando, ergue o eclipse atrás de si e manda todos de uma vez
    a.p(.5, y=-.3, pit=16, ppit=10, cpit=24, abre=8, frente=.78, est=.94, olhos=1).p(.95, y=-.32).p(1.3, cpit=2, olhos=0, y=-.24).p(2.3, y=.08, pit=-8, ppit=-11, cpit=-16, abre=96, frente=0, lequea=18, est=1.06, ppe=16, cauda=26, leque=20, bico=20).p(2.85, y=.1, abre=104, cpit=-22, bico=34).treme(2.0, 2.95, 1.4, 16)
    a.p(3.1, y=-.2, pit=22, ppit=12, cpit=0, abre=34, frente=.8, lequea=-8, est=.96, ppe=0, bico=36, cauda=16, d_pz=.2, e_pz=-.26, jeito="tiro").p(3.8, pit=22, frente=.86, bico=22).p(4.15, bico=0).p(4.6, y=-.1, pit=14, ppit=8, cpit=16, abre=10, frente=.6, olhos=.7, d_pz=0, e_pz=0, cauda=6, leque=2, lequea=0, est=.99).p(5.05, y=0, pit=1, ppit=0, cpit=0, frente=.05, abre=2, olhos=0, est=1, cauda=0, leque=0)
@de("alectarion", "adaptacao", 4.0)
def _(a):   # de olhos fechados; a cada selo que acende o corpo se ajeita um pouco, até não ter mais por onde errar
    a.p(.4, y=-.12, pit=8, ppit=5, cpit=16, abre=6, frente=.35, olhos=1, est=.98)
    for i, h in enumerate((.47, .81, 1.15, 1.49, 1.90, 2.24, 2.58, 2.92)):
        s = 1 if i % 2 else -1; q = (i + 1) / 8; a.p(h + .07, y=-.12 + .16 * q + .03, pit=8 - 13 * q, ppit=5 - 13 * q - 2, cpit=16 - 24 * q - 4, crol=3 * s * (1 - q), abre=8 + 62 * q ** 1.3, frente=.35 * (1 - q), yaw=3 * s * (1 - q), olhos=1 if i < 7 else 0, est=1 + .03 * q, jeito="tiro")
        if i < 7: a.p(h + .28, y=-.12 + .16 * q, cpit=16 - 24 * q)
    a.p(3.25, abre=74, y=.05, lequea=8, cauda=10, leque=8).p(3.65, y=-.02, pit=0, ppit=-2, cpit=0, abre=10, est=1, lequea=0, cauda=2, leque=0)
@de("alectarion", "oitava_volta", 5.8)
def _(a):   # ergue a lâmina devagar, volta por volta; na oitava ela desce uma vez só
    s = 1; a.p(.5, y=-.1, pit=6, ppit=4, cpit=12, abre=8, frente=.3, olhos=1, est=.98).p(1.3, y=-.06, d_abre=30, d_frente=.35, cpit=8).p(1.77, olhos=0, cpit=0, d_abre=52, d_frente=.5, yaw=10).p(3.3, y=.06, pit=-9, ppit=-8, cpit=-6, yaw=26, pyaw=10, cyaw=0, d_abre=92, d_frente=.95, d_lequea=10, e_abre=34, e_frente=.55, est=1.05, ppe=12, cauda=16, leque=12, d_pz=-.24, e_pz=.2).p(3.48, y=.08, yaw=30, d_frente=1.0).treme(2.6, 3.5, 1.1, 18)
    a.p(3.65, y=-.32, pit=24, ppit=12, cpit=2, yaw=-26, pyaw=-14, d_abre=16, d_frente=.42, d_lequea=-6, e_abre=60, e_frente=-.3, est=.95, ppe=0, d_pz=.5, e_pz=-.5, bico=14, cauda=22, jeito="tiro").p(4.3, y=-.33, pit=25, bico=0, yaw=-28).p(4.75, y=-.05, pit=2, ppit=0, cpit=2, yaw=0, pyaw=0, d_abre=26, d_frente=.4, e_abre=10, e_frente=0, est=1, d_pz=0, e_pz=0, cauda=4, leque=2).p(5.2, d_abre=4, d_frente=0, olhos=.8, cpit=8, y=-.03).p(5.5, olhos=0, cpit=0, y=0)
# O cavaleiro da véspera. Tudo dele é espada pesada: prepara devagar, para no ar, cai de uma vez, fica cravado e só então se recolhe.
# O lado direito é a espada; o esquerdo, a asa caída, que só obedece quando a escuridão manda.
@de("vesperon", "salto", 5.0)
def _(a):   # três cambalhotas com a espada: cada pancada racha o chão, cada salto vai mais alto que o anterior; a terceira fica cravada
    a.pano((.4, -6), (.7, 30, "volta"), (1.1, 46, "tiro"), (1.34, 6), (1.6, 34), (2.02, 48, "tiro"), (2.4, 4), (2.9, 36), (3.45, 54, "tiro"), (3.95, 2), (4.3, 16), (4.9, 0)).foices((.5, 0), (.8, 18), (1.12, 30, "volta"), (1.35, 6), (1.7, 20), (2.02, 34, "volta"), (2.4, 4), (3.0, 24), (3.46, 42, "volta"), (4.0, 8), (4.9, 0)); a.c.crava = {"d"}; a.p(.4, y=-.34, pit=16, ppit=6, cpit=-14, yaw=-14, d_frente=-.02, d_abre=16, est=.93, d_pz=-.22, e_pz=.24).p(.52, y=-.36, cpit=-15)
    for de, ate, alto, para in ((.54, 1.08, .74, 1.34), (1.42, 1.98, .92, 2.3), (2.66, 3.42, .98, 3.98)):
        a.cambalhota(de, ate, alto).p(de + .1, y=0, pit=6, ppit=8, cpit=10, yaw=0, d_frente=.7, d_abre=0, d_varre=24, e_abre=10, est=1.05, d_pz=.1, e_pz=-.1, jeito="sai").p(de + .62 * (ate - de), d_frente=1.6, ppit=14, cpit=16, est=1.02, cauda=40)
        a.p(ate + .03, y=-.34, pit=22, ppit=10, cpit=-10, d_frente=.87, d_varre=26, e_abre=0, e_frente=.1, est=.91, cauda=26, d_pz=.34, e_pz=-.36, jeito="tiro").treme(ate + .02, ate + .3, 2.2, 17).p(para, y=-.3, pit=20, d_frente=.86, est=.96, cauda=10)
        if para == 2.3: a.p(2.6, y=-.4, pit=14, ppit=4, cpit=-16, yaw=-18, d_frente=0, d_varre=0, d_abre=20, est=.92, d_pz=-.2, e_pz=.22)
    a.p(4.1, y=-.36, pit=24, cpit=2).p(4.26, y=-.1, pit=2, ppit=-4, cpit=-6, d_frente=1.15, d_varre=10, est=1.02, jeito="tiro").p(4.62, y=-.06, pit=4, ppit=0, cpit=4, d_frente=.1, d_varre=0, d_abre=18, est=.99, cauda=2, d_pz=0, e_pz=0, e_frente=0)
@de("vesperon", "estocada", 3.8)
def _(a):   # de lado, a ponta mirando o rival, tudo quieto... um passo que não acaba, a lâmina congelando o que toca, e o rasgo para cima
    a.pano((.5, -6), (1.0, -8), (1.16, 42, "tiro"), (1.7, 10), (2.16, 30, "tiro"), (2.6, 6), (3.6, 0)).foices((.6, 0), (1.0, -6), (1.18, 24, "volta"), (1.9, 6), (2.18, 32, "volta"), (2.9, 4), (3.6, 0)); a.c.crava = {"d"}; a.p(.4, yaw=-44, pyaw=-10, cyaw=0, y=-.24, pit=2, cpit=-2, z=-.18, d_frente=1.0, d_abre=0, d_varre=-28, d_az=-.3, e_abre=6, est=.97, d_pz=-.4, e_pz=.4).p(1.0, yaw=-50, y=-.34, z=-.26, pit=-4, d_varre=-26, d_az=-.38, est=.94).treme(.6, 1.0, .7, 20)
    a.p(1.14, yaw=16, pyaw=10, y=-.38, pit=26, ppit=8, cpit=-8, z=.42, d_frente=1.0, d_varre=27, d_az=.34, est=1.06, d_pz=1.0, e_pz=-1.05, e_frente=-.3, e_abre=16, cauda=24, jeito="tiro").p(1.75, z=.5, y=-.36, pit=24, cauda=12).p(1.95, y=-.4, est=.97, cpit=0)
    a.p(2.14, yaw=-22, pyaw=-10, y=.04, pit=-10, ppit=-8, cpit=-12, z=.3, d_frente=1.62, d_varre=16, d_abre=10, d_az=0, est=1.05, d_pz=.3, e_pz=-.4, e_frente=0, e_abre=8, cauda=18, jeito="tiro").p(2.5, y=.03, d_frente=1.66, z=.24).p(2.78, yaw=-8, pyaw=0, y=-.12, pit=8, ppit=2, cpit=4, z=.1, d_frente=.55, d_varre=0, d_abre=42, est=.98, jeito="tiro").p(3.3, yaw=0, y=-.03, pit=4, z=0, d_frente=.04, d_abre=10, e_abre=0, d_pz=0, e_pz=0, est=1, cauda=2)
@de("vesperon", "ceifa", 4.0)
def _(a):   # duas voltas arrastando a lâmina em roda; no embalo, a asa caída acorda, passa por cima da cabeça e desaba no chão
    a.pano((.5, -6), (.9, 34, "volta"), (1.5, 30), (1.8, 6), (2.0, -4), (2.26, 46, "tiro"), (2.8, 6), (3.6, 0)).foices((.6, 0), (1.0, 26), (1.6, 18), (2.0, 4), (2.28, 38, "volta"), (2.9, 6), (3.7, 0)); a.c.crava = {"d", "e"}; a.p(.45, yaw=-52, pyaw=-12, cyaw=20, y=-.32, pit=10, ppit=4, cpit=-6, d_abre=34, d_frente=.12, est=.95, d_pz=-.26, e_pz=.28).p(.62, yaw=-56, y=-.34)
    a.giro(.64, 1.62, 1, "suave"); a.c.yaw += K(a.t, [(0, 0), (.9, 0), (1.62, 360, "io")])
    a.p(.8, yaw=0, pyaw=14, cyaw=0, y=-.28, pit=14, d_abre=44, d_frente=.34, est=1.02, cauda=16, d_pz=0, e_pz=0, jeito="sai").p(1.5, y=-.24, d_abre=46, e_abre=30, e_frente=0).p(1.74, y=-.2, yaw=-26, pyaw=-16, pit=2, d_abre=24, d_frente=0, e_abre=70, e_frente=.5, est=1.0)
    a.p(1.98, y=.02, yaw=-30, pyaw=-18, pit=-12, ppit=-6, cpit=-8, e_abre=30, e_frente=1.5, est=1.05, rol=6).p(2.1, y=.04, e_frente=1.6).p(2.24, y=-.4, yaw=24, pyaw=18, pit=26, ppit=10, cpit=-6, rol=-6, e_abre=4, e_frente=.86, est=.92, cauda=26, d_pz=-.4, e_pz=.4, jeito="tiro").treme(2.23, 2.6, 2.4, 16).p(2.8, y=-.38, pit=26, cpit=8, est=.96)
    a.acorda((1.1, 0), (1.6, 1), (2.8, 1), (3.1, .1, "entra"), (3.6, 0)).fumo((1.1, 1), (2.2, 1.6), (2.6, 1.7), (3.3, 1)).p(3.2, y=-.16, yaw=6, pyaw=0, rol=4, pit=10, ppit=4, cpit=10, e_frente=.1, e_abre=0, d_abre=12, est=.98, cauda=4, d_pz=0, e_pz=0).p(3.65, y=-.03, yaw=0, rol=0, pit=3, ppit=0, cpit=0, d_abre=6, d_frente=0, e_frente=0, est=1)
@de("vesperon", "uivo", 5.6)
def _(a):   # crava a espada, ajoelha e deixa a escuridão entrar: a asa caída se debate, a fumaça cresce, ele some dentro dela... e uiva
    a.pano((.5, 10), (.68, 14), (.86, 30, "tiro"), (1.3, 2), (2.6, 8), (2.9, -8), (3.08, 52, "volta"), (4.2, 36), (4.8, 4), (5.4, 0)).foices((.8, 0), (.9, 18, "volta"), (1.5, 2), (2.8, -4), (3.08, 44, "volta"), (4.2, 36), (5.2, 0)); a.c.crava = {"d"}; a.p(.5, y=.05, pit=-7, ppit=-6, cpit=-4, d_frente=1.5, d_varre=24, d_abre=4, est=1.03).p(.68, y=.06, d_frente=1.55).p(.84, y=-.34, pit=16, ppit=8, cpit=16, d_frente=.86, d_varre=22, d_abre=0, est=.94, d_pz=.24, e_pz=-.3, cauda=14, jeito="tiro").treme(.84, 1.1, 1.8, 17)
    a.p(1.6, y=-.38, pit=18, ppit=10, cpit=26, est=.95, cauda=-4, e_abre=8).p(2.5, y=-.42, pit=20, ppit=12, cpit=32, d_frente=.88, est=.93, e_abre=26, e_frente=.1).p(2.86, y=-.48, pit=24, ppit=14, cpit=38, d_frente=.9, est=.89, e_abre=-4, e_frente=.3).treme(1.3, 2.2, .8, 15).treme(2.1, 2.9, 1.9, 19).vaivem("e_abre", 1.1, 2.7, 15, 4.5)
    a.p(3.04, y=.06, pit=-9, ppit=-14, cpit=-42, cy=.1, d_frente=.8, d_varre=20, e_abre=96, e_frente=.2, est=1.07, cauda=32, d_pz=.1, e_pz=-.16, jeito="volta").p(4.2, y=.04, cpit=-46, e_abre=104, est=1.05).canta(3.04, 4.2, 1.5).treme(3.04, 3.5, 2.2, 18).vaivem("e_abre", 3.1, 4.2, 6, 3)
    a.acorda((.9, 0), (1.5, .6), (2.8, .8), (3.04, 1), (4.2, 1), (4.7, 0)).fumo((.84, 1), (2.8, 2.1, "entra"), (3.1, 2.7, "tiro"), (4.2, 2.3), (5.0, 1))
    a.p(4.65, y=-.18, pit=10, ppit=6, cpit=12, cy=0, d_frente=.5, d_varre=8, d_abre=20, e_abre=4, e_frente=0, est=.97, cauda=6).p(5.2, y=-.02, pit=2, ppit=0, cpit=0, d_frente=.02, d_varre=0, d_abre=6, e_abre=0, est=1, d_pz=0, e_pz=0, cauda=0)
@de("vesperon", "asa_caida", 2.4)
def _(a):   # a espada ainda está baixa quando a asa que não obedece se ergue sozinha por trás, passa por cima da cabeça e desaba no rival
    a.pano((.3, -4), (.7, 12), (1.0, -4), (1.12, 42, "tiro"), (1.5, 6), (2.2, 0)).foices((.3, 0), (.8, 12), (1.12, 34, "volta"), (1.6, 6), (2.2, 0)); a.c.crava = {"d", "e"}; a.p(.3, y=-.24, pit=12, ppit=4, cpit=6, yaw=14, d_frente=.5, d_varre=14, d_abre=8, e_abre=26, e_frente=-.05, est=.97, d_pz=.2, e_pz=-.2).p(.66, y=-.04, pit=-9, ppit=-6, cpit=-8, yaw=-26, pyaw=-16, cyaw=12, rol=7, e_abre=34, e_frente=1.35, d_frente=.2, d_varre=0, d_abre=20, est=1.05, d_pz=.1, e_pz=-.14, cauda=8)
    a.p(.94, y=.02, yaw=-30, pyaw=-18, pit=-12, e_abre=28, e_frente=1.6).p(1.1, y=-.38, yaw=24, pyaw=18, cyaw=-6, pit=25, ppit=10, cpit=-4, rol=-6, e_abre=4, e_frente=.9, d_abre=34, d_frente=-.1, est=.92, cauda=24, d_pz=-.36, e_pz=.38, bico=16, jeito="tiro").treme(1.09, 1.42, 2.3, 17).p(1.5, y=-.36, pit=25, cpit=6, est=.96, bico=4)
    a.acorda((.12, 0), (.5, 1), (1.5, 1), (1.85, .1, "entra"), (2.2, 0)).fumo((.12, 1), (.7, 1.7), (1.12, 2.0, "tiro"), (1.6, 1.5), (2.2, 1)).p(1.85, y=-.14, yaw=6, pyaw=0, cyaw=0, rol=3, pit=10, ppit=3, cpit=6, e_frente=.1, e_abre=0, d_abre=10, d_frente=0, est=.99, cauda=4, bico=0, d_pz=0, e_pz=0).p(2.15, y=-.03, yaw=0, rol=0, pit=3, ppit=0, cpit=0)
@de("vesperon", "de_joelhos", 4.2)
def _(a):   # o golpe que era o último: recua, crava a espada e cai de joelhos em cima dela; quieto... até a escuridão tomar a asa e pôr ele de pé
    a.pano((.16, -14, "tiro"), (.5, 40, "tiro"), (.95, 4), (1.9, -4), (2.16, 50, "volta"), (2.8, 30), (3.4, 6), (4.0, 0)).foices((.3, 0), (.52, 20, "volta"), (1.0, 2), (1.9, -4), (2.16, 44, "volta"), (2.9, 24), (3.9, 0)); a.c.crava = {"d"}; a.p(.16, y=-.02, pit=-15, ppit=-9, cpit=-18, z=-.2, d_frente=1.3, d_varre=18, d_abre=10, e_abre=20, est=1.03, bico=22, cauda=-10, d_pz=.16, e_pz=-.2, jeito="tiro").p(.5, y=-.36, pit=20, ppit=10, cpit=26, z=-.12, d_frente=.87, d_varre=22, d_abre=0, e_abre=2, est=.93, bico=6, cauda=12, d_pz=.26, e_pz=-.32, jeito="tiro").treme(.5, .8, 2.2, 17)
    a.p(.95, y=-.47, pit=24, ppit=13, cpit=38, d_frente=.9, est=.9, olhos=.8, bico=0, cauda=-4).p(1.72, y=-.49, pit=25, cpit=41, olhos=1, est=.89).treme(1.0, 1.7, .6, 13).vaivem("e_abre", 1.35, 2.0, 11, 5)
    a.p(1.98, y=-.45, pit=22, cpit=34, e_abre=10, olhos=1).p(2.14, y=-.3, pit=12, ppit=2, cpit=-14, e_abre=100, e_frente=.25, est=1.03, olhos=0, bico=20, cauda=20, jeito="volta").treme(2.12, 2.6, 2.4, 18).p(2.75, y=-.24, pit=10, cpit=-10, e_abre=92, bico=8, est=1.0)
    a.acorda((1.3, 0), (1.9, .5), (2.12, 1, "tiro"), (3.0, 1), (3.7, 0)).fumo((.5, 1), (1.7, 1.5, "entra"), (2.14, 2.7, "tiro"), (2.9, 2.2), (3.8, 1))
    a.p(3.2, y=.02, pit=-3, ppit=-5, cpit=-6, z=0, d_frente=1.1, d_varre=12, d_abre=4, e_abre=40, e_frente=.1, est=1.03, bico=0, d_pz=.08, e_pz=-.1).p(3.75, y=-.08, pit=6, ppit=1, cpit=2, d_frente=.1, d_varre=0, d_abre=14, e_abre=2, e_frente=0, est=.99, cauda=2, d_pz=0, e_pz=0)
def vitoria_do_cavaleiro(e, j):
    """Não comemora: agradece. A espada sobe riscando um arco até apontar o céu, desce cravada na frente dele, e a asa caída se ergue no uivo."""
    a = Palco(e, j, 2.8, "vitoria"); a.c.crava = {"d"}
    a.p(.3, y=-.18, pit=12, ppit=4, cpit=10, yaw=-20, d_abre=24, d_frente=-.05, est=.96, d_pz=-.14, e_pz=.14).p(.6, y=.07, pit=-11, ppit=-9, cpit=-22, yaw=6, d_abre=5, d_frente=1.72, d_varre=10, est=1.06, cauda=22, bico=8, jeito="volta").p(1.06, y=.06, d_frente=1.78, cpit=-24, est=1.045).treme(.62, 1.0, .5, 15)
    a.p(1.26, y=-.28, pit=15, ppit=8, cpit=16, yaw=0, d_frente=.87, d_varre=23, d_abre=0, est=.93, cauda=28, bico=0, d_pz=.16, e_pz=-.18, jeito="tiro").treme(1.26, 1.55, 2.0, 17).p(1.5, y=-.26, cpit=20, est=.97, cauda=8)
    a.p(1.74, y=.02, pit=-6, ppit=-11, cpit=-38, cy=.08, d_frente=.82, d_varre=21, e_abre=74, e_frente=.1, est=1.05, cauda=28, jeito="volta").p(2.24, cpit=-40, e_abre=80).canta(1.74, 2.26, 1.3).p(2.56, y=-.06, pit=4, ppit=1, cpit=5, cy=0, d_frente=.3, d_varre=5, d_abre=14, e_abre=2, e_frente=0, est=.99, cauda=3, d_pz=0, e_pz=0)
    a.acorda((1.3, 0), (1.7, 1), (2.26, .9), (2.6, 0)).fumo((1.2, 1), (1.74, 2.0, "tiro"), (2.3, 1.7), (2.75, 1)).pano((.3, -5), (.62, 26, "volta"), (1.05, 12), (1.28, 34, "tiro"), (1.7, 4), (1.95, 18), (2.7, 0)).foices((.3, 0), (.64, 22, "volta"), (1.1, 12), (1.3, 30, "volta"), (1.6, 8), (1.8, 30), (2.3, 24), (2.75, 0))
    return a.feito()
# ---- os de treinador -----------------------------------------------------------------------------------------
@de("garnaparte", "poleiro", 5.6)
def _(a):   # arma o banquinho com um pulo, passa a tropa em revista lá de cima e canta a ordem
    e, c, t = a.e, a.c, a.t; b = e.base["poleiro"]; alto = np.array([b.amostrar(h)["galeto"][1][1] for h in t]) / e.L; c.y += alto
    for k in "de": c.p[k]["y"] += alto + (.16 * a.q) * np.sin(np.pi * np.clip((t - .58) / .85, 0, 1)) + (.16 * a.q) * np.sin(np.pi * np.clip((t - 4.2) / .75, 0, 1)); c.p[k]["pit"] += 24 * pulso(t, .62, .1) + 24 * pulso(t, 4.24, .1); c.p[k]["x"] += -.1 * K(t, [(0, 0), (.8, 0), (1.4, 1), (4.1, 1), (4.7, 0)])
    a.p(.3, y=-.2, pit=10, cpit=6, abre=10, est=.95).p(.52, y=-.3, pit=14, est=.92, abre=20).p(.85, y=0, pit=-6, cpit=-6, abre=70, est=1.06, bico=10).p(1.45, y=-.18, est=.95, abre=34, pit=6, bico=0).p(1.72, y=.03, pit=-9, ppit=-8, cpit=-8, est=1.03, d_frente=.75, d_abre=-4, e_abre=6, cyaw=30).p(1.98, cyaw=-26).p(2.08, cyaw=0, y=-.1, est=.97)
    a.p(2.22, y=.06, pit=-10, ppit=-10, cpit=-26, cy=.06, d_frente=.2, d_abre=30, e_abre=70, e_frente=.2, est=1.05, bico=38, cauda=20, leque=12, jeito="volta").p(2.95, bico=32, cpit=-28).canta(2.22, 2.95, 1.1).p(3.2, y=-.06, cpit=4, cy=0, bico=0, pit=2, ppit=0, e_abre=14).p(3.42, d_frente=1.0, d_abre=10, yaw=-10, pit=8, bico=24, cpit=-2, y=0, jeito="tiro").p(3.8, bico=6).p(4.12, d_frente=0, d_abre=16, e_abre=16, yaw=0, y=-.24, est=.94, bico=0, pit=8, cauda=4, leque=0).p(4.45, abre=66, y=0, est=1.05, pit=-4).p(4.98, y=-.26, est=.93, abre=24, pit=8, jeito="entra").p(5.3, y=0, est=1.01, abre=2, pit=0)
@de("karakanto", "marionete", 4.3)
def _(a):   # joga os fios da cauda até as asas e rege: uma puxa, a outra solta, e no fim corta tudo
    e, c, t = a.e, a.c, a.t; tail = "cauda_6"
    w = K(t, [(0, 0), (.86, 0), (1.08, 1, "sai"), (3.2, 1), (3.42, 0, "entra")])
    q = e.base["marionete"].amostrar(2.3); topo = e.pivo["fio_d0"] + np.array(q["fio_d0"][1]); topo = e.P[tail] + (topo - topo) + np.array([.6, .4, -1.2])
    for k in "de":
        ponta = e.NR[e.asa[k]] @ e.ponta_da_asa(k, .86) + e.Nb[e.asa[k]]
        for i, d in ((0, 0.0), (1, .42)): c.estica(f"fio_{k}{i}", (tail, topo), (e.asa[k], ponta), .4, w, d)
    a.efeitos = [n for n in a.efeitos if not n.startswith("fio_")]
    a.p(.35, y=-.18, pit=10, ppit=6, cpit=12, abre=10, frente=.2, est=.96, cauda=-8).p(.72, y=-.02, pit=-5, ppit=-5, cpit=-6, abre=74, frente=.15, est=1.03, cauda=8).p(1.08, y=-.08, abre=54, cpit=4, crol=10)
    a.p(1.4, crol=-12, x=.05).p(1.58, y=-.02, abre=70).p(1.72, y=-.16, pit=9, abre=38, frente=.4, cpit=2, bico=22, crol=0, x=0, jeito="tiro").p(2.0, y=-.05, pit=0, abre=56, frente=.15, bico=6, crol=12, x=-.05).p(2.6, crol=-12, x=.05).p(3.1, crol=6, x=0).vaivem("d_abre", 1.85, 3.15, 22, 1.9).vaivem("e_abre", 1.85, 3.15, 22, 1.9, .5).vaivem("rol", 1.85, 3.15, 6, .95).vaivem("d_mao", 1.2, 3.15, 14, 3.8).vaivem("e_mao", 1.2, 3.15, 14, 3.8, .5)
    a.p(3.24, y=.02, abre=84, frente=-.05, pit=-6, cpit=-8, est=1.03, bico=26, crol=0, jeito="tiro").p(3.6, abre=60, bico=6).p(3.95, y=0, pit=0, ppit=0, cpit=0, abre=6, frente=0, est=1, bico=0, cauda=0)
@de("karakanto", "ferrao", 2.1)
def _(a):   # o ferrão passa por cima da cabeça como chicote; o corpo se abaixa para dar passagem
    c, t = a.c, a.t; m = K(t, [(0, 0), (.3, -7), (.6, -12), (.85, 21, "tiro"), (1.0, 19), (1.2, -5), (1.5, 2), (1.75, 0)])
    for i, f in ((1, .55), (2, .8), (3, 1.0), (4, 1.15), (5, 1.2), (6, 1.1)): c.mais(f"cauda_{i}", pit=np.interp(t - .018 * i, t, m) * f)
    c.sem_mola |= {f"cauda_{i}" for i in range(1, 7)}
    a.p(.3, y=-.14, pit=-4, ppit=-4, cpit=-4, abre=26, frente=.1).p(.58, y=-.2, pit=-10, ppit=-6, cpit=-6, abre=40, frente=-.1, est=.97, z=-.06, d_pz=.1, e_pz=-.1).pulo(.56, .84, .05, .1).p(.85, y=-.42, pit=28, ppit=10, cpit=10, abre=64, frente=-.2, est=.95, z=.08, d_pz=.3, e_pz=-.4, bico=22, jeito="tiro").p(1.02, y=-.4, bico=10).pulo(1.14, 1.5, .07, .12).p(1.32, y=0, pit=-4, ppit=0, cpit=-2, abre=36, est=1.02, z=0, d_pz=0, e_pz=0, bico=0).p(1.54, y=-.16, est=.96, pit=6, abre=12, frente=0).p(1.85, y=0, est=1, pit=0, abre=0)
@de("esporacus", "espora", 2.2)
def _(a):   # voadora dupla de arena: os dois pés juntos, a corrente estalando atrás
    q = min(1.5, a.q); a.p(.28, y=-.22, pit=10, abre=18, est=.96, cpit=2).p(.46, y=-.4, pit=18, ppit=6, abre=52, frente=-.15, est=.92).pulo(.48, 1.4, .3, .12).p(.64, y=0, pit=-8, cpit=6, abre=8, frente=.1, est=1.06, py=.35, pz=.2).p(.85, pit=-38, ppit=-6, cpit=16, abre=72, frente=-.1, lequea=12, est=1.05, py=.5, pz=1.0 * q, ppe=-50, bico=30, cauda=26, leque=14, jeito="tiro").p(1.0, pit=-40, abre=50, d_pz=1.05 * q, e_pz=.7 * q)
    a.p(1.24, pit=4, ppit=0, cpit=0, abre=54, frente=0, pz=0, py=.16, ppe=6, est=1, bico=0, cauda=6, leque=0).p(1.44, y=-.34, pit=14, abre=26, py=0, ppe=0, est=.92, jeito="entra").p(1.7, y=.02, pit=-3, abre=8, est=1.02).p(1.95, y=0, pit=0, abre=0, est=1)
@de("esporacus", "espeto", 4.7)
def _(a):   # saca o espeto das costas, gira, espeta de corpo inteiro e guarda sem olhar
    e, c, t = a.e, a.c, a.t; fl = np.array([-1.0, 1, 1]); punho = np.array([-3.57, 16.46, 4.44]) * fl; ponta = np.array([5.0, 5.88, 5.87]) * fl
    w = K(t, [(0, 0), (.46, 0), (.86, 1, "io"), (3.72, 1), (4.12, 0, "io")])
    pit = K(t, [(0, -70), (.86, -62), (1.1, -8, "sai"), (1.75, -4), (2.08, -14), (2.4, 2, "tiro"), (2.62, 0), (2.86, -26, "sai"), (3.2, -8), (3.45, -70, "io"), (4.2, -80)])
    yaw = K(t, [(0, 0), (1.1, 0), (2.05, 16), (2.4, 0, "tiro"), (3.0, 0)]); rol = K(t, [(0, 0), (1.16, 0), (1.72, 360, "io"), (4.7, 360)])
    c.pega("espeto", "d", punho, ponta, w, pit=pit, yaw=yaw, rol=0, arco_y=3.2, arco_x=1.6)
    a.p(.42, d_abre=66, d_frente=-.35, yaw=10, pyaw=6, y=-.06, cpit=-2, crol=-6).p(.62, d_abre=74, d_frente=-.2, y=-.1).p(.95, d_abre=40, d_frente=.75, yaw=-4, pyaw=0, y=.02, crol=0, est=1.02, bico=14, jeito="sai").p(1.14, d_abre=22, d_frente=.72, bico=0).p(1.44, d_abre=44, d_frente=.55, yaw=14, y=-.06).p(1.74, d_abre=20, d_frente=.7, yaw=0, y=-.1)
    a.p(2.08, y=-.26, yaw=36, pyaw=12, pit=-6, z=-.1, d_abre=34, d_frente=.55, e_abre=10, e_frente=.6, est=.96, d_pz=-.2, e_pz=.2).pulo(2.12, 2.38, .06, .08).p(2.4, y=-.3, yaw=-16, pyaw=-10, pit=22, ppit=8, cpit=0, z=.14, d_abre=10, d_frente=.96, e_abre=50, e_frente=-.4, est=1.05, d_pz=.9, e_pz=-.8, e_ppe=30, bico=26, cauda=16, jeito="tiro").p(2.6, z=.15).p(2.86, y=-.12, pit=2, ppit=-4, cpit=-6, d_frente=1.12, z=.04, bico=12, est=1.02)
    a.pulo(2.94, 3.26, .08, .1).p(3.28, y=-.12, yaw=0, pyaw=0, pit=4, ppit=0, cpit=0, z=0, d_abre=24, d_frente=.8, e_abre=10, e_frente=0, est=.98, d_pz=0, e_pz=0, e_ppe=0, bico=0, cauda=4).p(3.52, y=.02, d_abre=50, d_frente=.5, cpit=-8, est=1.01, cyaw=0).p(3.92, d_abre=72, d_frente=-.2, yaw=8, cyaw=-22, cpit=-6).p(4.2, d_abre=50, d_frente=-.2).p(4.42, d_abre=6, d_frente=0, yaw=0, cyaw=0, cpit=0, y=0, est=1)
@de("kintsugema", "guarda", 4.4)
def _(a):   # se deixa trincar, os cacos giram em volta com a maré, e cada um volta para o lugar
    a.p(.4, y=.03, pit=-6, ppit=-5, cpit=-8, abre=52, frente=-.05, est=1.03).p(.78, y=-.1, pit=6, cpit=10, abre=20, frente=.3, est=.98).p(.95, y=-.2, pit=10, rol=8, crol=12, cpit=14, abre=26, olhos=.9, est=.95, jeito="tiro").treme(.95, 1.3, 2.4, 23)
    a.p(1.32, y=-.12, rol=0, crol=0, abre=58, frente=0, olhos=.4).p(1.7, y=-.28, pit=14, ppit=9, cpit=12, abre=18, frente=.8, lequea=8, est=.94, olhos=0, px=.08, jeito="tiro").p(3.1, y=-.28, frente=.76).vaivem("yaw", 1.8, 3.1, 7, .8).vaivem("y", 1.8, 3.1, .03, 1.6)
    a.p(3.5, y=.02, pit=0, ppit=0, cpit=0, abre=36, frente=.1, px=0, est=1.0).p(3.62, y=.05, pit=-8, ppit=-9, cpit=-12, abre=64, frente=0, lequea=10, est=1.05, cauda=14, leque=10, jeito="tiro").p(3.9, abre=58, y=.03).p(4.15, y=0, pit=0, ppit=0, cpit=0, abre=8, lequea=0, est=1, cauda=0, leque=0); return 1.3
@de("kintsugema", "mare", 2.4)
def _(a):   # salta, crava os pés e a maré sai do lugar onde ele pisou
    a.p(.26, y=-.26, pit=12, abre=10, est=.94, cpit=4).pulo(.36, 1.02, .24, .3).p(.6, y=.02, pit=-10, ppit=-6, cpit=-6, abre=76, lequea=12, est=1.06, bico=16, cauda=12).p(.86, pit=-4, abre=86, d_frente=.1, e_frente=.1).p(1.05, y=-.38, pit=18, ppit=10, cpit=8, abre=30, frente=.4, lequea=-8, est=.88, px=.1, cauda=20, jeito="entra").p(1.25, y=-.24, pit=14, frente=.85, abre=34, est=.98, bico=26, cpit=-2, jeito="tiro").p(1.62, y=-.22, frente=.9, bico=8).treme(1.05, 1.4, 1.4, 19).p(2.0, y=0, pit=0, ppit=0, cpit=0, frente=.05, abre=8, px=0, est=1.01, bico=0, cauda=0, lequea=0)
# ---- as primeiras formas: o primeiro truque, ainda meio desajeitado -----------------------------------------
@de("cinerim", "primeira_chama", 3.6)
def _(a):   # esfrega as asas, nasce uma chama, ele se espanta, e sopra
    a.p(.25, y=-.12, pit=8, cpit=16, frente=.75, abre=4, est=.97).vaivem("d_frente", .28, .86, 13, 7).vaivem("e_frente", .28, .86, 13, 7, .5).p(.88, y=-.18, cpit=18, olhos=.7).p(1.02, y=.06, pit=-12, ppit=-8, cpit=-14, z=-.08, abre=60, frente=.2, est=1.07, bico=26, olhos=0, jeito="tiro").p(1.34, y=0, abre=46, cpit=-6, bico=14)
    a.p(1.5, pit=-10, ppit=-10, cpit=-14, est=1.07, bico=0, y=.03, cz=-.1).p(1.65, y=-.1, pit=16, ppit=8, cpit=0, z=0, cz=.2, abre=34, frente=-.25, est=.95, bico=34, cauda=16, jeito="tiro").p(2.15, bico=26, pit=17).p(2.4, y=0, pit=0, ppit=0, cpit=-4, cz=0, abre=30, frente=0, est=1.01, bico=8).pulo(2.5, 2.8, .07, .2).p(2.65, abre=50, est=1.04, bico=22).p(2.84, y=-.12, est=.95, abre=20).p(3.15, y=0, est=1, abre=2, bico=0, cpit=0)
@de("marulino", "onda", 3.6)
def _(a):   # surfa sem prancha: vai de um lado para o outro e empurra a onda com a barriga
    a.p(.35, y=-.12, x=-.08, rol=-9, d_abre=40, e_abre=10, crol=6, est=.98).p(.75, x=.1, rol=10, e_abre=44, d_abre=10, crol=-7, y=-.04).p(1.15, x=-.1, rol=-11, d_abre=50, e_abre=20, crol=8, bico=14, y=-.1).p(1.55, x=.08, rol=10, e_abre=52, d_abre=20, crol=-8, y=-.04).p(1.82, x=0, rol=0, crol=0, y=-.2, pit=-12, ppit=-6, cpit=-6, z=-.1, abre=30, frente=-.2, est=.95, bico=0)
    a.p(2.0, y=-.04, pit=18, ppit=8, cpit=0, z=.12, abre=30, frente=.8, est=1.05, bico=28, cauda=14, jeito="tiro").p(2.45, z=.1, bico=18).p(2.75, y=-.06, z=0, pit=2, ppit=0, abre=16, frente=.1, est=.985, bico=0, cauda=0).p(3.1, y=0, est=1, abre=4, frente=0)
@de("oleana", "polen", 3.6)
def _(a):   # roda como pião, prende o espirro, e o pólen sai todo de uma vez
    a.p(.22, y=-.16, abre=8, est=.95, yaw=0).giro(.3, 1.1, a.s).p(.65, abre=54, y=.04, est=1.04, cpit=-6).p(1.14, abre=20, y=-.08, est=.97).p(1.4, pit=-10, ppit=-10, cpit=-24, y=.03, est=1.05, olhos=1, bico=14, abre=30, cy=.05).p(1.56, cpit=-28, bico=20).p(1.72, cpit=-24).p(1.82, cpit=-32, est=1.08, bico=24)
    a.p(1.95, y=-.2, pit=20, ppit=12, cpit=18, cy=0, cz=.15, est=.92, bico=36, abre=60, frente=-.3, lequea=12, jeito="tiro").pulo(1.95, 2.2, .05, .1).p(2.3, y=-.12, pit=10, bico=6, cz=0).p(2.6, y=0, pit=0, ppit=-3, cpit=-4, est=1.02, olhos=0, abre=30, frente=0, crol=9, bico=0).p(3.05, crol=-7, abre=16).p(3.35, crol=0, abre=2, cpit=0, ppit=0, est=1)
@de("dunico", "espiral_de_areia", 3.6)
def _(a):   # vira redemoinho com a areia, para de repente e fica tonto
    a.p(.3, y=-.24, pit=10, yaw=0, abre=10, frente=.2, est=.94).p(.62, y=-.28, est=.92).giro(.7, 1.62, 1, "suave").p(.95, y=-.06, abre=64, est=1.03, pit=4, cpit=0).p(1.5, abre=70).p(1.65, y=-.22, pit=12, abre=26, frente=.75, est=.95, bico=26, cpit=-2, jeito="tiro").p(2.05, bico=10)
    a.p(2.3, y=-.04, pit=0, frente=.1, abre=30, rol=8, x=.08, crol=14, bico=6, est=1).p(2.62, rol=-7, x=-.07, crol=-14).p(2.9, rol=4, x=.04, crol=9).p(3.1, rol=0, x=0, crol=0, olhos=1).p(3.3, olhos=0, abre=2, frente=0, y=0, bico=0).vaivem("cyaw", 2.25, 3.0, 9, 1.6)
@de("ventisco", "corte_de_vento", 3.6)
def _(a):   # um corte para cada lado e o carimbo do ninja no fim
    a.p(.35, y=-.18, pit=8, yaw=26, pyaw=8, d_abre=54, d_frente=-.35, e_abre=10, e_frente=.4, est=.96).p(.72, yaw=32, d_abre=60, d_frente=-.45).p(.9, y=-.1, yaw=-24, pyaw=-10, d_abre=40, d_frente=.75, e_abre=30, e_frente=-.3, est=1.03, bico=22, rol=-6, d_pz=.2, jeito="tiro").p(1.14, yaw=-34, pyaw=-12, d_abre=20, d_frente=.9, e_abre=58, e_frente=-.45, y=-.18, rol=0, bico=0).p(1.24, est=.96)
    a.p(1.44, y=-.06, yaw=26, pyaw=10, e_abre=40, e_frente=.75, d_abre=30, d_frente=-.3, est=1.04, bico=24, rol=6, d_pz=0, e_pz=.2, jeito="tiro").p(1.62, y=-.24, yaw=0, pyaw=0, abre=12, frente=.3, est=.93, rol=0, bico=0, e_pz=0).p(1.8, y=.02, pit=6, abre=62, frente=.35, est=1.04, bico=28, cauda=16, jeito="tiro").p(2.25, bico=12, abre=56).p(2.55, y=-.12, pit=4, frente=.9, abre=2, cpit=8, olhos=1, est=.985, bico=0, cauda=2).p(3.0, olhos=1, frente=.9).p(3.3, y=0, pit=0, frente=0, abre=2, cpit=0, olhos=0, est=1)
@de("trovim", "arco_eletrico", 3.6)
def _(a):   # carrega nas asas, segura o choque quase sem aguentar, e solta caindo sentado
    a.p(.25, y=-.12, frente=.75, abre=4, cpit=12, est=.97).vaivem("d_frente", .26, .84, 12, 8).vaivem("e_frente", .26, .84, 12, 8, .5).p(.9, y=.0, pit=-6, ppit=-4, cpit=-4, frente=.75, abre=30, est=1.03, bico=20, jeito="tiro").treme(.9, 1.36, 2.6, 23).p(1.28, y=.03, pit=-9, z=-.05, est=1.05, bico=26)
    a.p(1.4, y=-.08, pit=14, ppit=6, cpit=0, z=.04, frente=.95, abre=16, est=.96, bico=32, cauda=16, jeito="tiro").p(1.7, y=-.1, bico=20).treme(1.4, 1.8, 1.6, 21).p(2.05, y=.03, pit=-16, ppit=-6, cpit=-10, z=-.1, abre=60, frente=.3, est=1.04, bico=26).p(2.3, y=-.42, pit=-12, z=-.14, est=.92, abre=40, frente=.1, pz=.3, ppe=-20, bico=8, cpit=6, jeito="entra").p(2.7, y=-.4, crol=8, olhos=.9).p(3.15, y=0, pit=2, ppit=0, z=0, abre=10, frente=0, est=1.01, pz=0, ppe=0, crol=0, olhos=0, bico=0, cpit=0, cauda=0)
@de("cisneve", "cisne_de_gelo", 3.6)
def _(a):   # desenha o cisne no ar com as asas e o empurra com um sopro
    a.p(.35, y=-.1, pit=6, cpit=10, abre=10, frente=.55, est=.98, olhos=.5).p(.9, y=.03, pit=-4, ppit=-4, cpit=-4, d_abre=66, d_frente=.4, e_abre=16, e_frente=.6, rol=5, crol=-8, olhos=0, ppe=8).p(1.35, e_abre=66, e_frente=.4, d_abre=18, d_frente=.6, rol=-5, crol=8).p(1.75, abre=60, frente=0, rol=0, crol=0, pit=-10, ppit=-10, cpit=-16, y=.05, est=1.06, ppe=14, cz=-.1)
    a.p(2.0, y=-.1, pit=15, ppit=8, cpit=0, abre=34, frente=.6, est=.95, bico=26, cz=.18, ppe=0, cauda=14, jeito="tiro").p(2.4, bico=20).p(2.75, y=-.08, pit=12, ppit=6, cpit=14, abre=46, frente=-.05, cz=0, olhos=1, bico=0, est=.99, cauda=6).p(3.25, y=0, pit=0, ppit=0, cpit=0, abre=2, frente=0, olhos=0, est=1, cauda=0)
@de("corvino", "eclipse", 3.6)
def _(a):   # puxa a lua preta para cima com as duas asas e cai na gargalhada
    a.p(.35, y=-.22, pit=14, ppit=8, cpit=16, abre=10, frente=.6, est=.94).p(.72, y=-.26, frente=.55).p(1.6, y=.05, pit=-8, ppit=-8, cpit=-16, abre=78, frente=.15, lequea=12, est=1.05, ppe=12, bico=14, cauda=14).treme(.95, 1.6, 1.4, 18).p(1.72, y=.07, abre=90, frente=0, cpit=-20, bico=34, cauda=20, jeito="tiro")
    a.p(2.6, abre=76, bico=28, cpit=-16, y=.03, ppe=0).vaivem("y", 1.8, 2.7, .045, 6).vaivem("cpit", 1.8, 2.7, 6, 6).p(2.95, y=-.12, pit=8, ppit=2, cpit=8, frente=.5, abre=12, est=.98, bico=6, lequea=0, cauda=2).p(3.3, y=0, pit=0, ppit=0, cpit=0, frente=0, abre=2, est=1, bico=0, cauda=0)
