"""O roupeiro: veste a gente dos povos do mundo. Uma pessoa é uma linha de tabela.

Cada povo tem a tabela dele em povos/<id>.py ({@code GENTE}). O corpo, o rosto e as estampas são os do ateliê de gente (gente.py e
gente_roupas.py); aqui estão as peças que servem a muitos povos, feitas pela medida de quem veste: a mesma túnica cabe num adulto e
numa criança. Peça que é só de um povo fica no arquivo dele, como uma função que recebe a pessoa: {@code def cartucheira(k, cor): ...}.

    dict(idade="moca", pele="areia", olho="preto", cabelo=("trancas", "preto", "#D8432E"),
         roupa=[("tunica", "#2E6A4A", dict(barra="#F2C23A", gola="lado")), ("faixa", "#E08A2E"), ("botas", "#6A4028")],
         cabeca=("gorro", "#8E2E2E"), leva=[("bebe", "#E8B84A")])

- idade: crianca, moca, moco, adulta, adulto, velha, velho. É a mesma palavra do arquivo de dados do povo.
- pele, olho, cabelo: nomes de PELE, OLHO e CABELO. O desenho do olho é um só para todo mundo.
- cabelo: (jeito, cor, o que o jeito pede): raspado, curto, topete, liso, comprido, coque, coques, tranca, trancas, rabo, cacheado, black.
  Debaixo de chapéu o cabelo fica rente: volume fura o pano.
- roupa, cabeca, leva: (peça, o que ela pede..., dict com o resto). Vai na ordem: o que vem depois fica por cima.

Quem grava e tira a folha de conferência é gerar_povos.py.
"""
import importlib
import json
import random
from pathlib import Path

from PIL import Image

import gente_roupas as R
from gente import FACES, LADOS, RECURSOS, Boneco, mistura, rgb, rosto, tom
from gente_roupas import COURO, MADEIRA, bolinhas, chita, cortar, listras, xadrez

DADOS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/galetocraft_dados/povos"

PELE = dict(porcelana=R.PORCELANA, rosada=R.ROSADA, areia=R.AREIA, clara=R.CLARA, dourada=R.DOURADA, oliva=R.OLIVA, morena=R.MORENA, cobre=R.COBRE, parda=R.PARDA, canela=R.CANELA,
    ambar=R.AMBAR, negra=R.NEGRA, ebano=R.EBANO, retinta=R.NOITE)
OLHO = dict(castanho="#3A2416", preto=R.OLHO_PRETO, mel=R.OLHO_MEL, verde=R.OLHO_VERDE, azul=R.OLHO_AZUL, cinza=R.OLHO_CINZA)
CABELO = dict(preto="#1A1416", castanho="#4A2E1C", mel=R.MEL, loiro=R.LOIRO, ruivo=R.ACOBREADO, cinza="#8E8A86", branco="#ECE6DA")
MULHER = ("moca", "adulta", "velha")
RUGAS = dict(adulta=0, adulto=0, velha=2, velho=2)


class Pessoa(Boneco):
    """Quem está sendo vestida: as caixas do corpo ({@code c}) e as medidas dela.

    O que se põe na cabeça é desenhado para a altura de um adulto e desce sozinho até a cabeça de uma criança.
    """

    def __init__(self, nome, idade="adulto", largo=0, medidas=None):
        """medidas: {"tronco", "braco", "perna"}, para quem não tem o corpo de todo mundo."""
        super().__init__(nome)
        self.idade, self.menor, self.desce = idade, idade == "crianca", 0
        self.fino = idade in MULHER
        self.tronco = (6, 8, 4) if self.menor else (8 + 2 * largo, 12, 4 + 2 * largo)
        self.braco = (3, 8, 3) if self.menor else (3 if self.fino else 4, 12, 4)
        self.perna = (3, 7, 3) if self.menor else (4 + largo, 12, 4 + largo)
        for parte, tam in (medidas or {}).items():
            setattr(self, parte, tam)
        self.c = self.corpo(tronco=self.tronco, braco=self.braco, perna=self.perna)
        self.quadril = self.perna[1]
        self.desce = self.topo - 24

    def _da_cabeca(self, osso):
        while osso not in ("head", "hat", "body", None):
            osso = self.ossos[osso].get("parent")
        return osso in ("head", "hat")

    def osso(self, nome, pai=None, pivo=(0, 0, 0), giro=(0, 0, 0)):
        if pai and self.desce and self._da_cabeca(pai):
            pivo = (pivo[0], pivo[1] + self.desce, pivo[2])
        return super().osso(nome, pai, pivo, giro)

    def caixa(self, osso, origem, tam, nome=None, inflar=0.0, giro=None, pivo=None, **resto):
        if getattr(self, "desce", 0) and self._da_cabeca(osso):
            origem = (origem[0], origem[1] + self.desce, origem[2])
            pivo = pivo and (pivo[0], pivo[1] + self.desce, pivo[2])
        return super().caixa(osso, origem, tam, nome, inflar, giro, pivo, **resto)

    # ---- camadas pela medida de quem veste
    def volta(self, nome, de, alto, inflar=0.3, osso="body"):
        """Uma camada em volta do tronco: {@code de} pontos acima da cintura (negativo desce), com {@code alto} de altura."""
        w, _, d = self.tronco
        return self.caixa(osso, (-w / 2, self.quadril + de, -d / 2), (w, alto, d), nome, inflar)

    def mangas(self, nome, de, alto, inflar=0.3, lados=(-1, 1)):
        """A mesma camada nos braços: {@code de} pontos abaixo do ombro. lados: -1 é o direito dela, 1 o esquerdo."""
        w, _, d = self.braco
        x = self.tronco[0] / 2
        return [self.caixa(("right_arm", "", "left_arm")[l + 1], (x if l > 0 else -x - w, self.topo - de - alto, -d / 2), (w, alto, d), "%s%d" % (nome, l), inflar) for l in lados]

    def pernas(self, nome, de, alto, inflar=0.3):
        """A mesma camada nas duas pernas: {@code de} pontos acima do chão."""
        w, _, d = self.perna
        return [self.caixa(o, (a, de, -d / 2), (w, alto, d), "%s_%s" % (nome, o), inflar) for o, a in (("right_leg", -w), ("left_leg", 0))]


# ---------------------------------------------------------------- cabelo e rosto

def _cabelo(k, chapeu, jeito, cor, *resto):
    """chapeu: o nome do que ela tem na cabeça, ou None."""
    b, c, fita = k, k.c, resto[0] if resto else None
    if chapeu in ("lenco no queixo", "capuz") and jeito in ("coque", "coques", "comprido", "rabo", "liso"):
        jeito = "curto"  # o pano cobre tudo
    if jeito == "raspado":
        return R.raiz(c, mistura(cor, k.pele, 0.35), 0 if chapeu else 1, 3, 4)
    if chapeu:
        R.raiz(c, cor, 1, 4, 7 if jeito in ("comprido", "coque", "tranca", "trancas", "liso") else 6)
    if jeito == "black":
        return R.raiz(c, cor, 1, 4) if chapeu else R.black_power(b, c, cor)
    if not chapeu:
        R.curto(b, c, cor, jeito == "topete")
    if jeito == "liso":  # até o queixo, com a franja reta
        q = b.caixa("hat", (-4, 24, -3), (8, 5, 7), "chanel", 0.55).pintar(cor, "cabelo")
        cortar(q, "frente", 0, 0, 7, 4), cortar(q, "baixo", 0, 0, 7, 6), cortar(q, "cima", 0, 0, 7, 6)
    elif jeito == "comprido":
        o = b.osso("cabelao", "head", (0, 27, 4))
        ate = resto[0] if resto else 18
        q = b.caixa(o, (-4, ate, 2.6), (8, 28 - ate, 2), "cabelao").pintar(cor, "cabelo")
        q.franja("tras", sorte=4, maximo=2), q.franja("frente", sorte=4, maximo=2)
        b.balanca(o, "x", 2.5, 0.05, passo=10, vento=5)
    elif jeito == "coque":
        b.caixa("head", (-2, 25, 4), (4, 4, 3), "coque").pintar(cor, "cabelo", k=0.04)
        if fita:
            b.caixa("head", (-2, 25, 4), (4, 4, 1), "enfeite", 0.5).pintar(fita, "pano")
    elif jeito == "coques":  # dois, no alto
        for s in (-1, 1):
            b.caixa("hat", (3 * s - 1.5, 31, -1), (3, 3, 3), "coque%d" % s, 0.2).pintar(cor, "cabelo", k=0.05)
            if fita:
                b.caixa("hat", (3 * s - 1.5, 31, -1), (3, 1, 3), "enfeite%d" % s, 0.4).pintar(fita, "pano")
    elif jeito in ("tranca", "trancas"):
        for s in (-1, 1) if jeito == "trancas" else (1,):
            R.tranca(b, c, cor, fita or "#D8432E", s, 16 if k.menor else 14, -4.4 if jeito == "trancas" else 2.4, cabelo=False)
    elif jeito == "rabo":
        o = b.osso("rabo", "head", (0, 30, 4), (14, 0, 0))
        b.caixa(o, (-1, 29, 4), (2, 2, 1), "rabo_no", 0.2).pintar(fita or "#D8432E", "pano")
        b.caixa(o, (-1.5, 21, 4.4), (3, 9, 2), "rabo").pintar(cor, "cabelo").franja("tras", sorte=3, maximo=2)
        b.balanca(o, "x", 3, 0.05, passo=12, vento=6)
    elif jeito == "cacheado":
        r = random.Random(5)
        q = b.caixas["cabelo"] if not chapeu else c["cabeca"]
        for lado in (*LADOS, "cima") if not chapeu else ("tras",):
            w, h = q.medida(lado)
            for x in range(w):
                for y in range(h):
                    if q.cor(lado, x, y)[3] and (x + y // 2) % 3 == 0:
                        q.ponto(lado, x, y, tom(cor, r.choice((0.24, 0.14, -0.3))))


CHAPEUS = {}


def _peca(f):
    CHAPEUS[f.__name__] = f
    return f


# ---------------------------------------------------------------- na cabeça

@_peca
def chapeu_conico(k, cor=R.PALHA, fita=None, voltas=((16, 28), (12, 29), (8, 30), (4, 31)), osso="hat"):
    """O cone de palha: degraus de aba, cada um menor."""
    for i, (l, y) in enumerate(voltas):
        q = k.caixa(osso, (-l / 2, y + 1.4, -l / 2), (l, 1, l), "cone%d" % i, 0.05).pintar(tom(cor, 0.04 * i), "palha").linha(0, tom(cor, -0.2), passo=2)
        if not i:
            q.pintar(tom(cor, -0.35), "palha", "baixo")
    k.caixa(osso, (-1, voltas[-1][1] + 2.4, -1), (2, 1, 2), "cone_ponta").pintar(tom(cor, 0.12), "palha")
    if fita:
        for s in (-1, 1):
            k.caixa("head", (4 * s - 0.5, 23, -1), (1, 7, 1), "fita%d" % s, -0.15).pintar(fita, "pano")


@_peca
def chapeu_de_aba(k, cor=R.PALHA, fita="#7A2E26", aba=12, copa=4, material="couro"):
    q = k.caixa("hat", (-aba / 2, 30, -aba / 2), (aba, 1, aba), "aba").pintar(cor, material).linha(0, tom(cor, -0.18), passo=2 if material == "palha" else 1)
    q.pintar(tom(cor, -0.35), material, "baixo")
    for lado in ("cima", "baixo"):  # canto de aba é redondo
        for x, y in ((0, 0), (0, -1), (-1, 0), (-1, -1)):
            q.ponto(lado, x, y, None)
    for lado in LADOS:
        q.ponto(lado, 0, 0, None), q.ponto(lado, -1, 0, None)
    q = k.caixa("hat", (-4, 31, -4), (8, copa, 8), "copa", 0.15).pintar(cor, material).linha(-1, fita)
    q.pintar(tom(cor, -0.16), material, "cima", 3, 1, 4, 6)


@_peca
def chapeu_chato(k, cor, barra=None, desenho=None, material="linho", alto=3):
    """Barrete redondo e reto, sem aba."""
    q = k.caixa("hat", (-4, 29.4, -4), (8, alto, 8), "chato", 0.45).pintar(cor, material)
    cortar(q, "baixo", 0, 0, 7, 7), q.linha(-1, barra or tom(cor, -0.25))
    if desenho:
        em_volta(q, desenho, y=0)


@_peca
def gorro(k, cor, riscas=(), pompom=None, material="linho"):
    q = k.caixa("hat", (-4, 29, -4), (8, 4, 8), "gorro", 0.5).pintar(cor, material)
    cortar(q, "baixo", 0, 0, 7, 7)
    q.linha(-1, tom(cor, -0.2)).linha(-2, tom(cor, 0.1), passo=2)
    for i, r in enumerate(riscas):
        q.linha(i, r, passo=1 + i % 2)
    if pompom:
        k.caixa("hat", (-1.5, 33.2, -1.5), (3, 3, 3), "pompom").pintar(pompom, "pena")


@_peca
def gorro_de_orelhas(k, cor, pelo="#EFE6D2", desce=True, material="linho", riscas=()):
    """Aba de pelo na testa e nas orelhas; {@code desce}: as orelhas soltas; senão, amarradas no alto."""
    q = k.caixa("hat", (-4, 29.6, -4), (8, 3, 8), "gorro", 0.5).pintar(cor, material)
    cortar(q, "baixo", 0, 0, 7, 7)
    for i, r in enumerate(riscas):
        q.linha(i, r, passo=1 + i % 2)
    la(k.caixa("hat", (-4, 28.4, -5.4), (8, 3, 2), "testeira", 0.15), pelo)
    for s in (-1, 1):
        o = k.osso("orelha%d" % s, "hat", (4.6 * s, 30, 0), (0, 0, 0 if desce else 12 * s))
        la(k.caixa(o, (4.5 * s - 1, 24 if desce else 29, -2.5), (2, 6 if desce else 4, 5), "orelha%d" % s), pelo)
        if desce:
            k.balanca(o, "z", 2, 0.06, s, passo=6, vento=4)
    la(k.caixa("hat", (-4, 26.6, 3), (8, 4, 2), "nuca", 0.15), pelo)


@_peca
def capuz(k, cor, barra=None, ponta=False, material="pano"):
    q = k.caixa("hat", (-4, 24, -4), (8, 8, 8), "capuz", 0.75).pintar(cor, material)
    cortar(q, "frente", 1, 1, 6, 7), cortar(q, "baixo", 0, 0, 7, 7)
    q.desenho("frente", 0, 0, ["bbbbbbbb", *["b......b"] * 7], {"b": barra or tom(cor, -0.2)})
    if ponta:
        k.caixa("hat", (-2, 29, 4), (4, 3, 2), "capuz_ponta").pintar(cor, material, k=-0.05)
    w, _, d = k.tronco
    q = k.caixa("body", (-w / 2, k.topo - 3, -d / 2 - 1), (w, 3, d + 2), "capuz_gola", 0.35).pintar(cor, material).linha(-1, barra or tom(cor, -0.2))
    cortar(q, "baixo", 0, 0, w - 1, d + 1)


@_peca
def viseira(k, cor, luz="#7AF0E0"):
    q = k.caixa("hat", (-4, 28.6, -5), (8, 2, 3), "viseira", 0.4).pintar(cor, "metal")
    q.pintar(luz, "liso", "frente", 0, 0, 7, 1, brilha=True).linha(0, tom(luz, 0.4), "frente", brilha=True)
    for s in (-1, 1):
        k.caixa("hat", (4 * s - 1, 26, -2), (2, 4, 4), "fone%d" % s, 0.3).pintar(cor, "metal")


@_peca
def turbante(k, cor, cor2=None, joia=None):
    """Enrolado em voltas largas, do tamanho da cabeça."""
    q = k.caixa("hat", (-4, 29.3, -4), (8, 4, 8), "turbante", 0.9).pintar(cor, "pano")
    cortar(q, "baixo", 0, 0, 7, 7)
    for lado in LADOS:
        for x in range(8):
            for y in range(4):
                if (x + (2 if lado in ("tras", "esquerda") else 1) * y) % 4 == 0:
                    q.ponto(lado, x, y, tom(cor2 or cor, -0.18))
    k.caixa("hat", (-3, 34, -3), (6, 1, 6), "turbante2", 0.3).pintar(cor, "pano", k=0.06)
    if joia:
        k.caixa("hat", (-1, 30.4, -5.6), (2, 2, 1), "joia", 0.05).pintar(joia, "metal")


@_peca
def lenco(k, cor, estampa=None, no="queixo"):
    """Lenço na cabeça; o nó no queixo, na nuca ou no alto."""
    if no != "queixo":
        return R.lenco_na_cabeca(k, cor, estampa, "tras" if no == "nuca" else "frente")
    q = k.caixa("hat", (-4, 24, -4), (8, 8, 8), "lenco", 0.55).pintar(cor, "pano")
    cortar(q, "baixo", 0, 0, 7, 7)
    if estampa:
        estampa(q)
    q.linha(1, tom(cor, -0.25), "frente").linha(7, tom(cor, -0.2), "frente").desenho("frente", 3, 7, ["aa"], {"a": tom(cor, -0.45)})
    cortar(q, "frente", 1, 2, 6, 6)
    w, _, d = k.tronco  # as pontas, no peito
    k.caixa("body", (-1.5, k.topo - 3, -d / 2 - 1), (3, 3, 1), "ponta_do_lenco", -0.1).pintar(cor, "pano", k=-0.06).franja("frente", sorte=2, maximo=1)


@_peca
def boina(k, cor):
    R.boina(k, cor)


@_peca
def faixa_na_testa(k, cor, desenho=None):
    q = k.caixa("hat", (-4, 29, -4), (8, 2, 8), "testa", 0.55).pintar(cor, "pano")
    cortar(q, "cima", 0, 0, 7, 7), cortar(q, "baixo", 0, 0, 7, 7)
    if desenho:
        em_volta(q, desenho, y=0)


# ---------------------------------------------------------------- quem quer ser Galista

def chapeu_grande(k, folga):
    """O osso de um chapéu emprestado: com folga 2 fica torto e escorrega para o olho; com 1 já quase serve. Balança quando a pessoa anda."""
    o = k.osso("grande", "hat", (0, 29, 0), (7, 0, -9) if folga > 1 else (2, 0, -2))
    k.balanca(o, "z", 1.5 * folga, 0.05, passo=5 * folga, vento=2 * folga)
    return o


def lenco_de_galista(k, cor="#C8322E"):
    """O lenço no pescoço que todo Galista usa, em qualquer povo: a volta, o nó na frente e as duas pontas soltas."""
    w, _, d = k.tronco
    q = k.volta("lenco_volta", k.tronco[1] - 2, 2, 0.75).pintar(cor, "pano").linha(-1, tom(cor, -0.25), passo=2)
    cortar(q, "baixo", 0, 0, w - 1, d - 1), cortar(q, "cima", 1, 1, w - 2, d - 2)
    k.caixa("body", (-1, k.topo - 3, -d / 2 - 1.7), (2, 2, 1), "lenco_no", 0.15).pintar(tom(cor, 0.12), "pano")
    for s in (-1, 1):
        o = k.osso("lenco_ponta%d" % s, "body", (0, k.topo - 2.4, -d / 2 - 1), (0, 0, 24 * s))
        k.caixa(o, (-1, k.topo - 7, -d / 2 - 1.5), (2, 4, 1), "lenco_ponta%d" % s, -0.05).pintar(cor, "pano", k=0.05 * s).franja("frente", sorte=s + 2, maximo=1)
        k.balanca(o, "x", 2, 0.06, s, passo=8, vento=6)


def pena_no_chapeu(k, cor="#F2C23A", ponta="#E8862E", lado=1, y=31, fora=4.6):
    """Uma pena de galeto espetada do lado do chapéu que enfim serve."""
    o = k.osso("pena", "hat", (fora * lado, y, 0), (-12, 32 * lado, -20 * lado))
    q = k.caixa(o, (fora * lado - 1.5, y - 1, 0), (3, 9, 0), "pena")
    q.desenho("frente", 0, 0, [".b.", "bbd", "abd", "aad", "aac", "aac", "aac", ".h.", ".h."], {"a": cor, "b": ponta, "c": tom(cor, -0.18), "d": tom(ponta, -0.18), "h": "#F2E6CC"})
    k.balanca(o, "z", 2, 0.07, passo=7, vento=8)


# ---------------------------------------------------------------- pano, pelo e barra

def la(q, cor="#EFE6D2"):
    """Pelo de ovelha ou lã crua: tufos claros e escuros."""
    q.pintar(cor, "pena")
    for lado in FACES:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                if q.r.random() < 0.34:
                    q.ponto(lado, x, y, tom(cor, q.r.choice((0.3, -0.14, -0.24))))
    return q


def em_volta(q, desenho, y=0, lados=LADOS):
    """Repete um desenho de letras em volta da caixa: a barra bordada. desenho = (linhas, paleta)."""
    linhas, paleta = desenho
    passo, n = len(linhas[0]), 0
    for lado in lados:
        w, h = q.medida(lado)
        for x in range(w):
            for j, l in enumerate(linhas):
                cor = paleta.get(l[(x + n) % passo])
                yy = y + j if y >= 0 else h + y + j
                if cor and 0 <= yy < h and q.cor(lado, x, yy)[3]:
                    q.ponto(lado, x, yy, cor)
        n += w
    return q


def grega(cor, fundo=None):
    """Martelinhos em fila, de dois pontos de altura."""
    return ["aaab", "abab"], {"a": cor, **({"b": fundo} if fundo else {})}


# ---------------------------------------------------------------- roupa

def camisa(k, cor, manga="longa", gola=None, punho=None, material="linho", decote=True):
    """Pano no tronco e nos braços. manga: sem, curta, dobrada, longa ou larga."""
    k.c["corpo"].pintar(cor, material)
    alto = k.braco[1]
    ate = {"sem": 0, "curta": alto // 3, "dobrada": alto // 2, "longa": alto - 2, "larga": alto - 2}[manga]
    for x in ("bd", "be"):
        if ate:
            k.c[x].pintar(cor, material, y1=ate - 1).pintar(k.pele, "pele", y0=ate)
            k.c[x].linha(ate - 1, punho or tom(cor, -0.25))
    if manga in ("curta", "dobrada"):
        for q in k.mangas("dobra", max(0, ate - 2), 2, 0.35):
            q.pintar(tom(cor, 0.06), material).linha(-1, punho or tom(cor, -0.25))
    elif manga == "larga":
        for q in k.mangas("larga", alto // 2, alto // 2 - 1, 0.8):
            q.pintar(cor, material).linha(-1, punho or tom(cor, -0.25))
            q.pintar(tom(cor, -0.55), "liso", "baixo")
    if decote:
        m = k.tronco[0] // 2
        k.c["corpo"].desenho("frente", m - 2, 0, ["gppg", ".gg."], {"p": k.pele, "g": gola or tom(cor, 0.15)})


def _beira(k):
    """Por onde passa a beira da aba de cima, linha por linha do peito, de quem olha: do alto à direita para baixo à esquerda."""
    w, h, _ = k.tronco
    return [max(0, round(w - 2.6 - y * (w - 2) / (h - 1))) for y in range(h)]


def cruzada(k, cor, barra, jeito="y", dentro=None, botao=None, material="pano", **manga):
    """A roupa que fecha de um lado para o outro. Quem veste sempre passa a aba esquerda por cima: de frente se vê um "y".

    jeito: "y" (a gola desce inteira até a cintura) ou "lado" (gola em pé, a beira corre até debaixo do braço direito e desce).
    """
    camisa(k, cor, **{"manga": "longa", "punho": barra, "material": material, "decote": False, **manga})
    q, (w, h, d) = k.c["corpo"], k.tronco
    if jeito == "y":
        t = _beira(k)
        for y, x in enumerate(t):
            q.ponto("frente", x, y, tom(barra, 0.08 - 0.015 * y))
            if dentro and y < 4:
                q.ponto("frente", x - 1, y, dentro)
        q.desenho("frente", w // 2 - 2, 0, ["b", "b", ".b"], {"b": tom(barra, -0.12)})
        for y in range(2):
            for x in range(w // 2 - 1, t[y] - bool(dentro)):
                q.ponto("frente", x, y, k.pele)
        q.linha(0, barra, "tras", k=-0.05)
    else:
        m = w // 2
        beira = [(m, 1), (m - 1, 1), (m - 1, 2), (m - 2, 2), (m - 2, 3), (m - 3, 3), *(((1, 4), (0, 4)) if w > 6 else ((0, 3),)), *((0, y) for y in range(5, h))]
        for x, y in beira:
            q.ponto("frente", x, y, tom(barra, 0.05 - 0.01 * y))
            q.ponto("frente", x, y + 1, tom(cor, -0.22)) if (x, y + 1) not in beira else None
        q.coluna("direita", d - 1, barra, 4)
        for x, y in ((m, 1), (0, 4), (0, h - 4)) if botao else ():
            q.ponto("frente", x, y, botao)
        for g in (k.caixa("body", (-w / 2 + 1, k.topo - 1, -d / 2 - 0.4), (w - 2, 1, d + 1), "gola", 0.18),):
            g.pintar(barra, "pano").linha(0, tom(barra, 0.2))
    return q


def saiote(k, cor, ate, barra=None, roda=1, estampa=None, material="pano", abertura=None, borda=None):
    """Da cintura para baixo, em dois lances que dobram quando ela senta. ate: a altura da barra; roda: o quanto abre."""
    w, _, d = k.tronco
    j = max(ate + 2, round(k.quadril * 0.58))
    for x in ("pd", "pe"):  # a perna que empurra o pano tem a cor dele
        k.c[x].pintar(tom(cor, -0.16), material, y1=k.quadril - ate - 1)
    k.osso("saia", "body", (0, k.quadril + 1, 0))
    s = k.caixa("saia", (-w / 2 - 0.5, j, -d / 2 - 0.5), (w + 1, k.quadril + 1 - j, d + 1), "saia", 0.1).pintar(cor, material)
    k.osso("saia_barra", "saia", (0, j, 0))
    f = 1 + roda
    p = k.caixa("saia_barra", (-w / 2 - f / 2, ate, -d / 2 - f / 2), (w + f, j - ate, d + f), "saia_barra", 0.15).pintar(tom(cor, -0.04), material)
    p.pintar(tom(cor, -0.6), "liso", "baixo"), p.pintar(cor, "liso", "cima")
    for q in (s, p):
        if estampa:
            estampa(q)
        if abertura:  # a beira da aba, que desce do lado direito de quem veste
            q.coluna("frente", 1, abertura, k=-0.04), q.coluna("frente", 2, tom(cor, -0.24))
    if borda:
        em_volta(p, borda, -len(borda[0]))
    elif barra:
        p.linha(-1, barra)
    k.balanca("saia_barra", "z", 1.2, 0.04), k.balanca("saia_barra", "x", 1.0, 0.05, 0.7)
    return s, p


def tunica(k, cor, barra=None, gola="v", ate=3, roda=1, manga="longa", punho=None, estampa=None, borda=None, material="pano", dentro=None, botao=None, capa=None):
    """O pano reto do ombro à canela. gola: "v", "y" (cruzada), "lado" (cruzada, fecha debaixo do braço) ou "reta"."""
    barra = barra or tom(cor, -0.3)
    if gola in ("y", "lado"):
        cruzada(k, cor, barra, gola, dentro, botao, material, manga=manga, punho=punho or barra)
    else:
        camisa(k, cor, manga, barra, punho or barra, material, gola == "v")
        if gola == "reta":
            k.c["corpo"].linha(0, barra)
    if estampa:
        estampa(k.c["corpo"])
    if k.menor:
        ate = max(2, ate - 1)
    saiote(k, cor, ate, barra, roda, estampa, material, barra if gola in ("y", "lado") else None, borda)
    if capa:
        capuz(k, capa)


def saia(k, cor, ate=2, barra=None, roda=2, estampa=None, material="pano", borda=None):
    saiote(k, cor, ate, barra, roda, estampa, material, borda=borda)


def saia_em_camadas(k, *cores, ate=2, borda=None):
    """Uma saia por cima da outra, cada barra aparecendo um pouco."""
    s, p = saiote(k, cores[0], ate, None, 2)
    w, h = p.medida("frente")
    for i, cor in enumerate(cores[1:]):
        p.linha(-1 - i, cor).linha(-1 - i, tom(cor, -0.12), passo=2)
    if borda:
        em_volta(s, borda, 1)
    return s, p


def canga(k, cor, estampa=None, ate=3, barra=None, no=True):
    """O pano enrolado na cintura, com a ponta que cruza na frente."""
    s, p = saiote(k, cor, ate, barra, 0, estampa)
    for q in (s, p):
        q.coluna("frente", 5 if not k.menor else 3, tom(cor, -0.3)), q.coluna("frente", 6 if not k.menor else 4, tom(cor, 0.18))
    if no:
        k.caixa("saia", (0.5, k.quadril - 1, -k.tronco[2] / 2 - 1.4), (3, 2, 1), "no_da_canga").pintar(cor, "pano", k=0.08)


def calca(k, cor, ate=1, material="pano", larga=False, barra=None):
    alto = k.perna[1]
    for x in ("pd", "pe"):
        k.c[x].pintar(cor, material, y1=alto - 1 - ate).linha(alto - 1 - ate, barra or tom(cor, -0.2))
    if larga:
        for q in k.pernas("larga", ate + 1, alto - ate - 2, 0.45):
            q.pintar(cor, material).linha(-1, barra or tom(cor, -0.25))
            cortar(q, "cima", 0, 0, 9, 9)


def botas(k, cor=COURO, cano=5, barra=None, bico=False):
    """De cano alto. bico: a ponta virada para cima."""
    cano = min(cano, k.quadril - 2)
    w, _, d = k.perna
    for i, q in enumerate(k.pernas("bota", 0, cano, 0.3)):
        q.pintar(cor, "couro").linha(0, barra or tom(cor, 0.2)).linha(-1, tom(cor, -0.5))
        osso, x = (("right_leg", -w), ("left_leg", 0))[i]
        k.caixa(osso, (x, 0, -d / 2 - 1), (w, 2, 1), "bico%d" % i, 0.2).pintar(cor, "couro", k=0.05).linha(-1, tom(cor, -0.5))
        if bico:
            k.caixa(osso, (x + w / 2 - 1, 1.2, -d / 2 - 2), (2, 1, 1), "ponta%d" % i, 0.1, (-14, 0, 0)).pintar(cor, "couro", k=0.1)


def sandalias(k, cor=COURO):
    for x in ("pd", "pe"):
        h = k.perna[1]
        k.c[x].linha(-1, cor).coluna("frente", 1, cor, h - 2, h - 2).coluna("frente", 2, cor, h - 2, h - 2)


def sapatos(k, cor, meia=None):
    h = k.perna[1]
    for x in ("pd", "pe"):
        if meia:
            k.c[x].pintar(meia, "linho", y0=h - 5)
        k.c[x].pintar(cor, "pano", y0=h - 2).pintar(cor, "pano", "baixo").linha(-1, tom(cor, -0.4))


def faixa(k, cor, alto=3, pontas=1, estampa=None, de=-1):
    """A faixa larga enrolada na cintura; pontas: quantas pontas caem de lado."""
    q = k.volta("faixa", de, alto, 0.62).pintar(cor, "pano")
    for lado in LADOS:  # as voltas do pano, um pouco tortas
        w, h = q.medida(lado)
        for x in range(w):
            q.ponto(lado, x, (x // 3 + (lado in ("direita", "tras"))) % h, tom(cor, -0.24))
    if estampa:
        estampa(q)
    w, _, d = k.tronco
    for i in range(pontas):
        o = k.osso("ponta_da_faixa%d" % i, "body", (w / 2 - 1.5 - 2 * i, k.quadril + 1, -d / 2 - 1))
        k.caixa(o, (w / 2 - 2.5 - 2 * i, k.quadril - (5 if not k.menor else 3) + i, -d / 2 - 1.6), (2, (6 if not k.menor else 4) - i, 1), "ponta_da_faixa%d" % i).pintar(cor, "pano", k=-0.04 + 0.08 * i).franja("frente", sorte=i, maximo=1)
        k.balanca(o, "x", 2.5, 0.06, i, passo=-16, vento=3)
    return q


def cinto(k, cor=COURO, fivela="#D8B45A"):
    m = k.tronco[0] // 2
    k.volta("cinto", 0, 2, 0.5).pintar(cor, "couro").desenho("frente", m - 1, 0, ["aa", "aa"], {"a": fivela})


def colete(k, cor, barra=None, comprido=0, aberto=1, estampa=None, material="pano", botao=None):
    """Sem manga, por cima de tudo. comprido: quantos pontos passa da cintura."""
    w, h, d = k.tronco
    q = k.volta("colete", -comprido, h + comprido, 0.5).pintar(cor, material)
    m = w // 2
    if estampa:
        estampa(q)
    cortar(q, "baixo", 0, 0, w - 1, d - 1), cortar(q, "cima", m - 2, 0, m + 1, d - 1)
    if aberto:
        cortar(q, "frente", m - aberto, 0, m - 1 + aberto, h + comprido)
    for x in (m - 1 - aberto, m + aberto):
        q.coluna("frente", x, barra or tom(cor, -0.3))
    for lado in ("direita", "esquerda"):  # a cava
        cortar(q, lado, 1, 0, d - 2, h // 3)
        for y in range(h // 3 + 1):
            q.ponto(lado, 0, y, barra or tom(cor, -0.3)), q.ponto(lado, d - 1, y, barra or tom(cor, -0.3))
    q.linha(-1, barra or tom(cor, -0.3))
    for y in (2, 5, 8) if botao else ():
        q.ponto("frente", m - 1 - aberto, y, botao), q.ponto("frente", m + aberto, y, botao)
    return q


def gola_de_pelo(k, cor="#EFE6D2"):
    w, _, d = k.tronco
    return la(k.caixa("body", (-w / 2, k.topo - 2, -d / 2 - 1), (w, 2, d + 2), "gola_de_pelo", 0.3), cor)


def punhos(k, cor, pelo=False, alto=2):
    for q in k.mangas("punho", k.braco[1] - 2 - alto, alto, 0.4):
        la(q, cor) if pelo else q.pintar(cor, "pano").linha(0, tom(cor, 0.2))


def avental(k, cor, barra=None, ate=5, peito=False, estampa=None, bolso=None):
    """O pano da frente, que mexe com o andar. Vale por cima de saia e de túnica."""
    w, _, d = k.tronco
    barra = barra or tom(cor, -0.25)
    if peito:
        k.caixa("body", (-w / 2 + 1, k.quadril + 1, -d / 2 - 1.2), (w - 2, k.tronco[1] * 2 // 3, 1), "peitilho").pintar(cor, "linho").linha(0, barra)
        for x in (-w / 2 + 1, w / 2 - 2):
            k.caixa("body", (x, k.quadril + 1, -d / 2), (1, k.tronco[1] - 1, d), "alca%g" % x, 0.5).pintar(barra, "pano")
    k.volta("amarra", 0, 1, 0.75).pintar(barra, "pano")
    o = k.osso("avental", "body", (0, k.quadril + 0.5, -d / 2 - 0.9))
    q = k.caixa(o, (-w / 2, ate, -d / 2 - 2.4), (w, k.quadril + 1 - ate, 1), "avental").pintar(cor, "linho")
    if estampa:
        estampa(q)
    q.linha(-1, barra)
    if bolso:
        k.caixa(o, (-2, ate + 2, -d / 2 - 3), (4, 3, 1), "bolso", -0.1).pintar(bolso, "linho").linha(0, barra)
    k.balanca(o, "x", 1.5, 0.06, passo=-20)
    return q


def poncho(k, cor, riscas=(), alto=11, franja=True, desenho=None):
    """O pano quadrado com um buraco no meio: cobre os ombros e cai na frente e atrás."""
    w, _, d = k.tronco
    alto = alto if not k.menor else alto * 2 // 3
    q = k.caixa("body", (-w / 2 - 2, k.topo - alto, -d / 2 - 1), (w + 4, alto, d + 2), "poncho", 0.1).pintar(cor, "linho")
    for i, r in enumerate(riscas):
        q.linha(alto // 3 + 2 * i, r).linha(alto // 3 + 1 + 2 * i, tom(r, -0.14), passo=2)
    if desenho:
        em_volta(q, desenho, 1)
    for lado in ("frente", "tras"):
        q.franja(lado, sorte=3, maximo=2) if franja else q.linha(-1, tom(cor, -0.25), lado)
    for lado in ("direita", "esquerda"):  # aberto dos lados: o braço passa
        cortar(q, lado, 1, alto // 2, d, alto)
    cortar(q, "cima", 4, 1, w - 1, d), cortar(q, "baixo", 0, 0, w + 3, d + 1)
    return q


def xale(k, cor, franja=None, ponto=None):
    assert not k.menor, "o xale é de gente grande"
    R.xale(k, cor, franja, ponto, k.braco[0])


def manto(k, cor, barra=None, lado=1, broche=None, ate=3, estampa=None):
    """A capa presa num ombro só (1: o esquerdo dela): cai pelas costas e cobre esse braço."""
    w, h, d = k.tronco
    barra = barra or tom(cor, -0.3)
    o = k.osso("manto", "body", (0, k.topo, d / 2))
    q = k.caixa(o, (-w / 2 - 1, ate, d / 2 + 0.5), (w + 2, k.topo - ate, 1), "manto", 0.1).pintar(cor, "pano")
    if estampa:
        estampa(q)
    q.linha(-1, barra)
    k.balanca(o, "x", 2, 0.05, passo=14, vento=6)
    p = k.caixa("body", (-w / 2, k.topo - 4, -d / 2), (w, 4, d), "manto_ombro", 0.55).pintar(cor, "pano")
    cortar(p, "baixo", 0, 0, w - 1, d - 1)
    for x in range(w):  # na frente, o pano sobe até o ombro onde se prende
        do_ombro = w - 1 - x if lado > 0 else x
        for y in range(4):
            if y > 3 - do_ombro * 4 // w:
                p.ponto("frente", x, y, None)
            elif y == 3 - do_ombro * 4 // w:
                p.ponto("frente", x, y, barra)
    for s in k.mangas("manto_braco", 0, 6 if not k.menor else 4, 0.6, (lado,)):
        cortar(s.pintar(cor, "pano").linha(-1, barra), "baixo", 0, 0, 3, 3)
    if broche:
        k.caixa("body", ((w / 2 - 2.5) if lado > 0 else (-w / 2 + 0.5), k.topo - 2, -d / 2 - 1.4), (2, 2, 1), "broche", -0.1).pintar(broche, "metal")


def toga(k, cor, barra=None, tunica_cor="#F2EAD6", lado=1):
    """Túnica curta e, por cima, o pano comprido que sai de um ombro, cruza o peito e volta pela cintura."""
    barra = barra or tom(cor, -0.3)
    tunica(k, tunica_cor, ate=5, roda=0, manga="curta")
    w, h, d = k.tronco
    q = k.volta("toga", 0, h, 0.5).pintar(cor, "linho")
    cortar(q, "baixo", 0, 0, w - 1, d - 1)
    for face in ("frente", "tras"):
        do_ombro = (lambda x: w - 1 - x) if (lado > 0) == (face == "frente") else (lambda x: x)
        for x in range(w):
            topo = do_ombro(x) * h * 2 // (w * 3)
            for y in range(h):
                if y < topo:
                    q.ponto(face, x, y, None)
                elif y == topo:
                    q.ponto(face, x, y, barra)
                elif (y + do_ombro(x)) % 3 == 0:
                    q.ponto(face, x, y, tom(cor, -0.16))
    solto = "direita" if lado > 0 else "esquerda"
    cortar(q, solto, 0, 0, d - 1, h * 2 // 3), cortar(q, "cima", 0 if lado > 0 else w // 2, 0, w // 2 - 1 if lado > 0 else w - 1, d - 1)
    s = k.caixa("saia", (-w / 2 - 0.5, 4, -d / 2 - 0.5), (w + 1, k.quadril - 4, d + 1), "toga_saia", 0.4).pintar(cor, "linho").linha(-1, barra)
    for x in range(1, w, 3):
        s.coluna("frente", x, tom(cor, -0.14)), s.coluna("tras", x, tom(cor, -0.14))


def capa(k, cor, barra=None, ate=6):
    """Nas costas, presa nos dois ombros."""
    w, _, d = k.tronco
    o = k.osso("capa", "body", (0, k.topo, d / 2))
    k.caixa(o, (-w / 2, ate, d / 2 + 0.4), (w, k.topo - ate, 1), "capa", 0.1).pintar(cor, "pano").linha(-1, barra or tom(cor, -0.3))
    k.balanca(o, "x", 2.5, 0.05, passo=16, vento=8)


def colares(k, *cores):
    m = k.tronco[0] // 2
    q = k.volta("colares", k.tronco[1] - 5, 5, 0.6)
    for f in FACES:
        w, h = q.medida(f)
        cortar(q, f, 0, 0, w - 1, h - 1)
    for i, cor in enumerate(cores):
        for x, y in ((m - 3, 0), (m - 2, 1), (m - 1, 2), (m, 2), (m + 1, 1), (m + 2, 0)):
            q.ponto("frente", x, y + i, tom(cor, 0.15 if (x + i) % 2 else -0.12))


def brincos(k, cor="#F2C84A"):
    for s in (-1, 1):
        k.caixa("head", (4 if s > 0 else -5, 25, -1), (1, 2, 1), "brinco%d" % s, -0.2).pintar(cor, "metal")


def pulseiras(k, cor="#F2C84A"):
    for q in k.mangas("pulseira", k.braco[1] - 3, 1, 0.25):
        q.pintar(cor, "metal")


# ---------------------------------------------------------------- o que se leva

def bebe(k, cor, pele=None, cab="preto", gorro="#F2E6CC"):
    """O bebê às costas, enrolado no pano amarrado no peito."""
    assert not k.menor, "criança não carrega bebê"
    d = k.tronco[2] / 2
    o = k.osso("bebe", "body", (0, 18, d + 1))
    k.caixa(o, (-3, 13, d + 0.4), (6, 7, 4), "bebe_pano", 0.1).pintar(cor, "pano").linha(0, tom(cor, 0.2)).linha(-1, tom(cor, -0.3))
    p = PELE[pele] if pele else k.pele
    q = k.caixa(o, (-2.5, 19.4, d + 0.4), (5, 5, 4), "bebe_cabeca").pintar(p, "pele")
    q.pintar(gorro, "linho", "cima").pintar(gorro, "linho", "volta", y1=1).pintar(gorro, "linho", "frente").linha(1, tom(gorro, -0.25))
    q.desenho("tras", 0, 2, [".o.o.", "b.m.b"], {"o": "#2A1A14", "b": mistura(p, "#D85A4A", 0.5), "m": mistura(p, "#7A2A24", 0.6)})  # olha para quem vem atrás
    r = k.volta("bebe_tira", 6, 3, 0.55).pintar(cor, "pano").linha(1, tom(cor, -0.16), passo=2)
    cortar(r, "cima", 0, 0, 9, 9), cortar(r, "baixo", 0, 0, 9, 9)
    k.caixa("body", (-1, 18.4, -d - 1.2), (2, 2, 1), "bebe_no").pintar(cor, "pano", k=0.1)
    k.balanca(o, "x", 1.2, 0.05, passo=5)


def nas_costas(k, nome="carga"):
    """O osso do que se carrega nas costas: some quando a pessoa senta."""
    return k.osso("costas_" + nome, "body", (0, k.topo - 4, k.tronco[2] / 2 + 1))


def cesto_nas_costas(k, cor="#B9874A", dentro=(), faixa_cor=None):
    o, d = nas_costas(k, "cesto"), k.tronco[2] / 2
    y = k.quadril + 1
    R.cesto(k, o, -4, y, d + 0.6, 8, 8 if not k.menor else 5, 6, cor, "cesto", faixa_cor)
    for i, c in enumerate(dentro):
        k.caixa(o, (-3.4 + 2.4 * i, y + (7 if not k.menor else 4), d + 1.4 + i % 2), (2, 3, 2), "no_cesto%d" % i).pintar(c, "pano")
    for x in (-k.tronco[0] / 2 + 1, k.tronco[0] / 2 - 2):
        k.caixa("body", (x, k.quadril + 1, -d), (1, k.tronco[1] - 1, k.tronco[2]), "alca_c%g" % x, 0.72).pintar(tom(cor, -0.35), "couro")


def na_mao(k, lado=-1):
    """(o osso do braço, o x do meio da mão, o z da frente dela, a altura da palma). lado: -1, a direita dela."""
    x = k.tronco[0] / 2 + k.braco[0] / 2
    return ("right_arm" if lado < 0 else "left_arm"), lado * x, -k.braco[2] / 2, k.topo - k.braco[1] + 1


def cajado(k, cor=MADEIRA, alto=22, ponta=None, lado=-1):
    osso, x, z, _ = na_mao(k, lado)
    k.caixa(osso, (x - 0.5, 0, z - 1), (1, alto, 1), "cajado").pintar(cor, "madeira").linha(-1, tom(cor, -0.4))
    if ponta:
        k.caixa(osso, (x - 1, alto, z - 1.5), (2, 2, 2), "cajado_ponta", 0.05).pintar(ponta, "madeira")


def ferramenta(k, cabo=MADEIRA, ferro="#9AA6B4", tipo="martelo", lado=-1):
    """Na mão, apontada para baixo: martelo, foice, enxada, colher ou pincel."""
    osso, x, z, y = na_mao(k, lado)
    alto = dict(martelo=7, foice=7, enxada=14, colher=8, pincel=6)[tipo]
    k.caixa(osso, (x - 0.5, y - alto + 2, z - 0.8), (1, alto, 1), "cabo").pintar(cabo, "madeira")
    base = y - alto + 2
    if tipo == "martelo":
        k.caixa(osso, (x - 1, base - 2, z - 2.3), (2, 2, 4), "ferro").pintar(ferro, "metal" if ferro.startswith("#9") else "madeira")
    elif tipo == "foice":
        q = k.caixa(osso, (x - 0.5, base - 4, z - 4.8), (1, 5, 5), "ferro", -0.2).pintar(ferro, "metal")
        for lado_ in ("direita", "esquerda"):
            for i in range(5):
                for j in range(5):
                    u = i if lado_ == "esquerda" else 4 - i
                    if not 3.2 < ((u - 4) ** 2 + (j - 0) ** 2) ** 0.5 < 5:
                        q.ponto(lado_, i, j, None)
    elif tipo == "enxada":
        k.caixa(osso, (x - 1.5, base - 1, z - 3.6), (3, 1, 3), "ferro").pintar(ferro, "metal")
    elif tipo == "colher":
        k.caixa(osso, (x - 1, base - 2, z - 1.4), (2, 2, 2), "ferro").pintar(ferro, "madeira")
    else:
        k.caixa(osso, (x - 0.5, base - 2, z - 0.8), (1, 2, 1), "ferro", 0.2).pintar(ferro, "pena")


def tigela(k, cor="#B8763A", dentro="#F2E6CC", lado=1, fumaca=False):
    """Uma tigela segura na mão, com a boca para cima."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 2, y - 1, z - 3.6), (4, 2, 4), "tigela").pintar(cor, "madeira").pintar(dentro, "liso", "cima", 1, 1, 2, 2).linha(-1, tom(cor, -0.3))


def balde(k, cor="#A8743E", dentro="#F4F0E4", lado=1, aro="#6A6A72"):
    osso, x, z, y = na_mao(k, lado)
    o = k.osso("balde", osso, (x, y, z + 2))
    q = k.caixa(o, (x - 2, y - 7, z), (4, 5, 4), "balde").pintar(cor, "madeira").linha(1, aro).linha(-1, aro)
    q.pintar(dentro, "liso", "cima", 1, 1, 2, 2)
    a = k.caixa(o, (x - 2, y - 2, z + 2), (4, 2, 0), "alca_do_balde")
    a.desenho("frente", 0, 0, [".aa.", "a..a"], {"a": aro})
    k.balanca(o, "x", 4, 0.07, passo=12)


def cesto_na_mao(k, cor="#B9874A", dentro=(), lado=1):
    osso, x, z, y = na_mao(k, lado)
    o = k.osso("cesto_da_mao", osso, (x, y, z + 2))
    R.cesto(k, o, x - 2.5, y - 6, z - 0.5, 5, 4, 5, cor, "cesto_m")
    for i, c in enumerate(dentro):
        k.caixa(o, (x - 2 + 1.6 * (i % 2), y - 3, z + 1.6 * (i // 2)), (2, 2, 2), "no_cesto_m%d" % i).pintar(c, "pano")
    a = k.caixa(o, (x - 2.5, y - 2, z + 2), (5, 2, 0), "alca_do_cesto")
    a.desenho("frente", 0, 0, [".aaa.", "a...a"], {"a": tom(cor, -0.3)})
    k.balanca(o, "x", 3, 0.07, passo=10)


PECAS = {n: f for n, f in list(globals().items()) if callable(f) and not n.startswith("_") and getattr(f, "__module__", "") == __name__ and n not in ("Pessoa", "la", "em_volta", "grega", "nas_costas", "na_mao")}


def vestir(nome, ficha):
    """Uma linha da tabela vira uma pessoa."""
    f = dict(ficha)
    idade = f.pop("idade", "adulto")
    k = Pessoa(nome, idade, f.pop("largo", 0), f.pop("medidas", None))
    k.pele = PELE[f.pop("pele")]
    for c in k.c.values():
        c.pintar(k.pele, "pele")
    jeito, cor, *resto = f.pop("cabelo")
    cab = CABELO.get(cor, cor)
    mulher = idade in (*MULHER, "crianca")
    olho = f.pop("olho", "castanho")
    rosto(k.c["cabeca"], k.pele, olho=OLHO[olho], cilio=None if olho == "preto" else OLHO["castanho"], sobrancelha=tom(cab, -0.25) if cor not in ("branco", "loiro") else tom(cab, -0.35),
        idade=RUGAS.get(idade, 0), moca=mulher, bochecha=f.pop("bochecha", mistura(k.pele, "#C8503A", 0.55)), boca=f.pop("boca", None), bravo=f.pop("bravo", 0))
    chapeu = f.pop("cabeca", None)
    nome_dele = chapeu and (chapeu[0] if isinstance(chapeu[0], str) else "outro")
    if nome_dele == "lenco" and not (isinstance(chapeu[-1], dict) and chapeu[-1].get("no", "queixo") != "queixo"):
        nome_dele = "lenco no queixo"
    _cabelo(k, None if nome_dele == "faixa_na_testa" else nome_dele, jeito, cab, *resto)
    barba = f.pop("barba", None)
    if barba:
        cb = CABELO.get(barba[1], barba[1])
        if barba[0] == "bigode":
            R.bigode(k, cb, *barba[2:])
        elif barba[0] == "cavanhaque":
            o = k.osso("barba_ponta", "head", (0, 24, -4))
            k.caixa(o, (-1, 24 - (barba[2] if len(barba) > 2 else 2), -4.8), (2, barba[2] if len(barba) > 2 else 2, 1), "barba_ponta").pintar(cb, "cabelo")
            k.balanca(o, "x", 2, 0.05, passo=4)
        else:
            R.barba(k, cb, *barba[2:])
            if "cabelo" in k.caixas and cor == "branco":
                R.temporas(k)
    oculos = f.pop("oculos", None)
    if oculos:
        R.oculos(k, "#3A3034" if oculos is True else oculos)
    for onde in (f.pop("roupa", ()), (chapeu,) if chapeu else (), f.pop("leva", ())):
        for peca, *resto in onde:
            mais = resto.pop() if resto and isinstance(resto[-1], dict) else {}
            (PECAS[peca] if isinstance(peca, str) else peca)(k, *resto, **mais)
    assert not f, "%s: não sei o que é %s" % (nome, ", ".join(f))
    return k


# ---------------------------------------------------------------- conferir e gravar

BRACO = {"right_arm": {"rotation": [0, 0, 6]}, "left_arm": {"rotation": [0, 0, -6]}}
ANDANDO = {"right_arm": {"rotation": [-24, 0, 4]}, "left_arm": {"rotation": [24, 0, -4]}, "right_leg": {"rotation": [26, 0, 0]}, "left_leg": {"rotation": [-26, 0, 0]}}
SENTADA = {"right_arm": {"rotation": [-36, 0, 0]}, "left_arm": {"rotation": [-36, 0, 0]}, "right_leg": {"rotation": [-56, 9, 0]}, "left_leg": {"rotation": [-56, -9, 0]},
    "saia": {"rotation": [-47, 0, 0]}, "saia_barra": {"rotation": [36, 0, 0]}, "avental": {"rotation": [-40, 0, 0]}}  # client/vila/PovoRenderer


def povo(id_):
    return importlib.import_module("povos." + id_)


def gente(id_, qual=None):
    return [vestir("%s_%d" % (id_, i), f) for i, f in enumerate(povo(id_).GENTE) if qual is None or i == qual]


def aprendizes(id_):
    """Os dois jovens do povo que querem ser Galistas, cada um nas três roupas do caminho (<id>_aprendiz<0|1>_<0|1|2>).

    Começam com a roupa de todo dia e um chapéu emprestado, grande demais; depois ganham o lenço e o chapéu já quase serve; no fim
    têm a roupa de festa do povo ({@code festa}), um chapéu que serve ({@code cabeca}) e a pena do galeto ({@code pena}).
    {@code lenco}: outra cor, onde o lenço vermelho já quer dizer outra coisa.
    """
    l = []
    for i, f in enumerate(povo(id_).APRENDIZ):
        f = dict(f)
        grande, festa, cabeca, pena = (f.pop(x) for x in ("grande", "festa", "cabeca", "pena"))
        lenco = (lenco_de_galista, *([f.pop("lenco")] if "lenco" in f else []))
        for etapa, mais in enumerate((dict(cabeca=(*grande, dict(folga=2))), dict(cabeca=(*grande, dict(folga=1)), leva=[lenco]),
                dict(roupa=festa, cabeca=cabeca, leva=[lenco, (pena_no_chapeu, *pena)]))):
            l.append(vestir("%s_aprendiz%d_%d" % (id_, i, etapa), dict(f, **mais)))
    return l


def folha(quem, saida, escala=7):
    """Cada pessoa numa coluna: de frente, de três quartos, de costas, andando e sentada."""
    vistas = [[p.vista(0, 0, escala, BRACO), p.vista(32, -12, escala, BRACO), p.vista(180, 0, escala, BRACO), p.vista(52, -8, escala, ANDANDO), p.vista(40, -8, escala, SENTADA)] for p in quem]
    larg = max(i.width for v in vistas for i in v)
    altos = [max(v[l].height for v in vistas) for l in range(5)]
    f = Image.new("RGB", (larg * len(vistas), sum(altos)), (150, 176, 140))
    for i, v in enumerate(vistas):
        for l, im in enumerate(v):
            f.paste(im, (i * larg + (larg - im.width) // 2, sum(altos[:l + 1]) - im.height))
    f.save(saida)
    return f


def gravar(id_):
    """Os corpos do povo, na ordem da lista de dados: o jogo e o desenho têm de contar a mesma gente."""
    quem = gente(id_)
    dados = json.loads((DADOS / (id_ + ".json")).read_text(encoding="utf-8"))["gente"]
    assert [d["corpo"] for d in dados] == [p.nome for p in quem], "os corpos de %s não são os do arquivo de dados" % id_
    for d, p in zip(dados, quem):
        assert d["idade"] == p.idade and d["mulher"] in ((True, False) if p.menor else (p.idade in MULHER,)), "%s: a idade do desenho não é a do arquivo de dados" % p.nome
    for velho in [*(RECURSOS / "gente/povos").glob(id_ + "_*"), *(RECURSOS / "textures/entity/povos").glob(id_ + "_*")]:
        velho.unlink()
    for p in quem + aprendizes(id_):
        p.salvar("povos")
    return len(quem)
