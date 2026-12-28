"""O arrasta-pé: os clipes 'dancar' e 'dancar_par' de uma espécie, em laço, para dois galetos frente a frente.

São 12 batidas de meio segundo (6 s = 120 ticks), iguais nas 24 espécies: assim qualquer par cai no mesmo compasso.
  0 a 3    dois passos para lá (abre, junta, abre, junta)
  4 a 7    dois passos para cá
  8 e 9    uma voltinha inteira, girando na ponta de um pé
  10 e 11  uma batida de asa
'dancar_par' é o espelho, para o par acompanhar (a esquerda de um é a direita do outro), e troca as duas últimas partes: enquanto
um roda, o outro bate asa. Também é por isso que as caudas não se cruzam: nunca estão os dois de costas ao mesmo tempo.

Como é feito: a pose de baixo é o 'idle' aprovado, inteiro (brilhos, peças escondidas e balanço das penas continuam como são). Por
cima dele o osso raiz anda de lado e roda; o corpo desce na pisada, joga o quadril para o pé de apoio e puxa cabeça, asas e cauda
com atraso. As pernas são resolvidas pela conta inversa: o tornozelo fica cravado onde o pé pisou (não desliza nem afunda) e só sai
do lugar quando o passo levanta. O tamanho de tudo sai da altura e da perna de cada um: pesado afunda mais e pula menos.
"""
import math
import numpy as np
import bedrock
from estilo import Animacao, _n

BATIDA, BATIDAS = 0.5, 12
DURACAO = BATIDA * BATIDAS
QUADROS = 120                                      # um por tick do jogo
# erro aceito ao tirar chaves: justo nas pernas e na raiz (o pé não pode deslizar), folgado no que só balança
TOL_PE = {"rotation": 0.2, "position": 0.02, "scale": 0.004}
TOL = {"rotation": 0.8, "position": 0.06, "scale": 0.01}
PADRAO = {"rotation": (0.0, 0.0, 0.0), "position": (0.0, 0.0, 0.0), "scale": (1.0, 1.0, 1.0)}
# batidas em que um pé chega ao chão: a pisada marcada
PISADAS = [0.62, 1.62, 2.62, 3.62, 4.62, 5.62, 6.62, 7.62]
# o quadril: +1 = peso no pé que abre o primeiro passo ('guia'), -1 = no outro; os dois últimos pares são da voltinha e da asa
QUADRIL = [(0.35, -1), (1.35, 1), (2.35, -1), (3.45, 1), (4.35, 1), (5.35, -1), (6.35, 1), (7.4, -0.8)]

# ------------------------------------------------------------------ curvas
def suave(u):
    u = min(1.0, max(0.0, u)); return u * u * (3 - 2 * u)

def curva(pontos, b):
    """Catmull-Rom fechada nas 12 batidas, com os pontos onde eles estiverem."""
    ps = sorted(pontos); n = len(ps)
    k = max((i for i in range(n) if ps[i][0] <= b % BATIDAS), default=n - 1)
    def p(i): return ps[i % n][0] + BATIDAS * (i // n), ps[i % n][1]
    x = b % BATIDAS + (BATIDAS if (b % BATIDAS) < ps[0][0] else 0)
    (t0, a), (t1, v1), (t2, v2), (t3, d) = p(k - 1), p(k), p(k + 1), p(k + 2)
    f = (x - t1) / (t2 - t1); h = t2 - t1
    m1, m2 = (v2 - a) / (t2 - t0) * h, (d - v1) / (t3 - t1) * h
    return (2 * f**3 - 3 * f * f + 1) * v1 + (f**3 - 2 * f * f + f) * m1 + (3 * f * f - 2 * f**3) * v2 + (f**3 - f * f) * m2

def trecho(pontos, u):
    """Curva suave que passa pelos pontos (u, valor), parada nas pontas."""
    if u <= pontos[0][0]: return pontos[0][1]
    for (a, va), (b, vb) in zip(pontos, pontos[1:]):
        if u <= b: return va + (vb - va) * suave((u - a) / (b - a))
    return pontos[-1][1]

def baque(b, momentos, sobe=0.16, desce=0.42):
    """A cada momento, um tranco que chega rápido e se desfaz devagar (0 a 1)."""
    v = 0.0
    for m in momentos:
        u = (b - m + sobe) % BATIDAS
        if u < sobe: v = max(v, suave(u / sobe))
        elif u < sobe + desce * 3: v = max(v, math.exp(-((u - sobe) / desce) ** 1.4))
    return v

# ------------------------------------------------------------------ contas de osso (espaço do Blockbench: x e y do giro e x da posição trocam de sinal)
def giro(rx, ry, rz):
    x, y, z = math.radians(rx), math.radians(ry), math.radians(rz)
    a, b, c, d, e, f = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return np.array([[e * c, e * d * b - f * a, e * d * a + f * b], [f * c, f * d * b + e * a, f * d * a - e * b], [-d, c * b, c * a]])

def angulos(m):
    """O contrário de giro(): (rx, ry, rz) em graus. Serve para giros pequenos, como o do pé."""
    return (math.degrees(math.atan2(m[2, 1], m[2, 2])), math.degrees(math.asin(max(-1, min(1, -m[2, 0])))), math.degrees(math.atan2(m[1, 0], m[0, 0])))

def matriz(osso, rot, pos, esc=(1, 1, 1)):
    r = giro(osso["rot"][0] - rot[0], osso["rot"][1] - rot[1], osso["rot"][2] + rot[2]) @ np.diag(esc)
    piv = np.array(osso["pivo"], float); m = np.eye(4)
    m[:3, :3] = r; m[:3, 3] = piv + np.array((-pos[0], pos[1], pos[2])) - r @ piv
    return m

def _cantos(osso):
    """Os cantos dos cubos do osso, na pose de montagem: 4 x n."""
    p = []
    for c in osso["cubos"]:
        r, piv = giro(*c["rot"]), np.array(c["pivo"], float)
        p += [r @ (np.array([x, y, z]) - piv) + piv for x in (c["de"][0], c["ate"][0]) for y in (c["de"][1], c["ate"][1]) for z in (c["de"][2], c["ate"][2])]
    return np.vstack([np.array(p).T, np.ones(len(p))])

class Danca:
    def __init__(self, rig, anims, altura_caixa):
        self.r, self.idle = rig, anims["idle"]
        self.raiz = next(n for n, o in rig.ossos.items() if o["pai"] is None)
        self.alt = rig.altura
        self.pesado = min(1.0, max(0.0, (altura_caixa - 1.2) / 1.8))        # 1,2 bloco dança leve; 3 blocos, no chão
        self.escala = altura_caixa / rig.altura                             # unidades do modelo -> blocos no jogo
        self.asas = rig.asas or {rig.lado(n): n for n in rig.ossos if n in ("ombro_d", "ombro_e")}
        self.patas = {}
        if rig.papel.get("corpo") and self.asas and all(rig.ossos[n]["pai"] == self.raiz for n in self.asas.values()):
            self.patas, self.asas = self.asas, {}                           # Salambrasa: as 'asas' são as patas da frente
        self.nuvem = "nuvem" if "nuvem" in rig.ossos else None
        self.pernas = {l: self._cadeia(p) for l, p in rig.pes.items()}
        L = self.alt * 0.35
        if self.pernas:
            coxa, *_, pe = next(iter(self.pernas.values()))
            L = rig.ossos[coxa]["pivo"][1] - rig.ossos[pe]["pivo"][1]
        self.L = L
        self.passo = min(0.75 * L, 0.16 * self.alt) if self.pernas else 0.16 * self.alt
        if L < 0.2 * self.alt: self.passo = max(self.passo, 0.085 * self.alt)   # perna curta debaixo de corpo grande
        if L < 0.13 * self.alt: self.passo = 0.092 * self.alt                    # as primeiras formas: quase só corpo
        if self.nuvem: self.passo = 4.0                                          # os dois passos cabem em cima da nuvem
        self.afunda = min(0.055 * self.alt, 0.28 * L) * (0.85 + 0.5 * self.pesado)
        self.cantos = {n: _cantos(o) for n, o in rig.ossos.items() if o["cubos"]}
        folga = min(self.cantos[n][1].min() for n in self._barriga()) if self.pernas else 9
        self.afunda = min(self.afunda, max(0.5, 0.45 * folga))              # barriga rente ao chão não tem para onde descer
        self.folga = folga
        meia = max(np.abs(self.cantos[n][0]).max() for n in self._barriga())
        self.rola = min(1.0, math.degrees(math.asin(min(1, 0.45 * folga / meia))) / 9) if self.pernas else 1.0
        self.levanta = max(0.34 * L, 0.045 * self.alt) * (1.1 - 0.35 * self.pesado)
        self.joelho = lado_do_joelho(rig, anims["walk"])

    def _cadeia(self, pe):
        """Coxa, canela e pé: sobe do pé até o osso que também leva o corpo (a raiz, ou o 'galeto' logo abaixo dela nas entregas de 27/12)."""
        acima, o = {self.raiz}, self.r.papel.get("corpo")
        while o: o = self.r.ossos[o]["pai"]; acima.add(o)
        c = [pe]
        while self.r.ossos[c[-1]]["pai"] not in acima: c.append(self.r.ossos[c[-1]]["pai"])
        return c[::-1]

    # -------------------------------------------------------------- a coreografia, em batidas
    def coreografia(self, par):
        volta, asa = (10, 8) if par else (8, 10)
        s = -1 if par else 1                                                # o par começa para o outro lado
        fins = [volta + 1.86, asa + 0.98]                                   # a volta acaba numa pisada; a asa desce num tranco
        pisadas = PISADAS + fins
        quadril = QUADRIL + [(volta + 0.4, -0.7), (volta + 1.3, -0.7), (asa + 0.5, 0), (asa + 1.4, 0)]
        S = self.passo
        def lado(b):
            """Quanto o corpo já andou de lado, sem o sinal."""
            return S * (suave((b - 0.1) / 1.0) + suave((b - 2.1) / 1.0) - suave((b - 4.1) / 1.0) - suave((b - 6.1) / 1.0))
        def pe(b, guia):
            """(quanto o pé já andou, quanto está fora do chão 0 a 1): o guia abre nas batidas 0 e 2 e junta nas 5 e 7."""
            anda, alto = 0.0, 0.0
            for ini, rumo in (((0, 1), (2, 1), (5, -1), (7, -1)) if guia else ((1, 1), (3, 1), (4, -1), (6, -1))):
                u = (b - ini - 0.08) / 0.56
                anda += rumo * S * suave(u)
                if 0 < u < 1: alto = max(alto, math.sin(math.pi * u) ** 0.8)
            u = (b - volta - 0.12) / 1.7                                    # na voltinha, o guia sai do chão
            if guia and 0 < u < 1: alto = max(alto, 0.9 * trecho([(0, 0), (0.2, 1), (0.75, 0.85), (1, 0)], u))
            return anda, alto
        return dict(volta=volta, asa=asa, s=s, pisadas=pisadas, quadril=lambda b: curva(quadril, b), lado=lado, pe=pe,
                    baque=lambda b, atraso=0.0: baque(b - atraso, pisadas))

    # -------------------------------------------------------------- pose de baixo
    def base(self, osso, canal, q):
        c = self.idle.ossos.get(osso, {}).get(canal)
        if c is None: return PADRAO[canal]
        t = 0.0 if osso == self.r.palpebra_unica else self.idle.duracao * q / QUADROS     # quem pisca é o controlador de piscar
        t = min(t, self.idle.duracao)
        return tuple(c.valor(t, {"anim_time": t, "life_time": t}))

    def de_baixo(self, osso, q):
        return matriz(self.r.ossos[osso], *(self.base(osso, c, q) for c in ("rotation", "position", "scale")))

    # -------------------------------------------------------------- as pernas
    def perna(self, cadeia, alvo, plano, quadril, chute, lado):
        """Acha os giros da coxa e da canela que levam o tornozelo ao alvo; o pé fica como 'plano' manda."""
        coxa, *meio, pe = cadeia; ossos = self.r.ossos
        def monta(v):
            ms = [matriz(ossos[coxa], (self.q_base[coxa][0] + v[0], self.q_base[coxa][1], self.q_base[coxa][2] + v[1]),
                         (quadril[0], quadril[1] + v[3], quadril[2]))]
            if meio: ms.append(matriz(ossos[meio[0]], (self.q_base[meio[0]][0] + v[2],) + tuple(self.q_base[meio[0]][1:]), self.p_base[meio[0]]))
            m = ms[0] @ ms[1] if meio else ms[0]
            return m
        piv = np.array([*ossos[pe]["pivo"], 1.0]) + np.array([-self.p_base[pe][0], self.p_base[pe][1], self.p_base[pe][2], 0])
        peso = np.array([0.012, 0.012, 0.012, 0.2])
        def erro(v): return np.concatenate([(monta(v) @ piv)[:3] - alvo, (v - np.array([chute[0], 0, chute[2], 0])) * peso])
        v = np.array(chute, float) if self.v0.get(coxa) is None else self.v0[coxa]
        for _ in range(12):
            e = erro(v); J = np.empty((7, 4))
            for k in range(4):
                d = np.zeros(4); d[k] = 0.05; J[:, k] = (erro(v + d) - e) / 0.05
            passo = np.linalg.lstsq(np.vstack([J, np.eye(4) * 0.02]), np.concatenate([-e, np.zeros(4)]), rcond=None)[0]
            v = v + np.clip(passo, -12, 12)
            if np.abs(passo).max() < 0.02: break
        self.v0[coxa] = v
        m = monta(v)
        R = np.array(ossos[pe]["rot"], float)
        x, y, z = angulos(m[:3, :3].T @ plano)
        return v, (R[0] - x, R[1] - y, z - R[2])

    # -------------------------------------------------------------- o clipe
    def clipe(self, par):
        co = self.coreografia(par); s, r = co["s"], self.r
        guia = s                                                            # lado do pé que abre: +1 = esquerda real
        linhas = {}
        def poe(osso, canal, q, v): linhas.setdefault((osso, canal), {})[q] = v
        def soma(osso, q, x=0.0, y=0.0, z=0.0):
            if osso in r.ossos: extra.setdefault(osso, [0.0, 0.0, 0.0]); extra[osso][0] += x; extra[osso][1] += y; extra[osso][2] += z
        corpo, peito, pescoco, cabeca = (r.papel.get(k) for k in ("corpo", "peito", "pescoco", "cabeca"))
        ordem = list(r.ossos)
        dentro_asa = {l: [f for f in self._abaixo(a) if f != a and "_brilho" not in f and f != "bastao"] for l, a in self.asas.items()}
        self.v0 = {}
        # 2 voltas: na primeira a conta das pernas se acomoda; a segunda é a que vale, e fecha o laço
        for q in list(range(QUADROS)) + list(range(QUADROS + 1)):
            b = q * BATIDAS / QUADROS
            if q == 0: linhas = {}
            extra = {}
            w, w2, w3 = co["quadril"](b), co["quadril"](b - 0.22), co["quadril"](b - 0.45)       # quadril, tronco, ponta
            k, k2, k3 = co["baque"](b), co["baque"](b, 0.12), co["baque"](b, 0.28)
            uv, ua = (b - co["volta"]) / 2, (b - co["asa"]) / 2
            roda = trecho([(0.05, 0), (0.94, 1)], uv) if 0 <= uv <= 1 else (1 if uv > 1 else 0)
            girando = math.sin(math.pi * min(1, max(0, uv))) ** 0.7
            bate = ua if 0 <= ua <= 1 else 0
            G = guia * s                                                    # w fala do guia; o guia fica do lado do sinal
            # ---- a raiz: anda, joga o quadril e roda na ponta do pé de apoio
            x = s * co["lado"](b) + s * 0.2 * self.passo * w
            y = 0.0
            if not self.pernas:                                             # quem flutua sobe e desce no compasso
                y = 0.04 * self.alt + 0.035 * self.alt * math.cos(2 * math.pi * (b - 0.1)) - 0.04 * self.alt * k + 0.08 * self.alt * girando
            y += 0.10 * self.levanta * (1 - self.pesado) * trecho([(0, 0), (0.3, 1), (0.48, 0)], bate) * (0 if self.pernas else 4)
            gira = -s * 360 * roda
            pos = np.array([x, y, 0.0])
            if self.pernas and 0 < uv < 1:                                  # o pé de apoio não sai do lugar
                pe = self.pernas[-guia][-1]
                a = (self.de_baixo_total(pe, q) @ np.array([*r.ossos[pe]["pivo"], 1.0]))[:3]
                d = a - giro(0, -gira, 0) @ (a + np.array([x, 0, 0]))
                pos = np.array([-d[0], y, d[2]])
            ry, rp = self.base(self.raiz, "rotation", q), self.base(self.raiz, "position", q)
            poe(self.raiz, "rotation", q, (ry[0], ry[1] + gira, ry[2])); poe(self.raiz, "position", q, tuple(rp[i] + pos[i] for i in range(3)))
            # ---- o tronco
            crista_asa = trecho([(0, 0), (0.12, -0.5), (0.34, 1), (0.52, -0.6), (0.8, 0.15), (1, 0)], bate)     # agacha, estica, afunda
            desce = -self.afunda * (0.25 + 0.75 * k) - self.afunda * 0.2 * girando + self.afunda * 0.8 * min(0, crista_asa)
            desce += self.afunda * 0.35 * max(0, crista_asa)
            for l in self.pernas:                                           # de pernas abertas o quadril baixa: a perna não estica
                longe = s * co["pe"](b, l == guia)[0] - x
                desce -= 0.9 * (self.L - math.sqrt(max(0.0, self.L ** 2 - longe ** 2))) * (0 if 0 < uv < 1 else 1) / len(self.pernas) * 1.4
            desce = max(desce, -0.75 * self.folga)
            rolo = self.rola * (-s * w * (7.5 + 1.5 * self.pesado) - s * 6 * girando)
            soma(corpo, q, self.rola * (4 * k - 6 * max(0, crista_asa) - 4 * min(0, crista_asa)), s * w2 * 9, rolo)
            soma(peito, q, 2 * k2 - 4 * max(0, crista_asa), -s * w2 * 5, -rolo * 0.4)
            cabec = 10 * k2 - 4 - 10 * max(0, crista_asa)
            soma(pescoco, q, cabec * 0.5, -s * w2 * 2, -rolo * 0.35)
            soma(cabeca, q, cabec * (0.5 if pescoco else 1), -s * w2 * 3 - s * 14 * girando, -rolo * 0.5 + s * w3 * 8)
            poe_corpo = self.base(corpo, "position", q)
            poe(corpo, "position", q, (poe_corpo[0], poe_corpo[1] + desce, poe_corpo[2]))
            # ---- asas: meio abertas no passo, abertas na voltinha e uma batida inteira no fim
            forca = 1 if self.pernas else 0.45                              # as asas da Libelocó já ficam para cima
            for l, a in self.asas.items():
                def abre(bb, l=l):
                    uv, ua = (bb - co["volta"]) / 2, (bb - co["asa"]) / 2
                    gir = math.sin(math.pi * min(1, max(0, uv))) ** 0.7
                    bat = trecho([(0, 0), (0.12, 6), (0.34, -72), (0.52, 10), (0.68, -20), (0.84, 3), (1, 0)], ua) if 0 <= ua <= 1 else 0
                    solta = 1 - min(1, max(0, ua * 8)) * min(1, max(0, (1 - ua) * 8)) if 0 <= ua <= 1 else 1
                    return forca * ((-8 - 12 * co["baque"](bb, 0.05) - 9 * l * s * co["quadril"](bb - 0.15)) * solta - 30 * gir + bat)
                z = abre(b)
                soma(a, q, 3 * k, 0, l * z)
                for f in dentro_asa[l]:
                    soma(f, q, 0, 0, l * max(-14, min(14, 0.35 * (abre(b - 0.16) - z))) / max(1, len(dentro_asa[l]) ** 0.5))
            # ---- cauda: vai atrás do quadril; na voltinha fica para trás
            for i, c in enumerate(self._cauda()):
                kk = 1.0 if i == 0 else 0.55
                soma(c, q, kk * (6 * co["baque"](b, 0.12 + 0.12 * i) - 1) + kk * 7 * max(0, crista_asa),
                     s * kk * (20 if not i else 11) * co["quadril"](b - 0.3 - 0.18 * i) + s * kk * 10 * girando, 0)
            # ---- o que só balança
            soma(r.papel.get("crista"), q, 5 * k3 - 2, 0, s * w3 * 3)
            soma(r.papel.get("barbela"), q, -7 * k3 + 2, 0, s * w3 * 7)
            soma(r.papel.get("bico_inf"), q, 16 * trecho([(0, 0), (0.25, 0), (0.36, 1), (0.6, 0.6), (0.75, 0)], bate))
            for n in ordem:
                if n in PENDURADOS:
                    f = PENDURADOS[n]; soma(n, q, f * (6 * k3 - 2), 0, s * f * 5 * w3 - s * f * 6 * girando)
                if n in LAMPIOES:                                           # pêndulo: pende reto, por mais que a asa suba
                    l = r.lado(n); asa = extra.get(r.ossos[n]["pai"], [0, 0, 0])[2] if r.ossos[n]["pai"] in self.asas.values() else 0
                    soma(n, q, 10 * math.sin(2 * math.pi * (b - 0.35)) * (0.4 + 0.6 * co["baque"](b, 0.4)), 0,
                         -asa * 0.9 + s * 24 * co["quadril"](b - 0.5) - s * 16 * girando + l * 14 * trecho([(0.4, 0), (0.6, -1), (0.8, 0.5), (1, 0)], bate))
            for n, (dx, dy, dz) in extra.items():
                v = self.base(n, "rotation", q); poe(n, "rotation", q, (v[0] + dx, v[1] + dy, v[2] + dz))
            # ---- pernas: o quadril vai com o corpo, o pé fica onde pisou
            antes = self.de_baixo(corpo, q)
            agora = matriz(r.ossos[corpo], linhas[corpo, "rotation"][q], linhas[corpo, "position"][q], self.base(corpo, "scale", q))
            leva = agora @ np.linalg.inv(antes)
            for l, cadeia in self.pernas.items():
                self.q_base = {o: self.base(o, "rotation", q) for o in cadeia}; self.p_base = {o: self.base(o, "position", q) for o in cadeia}
                coxa, pe = cadeia[0], cadeia[-1]
                h = np.array([*r.ossos[coxa]["pivo"], 1.0]); h[:3] += (-self.p_base[coxa][0], self.p_base[coxa][1], self.p_base[coxa][2])
                d = (leva @ h)[:3] - np.array(r.ossos[coxa]["pivo"], float); quadril = (-d[0], d[1], d[2])
                m = np.eye(4)
                for o in cadeia: m = m @ self.de_baixo(o, q)
                pisa = m @ np.array([*r.ossos[pe]["pivo"], 1.0])
                anda, alto = co["pe"](b, l == guia)
                fora = -(s * anda - x) if not 0 < uv < 1 else 0.0           # na voltinha os pés rodam com a raiz
                if 0 < uv < 1: fora = s * 0.2 * self.passo * w
                pisa[0] += fora; pisa[1] += alto * self.levanta - y
                plano = m[:3, :3] @ giro(-16 * alto, 0, 0)
                chute = (-9 * self.joelho - 10 * alto * self.joelho, 0, 16 * self.joelho + 22 * alto * self.joelho, 0)
                v, vpe = self.perna(cadeia, pisa[:3], plano, quadril, chute, l)
                poe(coxa, "rotation", q, (self.q_base[coxa][0] + v[0], self.q_base[coxa][1], self.q_base[coxa][2] + v[1]))
                poe(coxa, "position", q, (quadril[0], quadril[1] + v[3], quadril[2]))
                if len(cadeia) > 2:
                    c = cadeia[1]; poe(c, "rotation", q, (self.q_base[c][0] + v[2],) + tuple(self.q_base[c][1:]))
                poe(pe, "rotation", q, vpe)
            # ---- patas da frente (Salambrasa): pisam junto com a perna do outro lado
            for l, a in self.patas.items():
                anda, alto = co["pe"](b, l != guia)
                fora = s * anda - x if not 0 < uv < 1 else -s * 0.2 * self.passo * w
                d = (leva @ np.array([*r.ossos[a]["pivo"], 1.0]))[2] - r.ossos[a]["pivo"][2]
                poe(a, "rotation", q, (10 * alto, 0, 0)); poe(a, "position", q, (fora, alto * self.levanta, d))
            # ---- a nuvem do Wukocó fica no lugar enquanto ele dança em cima
            if self.nuvem:
                R = giro(0, -gira, 0); piv = np.array(r.ossos[self.nuvem]["pivo"], float)
                v = self.base(self.nuvem, "rotation", q); p = self.base(self.nuvem, "position", q)
                quer = np.array([piv[0] - p[0], 0, piv[2] + p[2]])          # onde o meio dela tem de estar
                aqui = R.T @ (quer - np.array([-pos[0], 0, pos[2]])) - np.array([piv[0], 0, piv[2]])
                poe(self.nuvem, "position", q, (-aqui[0], p[1], aqui[2])); poe(self.nuvem, "rotation", q, (v[0], v[1] - gira, v[2]))
        self._tira_do_chao(linhas)
        # o que a dança não toca segue como no idle
        for osso, canais in self.idle.ossos.items():
            if osso not in r.ossos: continue
            for canal in canais:
                if (osso, canal) not in linhas: linhas[osso, canal] = {q: self.base(osso, canal, q) for q in range(QUADROS + 1)}
        return self._grava("dancar_par" if par else "dancar", linhas)

    def _barriga(self):
        return [n for n in (self.r.papel.get("corpo"), self.r.papel.get("peito")) if n in self.cantos]

    def _tira_do_chao(self, linhas):
        """Ponta de asa, cauda comprida e avental que encostariam no chão sobem o quanto falta, sem tranco."""
        o = self.r.ossos; cauda = self._cauda()[:1]
        grupos = [(a, 2, -l) for l, a in self.asas.items()] + [(c, 0, 1) for c in cauda] + [(n, 0, -1) for n in ("tabardo",) if n in o]
        def canal(n, c, q):
            l = linhas.get((n, c)); return l[q] if l else self.base(n, c, q)
        for osso, eixo, sinal in grupos:
            baixo = [n for n in self._abaixo(osso) if n in self.cantos and not self._sumido(n)]
            if not baixo: continue
            cima = [];  p = o[osso]["pai"]
            while p: cima.append(p); p = o[p]["pai"]
            falta = []
            for q in range(QUADROS):
                ate = np.eye(4)
                for n in reversed(cima): ate = ate @ matriz(o[n], canal(n, "rotation", q), canal(n, "position", q), canal(n, "scale", q))
                dentro = {}
                def rel(n):
                    if n == osso: return np.eye(4)
                    if n not in dentro: dentro[n] = rel(o[n]["pai"]) @ matriz(o[n], canal(n, "rotation", q), canal(n, "position", q), canal(n, "scale", q))
                    return dentro[n]
                pts = np.hstack([rel(n) @ self.cantos[n] for n in baixo]); melhor = (-99.0, 0)
                for graus in range(0, 41):
                    v = list(canal(osso, "rotation", q)); v[eixo] += sinal * graus
                    y = (ate @ matriz(o[osso], v, canal(osso, "position", q)) @ pts)[1].min()
                    if y > melhor[0]: melhor = (y, graus)
                    if y >= 0.15: break
                falta.append(melhor[1])
            if not any(falta): continue
            largo = [max(falta[(q + d) % QUADROS] for d in range(-3, 4)) for q in range(QUADROS)]
            macio = [sum(largo[(q + d) % QUADROS] for d in range(-3, 4)) / 7 for q in range(QUADROS)]
            l = linhas.setdefault((osso, "rotation"), {q: self.base(osso, "rotation", q) for q in range(QUADROS + 1)})
            for q in range(QUADROS + 1):
                v = list(l[q]); v[eixo] += sinal * macio[q % QUADROS]; l[q] = tuple(v)

    def alcance(self, clipe):
        """Até onde o corpo chega na direção do par, em blocos a partir do meio dele: [dançando de frente, na voltinha], e até onde
        chega para os lados. Com isto o jogo sabe a distância que os dois corpos pedem."""
        a = bedrock.Animacao("danca", clipe.json("x")[1]); volta = self.coreografia(clipe.nome == "dancar_par")["volta"]
        ossos = [n for n in self.cantos if not self._sumido(n) and "_brilho" not in n]
        frente = roda = lado = 0.0
        for q in range(0, QUADROS, 2):
            t, g = DURACAO * q / QUADROS, {None: np.eye(4)}
            def de(n):
                if n not in g:
                    c = a.ossos.get(n, {})
                    g[n] = de(self.r.ossos[n]["pai"]) @ matriz(self.r.ossos[n], *(c[k].valor(t, {"anim_time": t}) if k in c else PADRAO[k] for k in ("rotation", "position", "scale")))
                return g[n]
            p = np.hstack([de(n) @ self.cantos[n] for n in ossos])
            z = -p[2].min()
            if volta <= q * BATIDAS / QUADROS <= volta + 2: roda = max(roda, z)
            else: frente = max(frente, z)
            lado = max(lado, np.abs(p[0]).max())
        return [round(float(v * self.escala), 2) for v in (frente, roda, lado)]

    def _sumido(self, n):
        return max(abs(x) for x in self.base(n, "scale", 0)) < 0.05

    def de_baixo_total(self, osso, q):
        m = np.eye(4)
        while osso != self.raiz: m = self.de_baixo(osso, q) @ m; osso = self.r.ossos[osso]["pai"]
        return m

    def _abaixo(self, n):
        saida = [n]
        for f in self.r.filhos.get(n, []): saida += self._abaixo(f)
        return saida

    def _cauda(self):
        o = self.r.ossos
        for c in (["cauda"], ["cauda_01", "cauda_02", "cauda_03", "cauda_04", "cauda_05"], ["cauda_1", "cauda_2", "cauda_3", "cauda_4", "cauda_5"]):
            if c[0] in o: return c
        return []

    def _grava(self, nome, linhas):
        a = Animacao(nome, DURACAO)
        firmes = {self.raiz, self.nuvem, *(o for c in self.pernas.values() for o in c), *self.patas.values()}
        for osso in self.r.ossos:
            canais = {}
            for canal in ("rotation", "position", "scale"):
                l = linhas.get((osso, canal))
                if not l: continue
                pts = [(DURACAO * q / QUADROS, tuple(l[q])) for q in range(QUADROS + 1)]
                pts[-1] = (DURACAO, pts[0][1]) if osso != self.raiz and osso != self.nuvem or canal != "rotation" else pts[-1]
                if all(max(abs(v[k] - PADRAO[canal][k]) for k in range(3)) < TOL_PE[canal] / 2 for _, v in pts): continue
                canais[canal] = _chaves(pts, (TOL_PE if osso in firmes else TOL)[canal])
            if canais: a.ossos[osso] = canais
        return a

def _reduz(p, tol):
    if len(p) <= 2: return p
    ts = np.array([t for t, _ in p]); v = np.array([x for _, x in p])
    f = ((ts - ts[0]) / (ts[-1] - ts[0]))[:, None]
    e = np.abs(v - (v[0] + (v[-1] - v[0]) * f)).max(axis=1); i = int(e.argmax())
    return [p[0], p[-1]] if e[i] <= tol else _reduz(p[:i + 1], tol)[:-1] + _reduz(p[i:], tol)

def _chaves(pts, tol):
    p = _reduz(pts, tol)
    if len(p) == 2 and max(abs(p[0][1][k] - p[1][1][k]) for k in range(3)) < 1e-6: return [_n(x) for x in p[0][1]]
    return {f"{_n(t)}": [_n(round(x, 2)) for x in v] for t, v in p}

# peças que só balançam com o corpo (osso: quanto) e os lampiões, que pendem como pêndulos
PENDURADOS = {"tabardo": 1.2, "faixa": 0.8, "saiote_d": 0.8, "saiote_e": 0.8, "manto_costas": 0.5, "manto_d": 0.4, "manto_e": 0.4, "aba_d": 0.5, "aba_e": 0.5,
              "borla_d": 2, "borla_e": 2, "talisma_d": 2.5, "talisma_e": 2.5, "fita_d": 1, "fita_e": 1, "barbelas": 1, "juba": 0.4, "crina": 0.4, "cipo": 0.6, "flor": 2,
              "topete": 0.5, "leque": 0.4, "leque_d": 0.5, "leque_e": 0.5, "pluma_0": 0.5, "pluma_1": 0.5, "pluma_2": 0.5, "onda_d": 0.5, "onda_central": 0.5,
              "onda_e": 0.5, "lenco": 0.8, "penas_nuca": 0.6, "lanterna_brilho": 0.0}
LAMPIOES = {"lampiaod_brilho", "lampiaoe_brilho", "lampiao"}

def lado_do_joelho(rig, walk):
    """+1 se a canela dobra como a de gente no andar aprovado (giro X positivo no arquivo), -1 se dobra como a de garça."""
    for pe in rig.pes.values():
        canela = rig.ossos[pe]["pai"]
        if canela in walk.ossos and "rotation" in walk.ossos[canela]:
            vs = [walk.ossos[canela]["rotation"].valor(walk.duracao * i / 24, {"anim_time": walk.duracao * i / 24})[0] for i in range(24)]
            return 1 if abs(max(vs)) >= abs(min(vs)) else -1
    return 1

def dancar(rig, anims, altura_caixa):
    """Os dois clipes e quanto espaço ele ocupa dançando (ver alcance)."""
    d = Danca(rig, anims, altura_caixa)
    clipes = [d.clipe(False), d.clipe(True)]
    return clipes, [max(x) for x in zip(*(d.alcance(c) for c in clipes))]
