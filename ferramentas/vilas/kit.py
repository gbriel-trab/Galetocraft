"""As partes de que uma casa é feita: parede, porta, janela, telhado, varanda, chaminé, muro, horta. Servem para qualquer estilo.

O estilo (estilos/<nome>.py) diz os materiais; cada planta junta as partes. A altura CHAO é a do bloco de grama: embaixo dela vai o
alicerce, que só aparece em ladeira, e a rua fica na mesma altura.
"""
import math
import zlib
from dataclasses import dataclass, field

from .nbt import Byte
from .pecas import GIRO, OPOSTO, PASSO, horario

CHAO = 3                                                                         # três camadas de alicerce embaixo da grama
# E.chao = DO_LUGAR: no jogo entra aqui o que já cobria a terra (capim, areia, barro: vila/ChaoDoLugar.java). Quem usa não põe este bloco em mais nada
DO_LUGAR = "coarse_dirt"


def acaso(x, y, z, semente=0):
    """Um número de 0 a 1 que só depende do lugar: a mesma planta sai sempre igual."""
    return (zlib.crc32(b"%d,%d,%d,%d" % (x, y, z, semente)) & 0xffffff) / 0x1000000


def disco(r):
    """Os lugares (x, z) de um círculo de raio r em volta do zero."""
    n = int(r + 1)
    return {(x, z) for x in range(-n, n + 1) for z in range(-n, n + 1) if math.hypot(x, z) <= r}


def aro(r):
    """Só a beira do círculo."""
    d = disco(r)
    return {(x, z) for x, z in d if any((x + a, z + b) not in d for a, b in PASSO.values())}


def _partes(texto):
    r = []
    for p in texto.split("|"):
        nome, _, peso = p.partition("*")
        r.append((nome, float(peso or 1)))
    total = sum(w for _, w in r)
    return [(n, w / total) for n, w in r]


def sortear(texto, k):
    """'a*2|b' e um número de 0 a 1: qual dos dois sai."""
    return _tirar(_partes(texto), k)


def _tirar(partes, k):
    for n, w in partes:
        k -= w
        if k < 0:
            return n
    return partes[-1][0]


def mistura(texto, semente=0):
    """'calcite*4|white_concrete': um bloco para cada lugar, sorteado pela posição."""
    partes = _partes(texto)
    if len(partes) == 1:
        return texto
    return lambda x, y, z: _tirar(partes, acaso(x, y, z, semente))


CHEIO = dict(brick="bricks", stone_brick="stone_bricks", mossy_stone_brick="mossy_stone_bricks", mud_brick="mud_bricks", resin_brick="resin_bricks",
             deepslate_tile="deepslate_tiles", deepslate_brick="deepslate_bricks", quartz="quartz_block", tuff_brick="tuff_bricks", purpur="purpur_block")
MADEIRAS = ("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "pale_oak", "bamboo", "crimson", "warped")


class Telha:
    """Uma mistura de famílias que têm escada e laje: 'brick*4|granite*3'."""

    def __init__(self, texto, semente=7):
        self.partes, self.semente = _partes(texto), semente

    def _f(self, x, y, z):
        return _tirar(self.partes, acaso(x, y, z, self.semente))

    def escada(self, lado, half="bottom"):
        return lambda x, y, z: "%s_stairs[facing=%s,half=%s]" % (self._f(x, y, z), lado, half)

    def laje(self, tipo="bottom"):
        return lambda x, y, z: "%s_slab[type=%s]" % (self._f(x, y, z), tipo)

    def cheio(self):
        def f(x, y, z):
            n = self._f(x, y, z)
            return n + "_planks" if n in MADEIRAS else CHEIO.get(n, n)
        return f


@dataclass
class Cor:
    """A cor de uma casa: a faixa de baixo, a porta, a folha da janela e as flores."""
    faixa: str
    porta: str
    folha: str
    flores: tuple = ("potted_poppy", "potted_dandelion", "potted_oxeye_daisy")
    pano: str = "white"


@dataclass
class Estilo:
    id: str
    cores: list
    parede: object
    telha: Telha
    cumeeira: Telha
    madeira: str                                                                 # a das cercas, vigas e móveis
    esteio: str                                                                  # tora dos postes da varanda e das vigas
    base: object                                                                 # alicerce e pé de chaminé
    piso: object                                                                 # de dentro de casa
    ladrilho: object                                                             # da varanda
    muro: str = "smooth_quartz"
    capa: str = "brick"
    vidro: str = "glass_pane"
    luz: str = "lantern"
    movel: str = ""                                                              # madeira das prateleiras (vazio = a mesma das vigas)
    mesa: str = "scaffolding[distance=0,bottom=false]"                           # o andaime tem tampo e quatro pés: é a mesa que mais parece mesa
    # o chão e as plantas do traçado (tracado.py)
    rua: object = mistura("dirt_path")                                           # rua de terra, no sítio e na vila
    pedra: object = mistura("cobblestone")                                       # calçada, trilha e pé de muro
    roda: object = mistura("packed_mud")                                         # o chão batido do meio da praça
    risco: object = mistura("mud_bricks")                                        # o risco no meio dela
    aro: object = mistura("stone_bricks")                                        # a beira da roda
    praca: object = None                                                         # o calçamento da praça da cidade: função (x, z, distância do meio)
    jardim: str = "poppy|dandelion|oxeye_daisy|short_grass*2"
    arbusto: str = "azalea|flowering_azalea"
    arvore: object = None                                                        # a mais bonita do lugar: (p, x, y, z, semente)
    sombra: object = None                                                        # copa larga, para banco e quintal
    alta: object = None                                                          # em fila na entrada
    # onde a terra não é de grama, ou onde a entrada e a rua são de outro jeito
    chao: object = "grass_block"                                                 # o chão do lote e do largo onde ninguém pôs nada (DO_LUGAR: o que já estava lá)
    terra: object = "dirt"                                                       # e o que há embaixo dele, no lote
    canteiro: object = "grass_block"                                             # o chão das plantas de canteiro
    moita: str = "flowering_azalea|azalea"                                       # nas pontas dos canteiros do largo
    mato: str = "short_grass*7|poppy*3"                                          # o que nasce sozinho no fundo do lote
    beira: str = "flowering_azalea*4|azalea*3|poppy*4|oxeye_daisy*3|short_grass*6"      # na beira da rua
    mureta: str = "cobblestone*3|mossy_cobblestone|stone_bricks"  # do poço
    sebe: str = "flowering_azalea_leaves[persistent=true]*9|azalea_leaves[persistent=true]*11"    # atrás das barracas
    pe: object = "cobblestone_wall"                                              # o pé dos lampiões e do sino
    guia: str = "stone_brick*8|mossy_stone_brick*2"                              # laje em volta dos canteiros da cidade
    bulbo: str = "waxed_copper_bulb"                                             # as doze luzes no chão da roda
    leito: object = None                                                         # a rua: (p, e, comprido, oeste, leste, semente, calcada)
    alto_da_rua: int = 5                                                         # mais que isso, só para quem estende coisa de um lado ao outro
    parado: object = None                                                        # o que descansa no largo do sítio, no lugar do carro de boi: (p, e, x, y, z)
    fonte: object = None                                                         # o que há no jardim da cidade, no lugar do chafariz: (p, e, x, y, z)
    poste: object = None                                                         # o lampião de dois braços da praça: (p, e, x, y, z, eixo)
    porteira: object = None                                                      # a entrada: (e, calcada)
    poco: object = None                                                          # rua que acaba num poço: (e, calcada)
    mirante: object = None                                                       # rua que acaba num tablado alto: (e, calcada)
    # a rua no morro (estrada.py)
    degrau: str = "cobblestone_stairs"                                           # onde ela sobe
    degrau_da_cidade: str = "stone_brick_stairs"
    aterro: str = "dirt"                                                         # o que a segura onde o morro desce
    arrimo: str = "cobblestone"                                                  # a beira do aterro
    ponte: str = "spruce_planks"                                                 # por cima d'água ou de uma grota
    estaca: str = "stripped_spruce_log"                                          # e o que segura a ponte
    tambem_rua: tuple = ()                                                       # blocos de rua ou degrau que faltam em CHAO_DE_RUA (montagem.py)
    # as bancas (barracas.py)
    mercadorias: dict = field(default_factory=dict)                              # {ofício: só o que muda em MERCADORIAS}
    pano: dict = field(default_factory=dict)                                     # {ofício: a madeira da lista escura do toldo, ou o par (escura, clara)}
    barraca: object = None                                                       # a armação deste povo, no lugar do toldo e do quiosque: (e, ofício) -> Peca

    @property
    def cerca(self):
        return self.madeira + "_fence"

    @property
    def prateleira(self):
        return (self.movel or self.madeira) + "_shelf"

    @property
    def portao(self):
        return self.madeira + "_fence_gate"


# ------------------------------------------------------------------ parede, porta e janela
def alicerce(p, e, x0, z0, x1, z1, ate=CHAO):
    """Pedra embaixo da casa inteira: em ladeira ela aparece como um pé de pedra, e nunca fica um vão."""
    p.encher((x0, 0, z0), (x1, ate, z1), e.base)


def assentar(p, e, chao=CHAO):
    """O chão do estilo onde o lote não pôs nada, e ar por cima: em ladeira o quintal fica plano e o morro não entra nele."""
    larg, alt, fundo = p.tam
    for x in range(larg):
        for z in range(fundo):
            for y in range(chao + 1):
                if p.ver(x, y, z) is None:
                    p.por(x, y, z, e.chao if y == chao else e.terra)
    p.limpar((0, chao + 1, 0), (larg - 1, alt - 1, fundo - 1))
    return p.fechar()


def paredes(p, e, c, x0, z0, x1, z1, y, alto, faixa=1):
    """As quatro paredes, com a faixa de cor embaixo; por dentro fica ar."""
    p.encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air")
    p.paredes((x0, y, z0), (x1, y + alto - 1, z1), e.parede)
    if faixa:
        p.paredes((x0, y, z0), (x1, y + faixa - 1, z1), c.faixa)


def porta(p, x, y, z, lado, bloco, mao="left"):
    """lado: para onde a casa olha ali (a fachada é north)."""
    for i, half in enumerate(("lower", "upper")):
        p.por(x, y + i, z, "%s[facing=%s,half=%s,hinge=%s,open=false]" % (bloco, OPOSTO[lado], half, mao))


def folha(bloco, lado, aberta=True, half="bottom"):
    return "%s[facing=%s,open=%s,half=%s]" % (bloco, lado, str(aberta).lower(), half)


def janela(p, e, c, x, y, z, lado, larg=1, alt=1, vaso=True, folhas=True, k=0):
    """Vão de vidro com folhas abertas dos dois lados e, embaixo, uma tábua com vasos de flor. (x, y, z) é a ponta de menor x e z."""
    dx, dz = PASSO[lado]
    ex, ez = (1, 0) if dz else (0, 1)
    for i in range(larg):
        for j in range(alt):
            p.por(x + ex * i, y + j, z + ez * i, e.vidro)
        if vaso:
            fx, fz = x + ex * i + dx, z + ez * i + dz
            p.por(fx, y - 1, fz, folha(c.folha, lado, False, "top"))
            p.por(fx, y, fz, c.flores[(k + i) % len(c.flores)])
    for i in (-1, larg) if folhas else ():
        for j in range(alt):
            p.por(x + ex * i + dx, y + j, z + ez * i + dz, folha(c.folha, lado))


# ------------------------------------------------------------------ telhado
class Telhado:
    """Junta as águas antes de pôr a telha: onde duas se cruzam, vale a mais alta, e o rincão se ajeita sozinho.

    O perfil de uma água vai da beira para a cumeeira: b = laje de baixo, t = laje de cima (juntas, sobem meio bloco por passo, o
    beiral que se abre das casas antigas), e = escada (sobe um bloco por passo), E = bloco com escada em cima (sobe dois).
    """
    SOBE = dict(b=0, t=1, e=1, E=2)

    def __init__(self, e, telha=None, cumeeira=None):
        self.e, self.telha, self.cume = e, telha or e.telha, cumeeira or e.cumeeira
        self.c = {}

    def _quer(self, x, z, y, tipo, lado):
        alto = 2 * y + {"b": 1, "t": 2, "e": 1.5, "E": 3.5, "c": 3, "p": 2}[tipo]
        if (x, z) not in self.c or alto > self.c[x, z][0]:
            self.c[x, z] = (alto, y, tipo, lado)

    def agua(self, xs, zs, y, perfil, lado):
        """Uma água só (varanda, puxado). lado: para onde ela sobe. O perfil corre em z se sobe para o sul ou o norte, senão em x."""
        deitada = lado in ("south", "north")
        passos = list(zs if deitada else xs)
        if lado in ("north", "west"):
            passos.reverse()
        assert len(passos) == len(perfil), "perfil de %d para %d passos" % (len(perfil), len(passos))
        for q, c in zip(passos, perfil):
            for o in (xs if deitada else zs):
                self._quer(o if deitada else q, q if deitada else o, y, c, lado)
            y += self.SOBE[c]
        return y

    def duas_aguas(self, x0, x1, z0, z1, y, frente, fundo, eixo="x"):
        """Cumeeira no eixo dito. y: altura da beira da frente (norte, ou oeste se a cumeeira corre em z). Devolve a altura da cumeeira."""
        n = len(frente)
        if eixo == "x":
            assert n + len(fundo) + 1 == z1 - z0 + 1, "o perfil não fecha: %d + %d + 1 != %d" % (n, len(fundo), z1 - z0 + 1)
            topo = self.agua(range(x0, x1 + 1), range(z0, z0 + n), y, frente, "south")
            self.agua(range(x0, x1 + 1), range(z1 - len(fundo) + 1, z1 + 1), topo - sum(self.SOBE[c] for c in fundo), fundo, "north")
            cume = [(x, z0 + n) for x in range(x0, x1 + 1)]
        else:
            assert n + len(fundo) + 1 == x1 - x0 + 1, "o perfil não fecha: %d + %d + 1 != %d" % (n, len(fundo), x1 - x0 + 1)
            topo = self.agua(range(x0, x0 + n), range(z0, z1 + 1), y, frente, "east")
            self.agua(range(x1 - len(fundo) + 1, x1 + 1), range(z0, z1 + 1), topo - sum(self.SOBE[c] for c in fundo), fundo, "west")
            cume = [(x0 + n, z) for z in range(z0, z1 + 1)]
        for x, z in cume:
            self._quer(x, z, topo - 1, "c", None)
        return topo

    def quatro_aguas(self, x0, x1, z0, z1, y, perfil):
        """Anéis que sobem para dentro; o que sobra no meio é a cumeeira. Devolve a altura dela."""
        for c in perfil:
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    if x in (x0, x1) or z in (z0, z1):
                        self._quer(x, z, y, c, "south" if z == z0 else "north" if z == z1 else "east" if x == x0 else "west")
            y += self.SOBE[c]
            x0, z0, x1, z1 = x0 + 1, z0 + 1, x1 - 1, z1 - 1
            if x0 > x1 or z0 > z1:
                return y
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                self._quer(x, z, y - 1, "c", None)
        return y

    def altura(self, x, z):
        """O bloco mais alto que uma parede pode ter ali sem furar a telha."""
        return self.c[x, z][1] - 1

    def oitao(self, p, xs, zs, y, parede=None):
        """Sobe paredes de y até a telha."""
        for x in xs:
            for z in zs:
                for yy in range(y, self.altura(x, z) + 1):
                    p.por(x, yy, z, parede or self.e.parede)

    def por(self, p, cheias=()):
        """Põe as telhas. cheias: lugares em cima de parede, onde a laje de cima vira bloco inteiro para não sobrar fresta."""
        cheias = set(cheias)
        for (x, z), (_, y, tipo, lado) in self.c.items():
            if tipo == "c":
                p.por(x, y, z, self.telha.cheio()).por(x, y + 1, z, self.cume.laje("bottom"))
            elif tipo in "eE":
                if tipo == "E":
                    p.por(x, y, z, self.telha.cheio())
                p.por(x, y + (tipo == "E"), z, self.telha.escada(lado))
            else:
                p.por(x, y, z, self.telha.laje("bottom" if tipo == "b" else "double" if (x, z) in cheias else "top"))
        return self

    def beirada(self, p, lugares, telha):
        """Põe de novo as telhas destes lugares, de outra madeira: a tábua clara que contorna o telhado."""
        t = Telhado(self.e, telha, telha)
        t.c = {q: v for q, v in self.c.items() if q in set(lugares)}
        t.por(p)
        return self


def chapeu(p, e, cx, cz, y, aneis, telha=None):
    """Telhado redondo, em anéis (raio, tipo) de fora para dentro. b e t: como nas águas; e: sobe um bloco; E: sobe dois. Devolve (telhado, altura da ponta)."""
    t = Telhado(e, telha)
    cheio = t.telha.cheio()
    for i, (r, tipo) in enumerate(aneis):
        dentro = disco(aneis[i + 1][0]) if i + 1 < len(aneis) else {(0, 0)}
        for x, z in disco(r) - dentro:
            lado = ("north" if z > 0 else "south") if abs(z) >= abs(x) else ("west" if x > 0 else "east")
            if tipo == "E":
                p.por(cx + x, y, cz + z, cheio)
            t._quer(cx + x, cz + z, y + (tipo == "E"), tipo.lower(), lado)
            if i > 1:
                p.por(cx + x, y - 1, cz + z, cheio)                             # sem isto dá para ver o céu entre um anel e outro
        y += dict(b=0, t=1, e=1, E=2)[tipo]
    t.por(p)
    for (x, z), (_, h, _, _) in t.c.items():                                    # no canto em que um anel fica fino, a palha desce até o de fora
        for yy in range(min(t.c[x + a, z + b][1] for a, b in PASSO.values() if (x + a, z + b) in t.c) + 1, h):
            if p.ver(x, yy, z) is None:
                p.por(x, yy, z, cheio)
    p.encher((cx, y - 1, cz), (cx, y, cz), cheio).por(cx, y + 1, cz, t.telha.laje("bottom"))
    return t, y


def chamine(p, e, x, z, y0, y1, corpo="bricks", boca="dark_oak_trapdoor"):
    """Chaminé com fumaça de verdade: a fogueira fica escondida na boca."""
    p.encher((x, y0, z), (x, y1, z), corpo)
    p.por(x, y1 + 1, z, "campfire[lit=true,signal_fire=false]")
    p.marcar("fogo", x, y1 + 1, z)
    for lado in GIRO:
        d = PASSO[lado]
        p.por(x + d[0], y1 + 1, z + d[1], folha(boca, lado))


# ------------------------------------------------------------------ gente
def capacho(p, x, y, z, lado="north", gente=1, porta=0):
    """O capacho de uma porta: é ele que chama quem mora ali. A porta fica logo atrás; as marcas da casa vão na memória dele.

    porta: em casa de várias portas, 0, 1, 2... para os vizinhos de parede não saírem com o mesmo corpo.
    """
    p.por(x, y, z, "galetocraft:capacho[facing=%s]" % lado, dict(gente=gente, porta=porta))
    p.marcar("capacho", x, y, z, lado)


def ladrilho(p, x, y, z, gente=0, lado="north", grande=False):
    """O ladrilho do galo, no chão: guarda as marcas de um lugar sem porta (a praça, o pomar). gente: quantos passeiam por ali.

    O grande é o do meio da praça: o desenho dele cobre os oito blocos em volta.
    """
    p.por(x, y, z, "galetocraft:ladrilho[facing=%s,grande=%s]" % (lado, str(grande).lower()), dict(gente=gente))
    p.marcar("ladrilho", x, y, z, lado)


def banca(p, oficio, x, y, z, lado="north"):
    """O balcão de quem vende: a pessoa fica atrás dele, olhando para o lado dito."""
    p.por(x, y, z, "galetocraft:banca[facing=%s,oficio=%s]" % (lado, oficio))
    p.marcar("banca", x, y, z, lado)


def luz(p, x, y, z, bloco="waxed_copper_bulb"):
    """Luz de dentro de casa: acende às seis da tarde e apaga quando a casa vai dormir."""
    p.por(x, y, z, bloco + "[lit=false]")
    p.marcar("luz", x, y, z)


def banco(p, x, y, z, lado, bloco):
    """Assento de meio bloco, onde alguém senta à tardinha. lado: para onde olha quem senta."""
    p.por(x, y, z, "%s_stairs[facing=%s]" % (bloco, OPOSTO[lado]))
    p.marcar("banco", x, y, z, lado)


def servico(p, talento, x, y, z):
    """Um bloco em que um galeto trabalha, quando não dá para adivinhar pelo que ele é: lenha, mina, obra, pesca (lida.py acha de onde se alcança)."""
    p.marcar("servico_" + talento, x, y, z)


# ------------------------------------------------------------------ dentro
def cama(p, x, y, z, lado, cor):
    """(x, z) é o pé; a cabeceira fica para o lado dito."""
    d = PASSO[lado]
    p.por(x, y, z, "%s_bed[facing=%s,part=foot]" % (cor, lado)).por(x + d[0], y, z + d[1], "%s_bed[facing=%s,part=head]" % (cor, lado))


def bau(p, x, y, z, lado, tabela="galetocraft:chests/vila/casa"):
    p.por(x, y, z, "chest[facing=%s]" % lado, dict(id="minecraft:chest", LootTable=tabela))


def assento(p, x, y, z, lado, bloco):
    """Cadeira de dentro de casa. lado: para onde olha quem senta."""
    p.por(x, y, z, "%s_stairs[facing=%s]" % (bloco, OPOSTO[lado]))


def mesa(p, e, x, y, z, em_cima=None):
    p.por(x, y, z, e.mesa)
    if em_cima:
        p.por(x, y + 1, z, em_cima)


def prateleira(p, e, x, y, z, lado, *coisas):
    """Prateleira de parede com até três coisas à mostra. lado: para onde ela olha; a parede fica atrás."""
    itens = [dict(Slot=Byte(i), id=c if ":" in c else "minecraft:" + c, count=1) for i, c in enumerate(coisas) if c]
    p.por(x, y, z, "%s[facing=%s]" % (e.prateleira, lado), dict(id="minecraft:shelf", Items=itens, align_items_to_bottom=True))


def pano_de_parede(p, x, y, z, lado, cor, linha="white", desenhos=("flower", "curly_border")):
    """Pano bordado na parede: o bloco fica em y e o pano desce até o meio de y - 1."""
    p.por(x, y, z, "%s_wall_banner[facing=%s]" % (cor, lado), dict(id="minecraft:banner", patterns=[dict(pattern="minecraft:" + d, color=linha) for d in desenhos]))


def tapete(p, x0, z0, x1, z1, y, beira, meio):
    """Tapete de duas cores. Não passa por cima do que já está no chão."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (p.ver(x, y, z) or ("minecraft:air",))[0] == "minecraft:air":
                p.por(x, y, z, (beira if x in (x0, x1) or z in (z0, z1) else meio) + "_carpet")


def viga(p, e, x0, x1, y, z, *luzes):
    """Viga de fora a fora da sala, com a luz embutida nela: nada pendurado na altura da cabeça."""
    p.encher((x0, y, z), (x1, y, z), e.esteio + "[axis=x]")
    for x in luzes:
        luz(p, x, y, z)


# ------------------------------------------------------------------ quintal
def muro_baixo(p, e, c, pontos, y=CHAO + 1):
    """Muro caiado com capa de telha."""
    for x, z in pontos:
        p.por(x, y, z, e.parede).por(x, y + 1, z, e.capa + "_slab[type=bottom]")


def mureta(p, e, x0, x1, z, portoes=(), y=CHAO + 1):
    """Frente de casa: pilares caiados com capa de telha e cerca baixa entre eles. portoes: os x por onde se entra."""
    pilares = {x0, x1} | {x + d for x in portoes for d in (-1, 1)}
    for x in range(x0, x1 + 1):
        if x in portoes:
            continue
        if x in pilares:
            p.por(x, y, z, e.parede).por(x, y + 1, z, e.capa + "_slab[type=bottom]")
        else:
            p.por(x, y, z, e.cerca)


def fundos(p, e, x0, x1, z0, z1, y=CHAO + 1):
    """Cerca dos dois lados e atrás."""
    for z in range(z0, z1 + 1):
        p.por(x0, y, z, e.cerca).por(x1, y, z, e.cerca)
    for x in range(x0, x1 + 1):
        p.por(x, y, z1, e.cerca)


def roca(p, x0, z0, x1, z1, y, plantas, agua=None):
    """Canteiros de terra molhada, cada fileira com uma planta."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if agua is not None and x == agua:
                p.por(x, y, z, "water")
                continue
            p.por(x, y, z, "farmland[moisture=7]")
            planta = plantas[(x - x0) % len(plantas)]
            if planta:
                p.por(x, y + 1, z, planta)


def lampiao(p, e, x, y, z, alto=3):
    p.por(x, y, z, e.pe)
    p.encher((x, y + 1, z), (x, y + alto - 1, z), e.cerca).por(x, y + alto, z, e.luz)


def lampiao_duplo(p, e, x, y, z, eixo="x"):
    """O lampião da praça: um poste com braço dos dois lados, um lampião pendurado em cada um e um telhadinho por cima.

    O telhadinho não é enfeite: sem ele o poste com o braço vira uma cruz, e cruzeiro não entra no jogo.
    """
    if e.poste:
        return e.poste(p, e, x, y, z, eixo)
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    p.por(x, y, z, e.pe).encher((x, y + 1, z), (x, y + 3, z), e.cerca)
    for d in (-1, 0, 1):
        p.por(x + d * dx, y + 4, z + d * dz, e.capa + "_slab")
        if d:
            p.por(x + d * dx, y + 3, z + d * dz, e.cerca).por(x + d * dx, y + 2, z + d * dz, e.luz + "[hanging=true]")


def poleiro(p, e, x, y, z, lado, quantos=0):
    """Poleiro da vila: os galetos da terra do estilo dormem nele. quantos: quantos moram ali."""
    memoria = dict(id="galetocraft:poleiro", da_vila=quantos, estilo=e.id)
    p.por(x, y, z, "galetocraft:poleiro[facing=%s,half=lower]" % lado, memoria).por(x, y + 1, z, "galetocraft:poleiro[facing=%s,half=upper]" % lado)


# ------------------------------------------------------------------ plantas
def bola(p, cx, cy, cz, rx, ry, rz, bloco, semente=0, falha=.35):
    """Copa de árvore: um ovo de folhas com a beira irregular. Não tira nada que já esteja no lugar."""
    for x in range(int(cx - rx - 1), int(cx + rx + 2)):
        for y in range(int(cy - ry - 1), int(cy + ry + 2)):
            for z in range(int(cz - rz - 1), int(cz + rz + 2)):
                d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2
                if d <= 1 and (d < .62 or acaso(x, y, z, semente) > falha) and p.dentro(x, y, z) and p.ver(x, y, z) is None:
                    p.por(x, y, z, bloco)


def ipe(p, x, y, z, alto=5, tronco="cherry_log", copa="cherry_leaves[persistent=true]", semente=3, petalas=True, raio=3.2):
    """Ipê-rosa: tronco fino que abre em galhos, copa redonda e um tapete de pétalas no chão."""
    p.encher((x, y, z), (x, y + alto - 1, z), tronco + "[axis=y]")
    for i, (dx, dz) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1))):
        if acaso(x + dx, y, z + dz, semente) < .75:
            h = y + alto - 2 + i % 2
            p.por(x + dx, h, z + dz, "%s[axis=%s]" % (tronco, "x" if dx else "z"))
    bola(p, x, y + alto + .4, z, raio, raio * .72, raio, copa, semente)
    bola(p, x + 1.4, y + alto + 1.6, z - .6, raio * .62, raio * .55, raio * .62, copa, semente + 1)
    if petalas:
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                a = acaso(x + dx, 0, z + dz, semente + 9)
                if dx * dx + dz * dz <= 10 and a < .55 and p.dentro(x + dx, y, z + dz) and p.ver(x + dx, y, z + dz) is None and p.gramado(x + dx, y - 1, z + dz):
                    p.por(x + dx, y, z + dz, "pink_petals[facing=%s,flower_amount=%d]" % (GIRO[int(a * 97) % 4], 1 + int(a * 61) % 4))


def fruteira(p, x, y, z, alto=4, tronco="oak_log", copa="oak_leaves[persistent=true]", raio=2.6, semente=5):
    """Pé de fruta de quintal: copa cheia e baixa."""
    p.encher((x, y, z), (x, y + alto - 1, z), tronco + "[axis=y]")
    bola(p, x, y + alto + .2, z, raio, raio * .8, raio, copa, semente, .3)


def palmeira(p, x, y, z, alto=8, tronco="stripped_pale_oak_log", copa="jungle_leaves[persistent=true]"):
    """Palmeira de porteira: tronco comprido e um leque de folhas que caem nas pontas."""
    p.encher((x, y, z), (x, y + alto - 1, z), tronco + "[axis=y]")
    t = y + alto
    folhas = [(0, 0, 0), (0, 1, 0)] + [(dx * n, h, dz * n) for dx, dz in PASSO.values() for n, h in ((1, 0), (2, 0), (3, -1), (3, -2))]
    folhas += [(dx * n, 1 - n, dz * n) for dx in (-1, 1) for dz in (-1, 1) for n in (1, 2)]
    for dx, h, dz in folhas:
        if p.dentro(x + dx, t + h, z + dz) and p.ver(x + dx, t + h, z + dz) is None:
            p.por(x + dx, t + h, z + dz, copa)


def canteiro(p, x0, z0, x1, z1, y, flores, semente=1, cheio=.7, chao="grass_block"):
    """Flores soltas na grama."""
    flores = _partes(flores)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if p.ver(x, y, z) is None and acaso(x, y, z, semente) < cheio:
                p.por(x, y - 1, z, chao)
                f = _tirar(flores, acaso(x, y, z, semente + 1))
                if f in ("rose_bush", "peony", "lilac", "sunflower", "tall_grass", "large_fern", "pitcher_plant"):
                    p.por(x, y, z, f + "[half=lower]").por(x, y + 1, z, f + "[half=upper]")
                elif f in ("pink_petals", "wildflowers"):
                    p.por(x, y, z, "%s[facing=%s,flower_amount=%d]" % (f, GIRO[int(acaso(x, y, z, 77) * 4)], 2 + int(acaso(x, y, z, 78) * 3)))
                else:
                    p.por(x, y, z, f)


# ------------------------------------------------------------------ coisas de quintal
def cercado(p, e, x0, z0, x1, z1, y, portoes=(), bloco=None):
    """Cerca em volta, com portão onde for dito (x, z, lado)."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                p.por(x, y, z, bloco or e.cerca)
    for x, z, lado in portoes:
        p.por(x, y, z, "%s[facing=%s,open=true]" % (e.portao, lado))


def varal(p, e, x, y, z, comprido, panos, eixo="x"):
    """Roupa no varal: panos de cor pendurados num fio entre dois postes."""
    dx, dz = (1, 0) if eixo == "x" else (0, 1)
    lado = "north" if eixo == "x" else "west"
    d = PASSO[lado]
    for i in range(comprido):
        a, b = x + dx * i, z + dz * i
        if i in (0, comprido - 1):
            p.encher((a, y, b), (a, y + 1, b), e.cerca)
        p.por(a, y + 2, b, e.cerca)
        if 0 < i < comprido - 1 and panos[(i - 1) % len(panos)]:
            p.por(a + d[0], y + 2, b + d[1], "%s_wall_banner[facing=%s]" % (panos[(i - 1) % len(panos)], lado))


def lenha(p, x0, z0, x1, z1, y, alto=2, tora="oak_log", eixo="x"):
    p.encher((x0, y, z0), (x1, y + alto - 1, z1), "%s[axis=%s]" % (tora, eixo))
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            servico(p, "lenha", x, y, z)


def cantaria(p, x, y, z, pedra="stone_bricks", bruta="cobblestone", giro=0):
    """Um canto de cortar pedra: a serra no meio, a pilha pronta de um lado e a pedra bruta do outro. (x, z) é onde fica quem trabalha; a pedra, atrás."""
    v = p.em(x, y, z, giro)
    v.por(0, 0, 1, "stonecutter[facing=north]").encher((-1, 0, 1), (-1, 1, 1), pedra).por(1, 0, 1, bruta)
    servico(v, "mina", -1, 0, 1), servico(v, "mina", 1, 0, 1)


def conserto(p, e, x, y, z, larg=4, alto=3, parede=None, giro=0):
    """Um pedaço de parede que ainda está subindo, com o andaime na frente da ponta mais baixa. (x, z) é a ponta alta; quem trabalha fica no norte dela."""
    v = p.em(x, y, z, giro)
    for i in range(larg):
        v.encher((i, 0, 0), (i, max(1, alto - max(0, i - larg + alto)) - 1, 0), parede or e.parede)
        servico(v, "obra", i, 0, 0)
    v.encher((larg - 1, 0, -1), (larg - 1, 1, -1), "scaffolding[distance=0,bottom=false]")


def poco(p, e, x, y, z, corpo=None, telha=None, abaixo=2):
    """Poço de 3 por 3 com telhadinho e balde na corrente. (x, z) é o meio e y o primeiro ar acima do chão.

    abaixo: quantas camadas a peça tem embaixo do chão. Na praça não há nenhuma, e a água fica dentro da mureta.
    """
    corpo = corpo or mistura(e.mureta)
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            for h in range(-1 - abaixo, 0):
                p.por(x + dx, y + h, z + dz, corpo) if dx or dz else p.por(x, y + h, z, "water" if h > -1 - abaixo else corpo)
            if dx or dz:
                p.por(x + dx, y, z + dz, corpo)
    p.por(x, y, z, "air" if abaixo else "water")
    for dx in (-1, 1):
        p.encher((x + dx, y + 1, z), (x + dx, y + 2, z), e.cerca)
    p.por(x, y + 2, z, "iron_chain[axis=y]").por(x, y + 1, z, "flower_pot")
    t = telha or e.telha
    for dx in (-1, 0, 1):
        p.por(x + dx, y + 3, z - 1, t.escada("south")).por(x + dx, y + 3, z + 1, t.escada("north")).por(x + dx, y + 3, z, e.esteio + "[axis=x]")
        p.por(x + dx, y + 4, z, t.laje("bottom"))


def forno(p, x, y, z, lado):
    """Forno de barro em cúpula, com a boca acesa. (x, z) é o meio de um 3 por 3."""
    barro = mistura("mud_bricks*3|packed_mud*2")
    v = p.em(x, y, z, GIRO.index(lado))
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            v.por(dx, 0, dz, barro)
    v.por(0, 1, 1, "mud_brick_stairs[facing=north]").por(-1, 1, 0, "mud_brick_stairs[facing=east]").por(1, 1, 0, "mud_brick_stairs[facing=west]")
    v.por(-1, 1, 1, "mud_brick_slab[type=bottom]").por(1, 1, 1, "mud_brick_slab[type=bottom]")
    v.por(0, 1, 0, "campfire[lit=true,signal_fire=false,facing=north]").por(0, 1, -1, "mud_brick_slab[type=bottom]")
    v.por(0, 0, -1, "smoker[facing=north,lit=true]")
