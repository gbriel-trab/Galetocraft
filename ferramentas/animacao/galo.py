"""Conjunto completo de animações de um galo do Galetocraft, no estilo Cobblemon, a partir do rig e de um perfil.

Nomes iguais aos do Cobblemon (animation.<id>.<nome>):
  ground_idle, ground_walk, ground_run, battle_idle, sleep            -> laços de pose (controlador 'movimento')
  blink                                                             -> controlador 'piscar' (ossos palpebra_*)
  cry, physical, special, status, recoil, faint                     -> golpes e reações (controlador 'acao', ADITIVO)
  levantar                                                          -> levanta do 'faint' e sacode as penas (ADITIVO)
  quirk_ciscar, quirk_sacudir, quirk_olhar                           -> manias do parado (controlador 'acao')
  air_idle, air_fly, air_glide                                      -> voo (só para quem voa; prontos para a IA de voo)

Princípios (ver o estudo):
1. Laços com senoides Molang de frequência inteira (o laço fecha sozinho) e FASES em cascata: cada parte segue a
   anterior com atraso (corpo -> peito -> pescoço -> cabeça -> crista; base da cauda -> ponta).
2. Ações com keyframes catmullrom: antecipação -> golpe rápido -> sobra (overshoot) -> volta amortecida.
3. Peso: corpo desce no contato do pé; a cabeça compensa (estabiliza); apêndices chegam depois (follow-through).
4. As ações são ADITIVAS (somadas à pose atual): o galo continua respirando/andando por baixo, como a mistura por
   intensidade do Cobblemon. Ossos com rotação de repouso recebem a compensação do GeckoLib 5.4.5 (comp()).
"""
import math
from dataclasses import dataclass, field
import numpy as np
import bedrock
import estilo
from estilo import Animacao, onda, soma, neg, mul, espelhar

# Ações tocadas no controlador ADITIVO 'acao' (somam por cima do que o 'movimento' estiver fazendo)
ADITIVAS = {"cry", "physical", "special", "status", "recoil", "faint", "levantar", "quirk_ciscar", "quirk_sacudir", "quirk_olhar", "nota", "desafina"}

# A pose em que o 'faint' termina e de onde o 'levantar' parte: os dois usam estes números, para não haver salto.
CAIDO = {"corpo": (10, 0, 84), "dobra": -32, "pescoco": (34, 0, -12), "cabeca": (20, 0, -22), "bico": 14, "asas": (0, 0, -28), "cauda": (16, 0, 12)}

# Como cada um se levanta (Perfil.levanta): (tempo, inclinação, tombo, apoio, salto, preso, dobra, vivo).
#   inclinação e tombo do corpo em graus; apoio 1 = deitado no chão .. 0 = em pé; salto em alturas de quadril (negativo =
#   agachado, com os pés plantados); preso 1 = a perna vai junto com o corpo .. 0 = de pé no chão; dobra da coxa em graus;
#   vivo 0 = cabeça mole, como no desmaio .. 1 = segura a cabeça (ela se endireita antes do corpo).
LEVANTA = {
    # leve: encolhe, dá um impulso com as asas, cai em pé e cambaleia
    "impulso": [(0, 10, 84, 1, 0, 1, -32, 0), (0.42, 10, 84, 1, 0, 1, -32, 0), (0.62, 15, 90, 1, 0, 1, -44, 0.75), (0.78, 6, 54, 0.8, 0.12, 1, -54, 1),
                (0.92, -5, 14, 0.12, 0.26, 0.75, -34, 1), (1.07, 9, -9, 0, -0.12, 0, 0, 1), (1.24, 2, 6, 0, 0, 0, 0, 1), (1.44, 4, -5, 0, -0.04, 0, 0, 1),
                (1.64, 0, 0, 0, 0, 0, 0, 1)],
    # pesado: tenta, volta, embala de novo e só então fica em pé, balançando
    "balanco": [(0, 10, 84, 1, 0, 1, -32, 0), (0.42, 10, 84, 1, 0, 1, -32, 0), (0.62, 8, 66, 1, 0, 1, -38, 0.6), (0.82, 11, 87, 1, 0, 1, -30, 0.5),
                (1.02, 6, 46, 0.85, 0, 1, -42, 1), (1.22, 2, 6, 0.2, 0.04, 0.5, -16, 1), (1.38, 5, -10, 0, -0.08, 0, 0, 1), (1.58, 2, 7, 0, 0, 0, 0, 1),
                (1.76, 0, 0, 0, 0, 0, 0, 1)],
    # Wukocó: num salto só, de lutador, e cai agachado em guarda
    "salto": [(0, 10, 84, 1, 0, 1, -32, 0), (0.42, 10, 84, 1, 0, 1, -32, 0), (0.58, 24, 88, 1, 0, 1, -84, 0.8), (0.74, -4, 46, 0.45, 0.42, 1, -92, 1),
              (0.88, -10, 4, 0, 0.66, 0.9, -62, 1), (1.02, 6, -3, 0, 0.24, 0.5, -20, 1), (1.12, 16, 0, 0, -0.16, 0, 0, 1), (1.38, 12, 0, 0, -0.12, 0, 0, 1),
              (1.62, 0, 0, 0, 0, 0, 0, 1)],
    # Libelocó: não tem perna, zumbe as asas e se descola do chão
    "voo": [(0, 10, 84, 1, 0, 1, -32, 0), (0.42, 10, 84, 1, 0, 1, -32, 0), (0.62, 8, 76, 1, 0, 1, -32, 0.6), (0.84, -8, 40, 0.62, 0.08, 1, -32, 1),
            (1.08, -14, 4, 0, 0.5, 0, 0, 1), (1.28, 5, -7, 0, 0.14, 0, 0, 1), (1.48, -3, 5, 0, 0.24, 0, 0, 1), (1.68, 0, 0, 0, 0, 0, 0, 1)],
}

# ------------------------------------------------------------------ perfil da espécie
@dataclass
class Perfil:
    velocidade: float = 0.27       # atributo MOVEMENT_SPEED (o Java usa o mesmo número para casar passo e chão)
    peso: float = 0.5              # 0 = leve e nervoso ... 1 = colossal (mais lento, amplitudes de posição maiores)
    energia: float = 0.5           # 0 = calmo ... 1 = agitado (idle mais rápido, mais manias)
    voador: bool = False
    fisico: str = "bicada"         # bicada | esporao
    andar: str = "passo"           # passo | pulo (aves pequenas e rápidas saltitam, como o Fletchling)
    amp_cadeia: float = 1.0        # multiplica a ondulação das cadeias (penas compridas, cipós, rabos)
    levanta: str = "impulso"       # como sai do desmaio (LEVANTA): impulso | balanco | salto | voo
    extras: dict = field(default_factory=dict)   # ajustes finos por espécie

# Velocidade real no chão (blocos/s), conferida no bytecode do 1.21.11: Mob.setSpeed(s) também faz zza = s, e
# LivingEntity soma s·zza·0,98 por tick com atrito 0,6·0,91 -> v = 20·0,98·s²/(1-0,546) = 43,17·s², s = atributo·modificador.
# Passeio (WaterAvoidingRandomStrollGoal) usa modificador 0,8; perseguição (MeleeAttackGoal) usa 1,2.
# O Java (GaloEntity.K_VELOCIDADE) usa as MESMAS fórmulas para acelerar/desacelerar o passo conforme a velocidade de verdade.
K_VEL = 20 * 0.98 / (1 - 0.6 * 0.91)
def vel_andar(p): return K_VEL * (p.velocidade * 0.8) ** 2
def vel_correr(p): return K_VEL * (p.velocidade * 1.2) ** 2

class Gerador:
    def __init__(self, rig, perfil):
        self.r, self.p = rig, perfil
        self.U = rig.altura / 39.0                 # escala de posição: 1,0 = galo de referência de 39 un (~2,4 blocos)
        self.lento = 0.85 + 0.35 * perfil.peso - 0.25 * perfil.energia   # >1 = mais lento
        self.anims = []

    # ---------------- utilidades
    def tem(self, n): return n is not None and self.r.tem(n)
    def o(self, papel): return self.r.papel.get(papel)

    def comp(self, osso, v):
        """Compensação do controlador ADITIVO do GeckoLib 5.4.5 (AnimationProcessor soma 'snapshot - rotação base'):
        em ossos com rotação de repouso, soma a rotação de repouso ao valor para o resultado ficar certo."""
        rx, ry, rz = self.r.repouso(osso)
        if abs(rx) + abs(ry) + abs(rz) < 1e-6: return v
        return tuple(soma(v[i], (rx, ry, rz)[i]) if not isinstance(v[i], (int, float)) else v[i] + (rx, ry, rz)[i] for i in range(3))

    def comp_chaves(self, osso, pontos):
        return {t: (v if isinstance(v, tuple) and v and v[0] == "degrau" else self.comp(osso, v)) for t, v in pontos.items()}

    def nova(self, nome, dur, laco=True):
        a = Animacao(nome, dur, laco); self.anims.append(a); return a

    def cadeias(self, a, dur, ciclos, amp, passo_fase=38.0, base_fase=0.0, eixo_y=0.5, aditivo=False):
        """Onda que corre da base para a ponta em todas as cadeias (atraso 'passo_fase' por segmento).
        Cada cadeia começa defasada das outras, para as penas não baterem juntas."""
        for k, (pref, c) in enumerate(sorted(self.r.cadeias.items())):
            if not c["encadeado"]: continue
            n = len(c["ossos"])
            for i, osso in enumerate(c["ossos"]):
                cresce = 0.55 + 0.45 * i / max(1, n - 1)          # a ponta mexe mais que a base
                f = base_fase + passo_fase * i + 47.0 * k
                ax = amp * self.p.amp_cadeia * cresce
                v = (onda(ax, dur, ciclos, f), onda(ax * eixo_y, dur, max(1, ciclos // 2) if ciclos > 1 else ciclos, f + 30), 0)
                a.rot(osso, *(self.comp(osso, v) if aditivo else v))

    def apendices(self, a, dur, ciclos, k=1.0, fase=0.0):
        """Partes moles que só acompanham: crista, barbela, orelhas, guelras, talismãs, manto, asas de inseto."""
        r = self.r
        if self.tem(self.o("crista")): a.rot(self.o("crista"), onda(2.5 * k, dur, ciclos, fase + 100), 0, onda(1.2 * k, dur, max(1, ciclos // 2), fase + 70))
        if self.tem(self.o("barbela")): a.rot(self.o("barbela"), onda(6 * k, dur, ciclos, fase + 130), 0, onda(3 * k, dur, max(1, ciclos // 2), fase + 100))
        for lado, n in r.orelhas.items():
            a.rot(n, *self.comp(n, espelhar((onda(3 * k, dur, ciclos, fase + 90), 0, onda(4 * k, dur, ciclos, fase + 120)), lado)))
        for lado, lista in r.guelras.items():
            for i, n in enumerate(lista):
                a.rot(n, *self.comp(n, espelhar((0, onda(5 * k, dur, ciclos, fase + 60 + 35 * i), onda(3 * k, dur, ciclos, fase + 90 + 35 * i)), lado)))
        for lado, n in r.talismas.items():
            a.rot(n, *self.comp(n, (onda(5 * k, dur, ciclos, fase + 120), 0, onda(3 * k, dur, ciclos, fase + 150))))
        for lado, n in r.mantos.items():
            a.rot(n, *self.comp(n, espelhar((onda(2 * k, dur, ciclos, fase + 80), 0, onda(1.5 * k, dur, ciclos, fase + 110)), lado)))
        for n in r.asas_inseto:
            if "_brilho" in n: continue
            lado = r.lado(n)
            a.rot(n, *self.comp(n, espelhar((0, onda(6 * k, dur, ciclos * 2, fase), onda(10 * k, dur, ciclos * 2, fase + 20)), lado)))

    # ================================================================== LAÇOS
    def idle(self):
        """Parado: respiração (corpo desce e sobe, peito estufa), cabeça viva, cauda e penas em onda lenta."""
        D = round(4.0 * self.lento, 2); a = self.nova("ground_idle", D)
        U = self.U
        a.pos(self.o("corpo"), 0, onda(0.18 * U, D, 1, 0, base=-0.18 * U), 0)   # só desce: as pernas são raiz (sem vão no quadril)
        a.rot(self.o("corpo"), onda(1.2, D, 1, 30), 0, onda(0.6, D, 1, 60))
        a.rot(self.o("pescoco"), onda(1.8, D, 1, 55), onda(2.0, D, 1, 80), 0)
        # cabeça: compensa o corpo (fica 'parada no ar') e dá uma olhadela lenta
        a.rot(self.o("cabeca"), soma(onda(-1.2, D, 1, 30), onda(1.5, D, 2, 90)), onda(4.0, D, 1, 110), onda(1.5, D, 1, 140))
        for lado, n in self.r.asas.items():
            a.rot(n, *espelhar((onda(1.0, D, 1, 45), 0, onda(1.6, D, 1, 45)), lado))
        self._asas_laco(a, D, 1, 2.0, 45, 1.0)
        for lado, n in self.r.pernas.items():   # pernas acompanham a descida do corpo
            a.pos(n, 0, onda(0.18 * U, D, 1, 0, base=-0.18 * U), 0)
        if self.tem(self.o("cauda")): a.rot(self.o("cauda"), onda(2.5, D, 1, 70), onda(3.0, D, 1, 40), 0)
        self.cadeias(a, D, 1, 4.0, passo_fase=35)
        self.apendices(a, D, 1, 1.0)
        return a

    def battle_idle(self):
        """Em guarda: agachado, inclinado para a frente, asas meio abertas, respiração rápida, peso trocando de pé."""
        D = round(2.0 * self.lento, 2); a = self.nova("battle_idle", D)
        U = self.U; c = self.o("corpo")
        desce = -0.06 * self.r.quadril
        a.pos(c, 0, onda(0.25 * U, D, 2, 0, base=desce), 0)
        a.rot(c, onda(1.5, D, 2, 30, base=8), onda(3, D, 1, 0), onda(2.5, D, 1, 20))
        a.rot(self.o("pescoco"), onda(2, D, 2, 60, base=10), onda(3, D, 1, 40), 0)
        a.rot(self.o("cabeca"), onda(2, D, 2, 90, base=-16), onda(4, D, 1, 70), 0)
        for lado, n in self.r.asas.items():
            a.rot(n, *espelhar((onda(2, D, 2, 45, base=-4), 0, onda(4, D, 2, 45, base=-14)), lado))
        self._asas_laco(a, D, 2, 5, 45, 2)
        for lado, n in self.r.pernas.items():
            a.pos(n, 0, onda(0.25 * U, D, 2, 0, base=desce), 0)
            a.rot(n, onda(2, D, 1, 0 if lado > 0 else 180, base=-4), 0, 0)
        if self.tem(self.o("cauda")): a.rot(self.o("cauda"), onda(3, D, 2, 70, base=-8), onda(4, D, 1, 50), 0)
        if self.tem(self.o("crista")): a.rot(self.o("crista"), onda(3, D, 2, 110, base=-6), 0, 0)
        self.cadeias(a, D, 2, 5.0, passo_fase=40)
        self.apendices(a, D, 2, 1.3)
        return a

    def _descendentes(self, n):
        saida = [n]
        for f in self.r.filhos.get(n, []):
            if "_lod" not in f: saida += self._descendentes(f)
        return saida

    def _apoio(self, n, ang, extra=None):
        """Quanto subir (+) ou descer (-) a perna para o ponto mais baixo dela (dedos, calcanhar, garra) ficar
        exatamente na altura do repouso: contato com o chão sem afundar nem flutuar. 'ang' é o giro da coxa (X do
        arquivo) e 'extra' o dos ossos de baixo ({tarso: graus, pe: graus}); a cadeia inteira é transformada."""
        extra = extra or {}
        cache = self.__dict__.setdefault("_cache_apoio", {})
        chave = (n, round(ang, 2), tuple(sorted((k, round(v, 2)) for k, v in extra.items())))
        if chave in cache: return cache[chave]
        giro = {n: ang, **extra}
        y0, y1 = [], []
        for m in self._descendentes(n):
            cadeia = []                                  # m, pai de m, ... até a coxa
            k = m
            while True:
                cadeia.append(k)
                if k == n: break
                k = self.r.ossos[k]["pai"]
            for c in self.r.ossos[m]["cubos"]:
                for x in (c["de"][0], c["ate"][0]):
                    for y in (c["de"][1], c["ate"][1]):
                        for z in (c["de"][2], c["ate"][2]):
                            p = np.array([x, y, z], float); y0.append(y)
                            for b in cadeia:
                                piv = np.array(self.r.ossos[b]["pivo"])
                                p = piv + self._matriz((giro.get(b, 0.0), 0, 0)) @ (p - piv)
                            y1.append(p[1])
        cache[chave] = float(min(y0) - min(y1)) if y0 else 0.0
        return cache[chave]

    def _passo(self, a, D, A, levanta, dur_apoio=0.5):
        """Pernas bípedes. Apoio: o pé fica no chão enquanto a coxa vai de -A (à frente) a +A (atrás); com tarso, o
        'joelho' cede um pouco no contato e estica no empurrão; com pé, ele contra-gira para ficar PLANO no chão. A
        altura sai da geometria da cadeia inteira (_apoio) em 5 pontos. Balanço: o tarso dobra (o pé sobe para trás),
        os dedos pendem, a perna passa para a frente, passa um pouco do ponto (sobra) e assenta com os dedos para cima."""
        tem_t = lambda lado: lado in self.r.tarsos
        tem_p = lambda lado: lado in self.r.pes
        for lado, n in self.r.pernas.items():
            f0 = 0.0 if lado < 0 else 0.5                  # direita real começa no contato
            rot, alt, rt, rp = {}, {}, {}, {}
            def chave(t, perna, tarso, pe_rel, sobe):
                tarso = tarso if tem_t(lado) else 0.0
                pe = -(perna + tarso) + pe_rel if tem_p(lado) else 0.0
                ex = {}
                if tem_t(lado): ex[self.r.tarsos[lado]] = tarso
                if tem_p(lado): ex[self.r.pes[lado]] = pe
                rot[t] = (perna, 0, 0); rt[t] = (tarso, 0, 0); rp[t] = (pe, 0, 0)
                alt[t] = (0, self._apoio(n, perna, ex) + sobe, 0)
            for k in range(5):                             # apoio: coxa em ritmo constante, pé parado e plano
                u = k / 4
                chave(u * dur_apoio, -A + 2 * A * u, 6 * math.sin(math.pi * u) - 4 * u, 0.0, 0.0)
            bal = 1 - dur_apoio
            for u, fa, tarso, pe_rel, fl in ((0.22, 0.55, 38, 28, 0.75), (0.5, -0.2, 26, 14, 1.0), (0.78, -1.08, 2, -8, 0.3)):
                chave(dur_apoio + u * bal, A * fa, tarso, pe_rel, levanta * fl)
            a.rot_chaves(n, self._ciclo(rot, f0, D))
            a.pos_chaves(n, self._ciclo(alt, f0, D))
            if tem_t(lado): a.rot_chaves(self.r.tarsos[lado], self._ciclo(rt, f0, D))
            if tem_p(lado): a.rot_chaves(self.r.pes[lado], self._ciclo(rp, f0, D))

    def _corpo_no_quadril(self, a, D, x=0, z=0, extra=0.0, n=16):
        """O corpo acompanha o quadril MAIS BAIXO das pernas (as pernas são raízes: se descessem mais que o corpo,
        abriria um vão na virilha; subindo, só entram no corpo). Amostra as pernas já animadas e grava keyframes."""
        c = self.o("corpo")
        if not self.tem(c) or not self.r.pernas: return
        canais = [bedrock.Canal(a.ossos[m]["position"]) for m in self.r.pernas.values() if "position" in a.ossos.get(m, {})]
        pts = {}
        for k in range(n + 1):
            t = D * k / n
            y = min(cn.valor(t, {"anim_time": t})[1] for cn in canais) + extra
            pts[round(t, 4)] = (x, round(y, 3), z)
        a.pos_chaves(c, pts)

    def _ciclo(self, pontos, f0, D):
        """Keyframes de um ciclo normalizado (0..1) deslocados por f0 e fechando o laço em 0 e D."""
        desloc = {}
        for t, v in pontos.items():
            desloc[round(((t - f0) % 1.0) * D, 4)] = v
        ts = sorted(desloc)
        # fecha o laço: o valor em 0 e em D tem de ser o mesmo (interpola entre o último e o primeiro)
        if 0.0 not in desloc:
            t1, t2 = ts[-1], ts[0] + D
            f = (D - t1) / (t2 - t1)
            v1, v2 = desloc[t1], desloc[ts[0]]
            desloc[0.0] = tuple(v1[i] + (v2[i] - v1[i]) * f for i in range(3))
        desloc[D] = desloc[0.0]
        return dict(sorted(desloc.items()))

    def _passada(self, v, A_min, A_max, D_min, D_max, aerea=1.0, L=None):
        """Escolhe a amplitude da perna (graus) e a duração do ciclo para o passo casar com a velocidade v (blocos/s):
        começa em A_min e abre a passada até o ciclo ficar >= D_min (pernas curtas e rápidas não ficam frenéticas).
        Se nem A_max basta, usa A_max e prende D em D_min (patina um pouco; o Java acelera a animação até 1,8x)."""
        L = L or self.r.quadril
        A = A_min
        while True:
            passo = 2 * L * math.sin(math.radians(A)) / 16.0 * aerea
            D = 2 * passo / v
            if D >= D_min or A >= A_max: break
            A += 1.0
        return A, round(max(D_min, min(D_max, D)), 3)

    def walk(self):
        """Andar: o passo casa com a velocidade (sem 'patinar'); corpo desce no contato e rola para o pé de apoio;
        pescoço faz o vai-e-vem do galo (segura e lança a cabeça); cauda e penas chegam atrasadas."""
        r, p, U = self.r, self.p, self.U
        if r.quadrupede: return self.walk_quadrupede()
        if p.andar == "pulo": return self.walk_pulo()
        A, D = self._passada(vel_andar(p), 24, 36, 0.34, 1.6)
        a = self.nova("ground_walk", D)
        self._passo(a, D, A, levanta=0.10 * r.quadril)
        c = self.o("corpo")
        # corpo: desce no contato (segue o quadril mais baixo), rola para o pé de apoio e torce o quadril (1x por ciclo)
        self._corpo_no_quadril(a, D, x=onda(0.35 * U, D, 1, 0))
        a.rot(c, onda(1.2, D, 2, 30, base=3), onda(4, D, 1, 20), onda(3.5, D, 1, 0))
        pe = self.o("pescoco")
        if self.tem(pe):   # vai-e-vem: o pescoço recua enquanto o corpo avança e lança no contato
            # meio ciclo = um passo: lança (0 -> 0,06), segura recuando devagar (0,06 -> 0,4), prepara (0,44)
            k = {}
            for m in (0.0, 0.5):
                k.update({m: (9, 0, 0), m + 0.06: (10, 0, 0), m + 0.25: (0, 0, 0), m + 0.42: (-7, 0, 0)})
            a.rot_chaves(pe, self._ciclo(k, 0, D))
            z = {}
            for m in (0.0, 0.5):
                z.update({m: (0, 0, -1.1 * U), m + 0.06: (0, 0, -1.2 * U), m + 0.25: (0, 0, 0), m + 0.42: (0, 0, 1.1 * U)})
            a.pos_chaves(pe, self._ciclo(z, 0, D))
        # cabeça: anula a inclinação do pescoço (o olhar fica nivelado) e balança pouco de lado
        a.rot(self.o("cabeca"), onda(-6, D, 2, 20, base=-3), onda(3, D, 1, 60), onda(-2.5, D, 1, 20))
        for lado, n in r.asas.items():
            a.rot(n, *espelhar((onda(2, D, 2, 60), 0, onda(3, D, 2, 75, base=1.5)), lado))
        self._asas_laco(a, D, 2, 4, 75, 2)
        if self.tem(self.o("cauda")): a.rot(self.o("cauda"), onda(3.5, D, 2, 90), onda(5, D, 1, 60), 0)
        self.cadeias(a, D, 2, 5.5, passo_fase=40, base_fase=60)
        self.apendices(a, D, 2, 1.5, fase=20)
        return a

    def run(self):
        """Correr: inclina para a frente, passada longa com fase aérea, asas meio abertas batendo para equilibrar
        (marca do galo correndo), cabeça esticada à frente e estável."""
        r, p, U = self.r, self.p, self.U
        if r.quadrupede: return self.run_quadrupede()
        if p.andar == "pulo": return self.walk_pulo("ground_run")
        A, D = self._passada(vel_correr(p), 38, 48, 0.26, 1.0, aerea=1.25)     # passada + fase aérea
        a = self.nova("ground_run", D)
        self._passo(a, D, A, levanta=0.2 * r.quadril, dur_apoio=0.42)
        c = self.o("corpo")
        self._corpo_no_quadril(a, D, x=onda(0.5 * U, D, 1, 0), z=onda(0.4 * U, D, 2, 0))
        a.rot(c, onda(3, D, 2, 60, base=16), onda(6, D, 1, 20), onda(4, D, 1, 0))
        a.rot(self.o("pescoco"), onda(4, D, 2, 90, base=14), onda(-5, D, 1, 40), 0)
        a.rot(self.o("cabeca"), onda(-5, D, 2, 120, base=-26), onda(-3, D, 1, 70), onda(3, D, 1, 40))
        for lado, n in r.asas.items():
            a.rot(n, *espelhar((onda(4, D, 2, 30, base=-10), onda(6, D, 2, 60), onda(-16, D, 2, 0, base=-28)), lado))
        self._asas_laco(a, D, 2, -14, 0, 4)
        if self.tem(self.o("cauda")): a.rot(self.o("cauda"), onda(5, D, 2, 100, base=-10), onda(7, D, 1, 60), 0)
        self.cadeias(a, D, 2, 8.0, passo_fase=45, base_fase=80)
        self.apendices(a, D, 2, 2.2, fase=30)
        return a

    def walk_quadrupede(self, nome="ground_walk", A=22.0, fator_vel=None, mult=1.0):
        """Quadrúpede (Salambrasa): passo em diagonal, coluna ondula de lado como salamandra."""
        r, p, U = self.r, self.p, self.U
        L = r.quadril
        A, D = self._passada(fator_vel or vel_andar(p), A, A + 14, 0.34 if nome == "ground_walk" else 0.26, 1.6)
        a = self.nova(nome, D)
        for k, grupo in r.pernas_q.items():
            for lado, n in grupo.items():
                diag = (lado > 0) == (k == "f")                 # frente-esquerda com trás-direita
                f0 = 0.0 if diag else 0.5
                a.rot_chaves(n, self._ciclo({0.0: (-A, 0, 0), 0.5: (A, 0, 0), 0.65: (A * 0.4, 0, 0), 0.85: (-A * 0.8, 0, 0)}, f0, D))
                a.pos_chaves(n, self._ciclo({0.0: (0, 0, 0), 0.5: (0, 0, 0), 0.68: (0, 0.12 * L, 0), 0.85: (0, 0.06 * L, 0)}, f0, D))
        c = self.o("corpo")
        a.pos(c, 0, onda(0.25 * U * mult, D, 2, 0), 0)
        a.rot(c, onda(1, D, 2, 30), onda(6 * mult, D, 1, 0), onda(3 * mult, D, 1, 30))
        a.rot(self.o("pescoco"), 0, onda(-5 * mult, D, 1, 40), 0)
        a.rot(self.o("cabeca"), onda(-2, D, 2, 60), onda(-4 * mult, D, 1, 80), 0)
        for lado, n in r.asas.items():
            a.rot(n, *espelhar((0, 0, onda(3, D, 2, 60)), lado))
        if self.tem(self.o("cauda")): a.rot(self.o("cauda"), 0, onda(8 * mult, D, 1, 60), 0)
        self.cadeias(a, D, 1, 7.0 * mult, passo_fase=40, base_fase=80, eixo_y=1.6)
        self.apendices(a, D, 2, 1.5)
        return a

    def walk_pulo(self, nome="ground_walk"):
        """Saltitar: os dois pés juntos. Agacha (antecipação) -> empurra -> voo curto com os pés recolhidos à frente e
        asas abrindo -> aterrissa com os pés à frente -> amortece. Um salto por ciclo; a duração casa com a velocidade
        (salto de ~3,5 pernas de comprimento)."""
        r, p, U = self.r, self.p, self.U
        L = r.quadril
        v = vel_andar(p) if nome == "ground_walk" else vel_correr(p)
        salto = 3.5 * L / 16.0 * (1.0 if nome == "ground_walk" else 1.5)
        D = round(max(0.25, min(1.0, salto / v)), 3)
        a = self.nova(nome, D)
        alto = (0.55 if nome == "ground_walk" else 0.8) * L
        corpo_y = {0: -0.12 * L, 0.14: -0.16 * L, 0.3: 0.5 * alto, 0.5: alto, 0.72: 0.45 * alto, 0.86: -0.04 * L, 1.0: -0.12 * L}
        pernas = {0: 6, 0.14: 14, 0.26: 30, 0.5: -18, 0.72: -26, 0.86: -8, 1.0: 6}
        k = lambda d, f: {t * D: f(v_) for t, v_ in d.items()}
        c = self.o("corpo")
        if self.tem(c):
            a.pos_chaves(c, k(corpo_y, lambda y: (0, y, 0)))
            a.rot_chaves(c, k({0: 6, 0.14: 10, 0.3: -4, 0.5: -6, 0.72: 2, 0.86: 8, 1.0: 6}, lambda x: (x, 0, 0)))
        for lado, n in r.pernas.items():
            a.rot_chaves(n, k(pernas, lambda x: (x, 0, 0)))
            # no chão os pés ficam no chão (o corpo agacha 'dentro' das pernas); no ar a perna sobe junto com o corpo
            a.pos_chaves(n, {t * D: (0, y if y > 0 else self._apoio(n, pernas[t]), 0) for t, y in corpo_y.items()})
        a.rot_chaves(self.o("pescoco"), k({0: 4, 0.14: 10, 0.3: -6, 0.5: -4, 0.8: 6, 0.9: 10, 1.0: 4}, lambda x: (x, 0, 0)))
        a.rot_chaves(self.o("cabeca"), k({0: -4, 0.14: -10, 0.3: 6, 0.5: 4, 0.8: -6, 0.9: -10, 1.0: -4}, lambda x: (x, 0, 0)))
        for lado, n in r.asas.items():
            a.rot_chaves(n, {t: espelhar(v_, lado) for t, v_ in k({0: 0, 0.2: -8, 0.42: -30, 0.62: -12, 0.86: 2, 1.0: 0}, lambda z: (0, 0, z)).items()})
        if self.tem(self.o("cauda")):
            a.rot_chaves(self.o("cauda"), k({0: 4, 0.2: 10, 0.45: -10, 0.75: -4, 0.9: 8, 1.0: 4}, lambda x: (x, 0, 0)))
        self.cadeias(a, D, 1, 6.0, passo_fase=40, base_fase=90)
        self.apendices(a, D, 2, 1.5, fase=30)
        return a

    def run_quadrupede(self):
        return self.walk_quadrupede("ground_run", A=34.0, fator_vel=vel_correr(self.p), mult=1.6)

    def sleep(self):
        """Dormindo: senta no chão (a barriga encosta), pernas dobradas para trás sob o corpo, cabeça recolhida no peito,
        olhos fechados, respiração lenta e funda."""
        r, U = self.r, self.U
        D = round(5.0 * self.lento, 2); a = self.nova("sleep", D)
        c = self.o("corpo")
        rc = (4, 0, 0)
        baixa = self._chao(rc) if self.tem(c) else -0.55 * r.quadril
        a.pos(c, 0, onda(0.12 * U, D, 1, 0, base=baixa), 0)
        a.rot(c, onda(0.8, D, 1, 30, base=rc[0]), 0, 0)
        a.esc(c, 1, onda(0.012, D, 1, 0, base=1), onda(0.01, D, 1, 0, base=1))
        for lado, n in (r.pernas or {}).items():
            px, py, pz = self._preso_ao_corpo(n, (0, baixa, 0), rc)
            a.pos(n, px, onda(0.12 * U, D, 1, 0, base=py), pz); a.rot(n, 84, 0, 0)
        for grupo in r.pernas_q.values():
            for lado, n in grupo.items():
                px, py, pz = self._preso_ao_corpo(n, (0, baixa, 0), rc)
                a.pos(n, px, py, pz); a.rot(n, -70 if n in r.pernas_q["f"].values() else 70, 0, 0)
        a.rot(self.o("pescoco"), onda(1, D, 1, 60, base=30), 0, 0)
        a.pos(self.o("pescoco"), 0, -0.06 * r.altura, 0.05 * r.altura)
        a.rot(self.o("cabeca"), onda(1.5, D, 1, 90, base=24), 8, 6)
        for lado, n in r.asas.items():
            a.rot(n, *espelhar((onda(0.8, D, 1, 45, base=4), 0, onda(1.2, D, 1, 45, base=3)), lado))
        if self.tem(self.o("cauda")): a.rot(self.o("cauda"), onda(1.5, D, 1, 70, base=12), 0, 0)
        self.cadeias(a, D, 1, 2.0, passo_fase=30)
        self.fechar_olhos(a)
        return a

    # ================================================================== olhos e bico
    def _palpebra(self, n):
        """Direção em que a pálpebra sai do esconderijo: do centro da cabeça para o olho, no eixo dominante (x ou -z)."""
        cab = self.r.ossos.get(self.o("cabeca") or "", {})
        cubos = self.r.ossos[n]["cubos"]
        if not cubos: return (0, 0, -0.1)
        cx = sum((c["de"][0] + c["ate"][0]) / 2 for c in cubos) / len(cubos)
        cz = sum((c["de"][2] + c["ate"][2]) / 2 for c in cubos) / len(cubos)
        px, _, pz = cab.get("pivo", [0, 0, 0])
        dx, dz = cx - px, cz - pz
        if abs(dz) >= abs(dx) * 0.8: return (0, 0, -0.1)                  # olho de frente: sai para -z
        return (0.1 if dx < 0 else -0.1, 0, 0)                            # olho de lado (espaço Blockbench -> arquivo)

    def fechar_olhos(self, a, de=None, ate=None):
        for lado, n in self.r.palpebras.items():
            v = self._palpebra(n)
            if de is None: a.pos(n, *v)
            else: a.pos_chaves(n, {0: ("degrau", (0, 0, 0), (0, 0, 0)), de: ("degrau", (0, 0, 0), v), ate: ("degrau", v, (0, 0, 0))}, "linear")

    def blink(self):
        """Piscar (0,1667 s, como no Cobblemon): a pálpebra escondida 0,1 atrás do olho salta 0,1 para a frente."""
        a = self.nova("blink", 0.1667, laco=False)
        for lado, n in self.r.palpebras.items():
            v = self._palpebra(n)
            a.pos_chaves(n, {0: v, 0.125: v, 0.1667: (0, 0, 0)}, "linear")
        return a

    def _bico(self, a, pontos):
        b = self.o("bico_inf")
        if self.tem(b): a.rot_chaves(b, self.comp_chaves(b, {t: (v, 0, 0) if not isinstance(v, tuple) else v for t, v in pontos.items()}))

    # ================================================================== AÇÕES (aditivas, somadas à pose atual)
    def _rot(self, a, papel_ou_osso, pontos):
        n = self.o(papel_ou_osso) or papel_ou_osso
        if self.tem(n): a.rot_chaves(n, self.comp_chaves(n, pontos))

    def _asas(self, a, pontos):
        """pontos pensados para a asa ESQUERDA real; o lado direito recebe o espelho. Se a asa tiver segmentos
        (asa_e2, asa_e3), cada um repete o movimento menor e ATRASADO (a ponta chega depois: follow-through), como as
        penas do Talonflame no Cobblemon."""
        fim = max(pontos)
        for lado, n in self.r.asas.items():
            a.rot_chaves(n, self.comp_chaves(n, {t: espelhar(v, lado) for t, v in pontos.items()}))
            for segs, k, atraso in ((self.r.asas2, 0.45, 0.05), (self.r.asas3, 0.3, 0.1)):
                if lado not in segs: continue
                m = segs[lado]; atrasado = {0: (0, 0, 0)}
                for t, v in sorted(pontos.items()):
                    if t == 0: continue
                    atrasado[round(min(t + atraso, fim), 4)] = tuple(mul(c, k) for c in v)
                atrasado[fim] = tuple(mul(c, k) for c in pontos[fim])
                a.rot_chaves(m, self.comp_chaves(m, {t: espelhar(v, lado) for t, v in atrasado.items()}))

    def _asas_laco(self, a, D, ciclos, amp_z, fase, amp_x=0.0):
        """Segmentos da asa nos laços: a mesma onda, menor e com a fase atrasada (a ponta segue o ombro)."""
        for segs, k, f in ((self.r.asas2, 0.5, 35), (self.r.asas3, 0.35, 70)):
            for lado, m in segs.items():
                a.rot(m, *self.comp(m, espelhar((onda(amp_x * k, D, ciclos, fase + f), 0, onda(amp_z * k, D, ciclos, fase + f)), lado)))

    def _todas_raizes_pos(self, a, pontos):
        """Desloca o corpo E as pernas (raízes) juntos: pulos, quedas, recuos do corpo inteiro."""
        for n in [self.o("corpo")] + list(self.r.pernas.values()) + [m for g in self.r.pernas_q.values() for m in g.values()]:
            if self.tem(n): a.pos_chaves(n, pontos)

    def cry(self):
        """Canto do galo: bate as asas duas vezes, estufa o peito, estica o pescoço para o alto, abre o bico e
        segura a nota com vibrato; depois fecha e assenta. 2,0 s."""
        a = self.nova("cry", 2.0, laco=False); h = self.r.altura
        self._asas(a, {0: (0, 0, 0), 0.08: (0, 0, -40), 0.18: (0, 0, 6), 0.28: (0, 0, -40), 0.4: (0, 0, 4), 0.55: (0, 0, -8),
                       1.4: (0, 0, "-8+math.sin(q.anim_time*1440)*2"), 1.7: (0, 0, 0), 2.0: (0, 0, 0)})
        self._rot(a, "corpo", {0: (0, 0, 0), 0.35: (-4, 0, 0), 0.55: (-7, 0, 0), 1.35: (-6, 0, 0), 1.7: (1.5, 0, 0), 2.0: (0, 0, 0)})
        c = self.o("corpo")
        if self.tem(c): a.esc_chaves(c, {0: (1, 1, 1), 0.4: (1.04, 1.05, 1.06), 1.35: (1.03, 1.04, 1.05), 1.7: (1, 1, 1), 2.0: (1, 1, 1)})
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.3: (10, 0, 0), 0.55: (-12, 0, 0), 1.35: (-11, 0, 0), 1.7: (4, 0, 0), 2.0: (0, 0, 0)})
        pe = self.o("pescoco")
        if self.tem(pe):   # o pescoço ESTICA para cima (o galo cresce ao cantar)
            a.pos_chaves(pe, {0: (0, 0, 0), 0.3: (0, -0.01 * h, 0.01 * h), 0.55: (0, 0.035 * h, -0.01 * h), 1.35: (0, 0.03 * h, -0.01 * h), 1.7: (0, 0, 0), 2.0: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.3: (8, 0, 0), 0.55: (-20, 0, 0), 0.7: ("-20+math.sin(q.anim_time*1800)*2.5", 0, "math.sin(q.anim_time*900)*2"),
                                1.35: ("-18+math.sin(q.anim_time*1800)*2.5", 0, "math.sin(q.anim_time*900)*2"), 1.65: (6, 0, 0), 2.0: (0, 0, 0)})
        self._bico(a, {0: 0, 0.45: 0, 0.58: 38, 0.7: "38+math.sin(q.anim_time*1800)*5", 1.35: "34+math.sin(q.anim_time*1800)*5", 1.55: 0, 2.0: 0})
        self._rot(a, "crista", {0: (0, 0, 0), 0.55: (-8, 0, 0), 0.7: (6, 0, 4), 0.9: (-4, 0, -4), 1.35: (2, 0, 2), 1.7: (0, 0, 0)})
        self._rot(a, "cauda", {0: (0, 0, 0), 0.4: (-10, 0, 0), 1.35: (-8, 0, 0), 1.75: (2, 0, 0), 2.0: (0, 0, 0)})
        return a

    def nota(self):
        """Um fôlego do concurso de canto: estufa, estica o pescoço, segura a nota tremendo e baixa um pouco para o próximo. 1,2 s."""
        a = self.nova("nota", 1.2, laco=False); h = self.r.altura
        treme = lambda g, v: f"{g}+math.sin(q.anim_time*{v})*2.5"
        self._asas(a, {0: (0, 0, 0), 0.1: (0, 0, -34), 0.22: (0, 0, -12), 0.9: (0, 0, "-16+math.sin(q.anim_time*1440)*3"), 1.2: (0, 0, 0)})
        self._rot(a, "corpo", {0: (0, 0, 0), 0.18: (-8, 0, 0), 0.95: (-9, 0, 0), 1.2: (0, 0, 0)})
        c = self.o("corpo")
        if self.tem(c): a.esc_chaves(c, {0: (1, 1, 1), 0.16: (1.06, 1.05, 1.08), 0.95: (1.0, 1.02, 1.01), 1.2: (1, 1, 1)})
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.18: (-13, 0, 0), 0.95: (-12, 0, 0), 1.2: (0, 0, 0)})
        pe = self.o("pescoco")
        if self.tem(pe): a.pos_chaves(pe, {0: (0, 0, 0), 0.18: (0, 0.035 * h, -0.01 * h), 0.95: (0, 0.03 * h, -0.01 * h), 1.2: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.18: (-22, 0, 0), 0.3: (treme(-22, 1800), 0, "math.sin(q.anim_time*900)*2"), 0.95: (treme(-20, 1800), 0, "math.sin(q.anim_time*900)*2"), 1.2: (0, 0, 0)})
        self._bico(a, {0: 0, 0.06: 0, 0.18: 40, 0.3: "38+math.sin(q.anim_time*1800)*5", 0.95: "34+math.sin(q.anim_time*1800)*5", 1.12: 4, 1.2: 0})
        self._rot(a, "crista", {0: (0, 0, 0), 0.2: (-8, 0, 0), 0.4: (5, 0, 4), 0.7: (-3, 0, -4), 1.2: (0, 0, 0)})
        self._rot(a, "cauda", {0: (0, 0, 0), 0.2: (-10, 0, 0), 0.95: (-8, 0, 0), 1.2: (0, 0, 0)})
        return a

    def desafina(self):
        """A nota quebra no meio: ele engasga, tosse duas vezes, encolhe e olha para os lados para ver se alguém ouviu. 2,0 s."""
        a = self.nova("desafina", 2.0, laco=False); h = self.r.altura
        self._asas(a, {0: (0, 0, 0), 0.1: (0, 0, -34), 0.25: (0, 0, -60), 0.38: (0, 0, 8), 0.5: (0, 0, -18), 0.6: (0, 0, 6), 0.72: (0, 0, -14), 0.85: (0, 0, 4), 1.7: (0, 0, 4), 2.0: (0, 0, 0)})
        self._rot(a, "corpo", {0: (0, 0, 0), 0.14: (-8, 0, 0), 0.3: (10, 0, 6), 0.42: (3, 0, -4), 0.52: (9, 0, 0), 0.62: (3, 0, 0), 0.74: (9, 0, 0), 0.95: (4, 0, 0), 1.7: (4, 0, 0), 2.0: (0, 0, 0)})
        c = self.o("corpo")
        if self.tem(c): a.esc_chaves(c, {0: (1, 1, 1), 0.14: (1.05, 1.05, 1.07), 0.32: (0.95, 0.96, 0.95), 0.95: (0.97, 0.96, 0.97), 1.7: (0.97, 0.97, 0.97), 2.0: (1, 1, 1)})
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.14: (-13, 0, 0), 0.26: (16, 0, 10), 0.4: (-4, 0, -6), 0.52: (15, 0, 0), 0.62: (2, 0, 0), 0.74: (14, 0, 0), 0.95: (8, 0, 0), 1.7: (8, 0, 0), 2.0: (0, 0, 0)})
        pe = self.o("pescoco")
        if self.tem(pe): a.pos_chaves(pe, {0: (0, 0, 0), 0.14: (0, 0.035 * h, -0.01 * h), 0.32: (0, -0.02 * h, 0), 1.7: (0, -0.02 * h, 0), 2.0: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.14: (-22, 0, 0), 0.26: (12, 0, 22), 0.4: (-10, 0, -14), 0.52: (12, 0, 0), 0.62: (-4, 0, 0), 0.74: (12, 0, 0), 0.95: (6, 0, 0), 1.1: (6, 26, 6), 1.32: (6, 26, 6), 1.46: (6, -26, -6), 1.7: (6, -26, -6), 2.0: (0, 0, 0)})
        self._bico(a, {0: 0, 0.12: 38, 0.26: 44, 0.36: 4, 0.46: 26, 0.56: 0, 0.68: 24, 0.8: 0, 2.0: 0})
        self._rot(a, "crista", {0: (0, 0, 0), 0.26: (14, 0, 8), 0.5: (18, 0, -6), 0.95: (16, 0, 0), 1.7: (16, 0, 0), 2.0: (0, 0, 0)})
        self._rot(a, "cauda", {0: (0, 0, 0), 0.26: (12, 0, 0), 0.95: (16, 0, 0), 1.7: (16, 0, 0), 2.0: (0, 0, 0)})
        return a

    def physical(self):
        """Golpe físico. 'bicada': recua (antecipação) -> lança corpo e pescoço (2 ticks) -> estalo do bico ->
        sobra -> volta amortecida. 'esporao': salta e chuta com as duas patas (galo de briga)."""
        if self.p.fisico == "esporao": return self.physical_esporao()
        a = self.nova("physical", 1.0, laco=False); h = self.r.altura; L = self.r.quadril
        self._rot(a, "corpo", {0: (0, 0, 0), 0.16: (-9, 0, 0), 0.26: (20, 0, 0), 0.36: (22, 0, 0), 0.55: (-3, 0, 0), 0.75: (1, 0, 0), 1.0: (0, 0, 0)})
        c = self.o("corpo")
        if self.tem(c): a.pos_chaves(c, {0: (0, 0, 0), 0.16: (0, -0.04 * L, 0.05 * h), 0.26: (0, -0.06 * L, -0.12 * h), 0.36: (0, -0.06 * L, -0.13 * h),
                                         0.6: (0, 0, 0.01 * h), 1.0: (0, 0, 0)})
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.16: (-22, 0, 0), 0.26: (34, 0, 0), 0.36: (30, 0, 0), 0.6: (-4, 0, 0), 1.0: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.16: (12, 0, 0), 0.26: (10, 0, 0), 0.31: (16, 0, 0), 0.45: (2, 0, 0), 1.0: (0, 0, 0)})
        self._bico(a, {0: 0, 0.18: 0, 0.24: 30, 0.3: 0, 1.0: 0})
        self._asas(a, {0: (0, 0, 0), 0.16: (-6, 0, -18), 0.26: (8, 0, -34), 0.4: (4, 0, -10), 0.7: (0, 0, 2), 1.0: (0, 0, 0)})
        self._rot(a, "cauda", {0: (0, 0, 0), 0.16: (-12, 0, 0), 0.3: (10, 0, 0), 0.5: (-4, 0, 0), 1.0: (0, 0, 0)})
        self._rot(a, "crista", {0: (0, 0, 0), 0.2: (-6, 0, 0), 0.32: (12, 0, 0), 0.5: (-5, 0, 0), 0.7: (2, 0, 0), 1.0: (0, 0, 0)})
        self.fechar_olhos_breve(a, 0.27, 0.33)
        return a

    def physical_esporao(self):
        a = self.nova("physical", 1.1, laco=False); h = self.r.altura; L = self.r.quadril
        self._todas_raizes_pos(a, {0: (0, 0, 0), 0.15: (0, -0.08 * L, 0.03 * h), 0.3: (0, 0.35 * L, -0.08 * h), 0.42: (0, 0.4 * L, -0.12 * h),
                                   0.58: (0, 0, -0.1 * h), 0.66: (0, -0.06 * L, -0.09 * h), 0.85: (0, 0, -0.02 * h), 1.1: (0, 0, 0)})
        self._rot(a, "corpo", {0: (0, 0, 0), 0.15: (8, 0, 0), 0.3: (-18, 0, 0), 0.42: (-22, 0, 0), 0.6: (4, 0, 0), 0.85: (-1, 0, 0), 1.1: (0, 0, 0)})
        for lado, n in self.r.pernas.items():
            a.rot_chaves(n, self.comp_chaves(n, {0: (0, 0, 0), 0.15: (10, 0, 0), 0.3: (-55, 0, 0), 0.38: (-75, 0, 0), 0.46: (-30, 0, 0), 0.6: (5, 0, 0), 1.1: (0, 0, 0)}))
        self._asas(a, {0: (0, 0, 0), 0.15: (0, 0, -20), 0.3: (0, 0, -60), 0.42: (0, 0, -10), 0.55: (0, 0, -45), 0.7: (0, 0, 0), 1.1: (0, 0, 0)})
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.3: (-10, 0, 0), 0.45: (10, 0, 0), 0.7: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.3: (14, 0, 0), 0.45: (8, 0, 0), 0.8: (0, 0, 0)})
        self._bico(a, {0: 0, 0.3: 0, 0.36: 25, 0.5: 0})
        self._rot(a, "cauda", {0: (0, 0, 0), 0.3: (-20, 0, 0), 0.5: (12, 0, 0), 0.8: (-3, 0, 0), 1.1: (0, 0, 0)})
        return a

    def fechar_olhos_breve(self, a, de, ate):
        if self.r.palpebras: self.fechar_olhos(a, de, ate)

    def special(self):
        """Golpe especial: concentra (agacha, abre as asas, treme, crista arrepiada) -> solta (pescoço em estocada,
        bico escancarado, corpo recua com o tranco) -> sustenta com vibrato -> fecha e volta. 1,8 s."""
        a = self.nova("special", 1.8, laco=False); h = self.r.altura; L = self.r.quadril
        treme = "math.sin(q.anim_time*2160)*1.6"
        c = self.o("corpo")
        if self.tem(c):
            a.pos_chaves(c, {0: (0, 0, 0), 0.45: (0, -0.1 * L, 0.02 * h), 0.55: (0, -0.08 * L, 0.06 * h), 0.62: (0, -0.06 * L, 0.04 * h), 1.25: (0, -0.05 * L, 0.03 * h), 1.8: (0, 0, 0)})
        for n in self.r.pernas.values(): a.pos_chaves(n, {0: (0, 0, 0), 0.45: (0, -0.1 * L, 0), 1.25: (0, -0.05 * L, 0), 1.8: (0, 0, 0)})
        self._rot(a, "corpo", {0: (0, 0, 0), 0.2: (6, 0, 0), 0.45: (8, 0, treme), 0.55: (-6, 0, 0), 0.62: (-3, 0, 0), 1.25: (-4, 0, treme), 1.55: (1, 0, 0), 1.8: (0, 0, 0)})
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.45: (-18, 0, 0), 0.55: (28, 0, 0), 0.62: (24, 0, 0), 1.25: (22, 0, 0), 1.55: (-3, 0, 0), 1.8: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.45: (16, 0, treme), 0.55: (-12, 0, 0), 1.25: (-10, 0, treme), 1.55: (2, 0, 0), 1.8: (0, 0, 0)})
        self._bico(a, {0: 0, 0.45: 0, 0.56: 42, 0.65: "42+math.sin(q.anim_time*1800)*4", 1.25: "40+math.sin(q.anim_time*1800)*4", 1.42: 0, 1.8: 0})
        self._asas(a, {0: (0, 0, 0), 0.45: (-10, 0, -50), 0.55: (12, -10, -70), 0.62: (8, -8, -58), 1.25: (6, -6, -55), 1.6: (0, 0, 4), 1.8: (0, 0, 0)})
        self._rot(a, "crista", {0: (0, 0, 0), 0.45: (-14, 0, treme), 0.6: (8, 0, 0), 1.25: (-6, 0, 0), 1.6: (0, 0, 0)})
        self._rot(a, "cauda", {0: (0, 0, 0), 0.45: (-14, 0, 0), 0.58: (6, 0, 0), 1.25: (-6, 0, 0), 1.8: (0, 0, 0)})
        return a

    def status(self):
        """Golpe de status (exibição): estufa, abre as asas bem largas e bate duas vezes, joga a cabeça para trás,
        crista sacode. 1,6 s."""
        a = self.nova("status", 1.6, laco=False); L = self.r.quadril
        c = self.o("corpo")
        if self.tem(c): a.esc_chaves(c, {0: (1, 1, 1), 0.35: (1.06, 1.07, 1.08), 1.2: (1.05, 1.06, 1.07), 1.6: (1, 1, 1)})
        self._todas_raizes_pos(a, {0: (0, 0, 0), 0.25: (0, -0.06 * L, 0), 0.4: (0, 0.12 * L, 0), 0.55: (0, 0, 0), 1.6: (0, 0, 0)})
        self._rot(a, "corpo", {0: (0, 0, 0), 0.25: (6, 0, 0), 0.45: (-10, 0, 0), 1.2: (-8, 0, 0), 1.6: (0, 0, 0)})
        self._asas(a, {0: (0, 0, 0), 0.3: (0, 0, -55), 0.45: (0, 0, -10), 0.6: (0, 0, -60), 0.75: (0, 0, -12), 0.9: (0, 0, -45), 1.25: (0, 0, -40), 1.6: (0, 0, 0)})
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.4: (-16, 0, 0), 1.2: (-14, 0, 0), 1.6: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.4: (-24, 0, 0), 0.6: (-22, 14, 6), 0.85: (-22, -14, -6), 1.1: (-20, 0, 0), 1.6: (0, 0, 0)})
        self._rot(a, "crista", {0: (0, 0, 0), 0.45: (0, 0, 12), 0.55: (0, 0, -12), 0.65: (0, 0, 10), 0.75: (0, 0, -8), 0.9: (0, 0, 0)})
        self._rot(a, "cauda", {0: (0, 0, 0), 0.4: (-18, 0, 0), 1.2: (-16, 0, 0), 1.6: (0, 0, 0)})
        self._bico(a, {0: 0, 0.42: 0, 0.5: 20, 0.7: 0})
        return a

    def recoil(self):
        """Dano: tranco para trás em 1 tick (olhos fecham, bico abre), rebote e volta amortecida. 0,7 s."""
        a = self.nova("recoil", 0.7, laco=False); h = self.r.altura
        c = self.o("corpo")
        if self.tem(c): a.pos_chaves(c, {0: (0, 0, 0), 0.05: (0, 0, 0.07 * h), 0.2: (0, 0, -0.015 * h), 0.4: (0, 0, 0.01 * h), 0.7: (0, 0, 0)})
        self._rot(a, "corpo", {0: (0, 0, 0), 0.05: (-12, 0, 4), 0.2: (5, 0, -2), 0.4: (-2, 0, 1), 0.7: (0, 0, 0)})
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.05: (-14, 0, 0), 0.22: (8, 0, 0), 0.42: (-2, 0, 0), 0.7: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.05: (-12, 8, 10), 0.25: (6, -4, -4), 0.45: (-2, 0, 1), 0.7: (0, 0, 0)})
        self._bico(a, {0: 0, 0.05: 22, 0.25: 8, 0.4: 0, 0.7: 0})
        self._asas(a, {0: (0, 0, 0), 0.05: (0, 0, -22), 0.25: (0, 0, 6), 0.45: (0, 0, -2), 0.7: (0, 0, 0)})
        self._rot(a, "cauda", {0: (0, 0, 0), 0.06: (-14, 0, 0), 0.25: (8, 0, 0), 0.45: (-3, 0, 0), 0.7: (0, 0, 0)})
        self._rot(a, "crista", {0: (0, 0, 0), 0.08: (-10, 0, 6), 0.28: (8, 0, -4), 0.5: (-2, 0, 1), 0.7: (0, 0, 0)})
        self.fechar_olhos_breve(a, 0.02, 0.4)
        return a

    @staticmethod
    def _matriz(rot_arquivo):
        """Rotação do arquivo (graus) -> matriz no espaço do Blockbench (o mesmo da prévia): Rz·Ry·Rx de (-x, -y, z)."""
        a, b, c = (math.radians(v) for v in (-rot_arquivo[0], -rot_arquivo[1], rot_arquivo[2]))
        Rx = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
        Ry = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
        Rz = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
        return Rz @ Ry @ Rx

    def _preso_ao_corpo(self, osso, pos_corpo, rot_corpo):
        """Posição (arquivo) que um osso RAIZ (perna) precisa para continuar preso ao corpo quando o corpo gira em
        torno do próprio pivô: p = p_corpo + (I - R)(pivô_corpo - pivô_osso)."""
        c = self.o("corpo")
        pc, po = np.array(self.r.ossos[c]["pivo"]), np.array(self.r.ossos[osso]["pivo"])
        p_bb = np.array([-pos_corpo[0], pos_corpo[1], pos_corpo[2]]) + (np.eye(3) - self._matriz(rot_corpo)) @ (pc - po)
        return (float(-p_bb[0]), float(p_bb[1]), float(p_bb[2]))

    def _chao(self, rot_corpo):
        """Quanto descer o corpo (girado) para a parte mais baixa dele encostar no chão (y = 0)."""
        c = self.o("corpo"); o = self.r.ossos[c]; piv = np.array(o["pivo"]); R = self._matriz(rot_corpo)
        ys = []
        for cubo in o["cubos"]:
            for x in (cubo["de"][0], cubo["ate"][0]):
                for y in (cubo["de"][1], cubo["ate"][1]):
                    for z in (cubo["de"][2], cubo["ate"][2]):
                        ys.append((piv + R @ (np.array([x, y, z]) - piv))[1])
        return -min(ys) if ys else -0.5 * self.r.quadril

    def faint(self):
        """Desmaio: cambaleia, fecha os olhos, desaba de lado e quica de leve; termina parado (o Java segura o último
        quadro e prolonga a morte para a queda ser vista). As pernas (raízes) seguem o corpo presas no quadril. 2,0 s."""
        a = self.nova("faint", 2.0, laco=False); L = self.r.quadril
        rots = {0: (0, 0, 0), 0.2: (4, 0, -8), 0.4: (6, 0, 9), 0.55: (8, 0, 2), 0.85: (10, 0, 80), 0.95: (10, 0, 86),
                1.08: (9, 0, 76), 1.22: CAIDO["corpo"], 2.0: CAIDO["corpo"]}
        deitado = self._chao(CAIDO["corpo"])
        desc = {0: 0, 0.2: 0, 0.4: -0.03 * L, 0.55: -0.06 * L, 0.85: deitado * 0.9, 0.95: deitado, 1.08: deitado * 0.88, 1.22: deitado, 2.0: deitado}
        c = self.o("corpo")
        posc = {t: (0, desc[t], 0) for t in rots}
        if self.tem(c):
            a.rot_chaves(c, self.comp_chaves(c, rots)); a.pos_chaves(c, posc)
        dobra = {0: 0, 0.2: 0, 0.4: -6, 0.55: -12, 0.85: -30, 0.95: -34, 1.08: -28, 1.22: CAIDO["dobra"], 2.0: CAIDO["dobra"]}
        raizes = list(self.r.pernas.values()) + [m for g in self.r.pernas_q.values() for m in g.values()]
        for n in raizes:
            a.pos_chaves(n, {t: self._preso_ao_corpo(n, posc[t], rots[t]) for t in rots})
            a.rot_chaves(n, self.comp_chaves(n, {t: (rots[t][0] + dobra[t], rots[t][1], rots[t][2]) for t in rots}))
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.2: (8, 6, 0), 0.4: (14, -8, 0), 0.85: (30, 0, -10), 1.0: (36, 0, -14), 1.15: (32, 0, -12), 2.0: CAIDO["pescoco"]})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.2: (6, -10, 8), 0.4: (10, 10, -8), 0.85: (16, 0, -18), 1.0: CAIDO["cabeca"], 2.0: CAIDO["cabeca"]})
        self._bico(a, {0: 0, 0.6: 0, 0.9: CAIDO["bico"], 2.0: CAIDO["bico"]})
        self._asas(a, {0: (0, 0, 0), 0.4: (0, 0, -14), 0.85: (0, 0, -32), 1.0: (0, 0, -22), 1.15: CAIDO["asas"], 2.0: CAIDO["asas"]})
        self._rot(a, "cauda", {0: (0, 0, 0), 0.85: (10, 0, 8), 1.05: (18, 0, 12), 2.0: CAIDO["cauda"]})
        for _, n in self.r.palpebras.items():
            v = self._palpebra(n)
            a.pos_chaves(n, {0: ("degrau", (0, 0, 0), (0, 0, 0)), 0.3: ("degrau", (0, 0, 0), v), 0.42: ("degrau", v, (0, 0, 0)),
                             0.55: ("degrau", (0, 0, 0), v), 2.0: v}, "linear")
        return a

    def levantar(self):
        """Levanta do desmaio e sacode as penas. Começa parado na pose em que o 'faint' termina (CAIDO), abre os olhos, põe-se
        em pé do jeito dele (LEVANTA), cambaleia de tontura, estufa, chacoalha do corpo à crista e acaba na pose neutra, com
        o peito para a frente. 3,2 s."""
        FIM = 3.2
        a = self.nova("levantar", FIM, laco=False); L = self.r.quadril; jeito = LEVANTA[self.p.levanta]
        em_pe = jeito[-1][0]; pesado = self.p.levanta == "balanco"
        s0, s1 = em_pe + 0.1, em_pe + 0.88                     # começo e fim do chacoalho
        vel, amp = (1080, 6) if pesado else (1440, 9)
        def treme(k, fase): return f"math.sin(q.anim_time*{vel}-{fase})*{estilo._fmt(amp * k)}"
        def sacode(pontos, x=0, y=None, z=None):
            """Junta aos pontos o chacoalho entre s0 e s1 (expressões iguais nas duas pontas) e a volta amortecida."""
            v = (x, y if y is not None else 0, z if z is not None else 0)
            return {**pontos, s0: (0, 0, 0), s0 + 0.06: v, s1: v, s1 + 0.1: (0, 0, 0)}

        c = self.o("corpo")
        rots = {t: (incl, 0, tombo) for t, incl, tombo, *_ in jeito}
        y = {t: apoio * self._chao(rots[t]) + salto * L for t, _, _, apoio, salto, *_ in jeito}
        depois = {s1 + 0.24: (-5, 0, 0), s1 + 0.46: (1.5, 0, 0), FIM: (0, 0, 0)}   # assenta com o peito para a frente
        if self.tem(c):
            a.rot_chaves(c, self.comp_chaves(c, {**sacode(rots, z=treme(1, 0)), **depois}))
            a.pos_chaves(c, {**{t: (0, v, 0) for t, v in y.items()}, FIM: (0, 0, 0)})
            a.esc_chaves(c, {0: (1, 1, 1), em_pe: (1, 1, 1), s0 + 0.04: (1.08, 1.05, 1.08), s1: (1.06, 1.04, 1.06), s1 + 0.12: (0.98, 1.0, 0.98),
                             s1 + 0.28: (1.02, 1.02, 1.03), FIM: (1, 1, 1)})
        for n in list(self.r.pernas.values()) + [m for g in self.r.pernas_q.values() for m in g.values()]:
            pos, rot = {}, {}
            for t, incl, tombo, _, _, preso, dobra, _ in jeito:
                p = self._preso_ao_corpo(n, (0, y[t], 0), rots[t])
                pos[t] = tuple(preso * p[k] + (1 - preso) * (max(y[t], 0) if k == 1 else 0) for k in range(3))
                rot[t] = (preso * (incl + dobra), 0, preso * tombo)
            a.pos_chaves(n, {**pos, FIM: (0, 0, 0)}); a.rot_chaves(n, self.comp_chaves(n, {**rot, FIM: (0, 0, 0)}))

        # cabeça e pescoço: moles até acordar; depois endireitam antes do corpo, contra o tombo dele, e ficam tontos em pé
        pescoco, cabeca = {}, {}
        tontura = [(0, 0), (12, 7), (-14, -9), (10, 6), (0, 0)]                     # giro e inclinação da cabeça, do pouso em diante
        for i, (t, incl, tombo, _, _, _, _, vivo) in enumerate(jeito):
            ty, tz = tontura[max(0, i - len(jeito) + len(tontura))]
            mira = (-0.35 * incl + (8 if y[t] < 0 and vivo == 1 else 0), ty * 0.4, -0.45 * tombo)
            pescoco[t] = tuple(CAIDO["pescoco"][k] + (mira[k] - CAIDO["pescoco"][k]) * vivo for k in range(3))
            mira = (-0.6 * incl, ty, -0.4 * tombo + tz)
            cabeca[t] = tuple(CAIDO["cabeca"][k] + (mira[k] - CAIDO["cabeca"][k]) * vivo for k in range(3))
        self._rot(a, "pescoco", {**sacode(pescoco, z=treme(-1.1, 60)), s1 + 0.26: (-7, 0, 0), s1 + 0.48: (2, 0, 0), FIM: (0, 0, 0)})
        self._rot(a, "cabeca", {**sacode(cabeca, y=treme(1.4, 90), z=treme(-0.5, 60)), s1 + 0.28: (-6, 0, 0), s1 + 0.5: (2, 0, 0), FIM: (0, 0, 0)})
        pousa = next(t for t, *_, preso, _, _ in jeito if preso == 0)               # os pés chegam ao chão
        solta = jeito[2][0]                                                         # o fim do primeiro esforço
        self._bico(a, {0: CAIDO["bico"], 0.42: CAIDO["bico"], solta: 2, (solta + pousa) / 2: 20, pousa: 0, s0: 0, s0 + 0.1: 8, s1: 6, s1 + 0.1: 0, FIM: 0})
        zumbe = "math.sin(q.anim_time*3600)*16"
        if self.p.levanta == "voo":
            asas = {0: CAIDO["asas"], 0.42: CAIDO["asas"], 0.5: (0, 0, f"-28+{zumbe}"), pousa: (0, 0, f"-34+{zumbe}"), em_pe: (0, 0, f"-10+{zumbe}")}
        else:
            asas = {0: CAIDO["asas"], 0.42: CAIDO["asas"], solta: (4, 0, -10), (solta + pousa) / 2: (0, 0, -66), pousa - 0.06: (0, 0, -8),
                    pousa + 0.1: (0, 0, -48), pousa + 0.28: (0, 0, -20), pousa + 0.42: (0, 0, -32), em_pe: (0, 0, -6)}
        self._asas(a, {**asas, s0 + 0.04: (0, 0, -20), s0 + 0.1: (0, 0, f"-20+math.sin(q.anim_time*{2 * vel})*{estilo._fmt(amp * 1.1)}"),
                       s1: (0, 0, f"-16+math.sin(q.anim_time*{2 * vel})*{estilo._fmt(amp * 1.1)}"), s1 + 0.16: (0, 0, 5), s1 + 0.34: (0, 0, -4), FIM: (0, 0, 0)})
        self._rot(a, "cauda", {**sacode({0: CAIDO["cauda"], 0.42: CAIDO["cauda"], solta: (6, 0, 6), (solta + pousa) / 2: (-16, 0, 0), pousa: (12, 0, 0),
                                         pousa + 0.2: (-6, 0, 0), em_pe: (0, 0, 0)}, y=treme(1.5, 120)), s1 + 0.26: (-9, 0, 0), s1 + 0.5: (3, 0, 0), FIM: (0, 0, 0)})
        self._rot(a, "crista", {**sacode({0: (0, 0, 0), 0.42: (0, 0, 0), solta: (6, 0, 0), pousa - 0.1: (-8, 0, 0), pousa: (10, 0, 0), pousa + 0.18: (-6, 0, 5),
                                          em_pe: (0, 0, 0)}, z=treme(1.3, 150)), s1 + 0.3: (-6, 0, 0), s1 + 0.5: (2, 0, 0), FIM: (0, 0, 0)})
        self._rot(a, "barbela", {**sacode({0: (0, 0, 0), em_pe: (0, 0, 0)}, z=treme(1.6, 170)), FIM: (0, 0, 0)})
        for _, n in self.r.palpebras.items():
            v, z = self._palpebra(n), (0, 0, 0)
            pares = self.olhos_do_levantar()
            a.pos_chaves(n, {t: ("degrau", v if pares[max(0, i - 1)][1] else z, v if fecha else z) for i, (t, fecha) in enumerate(pares)}, "linear")
        return a

    def olhos_do_levantar(self):
        """[(tempo, 1 fechado | 0 aberto)] do 'levantar': abre com esforço, pisca de tontura e fecha enquanto chacoalha."""
        em_pe = LEVANTA[self.p.levanta][-1][0]
        return [(0, 1), (0.5, 0), (0.6, 1), (0.72, 0), (em_pe - 0.36, 1), (em_pe - 0.26, 0), (em_pe + 0.1, 1), (em_pe + 0.92, 0), (3.2, 0)]

    # ================================================================== manias (quirks) do parado
    def quirk_ciscar(self):
        """Cisca o chão com um pé (duas raspadas para trás) e dá uma bicada no chão. 2,4 s."""
        a = self.nova("quirk_ciscar", 2.4, laco=False); L = self.r.quadril
        pe = self.r.pernas.get(-1) or self.r.pernas.get(1)
        if pe:
            a.rot_chaves(pe, self.comp_chaves(pe, {0: (0, 0, 0), 0.25: (-22, 0, 0), 0.42: (30, 0, 0), 0.62: (-20, 0, 0), 0.8: (30, 0, 0), 1.0: (0, 0, 0), 2.4: (0, 0, 0)}))
            a.pos_chaves(pe, {0: (0, 0, 0), 0.25: (0, 0.12 * L, 0), 0.42: (0, 0, 0), 0.62: (0, 0.12 * L, 0), 0.8: (0, 0, 0), 2.4: (0, 0, 0)})
        self._rot(a, "corpo", {0: (0, 0, 0), 0.3: (6, 0, 3), 0.9: (6, 0, -2), 1.22: (24, 0, 0), 1.6: (28, 0, 0), 1.78: (8, 0, 0), 2.4: (0, 0, 0)})
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.4: (10, 0, 0), 1.0: (12, 0, 0), 1.25: (50, 0, 0), 1.33: (68, 0, 0), 1.41: (54, 0, 0), 1.49: (68, 0, 0),
                                 1.57: (56, 0, 0), 1.75: (16, 0, 0), 2.4: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.4: (18, 14, 8), 1.0: (20, -10, -6), 1.3: (22, 0, 0), 1.6: (20, 0, 0), 1.8: (8, 12, 10), 2.1: (4, 0, 0), 2.4: (0, 0, 0)})
        self._bico(a, {0: 0, 1.29: 0, 1.33: 18, 1.37: 0, 1.45: 18, 1.49: 0, 2.4: 0})
        self._rot(a, "cauda", {0: (0, 0, 0), 1.3: (-10, 0, 0), 1.7: (-6, 0, 0), 2.4: (0, 0, 0)})
        return a

    def quirk_sacudir(self):
        """Sacode e arruma as penas: estufa, chacoalha rápido (4 Hz) e assenta. 1,3 s."""
        a = self.nova("quirk_sacudir", 1.3, laco=False)
        chac = "math.sin(q.anim_time*1440)*7"
        c = self.o("corpo")
        if self.tem(c): a.esc_chaves(c, {0: (1, 1, 1), 0.2: (1.07, 1.05, 1.07), 0.8: (1.06, 1.04, 1.06), 1.05: (0.99, 1.0, 0.99), 1.3: (1, 1, 1)})
        self._rot(a, "corpo", {0: (0, 0, 0), 0.2: (0, 0, 0), 0.25: (0, 0, chac), 0.8: (0, 0, chac), 0.9: (0, 0, 0), 1.3: (0, 0, 0)})
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.25: (0, 0, "math.sin(q.anim_time*1440-60)*-9"), 0.8: (0, 0, "math.sin(q.anim_time*1440-60)*-9"), 0.95: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.25: (0, "math.sin(q.anim_time*1440-90)*10", 0), 0.85: (0, "math.sin(q.anim_time*1440-90)*10", 0), 1.0: (0, 0, 0)})
        self._asas(a, {0: (0, 0, 0), 0.2: (0, 0, -16), 0.3: (0, 0, "-16+math.sin(q.anim_time*2880)*8"), 0.8: (0, 0, "-14+math.sin(q.anim_time*2880)*8"), 1.0: (0, 0, 2), 1.3: (0, 0, 0)})
        self._rot(a, "cauda", {0: (0, 0, 0), 0.25: (0, "math.sin(q.anim_time*1440-120)*12", 0), 0.85: (0, "math.sin(q.anim_time*1440-120)*12", 0), 1.0: (0, 0, 0)})
        self._rot(a, "crista", {0: (0, 0, 0), 0.25: (0, 0, "math.sin(q.anim_time*1440-150)*10"), 0.9: (0, 0, "math.sin(q.anim_time*1440-150)*10"), 1.1: (0, 0, 0)})
        return a

    def quirk_olhar(self):
        """Olha para um lado, inclina a cabeça (olho de ave mira de lado), olha para o outro. 3,0 s."""
        a = self.nova("quirk_olhar", 3.0, laco=False)
        self._rot(a, "pescoco", {0: (0, 0, 0), 0.35: (0, 16, 0), 1.2: (0, 18, 0), 1.55: (0, -14, 0), 2.4: (0, -16, 0), 3.0: (0, 0, 0)})
        self._rot(a, "cabeca", {0: (0, 0, 0), 0.3: (0, 24, 0), 0.6: (-4, 26, 16), 1.2: (-4, 26, 18), 1.5: (0, -20, 0), 1.85: (-2, -24, -14), 2.4: (-2, -24, -14), 3.0: (0, 0, 0)})
        self.fechar_olhos_breve(a, 1.32, 1.48)   # pisca ao virar a cabeça, como gente e ave fazem
        return a

    # ================================================================== voo
    def _batida(self, D, amp_cima, amp_baixo):
        """Uma batida de asa (asa esquerda real): sobe devagar, desce forte. Keyframes de um ciclo."""
        return {0: (0, 0, amp_cima), 0.35 * D: (4, 0, amp_baixo * 0.2), 0.5 * D: (6, 0, amp_baixo), 0.7 * D: (2, 0, amp_baixo * 0.4), D: (0, 0, amp_cima)}

    def air_idle(self):
        """Pairando: corpo quase em pé, batidas fortes; o corpo sobe na descida da asa; pernas penduradas."""
        D = round(0.9 * (0.8 + 0.4 * self.p.peso), 2); a = self.nova("air_idle", D); U = self.U
        for lado, n in self.r.asas.items(): a.rot_chaves(n, {t: espelhar(v, lado) for t, v in self._batida(D, -70, 45).items()})
        for lado, n in self.r.asas2.items(): a.rot(n, *espelhar((0, onda(12, D, 1, 60, base=-10), onda(18, D, 1, 70)), lado))
        for lado, n in self.r.asas3.items(): a.rot(n, *espelhar((0, onda(8, D, 1, 100, base=-6), onda(14, D, 1, 110)), lado))
        c = self.o("corpo")
        a.pos(c, 0, onda(1.4 * U, D, 1, 160, base=0.6 * U), 0)
        a.rot(c, onda(3, D, 1, 150, base=-12), 0, 0)
        for n in self.r.pernas.values(): a.rot(n, onda(4, D, 1, 200, base=22), 0, 0); a.pos(n, 0, onda(1.4 * U, D, 1, 160, base=0.6 * U), 0)
        a.rot(self.o("pescoco"), onda(3, D, 1, 190, base=-4), 0, 0)
        a.rot(self.o("cabeca"), onda(-3, D, 1, 190, base=12), 0, 0)
        if self.tem(self.o("cauda")): a.rot(self.o("cauda"), onda(6, D, 1, 210, base=6), 0, 0)
        self.cadeias(a, D, 1, 7.0, passo_fase=40, base_fase=200)
        return a

    def air_fly(self):
        """Voando: corpo deitado para a frente, pescoço esticado, pés recolhidos para trás, batidas mais rápidas."""
        D = round(0.6 * (0.8 + 0.4 * self.p.peso), 2); a = self.nova("air_fly", D); U = self.U
        for lado, n in self.r.asas.items(): a.rot_chaves(n, {t: espelhar(v, lado) for t, v in self._batida(D, -55, 40).items()})
        for lado, n in self.r.asas2.items(): a.rot(n, *espelhar((0, onda(10, D, 1, 60, base=-6), onda(14, D, 1, 70)), lado))
        for lado, n in self.r.asas3.items(): a.rot(n, *espelhar((0, onda(7, D, 1, 100, base=-4), onda(10, D, 1, 110)), lado))
        c = self.o("corpo")
        a.pos(c, 0, onda(0.8 * U, D, 1, 160), 0)
        a.rot(c, onda(2, D, 1, 150, base=38), 0, 0)
        for n in self.r.pernas.values(): a.rot(n, 70, 0, 0); a.pos(n, 0, onda(0.8 * U, D, 1, 160, base=0.25 * self.r.quadril), 0.15 * self.r.quadril)
        a.rot(self.o("pescoco"), onda(2, D, 1, 190, base=-20), 0, 0)
        a.rot(self.o("cabeca"), onda(-2, D, 1, 190, base=-14), 0, 0)
        if self.tem(self.o("cauda")): a.rot(self.o("cauda"), onda(4, D, 1, 210, base=-24), 0, 0)
        self.cadeias(a, D, 1, 5.0, passo_fase=35, base_fase=200)
        return a

    def esvoacar(self):
        """O voo curto de quem não é de voar: batidas ligeiras e largas, o corpo quase em pé e as pernas remando no ar."""
        D = round(0.3 * (0.8 + 0.5 * self.p.peso), 2); a = self.nova("esvoacar", D); U = self.U
        for lado, n in self.r.asas.items(): a.rot_chaves(n, {t: espelhar(v, lado) for t, v in self._batida(D, -112, -14).items()})
        for lado, n in self.r.asas2.items(): a.rot(n, *espelhar((0, onda(10, D, 1, 60, base=-6), onda(18, D, 1, 70)), lado))
        for lado, n in self.r.asas3.items(): a.rot(n, *espelhar((0, onda(7, D, 1, 100, base=-4), onda(14, D, 1, 110)), lado))
        for n in self.r.asas_inseto:
            if "_brilho" not in n: a.rot(n, *espelhar((0, onda(10, D, 1, 0), onda(24, D, 1, 20)), self.r.lado(n)))
        c = self.o("corpo")
        a.pos(c, 0, onda(1.2 * U, D, 1, 160), 0)
        a.rot(c, onda(2, D, 1, 150, base=14), 0, 0)
        for lado, n in self.r.pernas.items(): a.rot(n, onda(16, D, 1, 90 + 90 * lado, base=30), 0, 0); a.pos(n, 0, onda(1.2 * U, D, 1, 160), 0)
        a.rot(self.o("pescoco"), onda(2, D, 1, 190, base=6), 0, 0)
        a.rot(self.o("cabeca"), onda(-2, D, 1, 190, base=-14), 0, 0)
        if self.tem(self.o("cauda")): a.rot(self.o("cauda"), onda(5, D, 1, 210, base=-10), 0, 0)
        self.cadeias(a, D, 1, 4.0, passo_fase=35, base_fase=200)
        return a

    def air_glide(self):
        """Planando: asas abertas paradas, só balanço lento e o vento nas penas."""
        D = 4.0; a = self.nova("air_glide", D); U = self.U
        for lado, n in self.r.asas.items(): a.rot(n, *espelhar((onda(1.5, D, 1, 0, base=4), 0, onda(3, D, 1, 30, base=-40)), lado))
        c = self.o("corpo")
        a.pos(c, onda(0.6 * U, D, 1, 0), onda(0.4 * U, D, 2, 0), 0)
        a.rot(c, onda(1, D, 2, 40, base=38), 0, onda(4, D, 1, 0))
        for n in self.r.pernas.values(): a.rot(n, 70, 0, 0); a.pos(n, 0, 0.25 * self.r.quadril, 0.15 * self.r.quadril)
        a.rot(self.o("pescoco"), -20, 0, onda(-2, D, 1, 30))
        a.rot(self.o("cabeca"), -14, onda(3, D, 1, 60), onda(-3, D, 1, 40))
        if self.tem(self.o("cauda")): a.rot(self.o("cauda"), onda(2, D, 2, 60, base=-24), onda(4, D, 1, 40), 0)
        self.cadeias(a, D, 2, 3.0, passo_fase=30)
        return a

    # ================================================================== tudo
    def todas(self):
        self.anims = []
        for f in (self.idle, self.walk, self.run, self.battle_idle, self.sleep, self.blink, self.cry, self.physical,
                  self.special, self.status, self.recoil, self.faint, self.levantar, self.quirk_ciscar, self.quirk_sacudir, self.quirk_olhar,
                  self.nota, self.desafina):
            f()
        if self.p.voador:
            for f in (self.air_idle, self.air_fly, self.air_glide): f()
        # tira ossos que não existem neste modelo (o GeckoLib ignoraria, mas o arquivo fica limpo)
        for a in self.anims:
            a.ossos = {n: c for n, c in a.ossos.items() if n and self.r.tem(n)}
            if a.nome in ADITIVAS:   # canal de rotação ausente num osso com repouso: o GeckoLib subtrairia o repouso
                for n, canais in a.ossos.items():
                    rx, ry, rz = self.r.repouso(n)
                    if "rotation" not in canais and abs(rx) + abs(ry) + abs(rz) > 1e-6: a.rot(n, rx, ry, rz)
        return self.anims
