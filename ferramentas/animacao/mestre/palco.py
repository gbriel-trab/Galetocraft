"""A entrada em cena: três segundos em que cada galeto diz quem é. Uma coreografia escrita para cada um dos 40; nenhuma se repete.

Cada uma é uma função pequena que recebe o Palco: p(t, pose, jeito) põe uma pose-chave (somada à postura de todo dia), pulo/giro/pisa/
treme/bate fazem o resto. Asas: 'frente' em FRAÇÃO de asa esticada para a frente (1 = aponta reto), o resto em graus; alturas em pernas."""
import numpy as np
from curvas import K, pulso, treme
from poses import ASA, poses, mais, bicada_no_chao
from viver import sorte, TAU

class Palco:
    def __init__(self, e, j, dur=3.2, nome="apresentacao", base=None):
        self.e, self.j, self.D = e, j, dur; self.c = e.cena(nome, dur); self.t = self.c.t; self.P = j.pose if base is None else base; self.lista = []; self.usou = {}; self.dobra = {}; self.comeca = self.fica = False; self.inteira = False      # inteira = a asa vai exatamente aonde a pose diz, sem somar a postura
        self.h = e.H / e.L; self.q = 1 if e.L > .28 * e.H else 1.7; self.r = {k: min(160, e.aponta(k)) for k in "de"}; self.cab = float(np.clip(1.35 - 1.15 * e.cab_h / e.H, .55, 1))
        self.c.firme[:] = .55; self.c.firme_y[:] = .2; self.s = sorte(e, "palco").choice((-1, 1))
    def p(self, t, jeito="io", est=None, frente=None, d_frente=None, e_frente=None, **v):
        if frente is not None: d_frente = e_frente = frente
        for k in ("pit", "ppit"):
            if k in v: self.dobra[k] = v[k]
        d = sum(self.dobra.values()) + self.P.get("pit", 0) + self.P.get("ppit", 0)                 # asa esticada aponta para o mundo, não para onde o peito dobrou
        if d_frente is not None: v["d_frente"] = d_frente * self.r["d"] + max(0, d_frente) * d
        if e_frente is not None: v["e_frente"] = e_frente * self.r["e"] + max(0, e_frente) * d
        if self.e.mar: self.q = 1
        for k in ("py", "d_py", "e_py", "pz", "d_pz", "e_pz"):
            if k in v and k.endswith("y"): v[k] *= self.q
        q = mais(v)
        if est is not None: q["est"] = est
        for k in q: self.usou.setdefault(k, self.P.get(k, 1.0 if k == "est" else 0.0))
        self.lista.append((t, {k: (x if k == "est" or self.inteira and k[2:] in ASA else x + self.P.get(k, 0)) for k, x in q.items()}, jeito)); return self
    def pulo(self, de, ate, alto, pe=.2, gira=0):
        c, t = self.c, self.t; u = np.clip((t - de) / (ate - de), 0, 1); c.y += alto * self.h * 4 * u * (1 - u); w = np.clip((t - de) / .05, 0, 1) * np.clip((ate - t) / .05, 0, 1)
        for k in "de": c.solto[k] = np.maximum(c.solto[k], w); c.p[k]["y"] += pe * self.q * 4 * u * (1 - u); c.p[k]["pit"] += 24 * pulso(t, de + .05, .1)
        if gira: c.yaw += gira * K(t, [(0, 0), (de, 0), (ate, 360, "io")])
        return self
    def cambalhota(self, de, ate, alto, pe=.25):
        """Um salto com o corpo dando a volta inteira para a frente; sai enrolando, demora lá em cima e cai com pressa."""
        self.pulo(de, ate, alto, pe); self.c.pit += K(self.t, [(0, 0), (de, 0), (de + .45 * (ate - de), 150, "lin"), (ate, 360, "suave")]); return self
    def acorda(self, *chaves):
        """A asa que não obedece volta a obedecer: 0 = peso morto, 1 = viva. Chaves (tempo, quanto[, jeito])."""
        self.c.viva += K(self.t, [(0, 0), *chaves]); return self
    def fumo(self, *chaves):
        """A fumaça aprovada segue no tempo dela, crescendo e encolhendo. Chaves (tempo, tamanho[, jeito])."""
        b = self.e.base["idle"]; am = [b.amostrar(h % b.duracao) for h in self.t]; g = K(self.t, [(0, 1), *chaves])
        for i, n in enumerate(n for n in self.e.efeitos if n in b.ossos): v = g * (1 + .06 * np.sin(TAU * 2.3 * self.t + 2 * i) * (g > 1.01)); self.c.cru[n] = [np.array([q[n][0] for q in am], float), np.array([q[n][1] for q in am], float), np.stack([v, v ** 1.15, v], -1)]
        return self
    def giro(self, de, ate, s=1, jeito="io"):
        """Uma volta inteira na ponta dos pés."""
        c, t = self.c, self.t; c.yaw += s * K(t, [(0, 0), (de, 0), (ate, 360, jeito)]); m = (t > de + .01) & (t < ate - .01); c.gira_pes[m] = 1; c.firme[(t > de - .05) & (t < ate + .05)] = 0
        f = 4.0 * (ate - de)
        for k, z in (("d", 0), ("e", np.pi)): c.p[k]["y"] += .13 * self.q * np.maximum(0, np.sin(TAU * f / 2 * np.clip((t - de) / (ate - de), 0, 1) + z)) * m
        return self
    def pisa(self, t0, lado, alto=.45, forca=1.0):
        """Uma pisada: levanta, crava e o corpo treme."""
        c, t = self.c, self.t; s = 1 if lado == "d" else -1; u = np.clip((t - t0 + .3) / .3, 0, 1); m = (t > t0 - .3) & (t < t0); c.p[lado]["y"] += np.where(m, alto * self.q * np.sin(np.pi * u ** 1.7), 0); c.p[lado]["pit"] += np.where(m, -14 * np.sin(np.pi * u), 0)
        a = np.where(m, np.sin(np.pi * u), 0); c.x += -.1 * s * a; c.rol += -7 * s * forca * a; g = np.clip((t - t0) / .34, 0, 1) * (t >= t0); b = np.where(t >= t0, np.exp(-g * 5) * np.sin(g * TAU * 2), 0) * (1 - g)
        c.y += -.11 * forca * np.where(t >= t0, np.sin(np.pi * np.clip((t - t0) / .22, 0, 1)), 0) - .04 * forca * b; c.est *= 1 - .035 * forca * np.where(t >= t0, np.sin(np.pi * np.clip((t - t0) / .2, 0, 1)), 0); c.cpit += 5 * forca * b; c.cristaa += 12 * forca * b; return self
    def osso(self, n, canal, *chaves):
        """Manda direto num osso que nenhum controle alcança (fita, isca, foice...). Chaves (tempo, graus[, jeito])."""
        if n in self.e.ossos: self.c.mais(n, **{canal: K(self.t, [(0, 0), *chaves])})
        return self
    def corrente(self, ossos, canal, *chaves, atraso=.045, peso=None):
        """Uma fila de ossos (rabo comprido, fita): o giro pedido se reparte por eles, e a onda desce de um para o outro."""
        ossos = [n for n in ossos if n in self.e.ossos]; peso = peso or [1] * len(ossos)
        for i, n in enumerate(ossos): self.c.mais(n, **{canal: peso[i] / sum(peso) * np.interp(self.t - i * atraso, self.t, K(self.t, [(0, 0), *chaves]))})
        return self
    def pano(self, *chaves, atraso=.12):
        """A capa que enche de ar (+ = sobe para trás); a barra chega depois dela."""
        return self.corrente(("capa", "franjas", "barra"), "pit", *chaves, atraso=atraso, peso=[1, .9, .9])
    def garra(self, *chaves):
        """A pinça do capitão (0 = fechada, 1 = toda aberta; abaixo de 0 aperta), somada ao que ela já faz sozinha."""
        self.c.tenaz += K(self.t, [(0, 0), *chaves]); return self
    def mar(self, *chaves):
        """A onda das costas. Chaves (tempo, tamanho, quanto está brava[, jeito])."""
        ini = [] if chaves[0][0] == 0 else [(0, 1, 0)]; q = [*ini, *chaves]; self.c.cheia = self.c.cheia * K(self.t, [(h[0], h[1], *h[3:]) for h in q]); self.c.bravo += K(self.t, [(h[0], h[2], *h[3:]) for h in q]); return self
    def foices(self, *chaves):
        """As penas de foice do rabo se abrem em leque, para os lados."""
        for i, s in ((1, -1), (2, .1), (3, 1)): self.osso(f"foice_{i}", "yaw", *[(h[0], s * h[1], *h[2:]) for h in chaves]); self.osso(f"foice_{i}", "rol", *[(h[0], .6 * s * h[1], *h[2:]) for h in chaves])
        return self
    def tamanho(self, n, *chaves):
        """Um osso que cresce ou encolhe (1 = o dele)."""
        if n in self.e.ossos: self.c.tam[n] = self.c.tam.get(n, 1.0) * K(self.t, [(0, 1), *chaves])
        return self
    def treme(self, de, ate, graus=1.6, hz=18):
        m = treme(self.t, hz, de, ate); self.c.crol += graus * m; self.c.rol += .5 * graus * m; self.c.x += .012 * graus * m
        for k, s in (("d", 1), ("e", -1)): self.c.a[k]["abre"] += 1.4 * graus * m * s
        return self
    def bate(self, de, ate, hz=5, graus=24):
        m = treme(self.t, hz, de, ate, some=.25)
        for k in "de": self.c.a[k]["abre"] += graus * m; self.c.a[k]["leque"] += -.35 * graus * treme(self.t, hz, de, ate, some=.25, fase=.2)
        self.c.y += -.05 * m; return self
    def vaivem(self, canal, de, ate, amp, hz, fase=0.0):
        v = amp * treme(self.t, hz, de, ate, some=.25, fase=fase); alvo = self.c
        if canal[:2] in ("d_", "e_"): alvo.a[canal[0]][canal[2:]] += v
        else: setattr(alvo, canal, getattr(alvo, canal) + v)
        return self
    def canta(self, de, ate, forca=1.0):
        m = treme(self.t, 14, de, ate, some=.2); self.c.cpit += 1.7 * forca * m; self.c.bico += 3 * forca * m; return self
    def feito(self, passo=0.0):
        ini = {**self.usou}; fim = {k: self.P.get(k, 1.0 if k == "est" else 0.0) for k in self.usou}
        fila = sorted(self.lista, key=lambda a: a[0])
        if self.comeca: fila = [(0, {**ini, **fila[0][1]})] + fila[1:]                               # já começa numa pose (o ovo, o caído)
        else: fila = [(0, ini)] + fila
        if not self.fica: fila.append((self.D, fim))                                                # fica = acaba na última pose, sem voltar à guarda
        poses(self.c, fila, passo=passo); return self.c

class Mania(Palco):
    """A mania: um gesto pequeno por cima do parado, sem mexer no resto do laço. Tempos contados a partir da hora em que ela começa."""
    def __init__(self, c, e, j, onde=.14):
        self.e, self.j, self.D, self.c, self.P = e, j, c.dur, c, {}; self.inteira = False; self.t0 = onde * c.dur; self.t = c.t - self.t0; self.lista = []; self.usou = {}; self.dobra = {}
        self.h = e.H / e.L; self.q = 1 if e.L > .28 * e.H else 1.7; self.r = {k: min(160, e.aponta(k)) for k in "de"}; self.cab = 1; self.s = sorte(e, "mania").choice((-1, 1))
    def feito(self, fim):
        nomes = self.usou; zero = {k: 1.0 if k == "est" else 0.0 for k in nomes}
        poses(self.c, [(0, zero), (max(.01, self.t0), zero)] + [(t + self.t0, d, *r) for t, d, *r in sorted(self.lista, key=lambda a: a[0])] + [(self.t0 + fim, zero), (self.D, zero)], passo=0); return self.c

A = {}
def de(id_, dur=3.2):
    def f(fn): A[id_] = (dur, fn); return fn
    return f

# ---- iniciais ------------------------------------------------------------------------------------------------
@de("cocorrego", 3.6)
def _(a):   # monge da maré: as mangas desenham a onda de um lado para o outro e ele se curva
    a.p(.5, x=-.08, rol=-5, yaw=-10, d_frente=.55, e_frente=.25, d_abre=34, e_abre=6, cpit=5, crol=4, olhos=.5).p(1.15, x=.1, rol=6, yaw=12, d_frente=.3, e_frente=.6, d_abre=8, e_abre=38, crol=-5).p(1.75, x=0, rol=0, yaw=0, frente=.75, abre=40, y=.02, pit=-5, cpit=-6, est=1.02, crol=0).p(2.35, frente=.95, abre=0, y=-.1, pit=20, ppit=12, cpit=20, olhos=1, cauda=8).p(2.8, pit=22, cpit=22).p(3.2, pit=0, ppit=0, cpit=-2, frente=.4, olhos=0, y=0)
@de("esporoco", 3.2)
def _(a):   # brota: encolhe como botão, abre em flor e solta o pólen sacudindo
    a.p(.45, y=-.34, pit=16, ppit=12, cpit=26, abre=-4, frente=.3, est=.9, olhos=1, cauda=-10).p(.8, y=-.36, est=.89).p(1.12, y=.08, pit=-12, ppit=-12, cpit=-20, abre=86, frente=0, lequea=18, est=1.07, olhos=0, cauda=24, leque=18, bico=20, jeito="volta").p(1.55, y=.05, abre=78, bico=8).p(2.4, y=.02, pit=-6, ppit=-6, cpit=-8, abre=56, bico=0).bate(1.5, 2.4, 6.5, 16).vaivem("yaw", 1.4, 2.4, 7, 3.2).vaivem("crol", 1.4, 2.5, 9, 3.2, .1)
@de("cocorak", 3.4)
def _(a):   # montanha: duas pisadas que mudam o mapa e o peito de pedra para fora
    a.pisa(.55, "d", .5, 1.4).pisa(1.2, "e", .55, 1.6).p(.3, d_abre=22, e_abre=14).p(1.0, d_abre=16, e_abre=30).p(1.5, y=-.14, pit=12, ppit=6, cpit=12, abre=14, est=.95).p(1.9, y=.04, pit=-10, ppit=-9, cpit=-8, abre=48, est=1.05, bico=30, cauda=14, jeito="volta").p(2.6, abre=44, bico=26, y=.03).treme(1.9, 2.55, 1.6, 14).p(2.85, bico=0, cpit=6, abre=16, est=1)
@de("cocorion", 3.2)
def _(a):   # ninja: some girando no ar, cai agachado de lâminas cruzadas e saca as duas
    a.p(.25, y=-.26, pit=16, abre=6, frente=-.25, est=.94).p(.55, y=.04, pit=-4, abre=60, frente=0, est=1.05).pulo(.28, .86, .24, .35, gira=a.s).p(.88, y=-.34, pit=26, ppit=10, cpit=4, abre=10, d_frente=.75, e_frente=.75, d_pz=.34, e_pz=-.4, est=.93, jeito="entra").p(1.5, y=-.33, cpit=2, olhos=.5).p(1.62, abre=84, frente=-.1, olhos=0, pit=18, bico=18, y=-.28, jeito="tiro").p(2.2, abre=76, bico=4).p(2.75, y=-.06, pit=4, ppit=0, cpit=0, abre=12, d_pz=0, e_pz=0)
@de("cocorvolt", 3.6)
def _(a):   # juiz da tempestade: chapéu baixo, silêncio, ergue o rosto e o raio passa por ele
    a.p(.5, pit=6, ppit=6, cpit=26, abre=6, y=-.05, olhos=1).p(1.2, cpit=28).p(1.55, pit=-3, ppit=-6, cpit=-8, olhos=0, y=.02).p(1.75, y=-.16, est=.94, abre=18, frente=.15).p(1.92, y=.06, est=1.06, abre=70, frente=0, lequea=12, cpit=-14, bico=24, cauda=14, jeito="tiro").treme(1.9, 2.6, 2.6, 21).p(2.6, abre=62, y=.03, bico=16).p(3.0, abre=14, y=-.05, cpit=6, bico=0, est=.985)
@de("renacoco", 3.4)
def _(a):   # o curador: abre o manto, ajoelha quase até o chão e se levanta com a luz
    a.p(.5, d_abre=60, d_frente=.2, e_abre=16, yaw=-14, cpit=-4, y=.02).p(1.0, yaw=0, d_abre=20, e_abre=20, d_frente=.55, e_frente=.55, y=-.42, pit=18, ppit=10, cpit=20, d_pz=.26, e_pz=-.3, olhos=1, est=.96).p(1.6, y=-.44, cpit=22).p(2.15, y=.06, pit=-8, ppit=-10, cpit=-18, abre=78, frente=0, lequea=12, d_pz=0, e_pz=0, olhos=.6, est=1.05, cauda=18, leque=10, ppe=14).p(2.7, abre=70, y=.05)
@de("sirenoco", 3.6)
def _(a):   # diva: rebola duas vezes, leva a asa ao peito e solta a nota longa
    a.p(.4, x=.1, rol=8, yaw=-8, crol=-8, cauday=-16, abre=24, y=-.06).p(.85, x=-.1, rol=-8, yaw=8, crol=8, cauday=16, abre=26).p(1.25, x=0, rol=0, yaw=0, crol=9, cauday=0, d_frente=.8, d_abre=2, e_abre=36, cpit=8, olhos=1, y=-.08).p(1.7, y=.05, pit=-8, ppit=-12, cpit=-30, cy=.12, crol=0, d_frente=.2, d_abre=66, e_abre=66, lequea=12, bico=34, est=1.05, cauda=18, leque=12, jeito="volta").p(2.8, cpit=-34, abre=74, bico=30).canta(1.75, 2.8, 1.2).vaivem("crol", 1.8, 2.8, 5, 1.4)
@de("quetzalcoco", 3.8)
def _(a):   # a serpente do céu: ondula do rabo à crista e abre o arco inteiro das asas
    a.p(.45, y=-.12, pit=14, ppit=-4, cpit=10, cauda=-12, abre=-4).p(.85, pit=-4, ppit=14, cpit=16, cauda=14, y=-.04).p(1.25, pit=8, ppit=-10, cpit=-12, cauda=-6, y=-.12).p(1.75, y=.07, pit=-12, ppit=-14, cpit=-16, abre=44, lequea=10, est=1.05, cauda=26, leque=16, bico=20, jeito="volta").p(2.9, abre=38, y=.04, bico=6).bate(2.0, 3.0, 1.8, 22).vaivem("cauday", .3, 3.0, 12, 1.3).vaivem("cyaw", 1.9, 3.0, 9, .8)
@de("wukoco", 3.6)
def _(a):   # o rei macaco: cambalhota de lado, coça a cabeça, mostra a língua e gira de novo
    a.p(.22, y=-.28, pit=14, abre=10, est=.93).pulo(.24, .74, .28, .4, gira=a.s).p(.5, abre=54, est=1.06).p(.78, y=-.3, pit=12, abre=24, est=.92, jeito="entra").p(1.1, y=-.12, pit=4, cpit=6, crol=18, e_abre=60, e_frente=.55, est=1, x=.06, rol=5).p(1.95, crol=20).vaivem("e_abre", 1.12, 1.9, 9, 6).vaivem("cpit", 1.12, 1.9, 3, 6).p(2.15, crol=-10, cpit=-10, bico=30, cz=.2, e_abre=20, e_frente=0, x=0, rol=0).p(2.6, crol=8, bico=26).p(2.95, y=-.2, pit=12, crol=0, bico=0, cz=0, cpit=-4, d_pz=-.3, e_pz=.34, yaw=-20, abre=16).p(3.3, y=-.12, d_pz=-.1, e_pz=.1, yaw=-6)
@de("alvorante", 3.6)
def _(a):   # o esgrimista do rei: saudação com a lâmina, cruza o ar e a reverência de corte
    a.p(.4, yaw=-30, cyaw=0, e_abre=14, e_frente=.95, y=.02, cpit=-4, d_abre=8, e_pz=.16).p(.95, e_frente=1.15, cpit=4, olhos=.5).p(1.2, e_abre=60, e_frente=.7, olhos=0).p(1.34, e_abre=4, e_frente=.55, yaw=-14, pit=8, bico=14, e_pz=.3, jeito="tiro").p(1.55, e_abre=66, e_frente=.8, yaw=-30, bico=0, jeito="tiro").p(2.1, yaw=0, pit=24, ppit=14, cpit=22, d_abre=60, d_frente=-.1, e_abre=6, e_frente=.6, y=-.16, d_pz=-.4, e_pz=.1, cauda=20, leque=12, olhos=1).p(2.65, pit=25, cpit=24).p(3.15, pit=0, ppit=0, cpit=-4, abre=6, frente=0, olhos=0, d_pz=0, e_pz=0, y=0, cauda=0)
@de("cisnevao", 3.8)
def _(a):   # balé: um pé só, asas em arco, uma volta lenta e a reverência
    s = a.s; l, o = ("d", "e") if s > 0 else ("e", "d")
    a.p(.55, **{"y": .06, "x": .1 * s, l + "_py": .5, l + "_pz": -.35, l + "_ppe": 50, "abre": 70, "lequea": 10, "pit": 6, "ppit": -14, "cpit": -10, "est": 1.03, o + "_ppe": 16}).p(.95, abre=78, y=.07).p(1.15, **{l + "_py": 0, l + "_pz": 0, l + "_ppe": 0, o + "_ppe": 14, "x": 0, "y": .03, "pit": -2}).giro(1.15, 2.05, s).p(2.05, abre=74).p(2.5, **{"pit": 22, "ppit": 10, "cpit": 26, "y": -.16, "abre": 84, "frente": -.1, o + "_ppe": 0, l + "_pz": -.4, o + "_pz": .14, "olhos": 1, "cauda": 22, "leque": 14}).p(2.95, pit=24).p(3.4, **{"pit": 0, "ppit": 0, "cpit": -4, "y": 0, "abre": 10, l + "_pz": 0, o + "_pz": 0, "olhos": 0, "cauda": 2, "leque": 0})
@de("corveu", 3.6)
def _(a):   # sombra encapuzada: fecha a capa na frente do rosto, espia e abre a noite inteira
    a.p(.55, frente=1.0, abre=10, pit=14, ppit=8, cpit=16, y=-.16, est=.96).p(1.15, y=-.18).p(1.35, cy=.18, cpit=4, crol=10, y=-.12).p(1.65, crol=-10).p(1.85, cy=0, crol=0, cpit=18, y=-.24, est=.94).p(2.05, frente=-.05, abre=92, lequea=20, pit=-8, ppit=-12, cpit=-6, y=.05, est=1.06, bico=30, cauda=24, leque=18, jeito="volta").p(2.75, abre=84, bico=24).treme(2.05, 2.7, 1.3, 15).p(3.15, frente=.3, abre=20, pit=12, cpit=8, bico=0, y=-.06, est=1)
@de("alectarion", 3.8)
def _(a):   # a Lenda: não faz força. Olha para um lado, para o outro, e o mundo se ajeita quando ele abre as asas
    a.p(.6, cyaw=40, yaw=10, pyaw=5, cpit=-5, ppit=-5, y=.02).p(.95, cyaw=40, yaw=10).p(1.5, cyaw=-40, yaw=-10, pyaw=-5, crol=-3).p(1.8, cyaw=-40, yaw=-10).p(2.2, cyaw=0, yaw=0, pyaw=0, crol=0, cpit=10, y=-.08, abre=4, olhos=1, est=.98).p(2.75, y=.06, pit=-6, ppit=-9, cpit=-10, abre=88, lequea=18, olhos=0, est=1.04, cauda=18, leque=14).p(3.2, abre=84, y=.05)
@de("vesperon", 4.4)
def _(a):   # o cavaleiro da véspera: a espada vem riscando o chão, sobe, crava na frente dele; ele se curva... e uiva
    a.pano((.5, -5), (.95, 8), (1.45, 24), (1.92, 44, "tiro"), (2.3, 4), (2.97, 34, "volta"), (3.6, 20), (4.3, 0)).foices((1.3, 0), (1.5, 14), (1.94, 30, "volta"), (2.4, 4), (2.98, 34, "volta"), (3.6, 24), (4.3, 0)); a.c.crava = {"d"}; a.p(.5, y=-.16, pit=8, ppit=4, cpit=14, yaw=-16, d_abre=20, d_frente=.02, est=.98).p(.95, yaw=10, d_abre=34, d_frente=.5, y=-.12, cpit=8, x=.04).p(1.45, yaw=0, y=.05, pit=-7, ppit=-6, cpit=-6, d_abre=6, d_frente=1.5, d_varre=24, est=1.03, cauda=8, x=0).p(1.72, y=.06, d_frente=1.55)
    a.p(1.9, y=-.3, pit=15, ppit=8, cpit=14, d_frente=.88, d_varre=22, d_abre=0, est=.95, cauda=16, d_pz=.2, e_pz=-.22, jeito="tiro").treme(1.9, 2.2, 1.6, 17).p(2.55, y=-.33, cpit=22).p(2.62, y=-.33)
    a.p(2.95, y=.02, pit=-6, ppit=-12, cpit=-36, cy=.06, d_frente=.84, d_varre=22, est=1.04, cauda=24, e_abre=34, jeito="volta").p(3.6, y=.02, cpit=-38, e_abre=42).canta(2.95, 3.6, 1.1).acorda((2.6, 0), (3.0, .8, "sai"), (3.6, .8), (3.9, 0)).fumo((1.9, 1), (2.95, 1.35), (3.6, 1.5), (4.2, 1))
    a.p(3.95, y=-.08, pit=4, ppit=2, cpit=8, cy=0, d_frente=.3, d_varre=6, d_abre=14, e_abre=0, est=.99, cauda=4, d_pz=0, e_pz=0)
# ---- comuns, raros e épicos ----------------------------------------------------------------------------------
@de("taturico", 3.2)
def _(a):   # vira bola de susto, rola no lugar e aparece rindo
    a.p(.16, y=.06, est=1.06, cpit=-12, bico=20, jeito="tiro").p(.42, y=-.42, pit=34, ppit=20, cpit=54, cz=-.3, cy=-.05, abre=-6, frente=.3, est=.92, olhos=1, cauda=-26, bico=0, py=.2, jeito="entra").p(1.6, y=-.42).p(1.85, y=.08, pit=-12, ppit=-10, cpit=-20, cz=0, cy=.05, abre=50, frente=0, est=1.07, olhos=0, cauda=10, bico=26, py=0, jeito="volta").vaivem("rol", .5, 1.6, 13, 2.2).vaivem("x", .5, 1.6, .09, 2.2, .1).p(2.6, y=0, bico=18, abre=26, cpit=-10).vaivem("cpit", 1.95, 2.6, 5, 7).vaivem("y", 1.95, 2.6, .04, 7)
@de("axococo", 3.2)
def _(a):   # nada no ar: braçadas, um mergulho e a boca aberta de alegria
    a.p(.3, x=.08, rol=9, d_abre=70, d_frente=-.2, e_abre=4, e_frente=.5, crol=-6, y=-.05).p(.62, x=-.08, rol=-9, e_abre=70, e_frente=-.2, d_abre=4, d_frente=.5, crol=6).p(.94, x=.08, rol=9, d_abre=70, d_frente=-.2, e_abre=4, e_frente=.5, crol=-6).p(1.25, x=0, rol=0, crol=0, y=-.3, pit=24, ppit=8, cpit=20, abre=8, frente=-.2, est=.93, olhos=1).p(1.55, y=.08, pit=-10, ppit=-8, cpit=-18, abre=80, frente=0, est=1.07, bico=36, olhos=0, cauda=16).pulo(1.36, 1.84, .14).p(1.88, y=-.2, est=.94, abre=30, jeito="entra").p(2.15, y=0, est=1.01, abre=44, bico=30, crol=10).p(2.6, crol=-10, bico=26).vaivem("cauday", .2, 2.8, 16, 2.4)
@de("vagalo", 3.0)
def _(a):   # pisca-pisca: olha em volta aos trancos e acende o rabo três vezes, orgulhoso
    a.p(.12, cyaw=34, crol=8, jeito="tiro").p(.4, cyaw=34).p(.5, cyaw=-30, crol=-10, jeito="tiro").p(.76, cyaw=-30).p(.86, cyaw=0, crol=0, cpit=10, y=-.14, pit=14, yaw=150 * 0, cauda=-6, jeito="tiro")
    for i in range(3): a.p(1.12 + i * .4, y=.02, pit=22, cauda=36, leque=18, est=1.04, cpit=-6, jeito="tiro").p(1.32 + i * .4, y=-.12, pit=12, cauda=4, leque=0, est=.97, cpit=6)
    a.p(2.45, y=.04, pit=-8, ppit=-8, cpit=-14, cauda=14, abre=40, est=1.04, bico=18).bate(2.2, 2.75, 12, 9)
@de("morcegalo", 3.4)
def _(a):   # embrulhado nas asas de cabeça baixa; um olho; e o susto
    a.p(.5, frente=.95, abre=6, pit=12, ppit=12, cpit=30, y=-.2, est=.95, olhos=1).p(1.2, y=-.22).p(1.35, cpit=10, crol=14, olhos=.3).p(1.75, crol=15).p(1.9, y=-.32, cpit=26, crol=0, est=.91).p(2.06, frente=0, abre=96, lequea=18, pit=-6, ppit=-10, cpit=-12, y=.08, est=1.09, bico=40, olhos=0, cauda=14, jeito="tiro").pulo(1.98, 2.34, .1).p(2.38, y=-.16, est=.95, abre=78, bico=34).p(2.8, y=-.04, abre=70, bico=18).bate(2.3, 2.85, 7, 14).treme(2.06, 2.5, 1.5, 17)
@de("espinhoco", 3.0)
def _(a):   # farejador: cheira rápido, arrepia cada espinho e espirra
    a.p(.25, pit=16, ppit=6, cpit=14, cz=.2, y=-.1, x=.06).p(.6, x=-.06, cyaw=16).p(.95, x=.05, cyaw=-14, cz=.26).vaivem("cpit", .2, 1.05, 4, 9).p(1.25, y=-.2, pit=10, cpit=20, cz=-.1, cyaw=0, x=0, est=.94, olhos=1).p(1.4, y=.05, pit=-6, ppit=-8, cpit=-14, cauda=34, leque=22, abre=50, lequea=16, est=1.07, olhos=0, cristaa=16, jeito="tiro").treme(1.4, 1.95, 2.4, 22).p(2.0, cpit=-26, bico=14, olhos=1, ppit=-14, abre=30, cauda=16).p(2.12, cpit=24, ppit=14, pit=14, y=-.14, bico=34, cz=.2, est=.95, jeito="tiro").p(2.45, cpit=-6, ppit=-2, pit=0, y=.01, bico=0, cz=0, olhos=0, abre=10, cauda=4, leque=0, est=1.01, crol=8)
@de("salambrasa", 3.4)
def _(a):   # lagarta de brasa: se espreguiça de barriga no chão, chicoteia o rabo e ergue o peito
    a.p(.55, y=-.2, pit=13, ppit=6, cpit=-12, z=-.18, cauda=10, bico=16, olhos=.8).p(.95, z=-.2, pit=14, bico=28).p(1.35, z=.05, y=-.1, pit=-2, ppit=0, cpit=4, bico=0, olhos=0, cauda=0, yaw=10, cauday=-34).p(1.55, yaw=-10, cauday=40, jeito="tiro").p(1.95, yaw=0, cauday=0, y=-.16, pit=6).p(2.2, y=.05, pit=-16, ppit=-10, cpit=-14, bico=34, cauda=16, est=1.03, z=0, jeito="volta").p(2.8, pit=-15, bico=28).treme(2.2, 2.8, 1.2, 14)
@de("quartzalo", 3.4)
def _(a):   # brutamontes: bate no peito, uma asa de cada vez, e urra
    a.p(.3, y=-.08, pit=-4, ppit=-6, abre=34, frente=.3, est=1.02)
    for i in range(5): l, o = ("d", "e") if i % 2 == 0 else ("e", "d"); a.p(.5 + i * .2, **{l + "_frente": .95, l + "_abre": 0, o + "_frente": .45, o + "_abre": 34, "yaw": 7 if l == "d" else -7, "y": -.1, "cpit": 4 if i % 2 else -2}, jeito="tiro")
    a.p(1.62, y=-.2, pit=12, cpit=14, frente=.2, abre=10, yaw=0, est=.94).p(1.9, y=.04, pit=-10, ppit=-12, cpit=-22, abre=64, frente=0, lequea=10, bico=38, est=1.06, cauda=12, jeito="volta").p(2.7, cpit=-24, bico=34, abre=60).treme(1.9, 2.7, 1.8, 15)
@de("carangoco", 3.2)
def _(a):   # anda de lado para lá e para cá, estala as pinças e provoca
    a.p(.25, x=.0, y=-.14, abre=30, frente=.35, rol=0).p(.45, x=.16, rol=7, d_px=.18, jeito="tiro").p(.65, x=.3, rol=-3, d_px=.3, e_px=-.3).p(.85, x=.16, rol=-7, e_px=-.1, jeito="tiro").p(1.05, x=0, rol=0, d_px=0, e_px=0)
    a.p(1.25, d_frente=.9, d_abre=20, e_abre=46, yaw=-12, cpit=-6, jeito="tiro").p(1.55, e_frente=.9, e_abre=20, d_abre=46, d_frente=.4, yaw=12, jeito="tiro").p(1.9, frente=.75, abre=60, yaw=0, y=-.1, est=1.03, bico=22, jeito="volta").p(2.6, abre=54, bico=10).vaivem("d_mao", 1.2, 2.6, 26, 5).vaivem("e_mao", 1.2, 2.6, 26, 5, .5).vaivem("d_abre", 1.95, 2.6, 7, 5).vaivem("e_abre", 1.95, 2.6, 7, 5, .5)
@de("faiscoco", 3.0)
def _(a):   # faísca solta: três quicadas cada vez mais altas e uma fagulha no fim
    t = .12
    for i, (d, alto) in enumerate(((.34, .1), (.42, .16), (.54, .26))): s = 1 if i % 2 else -1; a.p(t + .02, y=-.2, est=.93, abre=6, cpit=6, rol=0).pulo(t + .04, t + d, alto, .25, gira=(a.s if i == 2 else 0)).p(t + d * .5, y=0, est=1.06, abre=50 + 12 * i, cpit=-10, rol=6 * s, bico=18); t += d
    a.p(t + .04, y=-.3, est=.9, abre=20, rol=0, bico=0, cpit=10, jeito="entra").p(t + .3, y=.05, pit=-8, ppit=-8, cpit=-16, abre=82, lequea=14, est=1.06, bico=30, cristaa=16, cauda=16, jeito="volta").treme(t + .28, t + .85, 2.4, 22).p(t + .9, abre=70, bico=20)
@de("libeloco", 3.2)
def _(a):   # libélula: arranca para um lado, para no ar, arranca para o outro e mergulha de nariz
    a.p(.16, x=.5, y=.2, rol=22, yaw=-10, jeito="tiro").p(.55, x=.5, y=.24, rol=0, yaw=0, cyaw=20).p(.7, x=-.5, y=.4, rol=-24, yaw=10, cyaw=0, jeito="tiro").p(1.1, x=-.5, y=.36, rol=0, yaw=0, cyaw=-20).p(1.3, x=0, y=.55, pit=-14, cyaw=0).p(1.6, y=-.25, pit=34, z=.3, cpit=10, jeito="entra").p(1.85, y=.1, pit=-18, z=0, cpit=-12, cauda=20, jeito="sai").p(2.4, y=.14, pit=-4, cpit=0, crol=12, cauda=0).p(2.75, y=.04, crol=-6)
@de("castoroco", 3.2)
def _(a):   # mestre de obras: tamborila o rabo no chão, mede no olho e cospe nas asas
    a.p(.3, y=-.12, pit=-8, cpit=6, cyaw=0).vaivem("cauda", .3, 1.05, 20, 4.5).vaivem("y", .3, 1.05, -.035, 4.5).p(1.05, y=-.1).p(1.3, pit=2, d_frente=1.0, d_abre=4, crol=14, cpit=2, olhos=.35, cyaw=-6, y=-.04).p(1.8, crol=15).p(2.05, frente=.8, abre=0, cpit=18, crol=0, cyaw=0, olhos=0, bico=14, y=-.1).vaivem("d_frente", 2.08, 2.6, 9, 6).vaivem("e_frente", 2.08, 2.6, 9, 6, .5).p(2.6, frente=.75, cpit=8, bico=0).p(2.85, frente=.2, abre=26, pit=-4, ppit=-6, cpit=-8, y=.02, est=1.03, jeito="volta")
@de("mariposoco", 3.4)
def _(a):   # mariposa: abre e fecha as asas pintadas como quem hipnotiza, e flutua um palmo
    a.p(.4, abre=88, lequea=14, y=.0, cpit=-4).p(.8, abre=14, y=-.06, cpit=4).p(1.2, abre=92, lequea=16, y=.02, cpit=-6).p(1.5, abre=18, y=-.14, est=.96, cpit=6).pulo(1.56, 2.5, .13, .3).bate(1.6, 2.45, 4.5, 34).p(2.0, abre=60, y=.02, est=1.03, cpit=-8).p(2.52, abre=66, y=-.12, est=.96, jeito="sai").p(2.85, abre=80, y=0, est=1.01, cpit=-6, cauda=10)
@de("frankoco", 3.8)
def _(a):   # acorda por partes: um braço, outro braço, a cabeça num tranco... e o passo pesado
    a.p(.3, cpit=22, y=-.06, olhos=1, abre=0).p(.75, cpit=23).p(.86, d_frente=.75, d_abre=10, jeito="tiro").p(1.15, d_frente=.72).p(1.26, e_frente=.75, e_abre=10, jeito="tiro").p(1.55, e_frente=.72).p(1.66, cpit=-6, olhos=0, crol=16, bico=0, jeito="tiro").p(1.95, crol=16).p(2.03, crol=0, jeito="tiro").pisa(2.55, "d", .5, 1.4).p(2.5, frente=.6).p(2.75, frente=.8, abre=22, cpit=-10, ppit=-6, bico=30, est=1.03, jeito="volta").p(3.3, bico=26, abre=20).treme(2.75, 3.25, 1.6, 13)
    a.c.crol += 4 * treme(a.t, 16, 1.66, 1.95) + 3 * treme(a.t, 16, .86, 1.1)
@de("cabacoco", 3.8)
def _(a):   # a casa que anda: senta, chacoalha o telhado, e se levanta numa perna procurando visita
    s = a.s; l = "d" if s > 0 else "e"
    a.p(.45, y=-.5, est=.96, abre=4, cpit=8).p(.9, y=-.5).vaivem("rol", .45, 1.1, 4, 5).vaivem("yaw", .45, 1.1, 4, 5, .2).p(1.35, y=.06, est=1.03, abre=22, jeito="volta").p(1.7, **{"x": .16 * s, "rol": 6 * s, "y": .03, l + "_py": .55, l + "_pz": .1, "cyaw": 30 * s, "cpit": -4}).p(2.15, cyaw=30 * s).p(2.5, cyaw=-30 * s, rol=8 * s).p(2.8, **{"cyaw": 0, "x": 0, "rol": 0, l + "_py": 0, l + "_pz": 0, "y": -.16, "est": .97, "bico": 24}, jeito="entra").p(3.1, y=.01, est=1.01, bico=20, cpit=-6).p(3.45, bico=0, cpit=0)
@de("garnaparte", 3.4)
def _(a):   # o imperador: peito estufado, asa dentro da farda, passo de revista e o queixo lá em cima
    a.p(.3, y=.04, pit=-8, ppit=-8, cpit=-8, est=1.03, d_frente=.75, d_abre=-4, e_abre=4).pisa(.75, "d", .5, .7).pisa(1.15, "e", .5, .7).pisa(1.55, "d", .5, .7).p(1.65, cyaw=0).p(1.85, cyaw=38, cpit=-14).p(2.2, cyaw=38).p(2.45, cyaw=0, cpit=-20, bico=26, e_abre=64, e_frente=.45, y=.06, cauda=16, jeito="volta").p(2.95, cpit=-21, bico=22).canta(2.45, 2.9)
@de("karakanto", 3.4)
def _(a):   # o titereiro: as asas dançam como mãos nos fios e o ferrão escolhe alguém da plateia
    a.p(.35, abre=62, frente=.25, y=-.04, cpit=6, crol=10).vaivem("d_abre", .4, 1.7, 16, 2.4).vaivem("e_abre", .4, 1.7, 16, 2.4, .5).vaivem("d_mao", .4, 1.7, 14, 4.8).vaivem("e_mao", .4, 1.7, 14, 4.8, .5).vaivem("rol", .4, 1.7, 5, 1.2).p(1.0, crol=-10).p(1.7, crol=8).p(2.0, abre=20, frente=.2, y=-.2, pit=14, cpit=8, crol=0, cauda=22, est=.95).p(2.18, y=-.12, pit=24, ppit=6, cpit=-6, cauda=54, cz=.2, bico=24, est=1.02, jeito="tiro").p(2.6, cauda=48, bico=10).treme(2.18, 2.5, 1.4, 18).p(2.95, pit=2, ppit=0, cpit=-4, cz=0, cauda=4, bico=0, y=-.03)
@de("esporacus", 3.4)
def _(a):   # gladiador: uma volta para a arquibancada, asa erguida pedindo barulho, e o grito
    a.p(.25, y=-.12, abre=20, yaw=-10).giro(.3, 1.15, 1).p(.7, abre=46, y=.02, cpit=-8).p(1.2, y=-.1, abre=16, yaw=0).p(1.45, d_abre=100, d_frente=.1, e_abre=10, crol=-12, cyaw=24, cpit=-6, y=0).p(1.65, d_abre=84).p(1.8, d_abre=104).p(1.95, d_abre=30, crol=12, cyaw=-24, e_abre=100).p(2.15, e_abre=84).p(2.3, e_abre=104).p(2.45, y=-.22, pit=12, cpit=12, cyaw=0, crol=0, abre=12, est=.94).p(2.65, y=.05, pit=-8, ppit=-12, cpit=-22, abre=78, bico=38, est=1.06, cauda=16, leque=12, jeito="volta").p(3.05, bico=32, abre=72).treme(2.65, 3.05, 1.5, 15)
@de("kintsugema", 3.6)
def _(a):   # porcelana: gira devagar como peça de vitrine, para, racha num tremor e se endireita inteiro
    a.p(.3, y=.02, pit=-3, ppit=-4, cpit=-6, abre=26, frente=.1).giro(.35, 1.6, a.s, "suave").p(1.6, abre=30).p(1.85, y=-.12, pit=6, rol=9, crol=12, cpit=8, abre=6, est=.97, olhos=.6, jeito="tiro").treme(1.84, 2.25, 2.2, 23).p(2.3, rol=10).p(2.65, y=.04, pit=-6, ppit=-8, cpit=-10, rol=0, crol=0, abre=64, lequea=10, est=1.035, olhos=0, cauda=14, leque=10).p(3.1, abre=60)
# ---- as primeiras formas -------------------------------------------------------------------------------------
@de("cinerim", 3.0)
def _(a):   # quer cuspir fogo: enche o papo, sopra... soluça, e finge que era isso mesmo
    a.p(.4, y=.04, pit=-8, ppit=-10, cpit=-16, est=1.08, abre=20).p(.7, est=1.09, cpit=-18).p(.86, y=-.08, pit=14, ppit=8, cpit=2, cz=.2, bico=32, est=.95, abre=36, frente=-.2, jeito="tiro").p(1.15, bico=20).p(1.28, y=.09, cpit=-12, est=1.07, bico=0, cz=0, pit=0, ppit=0, frente=0, jeito="tiro").p(1.45, y=-.06, cpit=8, est=.97).p(1.6, y=.08, cpit=-10, est=1.05, jeito="tiro").p(1.78, y=-.04, cpit=4, est=.98).p(2.05, cyaw=26, cpit=4, olhos=.2).p(2.3, cyaw=-22).p(2.55, cyaw=0, y=.05, pit=-10, ppit=-8, cpit=-18, abre=42, est=1.04, olhos=.8, jeito="volta")
@de("marulino", 3.0)
def _(a):   # aprendiz de monge: imita a onda do mestre, perde o equilíbrio e se segura
    a.p(.45, x=-.1, rol=-10, d_abre=46, d_frente=.4, e_abre=4, crol=6, olhos=.6).p(.95, x=.12, rol=12, e_abre=50, e_frente=.4, d_abre=4, d_frente=0, crol=-8).p(1.25, x=.2, rol=22, e_abre=70, d_abre=40, crol=-16, olhos=0, bico=22, d_py=.0, e_py=.4).vaivem("d_abre", 1.2, 1.8, 26, 6).vaivem("e_abre", 1.2, 1.8, 26, 6, .5).p(1.75, x=.1, rol=12, e_py=.3).p(1.95, x=0, rol=-6, e_py=0, y=-.12, abre=16, frente=0, crol=5, bico=0, est=.96, jeito="entra").p(2.2, rol=0, crol=0, y=0, est=1.01).p(2.5, frente=.8, abre=0, pit=14, ppit=6, cpit=12, olhos=1, y=-.05)
@de("oleana", 3.0)
def _(a):   # brotinho: roda a saia de folhas, rebola e manda um beijo
    a.p(.2, y=-.14, abre=6, est=.95).giro(.25, .9, a.s).p(.55, abre=56, y=.04, est=1.04).p(.92, abre=34, y=-.08, est=.97).p(1.15, x=.1, rol=10, crol=-10, cauday=-18).p(1.38, x=-.1, rol=-10, crol=10, cauday=18).p(1.6, x=.08, rol=8, crol=-8, cauday=-14).p(1.85, x=0, rol=0, crol=8, cauday=0, d_frente=.95, d_abre=0, cpit=6, olhos=1, bico=0).p(2.1, d_frente=.6, d_abre=50, cpit=-6, cz=.15, olhos=.3, bico=14, y=.03, jeito="tiro").p(2.5, d_abre=44, crol=12, bico=0)
@de("dunico", 3.0)
def _(a):   # sumô de bolso: ergue um pé, ergue o outro, e se planta no chão
    a.p(.3, y=-.16, abre=22, frente=.3, px=.1).p(.55, rol=-16, x=-.12, y=-.06).p(.62, rol=-17).pisa(.8, "d", .6, 1.3).p(.84, rol=0, x=0, y=-.2, jeito="entra").p(1.25, rol=16, x=.12, y=-.06).pisa(1.55, "e", .6, 1.3).p(1.58, rol=0, x=0, y=-.22, jeito="entra").p(1.95, y=-.26, pit=10, frente=.75, abre=6, cpit=0, px=.14).p(2.12, y=-.18, frente=.95, pit=16, bico=26, cpit=-6, jeito="tiro").p(2.5, bico=20)
@de("ventisco", 3.0)
def _(a):   # ninja mirim: golpe, golpe, chute... e a pose, de olho fechado, esperando os aplausos
    a.p(.22, y=-.16, pit=8, yaw=-16, frente=.2).p(.36, d_frente=1.0, yaw=14, y=-.12, bico=14, jeito="tiro").p(.56, d_frente=.2, e_frente=1.0, yaw=-22, jeito="tiro").p(.8, e_frente=.2, yaw=0, bico=0, y=-.24, est=.93).p(.98, pit=-20, y=0, d_py=.7, d_pz=.9, d_ppit=0, d_ppe=-20, abre=46, est=1.04, bico=22).pulo(.84, 1.24, .15, .1).p(1.26, pit=6, d_py=0, d_pz=0, d_ppe=0, y=-.24, abre=12, est=.92, bico=0, jeito="entra").p(1.6, y=-.12, pit=2, yaw=-26, cyaw=-6, d_abre=74, d_frente=-.1, e_frente=.85, e_abre=2, d_pz=-.24, e_pz=.24, olhos=1, est=1.0).p(2.2, olhos=1).p(2.35, olhos=0, cyaw=24, crol=6).p(2.6, cyaw=24)
@de("trovim", 3.0)
def _(a):   # leva choque dele mesmo: esfrega as asas, estala, arrepia e ajeita o chapéu
    a.p(.25, frente=.7, abre=2, y=-.1, cpit=10).vaivem("d_frente", .28, .95, 12, 7).vaivem("e_frente", .28, .95, 12, 7, .5).p(.95, y=-.16, est=.95, cpit=14).p(1.04, y=.05, frente=.1, abre=70, est=1.08, cpit=-14, bico=30, cristaa=14, cauda=20, jeito="tiro").pulo(1.02, 1.4, .13).treme(1.04, 1.7, 3.2, 23).p(1.7, y=-.05, abre=40, est=1.0, bico=10).p(2.0, d_frente=.75, d_abre=52, e_abre=6, cpit=8, crol=10, bico=0, y=-.05).vaivem("crol", 2.02, 2.5, 5, 4).p(2.5, crol=0, cpit=2)
@de("cisneve", 3.0)
def _(a):   # quer ser bailarina: pontinha do pé, uma pirueta torta, e a reverência caprichada
    a.p(.3, y=.06, ppe=18, abre=60, cpit=-8, olhos=.6).giro(.38, 1.15, a.s).p(.8, abre=66, y=.07).p(1.2, ppe=0, y=-.08, rol=12, crol=-14, x=.08, d_abre=70, e_abre=20, olhos=0, bico=16, jeito="entra").p(1.5, rol=-8, crol=8, x=-.05).p(1.72, rol=0, crol=0, x=0, bico=0, y=0).p(2.1, pit=16, ppit=8, cpit=16, abre=58, frente=-.1, y=-.1, e_pz=-.3, olhos=1).p(2.5, pit=17)
@de("corvino", 3.0)
def _(a):   # pequeno vilão: se esconde na capinha, espia, e a gargalhada
    a.p(.35, frente=.9, abre=6, cpit=14, y=-.14, est=.96).p(.8, y=-.15).p(.95, cy=.16, cpit=2, crol=12).p(1.3, crol=13).p(1.4, cy=0, cpit=14, crol=0, y=-.2, est=.94).p(1.56, frente=-.05, abre=80, lequea=12, y=.05, pit=-8, ppit=-8, cpit=-18, bico=32, est=1.06, cauda=18, jeito="volta").p(2.5, abre=70, bico=28, cpit=-16).vaivem("y", 1.65, 2.5, .045, 6).vaivem("cpit", 1.65, 2.5, 6, 6).vaivem("est", 1.65, 2.5, .012, 6)

def apresentacao(e, j):
    if e.id == "wukoco" and "nuvem" in e.ossos: pass
    d, f = A[e.id]; a = Palco(e, j, d); f(a); return a.feito()
