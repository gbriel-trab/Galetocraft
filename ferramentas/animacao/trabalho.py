"""Os gestos do trabalho: dez clipes 'trabalho_<talento>' por espécie, um golpe cada um (obra, lenha, mina, plantio, rega, fogo,
energia, carga, pesca e cuidado).

São ADITIVOS, como as manias: somam por cima do que ele estiver fazendo (parado ou andando) e começam e terminam na pose neutra.
O golpe cai sempre na METADE do clipe: é ali que o jogo põe o som, a lasca e o item em cima da cabeça.

Como é feito: cada gesto é uma lista de curvas (corpo, cabeça, bico, asas, agachada) em função do tempo, de 0 a 1. O tamanho da
bicada não é um número fixo: a conta procura quanto o corpo tem de se dobrar para o bico chegar à altura do serviço, sem o peito nem
a cabeça entrarem no chão. Os pés ficam cravados onde estão (a mesma conta inversa do arrasta-pé, em danca.py), e cauda, crista,
barbela e pontas de asa vão atrás do corpo como molas. A pose de baixo é a média do 'idle' aprovado.
"""
import math
import numpy as np
import bedrock
from estilo import Animacao, _n
from danca import Danca, PADRAO, PENDURADOS, _chaves, angulos, giro, matriz, suave

FPS = 40
TOL = {"rotation": 0.5, "position": 0.04, "scale": 0.004}
TOL_PE = {"rotation": 0.2, "position": 0.02, "scale": 0.004}
NOMES = ("obra", "lenha", "mina", "plantio", "rega", "fogo", "energia", "carga", "pesca", "cuidado")

# Quantos ticks dura o golpe de cada um: os leves são ligeiros, os pesados capricham. Sempre par: a metade é o golpe.
RITMO = {"pirococo": 16, "cocorrego": 22, "esporoco": 18, "cocorak": 24, "cocorion": 16, "cocorvolt": 16, "taturico": 20, "axococo": 18,
         "vagalo": 16, "morcegalo": 16, "espinhoco": 18, "salambrasa": 18, "quartzalo": 22, "carangoco": 20, "faiscoco": 16, "libeloco": 16,
         "castoroco": 18, "mariposoco": 18, "renacoco": 20, "frankoco": 24, "cabacoco": 24, "sirenoco": 20, "quetzalcoco": 22, "wukoco": 18,
         "garnaparte": 16, "karakanto": 20, "alvorante": 18, "esporacus": 18, "kintsugema": 22, "cisnevao": 22, "corveu": 20, "alectarion": 24, "vesperon": 20, "abissario": 22,
         "tartugalo": 22, "polvoco": 18, "baiaco": 18, "martelion": 22, "morsgard": 24, "medusiria": 20, "abissolume": 20, "glacibala": 26, "orcarrasco": 22, "nidharok": 24,
         "cinerim": 16, "marulino": 18, "oleana": 18, "dunico": 20, "ventisco": 16, "trovim": 16, "cisneve": 18, "corvino": 18}
DEVAGAR = {"bocejar": 44}                                                             # o que não é golpe leva o tempo que precisa
SEM_PRESSA = {"plantio", "rega", "fogo", "energia", "carga", "pesca", "cuidado"}      # pedem um pouco mais de tempo que uma martelada

# ------------------------------------------------------------------ curvas
def curva(pontos, u):
    """Passa pelos pontos (u, valor[, jeito]); o jeito é o do trecho que CHEGA ao ponto: 'io' macio, 'in' acelera até bater,
    'out' chega freando, 'lin' reto."""
    if u <= pontos[0][0]: return pontos[0][1]
    for p, q in zip(pontos, pontos[1:]):
        if u <= q[0]:
            f = (u - p[0]) / (q[0] - p[0]); jeito = q[2] if len(q) > 2 else "io"
            f = {"io": suave(f), "in": f ** 2.4, "out": 1 - (1 - f) ** 2.4, "lin": f}[jeito]
            return p[1] + (q[1] - p[1]) * f
    return pontos[-1][1]

def mola(guia, dt, freq, amort=0.45):
    """Quem segue o guia com atraso e passa um pouco do ponto: devolve o quanto está atrás dele em cada instante."""
    w = 2 * math.pi * freq; x, v, saida = guia[0], 0.0, []
    for d in guia:
        for _ in range(4):
            v += (w * w * (d - x) - 2 * amort * w * v) * dt / 4; x += v * dt / 4
        saida.append(d - x)
    n = len(saida); fim = max(2, int(0.2 * n))
    return [s * min(1.0, (n - 1 - i) / fim) for i, s in enumerate(saida)]

def _parte(m, f):
    """A fração f de um giro (matriz 3x3), pelo caminho mais curto."""
    seno = np.array([m[2, 1] - m[1, 2], m[0, 2] - m[2, 0], m[1, 0] - m[0, 1]]) / 2; s = np.linalg.norm(seno)
    a = math.atan2(s, (np.trace(m) - 1) / 2)
    if s < 1e-6 or f <= 0: return np.eye(3) if f <= 0 else m
    x, y, z = seno / s; k = np.array([[0, -z, y], [z, 0, -x], [-y, x, 0]]); a *= f
    return np.eye(3) + math.sin(a) * k + (1 - math.cos(a)) * k @ k

class Trabalho(Danca):
    def __init__(self, id_, rig, anims, altura_caixa):
        super().__init__(rig, anims, altura_caixa)
        self.id = id_
        self.idle = anims.get("solo") or anims["idle"]                      # o Wukocó trabalha com os pés no chão
        self._media = {}
        self.corpo, self.peito, self.pescoco, self.cabeca = (rig.papel.get(k) for k in ("corpo", "peito", "pescoco", "cabeca"))
        self.voa = not self.pernas
        self.tronco = [n for n in self._abaixo(self.corpo) if n in self.cantos and "_brilho" not in n and not self._sumido(n)]
        presas = [n for a in self.asas.values() for n in self._abaixo(a)] + [n for c in self._cauda()[:1] for n in self._abaixo(c)]
        moles = {rig.papel.get("barbela"), *PENDURADOS}
        self.miolo = [n for n in self.tronco if n not in presas and n not in moles]         # o que não pode entrar no chão
        self.franja = [n for n in self.tronco if n in moles]                                # pano, borla e barbela: só podem roçar
        self.ponta = self._ponta_do_bico()
        self.golpes = {}

    # -------------------------------------------------------------- pose de baixo: a média do laço
    def base(self, osso, canal, q=0):
        if (osso, canal) not in self._media:
            c = self.idle.ossos.get(osso, {}).get(canal)
            if c is None: v = PADRAO[canal]
            elif osso == self.r.palpebra_unica: v = tuple(c.valor(0, {"anim_time": 0, "life_time": 0}))
            else:
                T, vs = self.idle.duracao, []
                for i in range(40):
                    t = T * i / 40; vs.append(c.valor(t, {"anim_time": t, "life_time": t}))
                v = tuple(sum(x[k] for x in vs) / len(vs) for k in range(3))
            self._media[osso, canal] = v
        return self._media[osso, canal]

    def _ponta_do_bico(self):
        """(osso, ponto): o meio da ponta do bico de baixo, na pose de montagem."""
        n = self.r.papel["bico_inf"]
        while n not in self.cantos: n = self.r.filhos[n][0]
        c = self.cantos[n]; z = c[2].min(); p = c[:, c[2] < z + 0.6]
        return n, np.array([p[0].mean(), p[1].mean(), z, 1.0])

    # -------------------------------------------------------------- o corpo inteiro numa pose
    def mundo(self, soma):
        """{osso: matriz}, com o que o gesto soma em cada osso ({(osso, canal): valor}), feita sob demanda."""
        g = {}
        def de(n):
            if n not in g:
                v = {}
                for canal in ("rotation", "position", "scale"):
                    b, d = self.base(n, canal), soma.get((n, canal))
                    v[canal] = b if d is None else tuple(b[k] * d[k] if canal == "scale" else b[k] + d[k] for k in range(3))
                m = matriz(self.r.ossos[n], v["rotation"], v["position"], v["scale"])
                pai = self.r.ossos[n]["pai"]
                g[n] = de(pai) @ m if pai else m
            return g[n]
        return de

    # como o tronco se dobra para a frente: graus de (corpo, peito, pescoço, cabeça) na dobra inteira, com e sem pescoço. O primeiro
    # é o de quem tem perna; quem tem a barriga rente ao chão dobra mais a cabeça que o corpo
    JEITOS = [((30, 14, 18, 26), (32, 18, 0, 36)), ((18, 16, 22, 36), (20, 20, 0, 50)), ((6, 14, 26, 48), (8, 18, 0, 64))]

    def _dobra(self, u, jeito=0, desce=0, frente=0):
        """O tronco dobrado para a frente: u = 1 é a dobra inteira (o bico aponta para o chão)."""
        s = {}
        corpo, peito, pescoco, cabeca = self.JEITOS[jeito][0 if self.pescoco else 1]
        s[self.corpo, "rotation"] = (corpo * u, 0, 0); s[self.corpo, "position"] = (0, -desce, -frente)
        if self.peito: s[self.peito, "rotation"] = (peito * u, 0, 0)
        if self.pescoco: s[self.pescoco, "rotation"] = (pescoco * u, 0, 0)
        s[self.cabeca, "rotation"] = (cabeca * u, 0, 0)
        return s

    def alcance_do_bico(self, alvo, desce, frente):
        """Quanto dobrar (0 a 1,15), de que jeito e quanto agachar para a ponta do bico descer até 'alvo' (0 = chão, 1 = onde ela está em
        repouso), sem o peito nem a cabeça entrarem no chão. Devolve (dobra, jeito, parte da agachada)."""
        n, p = self.ponta; melhor = None
        alto = (self.mundo({})(n) @ p)[1]; quer = max(0.3, alvo * alto)
        for jeito in range(len(self.JEITOS)):
            for parte in (1.0, 0.6, 0.25, -0.15):
                fica = (0.0, alto)
                for i in range(1, 24):
                    u = 1.15 * i / 23; de = self.mundo(self._dobra(u, jeito, desce * parte, frente))
                    if min((de(o) @ self.cantos[o])[1].min() for o in self.miolo) < 0.15: break
                    if min(((de(o) @ self.cantos[o])[1].min() for o in self.franja), default=0) < -0.6: break
                    fica = (u, (de(n) @ p)[1])
                    if fica[1] <= quer: break
                nota = max(0, fica[1] - quer) / alto + 0.06 * jeito + 0.05 * (1 - parte) + 0.25 * max(0, 0.55 - fica[0])
                if melhor is None or nota < melhor[0] - 1e-6: melhor = (nota, fica[0], jeito, parte)
        return melhor[1:]

    # -------------------------------------------------------------- os dez gestos: o que cada parte faz ao longo do tempo
    def gesto(self, nome):
        """As curvas de um gesto. 'dobra' é a do tronco inteiro (1 = até o alvo do bico); 'agacha' em agachadas; os giros em graus."""
        if nome == "obra":                     # ergue o corpo e martela duas vezes com o bico: uma para acertar, outra para valer
            return dict(alvo=0.42, dobra=[(0, 0), (.13, -.34, "out"), (.26, .66, "in"), (.31, .5, "out"), (.41, -.22), (.5, 1, "in"), (.56, .84, "out"), (.63, .9), (1, 0)],
                        agacha=[(0, 0), (.13, -.1), (.26, .7, "in"), (.41, .05), (.5, 1.2, "in"), (.66, .8), (1, 0)], frente=[(0, 0), (.13, -.6), (.26, .6, "in"), (.41, -.4), (.5, 1, "in"), (1, 0)],
                        asa=[(0, 0), (.13, -26), (.26, -6, "in"), (.41, -34), (.5, -4, "in"), (.62, -14, "out"), (1, 0)],
                        olhos=[(.47, .57)])
        if nome == "lenha":                    # vira de lado, ergue a asa e desce a machadada
            return dict(alvo=0.62, dobra=[(0, 0), (.34, -.3), (.5, .8, "in"), (.6, .7, "out"), (1, 0)], agacha=[(0, 0), (.34, .1), (.5, 1.1, "in"), (.64, .8), (1, 0)],
                        frente=[(0, 0), (.34, -.5), (.5, .8, "in"), (1, 0)], vira=[(0, 0), (.32, -30), (.38, -31), (.5, 30, "in"), (.58, 34, "out"), (1, 0)],
                        machado=[(0, 0), (.32, 1), (.38, 1.04), (.5, -1, "in"), (.6, -.9, "out"), (1, 0)], asa=[(0, 0), (.32, -14), (.5, -30, "in"), (.7, -12), (1, 0)], olhos=[(.47, .58)])
        if nome == "mina":                     # joga a cabeça para trás e finca o bico no chão, uma vez só, com tudo
            return dict(alvo=0.07, dobra=[(0, 0), (.3, -.5, "out"), (.38, -.52), (.5, 1, "in"), (.55, .84, "out"), (.61, .93), (.68, .88), (1, 0)],
                        agacha=[(0, 0), (.34, -.12), (.5, 1.4, "in"), (.68, 1.15), (1, 0)], frente=[(0, 0), (.34, -.8), (.5, 1.2, "in"), (.68, 1), (1, 0)],
                        asa=[(0, 0), (.34, -46), (.5, -4, "in"), (.6, -16, "out"), (1, 0)], olhos=[(.46, .62)])
        if nome == "plantio":                  # raspa a terra com um pé, larga a semente e assenta com uma pisadinha
            return dict(alvo=0.2, dobra=[(0, 0), (.14, .16), (.36, .22), (.5, 1), (.56, .97), (.7, .3), (.84, .24), (1, 0)],
                        agacha=[(0, 0), (.36, .4), (.5, 1.1), (.7, .4), (.8, .9, "in"), (1, 0)], frente=[(0, 0), (.36, .1), (.5, .9), (.72, .2), (1, 0)],
                        rola=[(0, 0), (.1, 5), (.36, 5), (.48, 0), (.66, 4), (.8, -1, "in"), (1, 0)], bico=[(0, 0), (.4, 0), (.48, 22), (.55, 0, "in"), (1, 0)],
                        cabeca_lado=[(0, 0), (.14, 12), (.36, 10), (.48, 0), (1, 0)], asa=[(0, 0), (.2, -14), (.36, -8), (.5, -4), (.7, -16), (.8, -2, "in"), (1, 0)],
                        pe=dict(z=[(0, 0), (.13, -.62), (.17, -.62), (.33, .62, "in"), (.45, 0), (1, 0)],
                                y=[(0, 0), (.08, .8), (.16, 0), (.33, 0), (.39, .5), (.46, 0), (.62, 0), (.71, .9), (.8, 0, "in"), (1, 0)]))
        if nome == "rega":                     # enche o papo e borrifa de um lado para o outro
            return dict(alvo=0.6, dobra=[(0, 0), (.28, -.55), (.42, .5, "in"), (.8, .42), (1, 0)], agacha=[(0, 0), (.28, -.1), (.42, .5), (.8, .4), (1, 0)],
                        frente=[(0, 0), (.28, -.6), (.42, .6), (.8, .4), (1, 0)], papo=[(0, 0), (.28, 1), (.4, .8), (.8, -.25), (1, 0)],
                        cabeca_lado=[(0, 0), (.3, -22), (.4, -30), (.6, 30), (.78, -16), (1, 0)], vira=[(0, 0), (.4, -8), (.6, 8), (.8, -4), (1, 0)],
                        bico=[(0, 0), (.32, 0), (.4, 34, "in"), (.76, 28), (.84, 0), (1, 0)], treme=("bico", 5, [(0, 0), (.4, 1), (.76, 1), (.8, 0), (1, 0)]),
                        asa=[(0, 0), (.28, -20), (.44, -38), (.76, -24), (1, 0)])
        if nome == "fogo":                     # puxa o ar até não caber mais e sopra comprido
            return dict(alvo=0.45, dobra=[(0, 0), (.32, -.75), (.36, -.75), (.48, .8, "in"), (.82, .92), (1, 0)], agacha=[(0, 0), (.34, -.15), (.48, .7, "in"), (.84, .8), (1, 0)],
                        frente=[(0, 0), (.34, -.9), (.48, .9, "in"), (.84, 1.2), (1, 0)], papo=[(0, 0), (.34, 1.35), (.44, 1.2), (.82, -.45), (1, 0)],
                        bico=[(0, 0), (.08, 14), (.3, 10), (.36, 0), (.46, 26, "in"), (.8, 22), (.88, 0), (1, 0)], treme=("cabeca", 1.6, [(0, 0), (.46, 1), (.8, 1), (.86, 0), (1, 0)]),
                        asa=[(0, 0), (.34, -30), (.48, -10, "in"), (.8, -6), (1, 0)], olhos=[(.26, .37)])
        if nome == "energia":                  # encolhe, arrepia, treme cada vez mais e solta de uma vez
            return dict(alvo=0.6, dobra=[(0, 0), (.2, .4), (.44, .55), (.5, -.55, "in"), (.62, -.4), (.8, -.1), (1, 0)], agacha=[(0, 0), (.2, 1), (.44, 1.35), (.5, -.35, "in"), (.64, .25), (1, 0)],
                        papo=[(0, 0), (.44, .5), (.5, 1.1, "in"), (.7, .3), (1, 0)], asa=[(0, 0), (.2, -16), (.44, -22), (.5, -84, "in"), (.62, -66), (.72, -74), (1, 0)],
                        crista=[(0, 0), (.4, -14), (.5, -20), (.75, -8), (1, 0)], cauda=[(0, 0), (.4, -12), (.5, -24, "in"), (.75, -8), (1, 0)],
                        bico=[(0, 0), (.45, 0), (.51, 30, "in"), (.64, 18), (.74, 0), (1, 0)], treme=("corpo", 5, [(0, 0), (.12, .15), (.44, 1), (.5, 1), (.7, .25), (.84, 0), (1, 0)]),
                        olhos=[(.2, .48)])
        if nome == "carga":                    # abaixa, pega com o bico e joga para cima da cabeça; o peso assenta
            return dict(alvo=0.1, dobra=[(0, 0), (.24, 1), (.3, 1), (.46, -.62, "in"), (.54, -.5), (.63, .22), (.76, .02), (1, 0)], agacha=[(0, 0), (.24, 1.3), (.3, 1.3), (.46, -.25), (.62, 1.2, "in"), (.78, .2), (1, 0)],
                        frente=[(0, 0), (.24, 1), (.3, 1), (.46, -.5), (1, 0)], bico=[(0, 0), (.12, 24), (.24, 26), (.29, 4, "in"), (.42, 4), (.47, 30), (.56, 0), (1, 0)],
                        asa=[(0, 0), (.24, -12), (.46, -48, "in"), (.62, -12), (.76, -20), (1, 0)])
        if nome == "pesca":                    # espreita imóvel, com o rabo nervoso, e dá o bote
            return dict(alvo=0.03, dobra=[(0, 0), (.14, .42), (.37, .36), (.5, 1, "in"), (.56, .98), (.68, -.42), (.84, -.2), (1, 0)], agacha=[(0, 0), (.14, .7), (.37, .95), (.5, 1.4, "in"), (.68, -.1), (1, 0)],
                        frente=[(0, 0), (.14, .3), (.37, .1), (.5, 1.4, "in"), (.7, 0), (1, 0)], cabeca_rola=[(0, 0), (.14, 14), (.36, 14), (.44, 0), (1, 0)],
                        bico=[(0, 0), (.4, 0), (.47, 30, "in"), (.52, 5, "in"), (.8, 5), (.88, 0), (1, 0)], cauda_lado=[(0, 0), (.16, 0), (.21, 14), (.27, -14), (.33, 12), (.38, 0), (1, 0)],
                        treme=("cabeca_lado", 15, [(0, 0), (.62, 0), (.68, 1), (.8, .8), (.88, 0), (1, 0)]), asa=[(0, 0), (.37, 0), (.5, -30, "in"), (.68, -44), (.88, -8), (1, 0)])
        if nome == "bocejar":                  # a cabeça vai para trás, o bico abre inteiro, treme no fim, e ele estala o bico
            return dict(alvo=0.85, dobra=[(0, 0), (.1, .1), (.38, -.62), (.62, -.7), (.76, .3), (1, 0)], agacha=[(0, 0), (.38, -.12), (.62, -.15), (.76, .4), (1, 0)],
                        papo=[(0, 0), (.36, 1.1), (.6, 1.2), (.78, -.2), (1, 0)], bico=[(0, 0), (.16, 5), (.4, 40), (.63, 42), (.7, 0, "in"), (.78, 0), (.83, 9), (.88, 0), (1, 0)],
                        asa=[(0, 0), (.36, -16), (.58, -44), (.76, -6), (1, 0)], crista=[(0, 0), (.4, -10), (.62, -14), (.78, 0), (1, 0)],
                        cabeca_rola=[(0, 0), (.4, 5), (.62, 9), (.78, 0), (1, 0)], treme=("cabeca", 1.4, [(0, 0), (.46, 0), (.54, 1), (.62, 1), (.66, 0), (1, 0)]), olhos=[(.26, .82)])
        # cuidado: abre as asas, aninha e balança de um lado para o outro
        return dict(alvo=0.62, dobra=[(0, 0), (.24, -.3), (.5, .7), (.8, .6), (1, 0)], agacha=[(0, 0), (.24, 0), (.5, .9), (.8, .8), (1, 0)], frente=[(0, 0), (.24, -.3), (.5, .5), (.8, .4), (1, 0)],
                    rola=[(0, 0), (.4, 0), (.52, 6), (.68, -6), (.84, 4), (1, 0)], cabeca_rola=[(0, 0), (.38, 0), (.52, 12), (.68, -10), (.84, 6), (1, 0)],
                    asa=[(0, 0), (.26, -62), (.5, -34), (.8, -30), (1, 0)], abraca=[(0, 0), (.26, 0), (.5, 1), (.8, .9), (1, 0)], papo=[(0, 0), (.3, .5), (.8, .3), (1, 0)], olhos=[(.46, .86)])

    # O braço do Wukocó com o bastão na mão, como no ataque aprovado
    EMPUNHA = {"asa_d": (3, -19, 13.7), "antebraco_d": (64, 24, -19), "mao_d": (84, -11, -110)}
    # por gesto: quanto do braço está em guarda (0 a 1), quantos graus o ergue e quanto o bastão desce (1 = até o alvo)
    BASTAO = {
        "obra": dict(alvo=0.3, dobra=0.45, guarda=[(0, 0), (.12, 1), (.76, 1), (1, 0)], ergue=[(0, 0), (.14, -62), (.26, -8, "in"), (.4, -84), (.5, 0, "in"), (.57, -9, "out"), (.64, -2), (1, 0)],
                     baixa=[(0, 0), (.14, 0), (.26, .7, "in"), (.4, 0), (.5, 1, "in"), (.57, .8, "out"), (.64, .95), (1, 0)]),
        "lenha": dict(alvo=0.42, dobra=0.4, guarda=[(0, 0), (.16, 1), (.76, 1), (1, 0)], ergue=[(0, 0), (.32, -78), (.38, -80), (.5, -4, "in"), (.6, 0), (1, 0)], baixa=[(0, 0), (.38, 0), (.5, 1, "in"), (.62, .9), (1, 0)]),
        "mina": dict(alvo=0.0, dobra=0.6, guarda=[(0, 0), (.16, 1), (.78, 1), (1, 0)], ergue=[(0, 0), (.31, -98), (.38, -102), (.5, 0, "in"), (.56, -12, "out"), (.64, -2), (1, 0)],
                     baixa=[(0, 0), (.38, 0), (.5, 1, "in"), (.56, .84, "out"), (.64, .96), (1, 0)]),
        "plantio": dict(alvo=0.0, dobra=0.5, guarda=[(0, 0), (.3, 1), (.7, 1), (1, 0)], ergue=[(0, 0), (.38, -34), (.5, 0, "in"), (.62, -14), (1, 0)], baixa=[(0, 0), (.38, .7), (.5, 1, "in"), (.62, .8), (1, 0)]),
        "pesca": dict(alvo=0.0, dobra=0.6, guarda=[(0, 0), (.14, 1), (.78, 1), (1, 0)], ergue=[(0, 0), (.14, -44), (.38, -58), (.5, 0, "in"), (.68, -50), (1, 0)], baixa=[(0, 0), (.14, .5), (.38, .55), (.5, 1, "in"), (.68, .1), (1, 0)]),
        "energia": dict(alvo=0.9, dobra=0.5, guarda=[(0, 0), (.2, 1), (.78, 1), (1, 0)], ergue=[(0, 0), (.44, 6), (.5, -46, "in"), (.74, -40), (1, 0)], baixa=[(0, 0), (1, 0)]),
    }

    def do_jeito_dele(self, nome, g):
        """O que só uma espécie faz."""
        if self.id == "castoroco" and nome == "obra":                       # depois das marteladas, o rabo de castor assenta a massa: paf!
            g["cauda"] = [(0, 0), (.52, 0), (.62, 26, "out"), (.72, -112, "in"), (.78, -86, "out"), (.85, -106), (1, 0)]
            for c, fim in (("dobra", [(.56, .84, "out"), (.7, -.2), (.86, -.12), (1, 0)]), ("agacha", [(.7, .2), (.86, .1), (1, 0)])): g[c] = [q for q in g[c] if q[0] <= .5] + fim
        if self.id == "wukoco" and nome in self.BASTAO: g["bastao"] = self.BASTAO[nome]
        if self.patas and "vira" in g: g["vira"] = [(q[0], q[1] * 0.55, *q[2:]) for q in g["vira"]]        # de quatro, gira menos
        return g

    def _desce_o_bastao(self, b, dobra, jeito, desce, frente):
        """Quantos graus o bastão gira na mão para a ponta chegar à altura do serviço."""
        soma = self._dobra(dobra, jeito, desce, frente); soma.update({(o, "rotation"): v for o, v in self.EMPUNHA.items()})
        alto = self.alt * b["alvo"]; melhor = (99.0, 0)
        for graus in range(0, 118, 3):
            soma["bastao", "rotation"] = (0, 0, -graus); de = self.mundo(soma)
            y = min((de(n) @ self.cantos[n])[1].min() for n in self._abaixo("bastao") if n in self.cantos)
            if abs(y - alto - 0.1) < melhor[0]: melhor = (abs(y - alto - 0.1), graus)
        return melhor[1]

    def _empunha(self, poe, b, graus, antes, k, u):
        """O braço direito vai à guarda pelo caminho mais curto, ergue o bastão e o desce."""
        guarda, ergue, baixa = (curva(b[c], u) for c in ("guarda", "ergue", "baixa"))
        for o, v in self.EMPUNHA.items():
            v = (v[0] + ergue, v[1], v[2]) if o == "asa_d" else v
            a = angulos(_parte(giro(-v[0], -v[1], v[2]), guarda)); a = (-a[0], -a[1], a[2])
            outro = (a[0] + 180, 180 - a[1], a[2] + 180); perto = antes.get(o, (0, 0, 0))
            volta = [tuple(x + 360 * round((p - x) / 360) for x, p in zip(c, perto)) for c in (a, outro)]
            antes[o] = min(volta, key=lambda c: sum(abs(x - p) for x, p in zip(c, perto))); poe(o, "rotation", k, antes[o])
        poe("bastao", "rotation", k, (0, 0, -graus * baixa * guarda))

    # -------------------------------------------------------------- o clipe
    def clipe(self, nome):
        g = self.do_jeito_dele(nome, self.gesto(nome)); r = self.r
        ticks = DEVAGAR.get(nome) or min(24, RITMO.get(self.id, 18) + (4 if nome in SEM_PRESSA else 0)); T = ticks / 20; n = round(T * FPS); dt = T / n
        us = [k / n for k in range(n + 1)]
        def faixa(chave, padrao=0.0): return [curva(g[chave], u) if chave in g else padrao for u in us]
        agachada = self.afunda if not self.voa else 0.10 * self.alt
        largo = 0.05 * self.alt                                             # quanto é um passo do corpo para a frente
        agacha, frente = [a * agachada for a in faixa("agacha")], [f * largo for f in faixa("frente")]
        bate = max(range(n + 1), key=lambda k: curva(g["dobra"], us[k]))      # o quadro em que ele está mais dobrado
        inteira, jeito, parte = self.alcance_do_bico(g["alvo"], agacha[bate], frente[bate])
        arma = g.get("bastao"); antes, giro_do_bastao = {}, 0
        if arma: inteira, jeito, parte = arma["dobra"], 0, 0.7               # quem tem bastão não precisa ir com o bico
        self.golpes[nome] = (inteira, jeito, parte)
        agacha = [a * parte if a > 0 else a for a in agacha]
        dobra = [d * (inteira if d > 0 else 0.55) for d in faixa("dobra")]
        if arma: giro_do_bastao = self._desce_o_bastao(arma, dobra[bate], jeito, agacha[bate], frente[bate])
        vira, rola, papo, asa = faixa("vira"), faixa("rola"), faixa("papo"), faixa("asa")
        bico, clado, crola = faixa("bico"), faixa("cabeca_lado"), faixa("cabeca_rola")
        cauda_x, cauda_y, crista = faixa("cauda"), faixa("cauda_lado"), faixa("crista")
        treme, quanto, forca = g.get("treme", (None, 0, [(0, 0), (1, 0)]))
        tremor = [quanto * curva(forca, u) * math.sin(2 * math.pi * 9 * u * T) for u in us]
        # quem vai atrás: molas puxadas pela dobra e pela virada do corpo
        leve = 1.25 - 0.45 * self.pesado
        corpo_x = [self.JEITOS[jeito][0][0] * d for d in dobra]; cabeca_x = [sum(self.JEITOS[jeito][0]) * d for d in dobra]
        solta_x, solta_y = mola(corpo_x, dt, 2.6 * leve), mola(vira, dt, 2.2 * leve)
        ponta_x, ponta_z = mola([0.4 * c for c in cabeca_x], dt, 3.6 * leve, 0.3), mola([a + b for a, b in zip(rola, vira)], dt, 3.2 * leve, 0.3)
        linhas = {}
        def poe(osso, canal, k, v): linhas.setdefault((osso, canal), {})[k] = tuple(float(x) for x in v)
        self.v0 = {}
        for k, u in enumerate(us):
            soma = {}
            def gira(osso, x=0.0, y=0.0, z=0.0):
                if osso in r.ossos:
                    a = soma.get((osso, "rotation"), (0, 0, 0)); soma[osso, "rotation"] = (a[0] + x, a[1] + y, a[2] + z)
            t = {None: 0}; t[treme] = tremor[k]
            desce = agacha[k]
            for (osso, canal), v in self._dobra(dobra[k], jeito).items():
                if canal == "rotation": gira(osso, *v)
            gira(self.corpo, 0, vira[k], rola[k] * self.rola + t.get("corpo", 0) * 0.5)
            gira(self.peito, 0, vira[k] * 0.35, -rola[k] * 0.3 + t.get("corpo", 0) * 0.5)
            gira(self.pescoco or self.cabeca, 0, -vira[k] * 0.3 + (clado[k] + t.get("cabeca_lado", 0)) * 0.35, 0)
            gira(self.cabeca, t.get("cabeca", 0), -vira[k] * 0.55 + (clado[k] + t.get("cabeca_lado", 0)) * 0.65, crola[k] - rola[k] * 0.4 - t.get("corpo", 0) * 0.6)
            sobe = self.raiz if self.voa else self.corpo                    # quem paira desce inteiro
            soma[sobe, "position"] = (0, -desce, -frente[k])
            if self.peito and abs(papo[k]) > 1e-3: soma[self.peito, "scale"] = (1 + .05 * papo[k], 1 + .04 * papo[k], 1 + .07 * papo[k])
            self._asas(gira, g, u, asa[k], ponta_x[k], t)
            self._machado(gira, g, u)
            for i, c in enumerate(self._cauda()):
                kk = 1.0 if i == 0 else min(0.5, 0.9 / (len(self._cauda()) - 1))       # cauda comprida: a volta se divide pelos gomos
                gira(c, kk * (-0.27 * corpo_x[k] + 0.9 * solta_x[k] + cauda_x[k]), kk * (1.1 * solta_y[k] + cauda_y[k]), 0)
            gira(r.papel.get("crista"), -0.5 * ponta_x[k] + crista[k], 0, -0.3 * ponta_z[k])
            gira(r.papel.get("barbela"), -0.9 * ponta_x[k] - 0.45 * cabeca_x[k], 0, -0.6 * ponta_z[k])
            for o, f in PENDURADOS.items():
                if o in r.ossos and f: gira(o, -f * 0.5 * ponta_x[k], 0, -f * 0.4 * ponta_z[k])
            gira(r.papel["bico_inf"], max(0, bico[k] + t.get("bico", 0)))
            for (osso, canal), v in soma.items(): poe(osso, canal, k, v)
            if arma: self._empunha(poe, arma, giro_do_bastao, antes, k, u)
            self._pes(poe, soma, g, k, u)
        self._acima_do_chao(linhas, n, arma)
        a = Animacao(nome if nome in DEVAGAR else "trabalho_" + nome, _n(T), laco=False)
        firmes = {o for c in self.pernas.values() for o in c} | set(self.patas.values())
        for osso in r.ossos:
            canais = {}
            rep = r.repouso(osso)
            for canal in ("position", "scale"):
                l = linhas.get((osso, canal))
                if l and any(max(abs(v[i] - PADRAO[canal][i]) for i in range(3)) > TOL[canal] / 2 for v in l.values()):
                    canais[canal] = _chaves([(T * k / n, l.get(k, PADRAO[canal])) for k in range(n + 1)], (TOL_PE if osso in firmes else TOL)[canal])
            l = linhas.get((osso, "rotation"), {})
            mexe = any(max(abs(x) for x in v) > TOL["rotation"] / 2 for v in l.values())
            if mexe or canais and max(abs(x) for x in rep) > 1e-6:          # o GeckoLib tira o repouso do que é aditivo: ele vai somado
                canais = {"rotation": _chaves([(T * k / n, tuple(l.get(k, (0, 0, 0))[i] + rep[i] for i in range(3))) for k in range(n + 1)], (TOL_PE if osso in firmes else TOL)["rotation"]), **canais}
            if canais: a.ossos[osso] = canais
        return a, [(T * x, T * y) for x, y in g.get("olhos", [])]

    # -------------------------------------------------------------- partes
    def _asas(self, gira, g, u, abre, ponta, t):
        """As duas asas abrem (negativo) e fecham; 'abraca' as traz para a frente. As pontas chegam depois."""
        if self.patas: return                                               # Salambrasa: as 'asas' são patas e ficam no chão
        abraca = curva(g["abraca"], u) if "abraca" in g else 0
        forca = 0.5 if self.voa else 1                                      # as asas da Libelocó já ficam para cima
        for l, a in self.asas.items():
            if "bastao" in g and l < 0: continue                            # este braço está com o bastão
            gira(a, 4 * abraca, l * 38 * abraca, l * forca * (abre + t.get("corpo", 0) * 1.6))
            for f in self._abaixo(a)[1:]:
                if self.r.ossos[f]["pai"] == a and "_brilho" not in f and f != "bastao": gira(f, 0, l * 16 * abraca, l * forca * 0.25 * (abre + 0.6 * ponta))

    def _machado(self, gira, g, u):
        """A asa direita vira machado: 1 = erguida para o lado, -1 = descida na frente."""
        if "machado" not in g or "bastao" in g: return
        m = curva(g["machado"], u); alto, baixo = max(0, m), max(0, -m)
        if self.patas: gira(self.patas[-1], -70 * alto - 38 * baixo, 0, 0); return
        a = self.asas.get(-1)
        if a: gira(a, -34 * alto - 30 * baixo, -20 * alto - 46 * baixo, 78 * alto + 26 * baixo)

    def _pes(self, poe, soma, g, k, u):
        """As pernas saem da raiz e não do corpo: o quadril vai com o corpo e o pé fica cravado onde está (ou faz o que o gesto manda)."""
        r = self.r; antes, agora = self.mundo({})(self.corpo), self.mundo(soma)(self.corpo)
        leva = agora @ np.linalg.inv(antes)
        for l, cadeia in self.pernas.items():
            self.q_base = {o: self.base(o, "rotation") for o in cadeia}; self.p_base = {o: self.base(o, "position") for o in cadeia}
            coxa, pe = cadeia[0], cadeia[-1]
            h = np.array([*r.ossos[coxa]["pivo"], 1.0]); h[:3] += (-self.p_base[coxa][0], self.p_base[coxa][1], self.p_base[coxa][2])
            d = (leva @ h)[:3] - np.array(r.ossos[coxa]["pivo"], float); quadril = (-d[0], d[1], d[2])
            m = np.eye(4)
            for o in cadeia: m = m @ self.de_baixo(o, 0)
            pisa = m @ np.array([*r.ossos[pe]["pivo"], 1.0]); alto = 0.0
            if "pe" in g and l < 0:                                         # o pé direito raspa a terra
                alto = curva(g["pe"]["y"], u); pisa[1] += alto * self.levanta * 0.9; pisa[2] += curva(g["pe"]["z"], u) * 0.62 * self.L
            plano = m[:3, :3] @ giro(-18 * alto, 0, 0)
            saiu = np.array(quadril) - np.array(self.p_base[coxa])
            dobrada = min(1.0, float(np.linalg.norm(saiu)) / (0.3 * self.afunda))   # em pé, a perna fica exatamente como estava
            chute = (-(6 * dobrada + 10 * alto) * self.joelho, 0, (10 * dobrada + 22 * alto) * self.joelho, 0)
            if k == 0: self.v0[coxa] = np.zeros(4)
            v, vpe = self.perna(cadeia, pisa[:3], plano, quadril, chute, l)
            b = self.base(coxa, "position"); poe(coxa, "position", k, (quadril[0] - b[0], quadril[1] + v[3] - b[1], quadril[2] - b[2]))
            poe(coxa, "rotation", k, (v[0], 0, v[1]))
            if len(cadeia) > 2: poe(cadeia[1], "rotation", k, (v[2], 0, 0))
            b = self.base(pe, "rotation"); poe(pe, "rotation", k, tuple(vpe[i] - b[i] for i in range(3)))
        for l, a in self.patas.items():                                     # as patas da frente acompanham o peito, no chão
            d = (leva @ np.array([*r.ossos[a]["pivo"], 1.0]))[:3] - np.array(r.ossos[a]["pivo"], float)
            erguida = max(0.0, abs(curva(g["machado"], u)) if "machado" in g and l < 0 else 0)
            poe(a, "position", k, (-d[0] * 0.5, max(d[1], 0) * 0.5 + erguida * 0.05 * self.alt, d[2] * 0.6))

    def _acima_do_chao(self, linhas, n, arma=None):
        """Ponta de asa e cauda comprida que encostariam no chão sobem o quanto falta, sem tranco."""
        o = self.r.ossos
        for osso, eixo, sinal in [(a, 2, -l) for l, a in self.asas.items() if not (arma and l < 0)] + [(c, 0, 1) for c in self._cauda()[:1]]:
            baixo = [x for x in self._abaixo(osso) if x in self.cantos and not self._sumido(x)]
            if not baixo: continue
            em_pe = self.mundo({}); piso = min(0.1, min((em_pe(x) @ self.cantos[x])[1].min() for x in baixo) - 0.05)
            falta = []
            for k in range(n + 1):
                soma = {c: v[k] for c, v in linhas.items() if k in v}; melhor = (-99.0, 0)
                v0 = soma.get((osso, "rotation"), (0, 0, 0))
                for graus in range(0, 76, 3):
                    v = list(v0); v[eixo] += sinal * graus
                    de = self.mundo({**soma, (osso, "rotation"): tuple(v)}); y = min((de(x) @ self.cantos[x])[1].min() for x in baixo)
                    if y > melhor[0]: melhor = (y, graus)
                    if y >= piso: break
                falta.append(melhor[1])
            if not any(falta): continue
            largo = [max(falta[max(0, k - 3):k + 4]) for k in range(n + 1)]
            macio = [sum(largo[min(n, max(0, k + d))] for d in range(-3, 4)) / 7 * min(1, k / 3, (n - k) / 3) for k in range(n + 1)]
            l = linhas.setdefault((osso, "rotation"), {k: (0, 0, 0) for k in range(n + 1)})
            for k in range(n + 1):
                v = list(l.get(k, (0, 0, 0))); v[eixo] += sinal * macio[k]; l[k] = tuple(v)

def trabalhar(id_, rig, anims, altura_caixa, nomes=NOMES):
    """[(clipe, [(quando os olhos fecham, quando abrem)])] dos dez gestos da espécie."""
    t = Trabalho(id_, rig, anims, altura_caixa)
    return [t.clipe(n) for n in nomes]
