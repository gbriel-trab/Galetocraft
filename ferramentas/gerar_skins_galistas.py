"""Gera as quatro aparências do galista de passagem (PROVISÓRIAS: o dono ainda vai aprovar).

Gente simples do Nordeste, em roupa de viagem: camisa, saia ou calça, chapéu de couro ou de palha de feira, alforje no
ombro, cabaça de água e chinelo. Nada de fantasia junina, remendo ou dente pintado.

  vaqueiro  senhor de bigode grisalho, chapéu e colete de couro
  feirante  moço de barba curta, chapéu de palha, manga curta e calça dobrada
  tropeira  mulher de cabelo cacheado preso, chapéu de couro, blusa de barro e lenço no pescoço
  madrinha  senhora de coque branco, chapéu de palha, xale de crochê e saia comprida

A folha tem 128×128. O canto de cima à esquerda (64×64) é a pele normal de jogador; o resto são as peças a mais do modelo
(client/galista/GalistaModelo), nas posições de CAIXAS. Mudou uma posição aqui, muda lá.

Uso: python3 ferramentas/gerar_skins_galistas.py
Saída: assets/galetocraft/textures/entity/galista/<id>.png
"""
import random
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parents[1]
SAIDA = RAIZ / "galetocraft/src/main/resources/assets/galetocraft/textures/entity/galista"

# peça: canto na folha (u, v) e tamanho (largura, altura, fundo). Braço de mulher tem 3 de largura.
CAIXAS = {
    "cabeca": (0, 0, 8, 8, 8), "cabelo": (32, 0, 8, 8, 8),
    "corpo": (16, 16, 8, 12, 4), "casaco": (16, 32, 8, 12, 4),
    "braco_d": (40, 16, 4, 12, 4), "manga_d": (40, 32, 4, 12, 4), "braco_e": (32, 48, 4, 12, 4), "manga_e": (48, 48, 4, 12, 4),
    "perna_d": (0, 16, 4, 12, 4), "calca_d": (0, 32, 4, 12, 4), "perna_e": (16, 48, 4, 12, 4), "calca_e": (0, 48, 4, 12, 4),
    "aba_1": (64, 0, 16, 1, 8), "aba_2": (64, 9, 12, 1, 12), "aba_3": (64, 22, 8, 1, 16), "copa": (64, 39, 9, 4, 9), "topo": (100, 39, 7, 1, 7),
    "aba_virada": (100, 47, 1, 1, 7), "coque": (64, 52, 4, 4, 3), "cacho": (64, 52, 7, 5, 4), "cacho_baixo": (86, 57, 5, 3, 3),
    "saia_1": (0, 64, 9, 4, 5), "saia_2": (0, 73, 10, 4, 7), "saia_3": (0, 84, 11, 4, 8),
    "bolsa": (64, 64, 4, 5, 2), "tampa": (76, 64, 4, 2, 2), "alca": (88, 64, 2, 1, 5), "tira": (102, 64, 2, 6, 1),
    "cabaca": (64, 72, 3, 3, 3), "cabaca_cima": (76, 72, 2, 2, 2), "rolha": (84, 72, 1, 1, 1),
}
# a aba do chapéu são três caixas em cruz, para ficar redonda; a do chapéu de couro é menor
ABA_COURO = {"aba_1": (13, 1, 7), "aba_2": (11, 1, 11), "aba_3": (7, 1, 13)}
LADOS = ("frente", "tras", "direita", "esquerda", "cima", "baixo")


def clarear(cor, k):
    """Puxa para a luz (k > 0, creme) ou para a sombra (k < 0, marrom arroxeado)."""
    alvo = (255, 240, 208) if k > 0 else (38, 20, 26)
    k = abs(k)
    return tuple(round(c + (a - c) * k) for c, a in zip(cor[:3], alvo))


class Pele:
    def __init__(self, nome, fino=False, couro=False):
        self.nome, self.fino, self.couro, self.sorte = nome, fino, couro, random.Random(nome)
        self.img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
        self.px = self.img.load()

    def medida(self, peca):
        u, v, w, h, d = CAIXAS[peca]
        if self.couro and peca in ABA_COURO:
            w, h, d = ABA_COURO[peca]
        return u, v, (3 if self.fino and peca[:5] in ("braco", "manga") else w), h, d

    def face(self, peca, lado):
        """(x, y, largura, altura) desta face na folha. Na frente, a esquerda da imagem é a direita da pessoa."""
        u, v, w, h, d = self.medida(peca)
        return {"cima": (u + d, v, w, d), "baixo": (u + d + w, v, w, d), "direita": (u, v + d, d, h), "frente": (u + d, v + d, w, h),
                "esquerda": (u + d + w, v + d, d, h), "tras": (u + 2 * d + w, v + d, w, h)}[lado]

    def ponto(self, peca, lado, x, y, cor):
        fx, fy, w, h = self.face(peca, lado)
        if 0 <= x < w and 0 <= y < h:
            self.px[fx + x, fy + y] = (*cor[:3], 255) if cor else (0, 0, 0, 0)

    def pintar(self, peca, lado, cor, y0=0, y1=99, x0=0, x1=99, grao=0.035, volume=0.10):
        """Preenche um pedaço da face com luz de cima, bordas mais escuras e um grão leve, como pano ou pele."""
        _, _, w, h = self.face(peca, lado)
        alto = self.medida(peca)[3]
        fundo = {"direita": -0.05, "esquerda": -0.05, "tras": -0.03, "baixo": -0.22, "cima": 0.05}.get(lado, 0)
        for y in range(max(0, y0), min(h, y1 + 1)):
            for x in range(max(0, x0), min(w, x1 + 1)):
                k = fundo + self.sorte.uniform(-grao, grao)
                if lado not in ("cima", "baixo"):
                    k += volume * (0.5 - y / max(1, alto - 1)) - (0.05 if x in (0, w - 1) and w > 2 else 0)
                self.ponto(peca, lado, x, y, clarear(cor, k))

    def tudo(self, peca, cor, y0=0, y1=99, **mais):
        """As seis faces (as de cima e de baixo só quando a faixa encosta nelas)."""
        h = self.medida(peca)[3]
        for lado in LADOS:
            if lado == "cima" and y0 > 0 or lado == "baixo" and y1 < h - 1:
                continue
            if lado in ("cima", "baixo"):
                self.pintar(peca, lado, cor, **mais)
            else:
                self.pintar(peca, lado, cor, y0, y1, **mais)

    def volta(self, peca, y, cor, k=0.0):
        """Uma linha em volta da peça."""
        for lado in ("direita", "frente", "esquerda", "tras"):
            for x in range(self.face(peca, lado)[2]):
                self.ponto(peca, lado, x, y, clarear(cor, k + self.sorte.uniform(-0.02, 0.02)))

    def salvar(self):
        SAIDA.mkdir(parents=True, exist_ok=True)
        self.img.save(SAIDA / f"{self.nome}.png", optimize=True)

    # ---- corpo ----

    def rosto(self, pele, olho, sobrancelha, boca, idade=0, bochecha=None):
        """Olhos de dois pixels (branco e íris), nariz de sombra, boca discreta. idade > 0: rugas finas."""
        self.tudo("cabeca", pele, volume=0.06)
        f = lambda x, y, c: self.ponto("cabeca", "frente", x, y, c)
        for x in range(8):  # sombra da aba na testa
            f(x, 1, clarear(pele, -0.20))
            f(x, 2, clarear(pele, -0.10))
        for lado in ("direita", "esquerda"):
            for x in range(8):
                self.ponto("cabeca", lado, x, 1, clarear(pele, -0.24))
        branco = clarear((236, 228, 214), -0.04)
        for x, dentro in ((1, 2), (6, 5)):
            f(x, 4, branco)
            f(dentro, 4, olho)
            f(x, 3, sobrancelha)
            f(dentro, 3, tuple((s + 2 * c) // 3 for s, c in zip(sobrancelha, pele)))  # leve por dentro: cara de amigo
        f(3, 4, clarear(pele, 0.06)), f(4, 4, clarear(pele, 0.03))
        f(3, 5, clarear(pele, -0.13)), f(4, 5, clarear(pele, -0.17))
        for x in (3, 4):
            f(x, 6, boca)
        f(2, 6, clarear(boca, 0.12)), f(5, 6, clarear(boca, 0.12))
        if bochecha:
            f(1, 5, bochecha), f(6, 5, bochecha)
        if idade:
            f(1, 5, clarear(pele, -0.11)), f(6, 5, clarear(pele, -0.11))
            f(0, 4, clarear(pele, -0.10)), f(7, 4, clarear(pele, -0.10))
        for x in range(8):  # queixo
            f(x, 7, clarear(pele, -0.08 if 0 < x < 7 else -0.14))
        for lado, x in (("direita", 4), ("esquerda", 3)):  # orelha
            self.ponto("cabeca", lado, x, 4, clarear(pele, 0.04))
            self.ponto("cabeca", lado, x, 5, clarear(pele, -0.12))

    def cabelo_liso(self, cor, ate, frente=1):
        """Cabelo curto, na própria cabeça: atrás e dos lados até a linha ``ate``, com a costeleta na frente da orelha."""
        self.pintar("cabeca", "cima", cor)
        self.pintar("cabeca", "tras", cor, 0, ate, grao=0.06)
        self.pintar("cabeca", "direita", cor, 0, ate, 0, 4, grao=0.06)
        self.pintar("cabeca", "esquerda", cor, 0, ate, 3, 7, grao=0.06)
        for lado, xs in (("direita", (5, 6, 7)), ("esquerda", (2, 1, 0))):
            for i, x in enumerate(xs):
                for y in range(0, 4 - i):
                    self.ponto("cabeca", lado, x, y, clarear(cor, self.sorte.uniform(-0.05, 0.05)))
        for x in range(8):
            for y in range(frente):
                self.ponto("cabeca", "frente", x, y, clarear(cor, self.sorte.uniform(-0.05, 0.05)))
        for x in (0, 7):
            for y in range(1, 4):
                self.ponto("cabeca", "frente", x, y, clarear(cor, self.sorte.uniform(-0.05, 0.05)))

    def cacheado(self, peca, lado, cor, x0=0, x1=99, y0=0, y1=99):
        """Cachos: manchas de luz e sombra em xadrez torto."""
        _, _, w, h = self.face(peca, lado)
        for y in range(max(0, y0), min(h, y1 + 1)):
            for x in range(max(0, x0), min(w, x1 + 1)):
                onda = ((x + (y // 2) % 2 * 2) // 2 + y // 2) % 2
                self.ponto(peca, lado, x, y, clarear(cor, (0.13 if onda and y % 2 == 0 else -0.10) + self.sorte.uniform(-0.05, 0.05)))

    def bracos(self, pele, manga, ate, barra=None):
        """Braços de pele com manga até a linha ``ate`` (0 = ombro); a barra dobrada fica em relevo."""
        for b, m in (("braco_d", "manga_d"), ("braco_e", "manga_e")):
            self.tudo(b, pele, volume=0.08)
            self.tudo(b, manga, 0, ate)
            self.volta(b, ate + 1, pele, -0.16)  # sombra da manga no braço
            if barra:
                for y in (ate - 1, ate):
                    self.volta(m, y, barra, 0.05 if y < ate else -0.10)
            for lado in ("frente", "tras"):  # dobras do pano no cotovelo
                w = self.face(b, lado)[2]
                if ate > 5:
                    self.ponto(b, lado, w - 1, 5, clarear(manga, -0.16))
                    self.ponto(b, lado, w - 2, 6, clarear(manga, -0.12))
            w = self.face(b, "frente")[2]
            for lado in ("frente", "tras"):  # dedos
                for x in range(w):
                    self.ponto(b, lado, x, 11, clarear(pele, -0.16 if x % 2 else -0.04))

    def pernas(self, calca, pele, sola, tira, ate=9, barra=None):
        """Calça até a linha ``ate``, canela de fora e chinelo de tiras."""
        for p, c in (("perna_d", "calca_d"), ("perna_e", "calca_e")):
            self.tudo(p, calca, 0, ate)
            for y in range(ate + 1, 12):
                self.volta(p, y, pele, -0.02 - 0.03 * (y - ate))
            for lado in ("frente", "tras"):  # vinco e dobra do joelho
                self.ponto(p, lado, 1, 5, clarear(calca, -0.14))
                self.ponto(p, lado, 2, 5, clarear(calca, -0.10))
                self.ponto(p, lado, 1 if p.endswith("d") else 2, 4, clarear(calca, 0.09))
            if barra:
                for y in (ate - 1, ate):
                    self.volta(c, y, barra, 0.08 if y < ate else -0.08)
            self.chinelo(p, pele, sola, tira)

    def chinelo(self, p, pele, sola, tira):
        self.volta(p, 11, sola)
        self.pintar(p, "baixo", sola)
        for x in range(4):  # dedos, e as tiras em V saindo do meio
            self.ponto(p, "frente", x, 10, clarear(pele, -0.02 if x % 2 else 0.07))
        self.ponto(p, "frente", 1, 9, tira), self.ponto(p, "frente", 2, 9, tira)
        self.ponto(p, "frente", 0, 10, tira), self.ponto(p, "frente", 3, 10, tira)
        for lado in ("direita", "esquerda"):
            for x in range(4):
                self.ponto(p, lado, x, 10, clarear(pele, -0.06))
            self.ponto(p, lado, 1, 10, tira), self.ponto(p, lado, 2, 10, tira)

    # ---- peças a mais ----

    def aba(self, tom):
        """As três caixas da aba, cada ponto pintado pela distância até o meio: tom(anel, da_beira, por_baixo, x, y) → cor."""
        raio = 6.5 if self.couro else 8
        for peca in ("aba_1", "aba_2", "aba_3"):
            for lado in LADOS:
                _, _, w, h = self.face(peca, lado)
                for x in range(w):
                    for y in range(h):
                        if lado in ("cima", "baixo"):
                            dx, dy = abs(x - (w - 1) / 2), abs(y - (h - 1) / 2)
                            anel = max(dx, dy, (dx + dy) * 0.72)
                        else:
                            anel = raio
                        self.ponto(peca, lado, x, y, tom(anel, raio - 0.5 - anel, lado == "baixo", x, y, lado))

    def chapeu_couro(self, cor, costura):
        """Chapéu de vaqueiro: copa redonda, aba curta virada dos lados e costura aparente."""
        def tom(anel, beira, embaixo, x, y, lado):
            if lado not in ("cima", "baixo"):
                return clarear(cor, -0.16)
            if not embaixo and 0.6 <= beira < 1.6 and (x + y) % 2 == 0:
                return costura
            return clarear(cor, (-0.14 if beira < 0.6 else 0.03) + self.sorte.uniform(-0.04, 0.04) - (0.26 if embaixo else 0))
        self.aba(tom)
        self.tudo("copa", cor, volume=0.18, grao=0.05)
        self.volta("copa", 3, cor, -0.34)  # fita de couro escuro
        self.volta("copa", 2, costura, -0.16)
        for lado in ("direita", "frente", "esquerda", "tras"):  # gomos da copa
            self.ponto("copa", lado, 4, 0, clarear(cor, -0.18))
            self.ponto("copa", lado, 4, 1, clarear(cor, -0.18))
        self.tudo("topo", cor, grao=0.05)
        for i in range(7):
            self.ponto("topo", "cima", 3, i, clarear(cor, -0.16))
            self.ponto("topo", "cima", i, 3, clarear(cor, -0.16))
        self.tudo("aba_virada", cor)
        self.pintar("aba_virada", "cima", clarear(cor, 0.12))

    def chapeu_palha(self, cor, fita):
        """Chapéu de palha de feira: trança em anéis, aba larga e uma fita lisa."""
        def tom(anel, beira, embaixo, x, y, lado):
            if lado not in ("cima", "baixo"):
                return clarear(cor, -0.20 if x % 2 else -0.08)
            k = (0.10 if int(anel) % 2 else -0.08) + (0.05 if (x + y) % 3 == 0 else 0) + self.sorte.uniform(-0.03, 0.03)
            return clarear(cor, k - (0.30 if embaixo else 0))
        self.aba(tom)
        for peca in ("copa", "topo"):
            for lado in LADOS:
                _, _, w, h = self.face(peca, lado)
                for x in range(w):
                    for y in range(h):
                        k = (0.09 if (x + y) % 2 else -0.05) - 0.03 * y + self.sorte.uniform(-0.03, 0.03) + (0.05 if lado == "cima" else 0)
                        self.ponto(peca, lado, x, y, clarear(cor, k))
        for y, k in ((2, 0.06), (3, -0.10)):
            self.volta("copa", y, fita, k)

    def alforje(self, cor, detalhe, trama=None):
        """Duas bolsas, uma na frente e outra atrás, presas por uma tira que passa no ombro."""
        for peca in ("bolsa", "tampa", "alca", "tira"):
            self.tudo(peca, cor if peca in ("bolsa", "tampa") else detalhe, volume=0.14, grao=0.04)
        if trama == "palha":
            for peca in ("bolsa", "tampa"):
                for lado in LADOS:
                    _, _, w, h = self.face(peca, lado)
                    for x in range(w):
                        for y in range(h):
                            self.ponto(peca, lado, x, y, clarear(cor, (0.14 if (x // 2 + y) % 2 else -0.12) + self.sorte.uniform(-0.03, 0.03)))
        elif trama == "listra":
            for y in (2, 4):
                self.volta("bolsa", y, detalhe, 0.02)
            self.volta("tampa", 1, detalhe, 0.02)
        for lado in ("frente", "tras"):  # beira da tampa e fecho
            for x in range(4):
                if trama != "listra":
                    self.ponto("tampa", lado, x, 1, clarear(cor, -0.24))
            self.ponto("tampa", lado, 1, 1, detalhe if trama != "listra" else clarear(detalhe, -0.2))
            self.ponto("tampa", lado, 2, 1, detalhe if trama != "listra" else clarear(detalhe, -0.2))
        self.volta("bolsa", 4, cor, -0.26)

    def cabaca_dagua(self):
        """A cabaça seca que guarda a água, com um cordão na cintura e a rolha de sabugo."""
        cor = (190, 134, 66)
        for peca in ("cabaca", "cabaca_cima"):
            self.tudo(peca, cor, volume=0.22, grao=0.04)
            self.ponto(peca, "frente", 0, 0, clarear(cor, 0.35))
            self.ponto(peca, "direita", 1, 0, clarear(cor, 0.30))
        self.volta("cabaca_cima", 1, (112, 74, 44))
        self.tudo("rolha", (222, 200, 150))

    def cinto(self, cor, fivela):
        for y in (10, 11):
            self.volta("corpo", y, cor, 0.04 if y == 10 else -0.12)
        self.ponto("corpo", "frente", 3, 10, fivela), self.ponto("corpo", "frente", 4, 10, fivela)
        self.ponto("corpo", "frente", 3, 11, clarear(fivela, -0.3)), self.ponto("corpo", "frente", 4, 11, clarear(fivela, -0.3))


# ---------------------------------------------------------------- as quatro pessoas

def vaqueiro():
    p = Pele("vaqueiro", couro=True)
    pele, camisa, couro, grisalho = (196, 138, 96), (226, 212, 180), (136, 86, 46), (176, 170, 162)
    p.rosto(pele, (74, 48, 30), (168, 160, 150), (140, 84, 66), idade=1)
    p.cabelo_liso(grisalho, 5)
    for x in range(8):
        p.ponto("cabeca", "frente", x, 6, clarear(pele, -0.06) if x in (0, 7) else clarear(grisalho, -0.10))
    p.ponto("cabeca", "frente", 3, 7, (150, 88, 72)), p.ponto("cabeca", "frente", 4, 7, (150, 88, 72))
    for x in range(1, 7):  # bigode de pontas caídas
        p.ponto("cabelo", "frente", x, 6, clarear(grisalho, 0.18 if x in (2, 3, 4, 5) else -0.04))
    p.ponto("cabelo", "frente", 1, 7, clarear(grisalho, -0.12)), p.ponto("cabelo", "frente", 6, 7, clarear(grisalho, -0.12))

    p.tudo("corpo", camisa)
    for x, y in ((3, 0), (4, 0), (3, 1), (4, 1)):  # colarinho aberto
        p.ponto("corpo", "frente", x, y, clarear(pele, -0.10 - 0.04 * y))
    for x in (2, 5):
        p.ponto("corpo", "frente", x, 0, clarear(camisa, 0.4))
    for y in (3, 5, 7, 9):  # botões de osso
        p.ponto("corpo", "frente", 4, y, clarear(camisa, -0.34))
    p.cinto((84, 52, 32), (190, 158, 92))
    # colete de couro aberto na frente, com costura clara
    costura = clarear(couro, 0.42)
    for lado in ("direita", "esquerda", "tras"):
        p.pintar("casaco", lado, couro, 0, 9, grao=0.05)
    for x0, x1 in ((0, 1), (6, 7)):
        p.pintar("casaco", "frente", couro, 0, 9, x0, x1, grao=0.05)
    for x in (2, 5):
        for y in range(2, 10):
            p.ponto("casaco", "frente", x, y, clarear(couro, -0.12 if y % 2 else 0.02))
    for y in range(2, 9, 2):
        p.ponto("casaco", "frente", 1, y, costura), p.ponto("casaco", "frente", 6, y, costura)
    for x in range(1, 7):
        p.ponto("casaco", "tras", x, 3, costura if x % 2 else clarear(couro, -0.16))
    p.volta("casaco", 9, couro, -0.22)
    p.ponto("casaco", "frente", 3, 9, None), p.ponto("casaco", "frente", 4, 9, None)
    for x in (0, 1, 2, 5, 6, 7):
        for y in range(4):
            p.ponto("casaco", "cima", x, y, clarear(couro, 0.02))
    p.bracos(pele, camisa, 7, barra=camisa)
    p.pernas((112, 98, 78), pele, (70, 44, 30), (98, 62, 38))
    p.chapeu_couro((128, 80, 42), clarear((128, 80, 42), 0.36))
    p.alforje((116, 70, 38), (74, 46, 30))
    p.cabaca_dagua()
    return p


def feirante():
    p = Pele("feirante")
    pele, camisa, preto = (112, 72, 49), (126, 148, 158), (34, 26, 24)
    p.rosto(pele, (38, 24, 20), clarear(pele, -0.55), (112, 58, 50))
    p.cabelo_liso(preto, 4)
    for x in range(8):  # barba curta, rente
        p.ponto("cabeca", "frente", x, 7, clarear(preto, 0.04 if x % 2 else 0.0))
    for x in (0, 1, 6, 7):
        p.ponto("cabeca", "frente", x, 6, clarear(preto, 0.05))
    for x in (2, 5):
        p.ponto("cabeca", "frente", x, 5, clarear(pele, -0.10))
        p.ponto("cabeca", "frente", x, 6, clarear(preto, 0.10))
    for lado, xs in (("direita", (5, 6, 7)), ("esquerda", (0, 1, 2))):
        for x in xs:
            p.ponto("cabeca", lado, x, 6, clarear(preto, 0.05))
            p.ponto("cabeca", lado, x, 7, clarear(preto, 0.0))

    p.tudo("corpo", camisa)
    for x, y in ((3, 0), (4, 0), (3, 1), (4, 1), (3, 2)):
        p.ponto("corpo", "frente", x, y, clarear(pele, -0.06 - 0.03 * y))
    for x, y in ((2, 0), (5, 0), (2, 1), (5, 1)):  # gola
        p.ponto("casaco", "frente", x, y, clarear(camisa, 0.26 - 0.1 * y))
    for y in range(3, 12):  # a carreira de botões
        p.ponto("corpo", "frente", 3, y, clarear(camisa, -0.16))
    for y in (4, 7, 10):
        p.ponto("corpo", "frente", 4, y, clarear(camisa, 0.55))
    for x in (5, 6):  # bolso
        p.ponto("casaco", "frente", x, 4, clarear(camisa, -0.18))
        p.ponto("casaco", "frente", x, 5, clarear(camisa, 0.10)), p.ponto("casaco", "frente", x, 6, clarear(camisa, 0.0))
    p.volta("casaco", 11, camisa, -0.10)  # camisa por fora da calça
    p.volta("casaco", 10, camisa, 0.06)
    p.bracos(pele, camisa, 4, barra=camisa)
    p.pernas((186, 164, 128), pele, (158, 112, 68), (196, 146, 90), ate=7, barra=(204, 184, 148))
    p.chapeu_palha((222, 188, 118), (92, 58, 36))
    p.alforje((198, 164, 98), (104, 68, 40), trama="palha")
    p.cabaca_dagua()
    return p


def tropeira():
    p = Pele("tropeira", fino=True, couro=True)
    pele, blusa, cacho = (158, 104, 70), (178, 88, 58), (52, 34, 28)
    p.rosto(pele, (58, 36, 24), (46, 30, 26), (150, 66, 58), bochecha=clarear((190, 108, 78), 0.02))
    for x, y in ((1, 3), (6, 3)):  # sobrancelha fina
        p.ponto("cabeca", "frente", x, y, clarear(pele, -0.32))
    p.pintar("cabeca", "cima", cacho)
    p.cacheado("cabeca", "tras", cacho, y1=6)
    p.cacheado("cabeca", "direita", cacho, x1=5, y1=5), p.cacheado("cabeca", "esquerda", cacho, x0=2, y1=5)
    for lado, xs in (("direita", (6, 7)), ("esquerda", (1, 0))):
        for x in xs:
            for y in range(0, 4):
                p.ponto("cabeca", lado, x, y, clarear(cacho, p.sorte.uniform(-0.08, 0.12)))
    for x in range(8):
        p.ponto("cabeca", "frente", x, 0, cacho), p.ponto("cabeca", "frente", x, 1, clarear(cacho, 0.06))
    for x in (1, 6):
        p.ponto("cabelo", "frente", x, 1, clarear(cacho, 0.10))
    for x in (0, 7):  # cachos soltos na frente
        for y in range(1, 6):
            p.ponto("cabelo", "frente", x, y, clarear(cacho, 0.12 if y % 2 else -0.06))
    for lado, x in (("direita", 7), ("esquerda", 0)):
        for y in range(1, 6):
            p.ponto("cabelo", lado, x, y, clarear(cacho, 0.0 if y % 2 else 0.12))
    for lado, x in (("direita", 4), ("esquerda", 3)):  # argolinha
        p.ponto("cabelo", lado, x, 6, (206, 164, 84))
    for peca in ("cacho", "cacho_baixo"):
        for lado in LADOS:
            p.cacheado(peca, lado, cacho)

    p.tudo("corpo", blusa)
    for y in range(5, 9):  # cintura e pregas da blusa
        p.ponto("corpo", "frente", 2, y, clarear(blusa, -0.13)), p.ponto("corpo", "frente", 5, y, clarear(blusa, -0.13))
    p.cinto((70, 44, 32), (178, 146, 86))
    # lenço de estrada no pescoço
    lenco = (232, 216, 180)
    p.volta("casaco", 0, lenco, 0.06)
    for x in range(1, 7):
        p.ponto("casaco", "frente", x, 1, clarear(lenco, -0.05 if x % 2 else 0.05))
    for x in range(2, 6):
        p.ponto("casaco", "frente", x, 2, clarear(lenco, -0.10 if x in (2, 5) else -0.02))
    p.ponto("casaco", "frente", 3, 3, clarear(lenco, -0.16)), p.ponto("casaco", "frente", 4, 3, clarear(lenco, -0.12))
    for x in range(8):
        for y in range(4):
            p.ponto("casaco", "cima", x, y, clarear(lenco, 0.0))
    p.bracos(pele, blusa, 6, barra=blusa)
    p.pernas((92, 76, 62), pele, (66, 42, 30), (110, 70, 42))
    p.chapeu_couro((150, 98, 56), clarear((150, 98, 56), 0.38))
    p.alforje((134, 78, 44), (84, 52, 34))
    p.cabaca_dagua()
    return p


def madrinha():
    p = Pele("madrinha", fino=True)
    pele, blusa, branco, saia = (222, 174, 136), (222, 196, 142), (226, 222, 214), (98, 112, 78)
    p.rosto(pele, (84, 60, 42), (186, 178, 168), (176, 98, 84), idade=1)
    f = lambda x, y, c: p.ponto("cabeca", "frente", x, y, c)
    f(2, 6, clarear(pele, -0.14)), f(5, 6, clarear(pele, -0.14))  # covinhas do sorriso
    f(1, 5, clarear((226, 152, 124), 0.0)), f(6, 5, clarear((226, 152, 124), 0.0))
    p.cabelo_liso(branco, 6)
    for x in range(8):  # cabelo repartido no meio
        f(x, 1, clarear(branco, -0.12 if x in (3, 4) else -0.02))
    for x in (1, 6):
        f(x, 2, clarear(branco, -0.06))
    for lado, x in (("direita", 4), ("esquerda", 3)):
        p.ponto("cabeca", lado, x, 4, clarear(pele, 0.02)), p.ponto("cabeca", lado, x, 5, (214, 176, 96))
    p.tudo("coque", branco, volume=0.18, grao=0.05)
    for i in range(3):  # o coque enrolado
        p.ponto("coque", "tras", i + (1 if i else 0), i, clarear(branco, -0.18))

    p.tudo("corpo", blusa)
    for x in (3, 4):  # gola redonda e botões
        p.ponto("corpo", "frente", x, 0, clarear(branco, 0.1))
    for y in range(1, 10):
        p.ponto("corpo", "frente", 3, y, clarear(blusa, -0.12))
    for y in (2, 5, 8):
        p.ponto("corpo", "frente", 4, y, clarear(branco, 0.2))
    # xale de crochê nos ombros, com a renda furada na ponta
    xale = (206, 130, 104)
    for lado in ("frente", "tras", "direita", "esquerda"):
        w = p.face("casaco", lado)[2]
        for x in range(w):
            meio = min(x, w - 1 - x)
            fim = {"frente": 5 - meio, "tras": 3 + meio}.get(lado, 5)
            for y in range(0, fim + 1):
                if y == fim and (x + y) % 2:
                    continue
                p.ponto("casaco", lado, x, y, clarear(xale, (0.05 if y % 2 else -0.03) + p.sorte.uniform(-0.03, 0.03) + (0.18 if y == fim else 0)))
    for x in range(8):
        for y in range(4):
            p.ponto("casaco", "cima", x, y, clarear(xale, 0.08 if y % 2 else 0.02))
    for m in ("manga_d", "manga_e"):
        for lado in ("frente", "tras", "direita", "esquerda"):
            for x in range(p.face(m, lado)[2]):
                for y in range(0, 3):
                    if y == 2 and x % 2:
                        continue
                    p.ponto(m, lado, x, y, clarear(xale, (0.05 if y % 2 else -0.03) + (0.18 if y == 2 else 0)))
        for x in range(3):
            for y in range(4):
                p.ponto(m, "cima", x, y, clarear(xale, 0.08 if y % 2 else 0.02))
    for b in ("braco_d", "braco_e"):
        p.tudo(b, pele, volume=0.08)
        p.tudo(b, blusa, 0, 8)
        p.volta(b, 9, pele, -0.14), p.volta(b, 8, branco, -0.04)
        for lado in ("frente", "tras"):
            for x in range(3):
                p.ponto(b, lado, x, 11, clarear(pele, -0.14 if x % 2 else -0.04))
    p.pernas(clarear(saia, -0.3), pele, (110, 70, 46), (150, 92, 58), ate=8)
    for i, peca in enumerate(("saia_1", "saia_2", "saia_3")):  # pregas que descem de uma peça para a outra
        for lado in LADOS:
            _, _, w, h = p.face(peca, lado)
            for x in range(w):
                prega = {0: 0.09, 1: 0.0, 2: -0.12}[(x + i) % 3]
                for y in range(h):
                    k = prega - 0.03 * i - 0.015 * y + p.sorte.uniform(-0.025, 0.025) - (0.25 if lado == "baixo" else 0)
                    p.ponto(peca, lado, x, y, clarear(saia, k))
    p.volta("saia_1", 0, (110, 74, 50))
    p.volta("saia_3", 2, (222, 204, 160), -0.04)  # um fio de renda na barra
    p.chapeu_palha((230, 204, 142), (150, 72, 54))
    p.alforje((222, 204, 166), (150, 96, 60), trama="listra")
    p.cabaca_dagua()
    return p


if __name__ == "__main__":
    for pessoa in (vaqueiro(), feirante(), tropeira(), madrinha()):
        pessoa.salvar()
    print("4 aparências em", SAIDA.relative_to(RAIZ))
