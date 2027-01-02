"""A mania de cada um: um gesto pequeno, de um segundo e pouco, que o galeto repete quando está parado. É por ela que se reconhece quem é de longe."""
import numpy as np
from viver import ASSINA, TAU
from palco import Mania

def mania(id_, fim, onde=.14):
    def f(fn):
        def faz(c, e, j): a = Mania(c, e, j, onde); fn(a); return a.feito(fim)
        ASSINA[id_] = faz; return fn
    return f

@mania("pirococo", 6.6, .08)       # afasta a capa com uma das asas, olha a brasa na palma da mão, guarda; mais tarde arrepia a gola e assenta as penas
def _(a):
    a.c.sopro = 1.0 + .5 * np.sin(TAU * a.c.t / a.D)
    a.p(.5, yaw=-5, pyaw=-5, x=.03, cpit=5, d_abre=14, d_frente=.02).p(1.0, yaw=8, pyaw=8, d_abre=54, d_frente=.16, d_lequea=5, d_mao=-34, cyaw=16, cpit=9, crol=5, est=1.01, y=.01).p(1.3, d_abre=50, cyaw=26, cpit=15, crol=8).p(2.3, d_abre=53, d_frente=.18, cyaw=27, cpit=16, crol=8, olhos=.25)
    a.p(2.7, d_abre=30, d_frente=.3, d_lequea=0, cyaw=12, cpit=8, yaw=3, pyaw=2, olhos=0).p(3.1, d_abre=-4, d_frente=.1, d_mao=0, yaw=0, pyaw=0, cyaw=0, cpit=0, crol=0, x=0, est=1, y=0)
    a.p(4.35, cristaa=0, y=0).p(4.6, y=.025, cristaa=46, ppit=-5, cpit=-5, abre=16, est=1.02).vaivem("crol", 4.6, 5.3, 6, 5).vaivem("prol", 4.6, 5.3, 3, 5, .1).vaivem("d_abre", 4.62, 5.35, 6, 5.5).vaivem("e_abre", 4.62, 5.35, 6, 5.5).p(5.25, cristaa=30, abre=10, cpit=2).p(5.7, cristaa=-6, y=-.02, abre=-2, ppit=1, cpit=3, est=.992, olhos=.7).p(6.1, olhos=0)
@mania("cocorrego", 2.2)           # recolhe as mãos nas mangas e respira
def _(a): a.p(.5, frente=.5, abre=-4, cpit=6, olhos=1, y=-.03).p(1.0, est=1.015, y=.005).p(1.6, frente=.5, est=.995, olhos=1)
@mania("esporoco", 1.8)            # deixa a flor dar uma volta
def _(a): a.p(.4, caudar=14, crol=8, abre=8).p(.9, caudar=-14, crol=-8, abre=12).p(1.35, caudar=8, crol=4)
@mania("cocorak", 1.6)             # bate o pé para acertar o chão
def _(a): a.pisa(.6, "d", .26, .7).p(.35, d_abre=10, e_abre=6).p(1.0, cpit=6)
@mania("cocorion", 1.5)            # confere se tem alguém atrás
def _(a): a.p(.14, cyaw=58, yaw=8, crol=4, y=-.05, abre=10, jeito="tiro").p(.6, cyaw=58, yaw=8).p(.76, cyaw=-34, yaw=-5, jeito="tiro").p(1.1, cyaw=-34)
@mania("cocorvolt", 1.8)           # leva um choquinho debaixo do chapéu
def _(a): a.p(.3, cpit=9).p(.5, cpit=-3, abre=14, est=1.02, jeito="tiro").treme(.48, .72, 1.8, 22).p(.8, abre=4).treme(1.0, 1.14, 1.3, 22).p(1.3, cpit=6)
@mania("taturico", 1.9)            # recolhe a cabeça no casco e espia
def _(a): a.p(.16, cz=-.3, cy=-.12, y=-.12, cpit=8, olhos=1, jeito="tiro").p(.85, cz=-.3, y=-.12, olhos=.8).p(1.1, cz=-.18, olhos=0, cyaw=18).p(1.4, cyaw=-16)
@mania("axococo", 1.6)             # sorri e abana o rabo
def _(a): a.p(.25, bico=26, crol=9, abre=14, est=1.015).p(.8, bico=22, crol=-9).p(1.2, bico=10).vaivem("cauday", .2, 1.4, 16, 3.2)
@mania("vagalo", 1.8)              # dois sinais com o rabo aceso
def _(a): a.p(.22, pit=9, cauda=24, leque=10, jeito="tiro").p(.5, pit=3, cauda=2, leque=0).p(.72, pit=9, cauda=24, leque=10, jeito="tiro").p(1.05, cauda=2, leque=0).p(1.35, cyaw=24, jeito="tiro")
@mania("morcegalo", 2.0)           # se embrulha nas asas
def _(a): a.p(.45, frente=.6, abre=2, cpit=10, y=-.05, olhos=1).p(1.3, frente=.62, olhos=1).p(1.5, frente=.5, olhos=0, crol=10).vaivem("cristay", 1.0, 1.5, 9, 6)
@mania("espinhoco", 1.7)           # fareja
def _(a): a.p(.3, pit=8, cpit=9, cz=.14, x=.03).p(.8, cz=.16, cyaw=14, x=-.02).p(1.2, cz=.1, cyaw=-12).vaivem("cpit", .2, 1.3, 3, 9)
@mania("salambrasa", 1.8)          # chicoteia o rabo de fogo
def _(a): a.p(.3, cauday=28, bico=14).p(.55, cauday=-30, bico=20, jeito="tiro").p(.95, cauday=20, bico=0).p(1.3, cauday=-8)
@mania("quartzalo", 1.4)           # uma batida no peito
def _(a): a.p(.3, d_abre=34, d_frente=.4, yaw=-5).p(.45, d_abre=0, d_frente=.8, yaw=5, bico=14, est=.985, jeito="tiro").p(.85, d_frente=.7, cpit=-6, ppit=-3)
@mania("carangoco", 1.6)           # estala as pinças, uma e outra
def _(a): a.p(.3, d_abre=14, e_abre=14, d_frente=.2, e_frente=.2).p(1.2, d_abre=12, e_abre=12).vaivem("d_mao", .25, .7, 26, 6).vaivem("e_mao", .7, 1.2, 26, 6)
@mania("faiscoco", 1.3)            # não consegue ficar com os pés no chão
def _(a): a.p(.14, y=-.12, est=.965, abre=8).p(.36, y=0, est=1.03, abre=34, bico=14).pulo(.18, .56, .06, .16).p(.6, y=-.1, est=.97, abre=12, jeito="entra").p(.85, y=0, est=1.005, crol=6)
@mania("libeloco", 1.5)            # troca de lugar num piscar e volta
def _(a): a.p(.12, x=.22, rol=12, jeito="tiro").p(.55, x=.22, rol=0, y=.04).p(.68, x=-.1, rol=-12, jeito="tiro").p(1.05, x=-.1, rol=0)
@mania("castoroco", 1.6)           # tamborila o rabo
def _(a): a.p(.25, y=-.05, cyaw=26, cpit=5).p(1.1, y=-.05, cyaw=26).vaivem("cauda", .25, 1.1, 15, 4.2)
@mania("mariposoco", 2.2)          # abre e fecha as asas pintadas
def _(a): a.p(.5, abre=58, lequea=10, cpit=-4).p(.9, abre=22).p(1.35, abre=50, lequea=8).p(1.7, abre=10)
@mania("renacoco", 2.2)            # uma prece curta
def _(a): a.p(.5, frente=.6, abre=0, cpit=14, olhos=1, ppit=3, y=-.03).p(1.5, frente=.6, cpit=15, olhos=1)
@mania("frankoco", 1.7)            # o pescoço dá um tranco e ele põe de volta
def _(a): a.p(.1, crol=17, cyaw=10, jeito="tiro").p(.6, crol=17, cyaw=10).p(.72, crol=-3, cyaw=0, jeito="tiro").p(1.0, crol=0, cpit=5); a.c.crol += 0
@mania("cabacoco", 1.8)            # a casa range
def _(a): a.p(.4, y=-.05, abre=8).p(1.2, y=-.04, abre=6).vaivem("rol", .25, 1.3, 2.6, 2.4).vaivem("caudar", .25, 1.3, 5, 2.4)
@mania("sirenoco", 2.0)            # ajeita o cabelo
def _(a): a.p(.45, d_frente=.9, d_abre=20, crol=10, cpit=4, cauday=10).p(1.0, d_frente=1.05, d_abre=26, crol=12, olhos=.8).p(1.4, crol=-5, d_frente=.4, olhos=0)
@mania("quetzalcoco", 2.2)         # uma onda corre do rabo à crista
def _(a): a.p(.4, cauday=20, ppit=5).p(.8, cauday=-20, ppit=-5, cpit=8).p(1.2, cauday=12, cpit=-7, cristaa=10).p(1.6, cauday=-4, abre=10)
@mania("wukoco", 1.7)              # coça a cabeça
def _(a): a.p(.3, e_abre=54, e_frente=.6, crol=14, cpit=5).p(1.1, e_abre=54, crol=15).vaivem("e_abre", .3, 1.1, 8, 7).p(1.35, crol=-6, e_abre=10, bico=16)
@mania("garnaparte", 2.0)          # a asa dentro da farda e o queixo para o alto
def _(a): a.p(.4, d_frente=.75, d_abre=-3, cpit=-11, ppit=-4, est=1.012).p(1.0, cyaw=20).p(1.5, cyaw=-10, d_frente=.75, cpit=-11)
@mania("karakanto", 2.0)           # dedilha fios que ninguém vê
def _(a): a.p(.4, abre=26, frente=.3, cpit=6).p(1.4, abre=26, frente=.3, cpit=6).vaivem("d_mao", .35, 1.5, 14, 4).vaivem("e_mao", .35, 1.5, 14, 4, .4).vaivem("d_abre", .35, 1.5, 6, 2).vaivem("e_abre", .35, 1.5, 6, 2, .5)
@mania("alvorante", 1.7)           # testa o fio da lâmina no ar
def _(a): a.p(.35, e_frente=.8, e_abre=8, yaw=-8).p(.55, e_abre=34, jeito="tiro").p(.78, e_abre=4, jeito="tiro").p(1.15, e_frente=.9, cpit=-5)
@mania("esporacus", 1.8)           # estala o pescoço de um lado e do outro
def _(a): a.p(.25, crol=19, d_abre=10, jeito="tiro").p(.6, crol=19).p(.8, crol=-19, e_abre=12, d_abre=0, jeito="tiro").p(1.15, crol=-19).p(1.45, ppit=-5, abre=14, est=1.015)
@mania("kintsugema", 1.7)          # um estalo de porcelana; ele se endireita como se nada
def _(a): a.p(.2, rol=3, crol=8, y=-.04, jeito="tiro").treme(.18, .42, 1.2, 23).p(.65, crol=8).p(.95, rol=0, crol=0, y=.02, ppit=-5, cpit=-7, est=1.015).p(1.3, cpit=-6)
@mania("cisnevao", 2.4)            # arruma uma pena da asa
def _(a): a.p(.5, cyaw=62, cpit=24, crol=-8, d_abre=22, d_lequea=6).p(1.3, cyaw=64, cpit=28, d_abre=24).vaivem("cpit", .55, 1.4, 5, 4).p(1.8, cyaw=0, cpit=-6, d_abre=8, est=1.01)
@mania("corveu", 1.7)              # a cabeça pula de um ângulo para outro
def _(a): a.p(.1, crol=24, cyaw=14, jeito="tiro").p(.5, crol=24, cyaw=14).p(.6, crol=-20, cyaw=-22, jeito="tiro").p(1.0, crol=-20, cyaw=-22).p(1.1, crol=6, cyaw=30, jeito="tiro").p(1.35, cyaw=30)
@mania("vesperon", 10.6, .08)      # a asa caída se mexe sozinha; ele olha para ela até ela parar. Depois finca a espada na frente, apoia nela e faz a vigília
def _(a):
    a.c.crava = {"d"}; a.p(4.1, yaw=0, y=0).p(4.55, yaw=-7, y=-.03, d_abre=16, d_frente=.12, cpit=5).p(5.1, yaw=0, y=.02, pit=-3, ppit=-3, cpit=-4, d_abre=5, d_frente=1.02, d_varre=20, est=1.015).p(5.36, y=-.13, pit=7, ppit=3, cpit=8, d_abre=0, d_frente=.8, d_varre=23, est=.975, cauda=7, jeito="tiro").treme(5.36, 5.6, .6, 16)
    a.p(6.1, y=-.15, pit=8, ppit=4, cpit=17, olhos=.85, est=.985).p(7.4, y=-.14, pit=7, ppit=3, cpit=18, olhos=1, est=.995).p(8.6, y=-.15, pit=8, cpit=17, olhos=1, est=.985).p(8.95, cpit=2, cyaw=-22, olhos=0, jeito="volta").p(9.35, cpit=2, cyaw=-22).p(9.75, y=-.03, pit=2, ppit=1, cpit=2, cyaw=0, d_frente=.42, d_varre=8, d_abre=14, est=1, cauda=2).p(10.25, d_frente=0, d_varre=0, d_abre=3)
    a.pano((.1, 0), (1.0, 4), (2.2, -2), (4.5, 0), (5.36, -6), (5.7, 14, "volta"), (6.6, 2), (8.0, 6), (9.3, 0), (9.8, 9), (10.5, 0)); a.p(.3, e_abre=16, e_frente=-.05, jeito="tiro").p(.42, cyaw=-6).p(.7, cyaw=-40, crol=-8, cpit=10, yaw=-4, y=-.03).p(1.5, cyaw=-40, crol=-8, cpit=13, e_abre=10).p(1.62, e_abre=0, jeito="tiro").vaivem("e_abre", .1, 1.5, 13, 7).acorda((.05, 0), (.15, 1), (1.45, .8), (1.65, 0))
@mania("alectarion", 2.6)          # fecha os olhos. Só isso
def _(a): a.p(.5, olhos=1, cpit=7, y=-.02).p(1.9, olhos=1, cpit=7, est=1.01)
@mania("cinerim", 1.3)             # soluço de fumaça
def _(a): a.p(.08, y=.05, est=1.035, cpit=-9, bico=16, jeito="tiro").p(.3, y=-.02, est=.99, bico=0, cpit=3).p(.62, y=.05, est=1.035, cpit=-9, bico=16, jeito="tiro").p(.85, y=0, cyaw=18, cpit=3)
@mania("marulino", 1.7)            # se equilibra numa onda de mentira
def _(a): a.p(.35, rol=6, x=.05, d_abre=16, crol=-5).p(.8, rol=-6, x=-.05, e_abre=16, d_abre=4, crol=5).p(1.2, rol=3, x=.02, crol=-2, e_abre=4)
@mania("oleana", 1.7)              # roda a saia de folhas
def _(a): a.p(.3, abre=24, y=-.02).p(1.1, abre=24).vaivem("yaw", .25, 1.3, 9, 1.9).vaivem("cauday", .25, 1.3, 12, 1.9, -.15)
@mania("dunico", 1.4)              # um passo de sumô em miniatura
def _(a): a.pisa(.55, a.s > 0 and "d" or "e", .34, .8).p(.3, abre=12).p(.7, cpit=5, y=-.03)
@mania("ventisco", 1.5)            # dois socos no vento
def _(a): a.p(.2, y=-.05, frente=.3).p(.34, d_frente=1.0, yaw=9, bico=10, jeito="tiro").p(.58, d_frente=.2, e_frente=1.0, yaw=-11, jeito="tiro").p(.95, e_frente=.3, yaw=0, cpit=-4)
@mania("trovim", 1.8)              # o chapéu cai nos olhos e ele empurra de volta
def _(a): a.p(.15, cpit=17, y=-.03, jeito="tiro").p(.6, cpit=18).p(.85, d_frente=.9, d_abre=20, cpit=15).p(1.0, cpit=-6, d_frente=1.05, est=1.015, jeito="tiro").p(1.3, cpit=0)
@mania("cisneve", 1.8)             # sobe na pontinha dos pés
def _(a): a.p(.4, ppe=15, y=.05, abre=36, cpit=-6, olhos=.7).p(1.0, ppe=16, y=.055, abre=42).p(1.25, ppe=0, y=-.03, abre=14)
@mania("corvino", 1.9)             # se esconde na capa e espia
def _(a): a.p(.35, frente=.75, abre=4, cpit=10, y=-.06).p(.8, frente=.75, cpit=10).p(1.0, cy=.09, cpit=-2, crol=8).p(1.4, cy=.09, crol=8, frente=.6)
