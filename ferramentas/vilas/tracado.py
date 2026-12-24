"""O traçado dos três tamanhos: praça, ruas, entradas e fins de rua, e o encaixe de uma peça na outra. Vale para qualquer estilo.

Tudo aqui é medido para nada se bater: a vila sai inteira em todo mundo, e o sorteio só escolhe quais casas, cores e bancas aparecem.

  sítio   praça de 27 com a casa-sede no fundo, uma casa e uma roça de cada lado, e uma trilha até a porteira
  vila    praça de 39 com a feira na beira da rua, o marco do outro lado, duas casas no norte e duas no sul, e uma casa em cada rua
  cidade  praça de 57 por 49 entre duas ruas compridas, com casas dos dois lados delas

A praça e as ruas têm o chão na camada 0. Lotes e entradas têm alicerce, e o chão deles fica em CHAO.
"""
from . import barracas
from .kit import *
from .pecas import Peca

NS = "galetocraft:"
RUA, LOTE, CANTO, BARRACA, PASSAGEM = NS + "rua", NS + "lote", NS + "canto", NS + "barraca", NS + "passagem"
RODA = 9.5                                                                       # raio livre no meio da praça, para a Rinha


# ------------------------------------------------------------------ encaixes
def soquete(p, x, y, z, frente, alvo, conjunto, ordem=0):
    """Um lugar da praça ou da rua onde entra outra peça."""
    p.encaixe(x, y, z, frente, PASSAGEM, alvo, conjunto, ordem=ordem)


def lote(p, e):
    """Prepara uma planta para ser lote: chão próprio e os dois encaixes da frente.

    "lote" fica no meio da frente. "canto" fica a cinco blocos da ponta de menor x: serve onde só um dos lados tem espaço sobrando (a
    planta espelhada tem o canto na outra ponta).
    """
    assentar(p, e)
    meio = p.tam[0] // 2
    p.encaixe(meio, CHAO + 1, 0, "north", LOTE, LOTE, "minecraft:empty")
    p.encaixe(5, CHAO + 1, 0, "north", CANTO, CANTO, "minecraft:empty")
    return p


def lote_espelhado(p, e):
    q = assentar(p.espelhada(), e)
    larg = q.tam[0]
    q.encaixe(larg // 2, CHAO + 1, 0, "north", LOTE, LOTE, "minecraft:empty")
    q.encaixe(larg - 6, CHAO + 1, 0, "north", CANTO, CANTO, "minecraft:empty")
    return q


def vaga(p, x, z, lado, conjunto, y=0):
    """Lugar de uma barraca de 5 por 4 em cima da praça. (x, z) é onde fica quem vende; lado é para onde a barraca olha."""
    p.encaixe(x, y, z, "up", PASSAGEM, BARRACA, conjunto, topo=lado, escolha=1)


def barraca(e, oficio):
    p = barracas.barraca(e, oficio)
    x, y, z = barracas.VENDEDOR
    return p.encaixe(x, y, z, "down", BARRACA, BARRACA, "minecraft:empty", topo="north")


# ------------------------------------------------------------------ enfeites de praça
def banco_da_arvore(p, e, x, y, z, semente, arvore=None):
    """Uma árvore com banco em volta do tronco."""
    for dx in (-1, 0, 1):
        banco(p, x + dx, y, z - 1, "north", e.madeira)
        banco(p, x + dx, y, z + 1, "south", e.madeira)
    banco(p, x - 1, y, z, "west", e.madeira)
    banco(p, x + 1, y, z, "east", e.madeira)
    p.por(x, y - 1, z, "dirt")
    (arvore or e.arvore)(p, x, y, z, semente)


def sineira(p, e, x, y, z, eixo="x"):
    """O sino da vila num cavalete com telhadinho."""
    v = p.em(x, y, z, 0 if eixo == "x" else 1)
    for d in (-1, 1):
        v.por(d, 0, 0, e.pe).encher((d, 1, 0), (d, 2, 0), e.esteio)
    v.encher((-2, 3, 0), (2, 3, 0), e.esteio + "[axis=x]").por(0, 2, 0, "bell[attachment=ceiling,facing=north]").marcar("sino", 0, 2, 0)
    for d in range(-2, 3):
        v.por(d, 3, -1, e.telha.escada("south")).por(d, 3, 1, e.telha.escada("north")).por(d, 4, 0, e.cumeeira.laje("bottom"))


def arquibancada(p, e, x0, x1, y, z, lado):
    """Dois degraus de banco de tábua, de costas para fora. z: a fila da frente; lado: para onde olha quem senta."""
    atras = -PASSO[lado][1]
    for x in range(x0, x1 + 1):
        banco(p, x, y, z, lado, e.madeira)
        p.por(x, y, z + atras, e.madeira + "_planks")
        banco(p, x, y + 1, z + atras, lado, e.madeira)


def carro_de_boi(p, e, x, y, z, giro=0):
    """Carro de boi parado, com fardos em cima. (x, z) é o meio de uma caixa de três por três."""
    v = p.em(x, y, z, giro)
    v.encher((-1, 0, 0), (1, 0, 0), e.madeira + "_slab[type=top]").encher((-1, 1, 0), (0, 1, 0), "hay_block[axis=x]")
    for d, lado in ((-1, "north"), (1, "south")):
        v.por(-1, 0, d, "dark_oak_trapdoor[facing=%s,open=true]" % lado).por(1, 0, d, "dark_oak_trapdoor[facing=%s,open=true]" % lado)
    v.por(2, 0, 0, e.cerca).por(3, 0, 0, e.cerca)


def chafariz(p, e, x, y, z):
    """Tanque redondo com um galo de ferro em cima do pilar."""
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            d = math.hypot(dx, dz)
            if d < 2.4:
                p.por(x + dx, y - 1, z + dz, "polished_andesite").por(x + dx, y, z + dz, "water")
            elif d < 3.4:
                p.por(x + dx, y - 1, z + dz, "polished_andesite").por(x + dx, y, z + dz, "polished_andesite")
    for dx, dz in ((3, 1), (-3, 1), (1, 3), (1, -3), (3, -1), (-3, -1), (-1, 3), (-1, -3), (3, 0), (-3, 0), (0, 3), (0, -3)):
        p.por(x + dx, y, z + dz, "polished_andesite")
    p.por(x, y, z, "polished_andesite").por(x, y + 1, z, "chiseled_stone_bricks").por(x, y + 2, z, "polished_andesite_slab[type=bottom]")
    p.por(x, y + 1, z - 1, "stone_brick_stairs[facing=south,half=top]").por(x, y + 1, z + 1, "stone_brick_stairs[facing=north,half=top]")
    p.por(x - 1, y + 1, z, "stone_brick_stairs[facing=east,half=top]").por(x + 1, y + 1, z, "stone_brick_stairs[facing=west,half=top]")
    for dx, dz in ((1, 1), (-2, 0), (0, -2)):
        p.por(x + dx, y + 1, z + dz, "lily_pad")
    p.por(x, y + 2, z, "chiseled_stone_bricks")
    p.por(x, y + 3, z, "galetocraft:galo_do_telhado[half=lower,facing=north,apoio=cheio]", dict(id="galetocraft:galo_do_telhado"))
    p.por(x, y + 4, z, "galetocraft:galo_do_telhado[half=upper,facing=north,apoio=cheio]")


def plantar(p, e, x0, z0, x1, z1, y, plantas, semente=1, cheio=.7):
    """Um canteiro inteiro no chão das plantas do estilo, mesmo onde não nasceu nada."""
    if e.canteiro != e.chao:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if p.ver(x, y, z) is None:
                    p.por(x, y - 1, z, e.canteiro)
    canteiro(p, x0, z0, x1, z1, y, plantas, semente, cheio, e.canteiro)


def jardim(p, e, x0, z0, x1, z1, y, semente, cheio=.8):
    """Canteiro de praça: flor no miolo e arbusto nas pontas."""
    for x in (x0, x1):
        for z in (z0, z1):
            if p.ver(x, y, z) is None:
                p.por(x, y - 1, z, e.canteiro).por(x, y, z, sortear(e.moita, acaso(x, 0, z, semente)))
    plantar(p, e, x0, z0, x1, z1, y, e.jardim, semente, cheio)


def canto_dos_galetos(p, e, x, z, lado, quantos):
    """Três por três na beira do largo: o poleiro no meio, feno e água atrás. Dali os galetos da terra passeiam até a roda, à vista de todos."""
    fx, fz = {"west": (-1, 0), "east": (1, 0), "south": (0, 1), "north": (0, -1)}[lado]
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            p.por(x + a, 0, z + b, e.roda if acaso(x + a, 0, z + b, 7) < .7 else "coarse_dirt")
    poleiro(p, e, x, 1, z, lado, quantos)
    p.por(x - fx + fz, 1, z - fz + fx, "hay_block[axis=%s]" % ("z" if fx else "x")).por(x - fx, 1, z - fz, "hay_block[axis=y]")
    p.por(x - fx + fz, 2, z - fz + fx, "hay_block[axis=%s]" % ("x" if fx else "z")).por(x - fx - fz, 1, z - fz - fx, "water_cauldron[level=3]")


def canto_dos_galetos(p, e, x, z, lado, quantos):
    """Três por três na beira do largo: o poleiro no meio, feno e água atrás. Dali os galetos da terra passeiam até a roda, à vista de todos."""
    fx, fz = {"west": (-1, 0), "east": (1, 0), "south": (0, 1), "north": (0, -1)}[lado]
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            p.por(x + a, 0, z + b, e.roda if acaso(x + a, 0, z + b, 7) < .7 else "coarse_dirt")
    poleiro(p, e, x, 1, z, lado, quantos)
    p.por(x - fx + fz, 1, z - fz + fx, "hay_block[axis=%s]" % ("z" if fx else "x")).por(x - fx, 1, z - fz, "hay_block[axis=y]")
    p.por(x - fx + fz, 2, z - fz + fx, "hay_block[axis=%s]" % ("x" if fx else "z")).por(x - fx - fz, 1, z - fz - fx, "water_cauldron[level=3]")


def placa(p, x, y, z, lado):
    """A tábua com o nome da vila, de três blocos de largura."""
    p.por(x, y, z, "galetocraft:placa_da_vila[facing=%s]" % lado, dict(id="galetocraft:placa_da_vila"))


# ------------------------------------------------------------------ a praça
class Praca:
    """Uma praça sendo desenhada: chão na camada 0, a roda livre no meio."""

    def __init__(self, e, larg, fundo, alt=13, gente=0):
        self.e, self.p, self.larg, self.fundo = e, Peca(larg, alt, fundo), larg, fundo
        assert larg % 2 and fundo % 2, "a praça precisa de um meio"
        self.cx, self.cz, self.gente = larg // 2, fundo // 2, gente
        self.chao = {}
        self.p.roda = (self.cx, self.cz, RODA)

    def longe(self, x, z):
        return math.hypot(x - self.cx, z - self.cz)

    def faixa(self, x0, z0, x1, z1, bloco):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                self.chao[x, z] = bloco

    def pisar(self, anel=11.8):
        """Põe o chão: a roda de barro, a beira de pedra, o passeio em volta e, no resto, o chão do estilo."""
        e = self.e
        for x in range(self.larg):
            for z in range(self.fundo):
                d = self.longe(x, z)
                if d <= RODA + .2:
                    b = self.barro(d)
                elif d <= anel:
                    b = e.pedra
                else:
                    b = self.chao.get((x, z), e.chao)
                self.p.por(x, 0, z, b)
        self.meio()

    def meio(self):
        """O ladrilho do galo e, na beira da roda, doze luzes no chão como um relógio: de noite elas desenham o terreiro da Rinha."""
        ladrilho(self.p, self.cx, 0, self.cz, self.gente, grande=True)
        for a, b in ((9, 0), (8, 4), (4, 8)):
            for x, z in ((a, b), (-b, a), (-a, -b), (b, -a)):
                luz(self.p, self.cx + x, 0, self.cz + z, self.e.bulbo)

    def barro(self, d):
        """A roda: barro batido com um risco no meio do caminho e a beira de pedra."""
        return self.e.aro if d > RODA - .9 else self.e.risco if 4.4 < d < 5.3 else self.e.roda

    def lampioes(self, raio, voltas=(45, 135, 225, 315)):
        for g in voltas:
            x, z = round(self.cx + raio * math.sin(math.radians(g))), round(self.cz - raio * math.cos(math.radians(g)))
            lampiao_duplo(self.p, self.e, x, 1, z)

    def pontos(self, raio, n=8):
        for i in range(n):
            a = 2 * math.pi * i / n
            x, z = round(self.cx + raio * math.sin(a)), round(self.cz - raio * math.cos(a))
            if self.p.ver(x, 1, z) is None:                                     # onde há banco ou canteiro, ninguém fica de pé
                self.p.marcar("ponto", x, 1, z)

    def pronta(self):
        p = self.p
        p.limpar((0, 1, 0), (self.larg - 1, p.tam[1] - 1, self.fundo - 1))
        for (x, y, z), (nome, _, _) in p.b.items():
            assert y == 0 or nome == "minecraft:air" or self.longe(x, z) > RODA, "tem coisa dentro da roda: %s em %s" % (nome, (x, y, z))
        return p.fechar()


def praca_do_sitio(e, pools):
    """Terreiro de fazenda: a sede no fundo, uma barraca de cada lado dela, casa e roça à direita e à esquerda, trilha na frente."""
    q = Praca(e, 27, 27, gente=1)
    p, m = q.p, 13
    q.faixa(m - 1, 0, m + 1, 26, e.pedra)
    q.faixa(0, 1, 26, 2, e.pedra)
    q.faixa(1, 0, 5, 3, e.pedra), q.faixa(21, 0, 25, 3, e.pedra)
    q.faixa(m - 2, 23, m + 2, 26, e.rua)
    q.faixa(0, 5, 3, 7, e.pedra), q.faixa(23, 5, 26, 7, e.pedra)
    q.faixa(0, 18, 4, 20, e.pedra), q.faixa(22, 18, 26, 20, e.pedra)
    q.pisar(10.9)
    banco_da_arvore(p, e, 3, 1, 22, 11)
    poco(p, e, 24, 1, 24, abaixo=0)
    sineira(p, e, 19, 1, 25)
    (e.parado or carro_de_boi)(p, e, 7, 1, 25)
    for x, z in ((10, 24), (16, 24), (5, 4), (21, 4)):
        lampiao(p, e, x, 1, z)
    for i, (x0, z0, x1, z1) in enumerate(((0, 9, 2, 12), (24, 9, 26, 12), (0, 14, 2, 16), (0, 25, 4, 26), (22, 21, 23, 21))):
        jardim(p, e, x0, z0, x1, z1, 1, i)
    for z in (12, 13, 14):
        banco(p, 3, 1, z, "east", e.madeira), banco(p, 23, 1, z, "west", e.madeira)
    canto_dos_galetos(p, e, 25, 16, "west", 2)
    q.pontos(10.4)
    p = q.pronta()
    vaga(p, 3, 1, "south", pools["bodega"]), vaga(p, 23, 1, "south", pools["quitutes"])
    soquete(p, m, 1, 0, "north", LOTE, pools["sede"])
    soquete(p, 0, 1, 6, "west", LOTE, pools["casa_a"]), soquete(p, 26, 1, 6, "east", LOTE, pools["casa_b"])
    soquete(p, 0, 1, 20, "west", LOTE, pools["terreiro"]), soquete(p, 26, 1, 20, "east", LOTE, pools["verde"])
    soquete(p, m, 1, 26, "south", RUA, pools["trilha"])
    return p


def praca_da_vila(e, pools):
    """A rua passa na beira da praça; do lado de cá a feira, do lado de lá o marco, e casas nas duas pontas."""
    q = Praca(e, 39, 39, gente=3)
    p, m = q.p, 19
    q.faixa(0, 0, 3, 38, e.pedra)
    q.faixa(4, 0, 8, 38, e.rua)
    q.faixa(0, 18, 9, 20, e.rua)
    q.faixa(9, 0, 38, 1, e.pedra), q.faixa(9, 37, 38, 38, e.pedra)
    q.faixa(16, 2, 18, 10, e.pedra), q.faixa(16, 28, 18, 36, e.pedra)
    q.faixa(29, 2, 30, 12, e.pedra), q.faixa(29, 26, 30, 36, e.pedra)
    q.faixa(28, 18, 38, 20, e.pedra), q.faixa(36, 8, 38, 30, e.pedra)
    q.pisar()
    banco_da_arvore(p, e, 34, 1, 5, 11)
    poco(p, e, 34, 1, 33, abaixo=0)
    sineira(p, e, 11, 1, 5, "z")
    banco_da_arvore(p, e, 12, 1, 33, 5, e.sombra)
    arquibancada(p, e, 20, 27, 1, 6, "south"), arquibancada(p, e, 20, 27, 1, 32, "north")
    q.lampioes(13.4)
    for x, z in ((14, 3), (14, 35), (32, 9), (32, 29)):
        lampiao(p, e, x, 1, z)
    for z in (15, 16, 22, 23):
        banco(p, 33, 1, z, "west", e.madeira)
    for i, (x0, z0, x1, z1) in enumerate(((10, 8, 14, 9), (20, 3, 27, 4), (20, 34, 27, 35), (32, 11, 34, 14), (10, 28, 14, 29), (31, 2, 31, 7), (31, 30, 31, 35), (10, 2, 13, 2))):
        jardim(p, e, x0, z0, x1, z1, 1, i)
    canto_dos_galetos(p, e, 33, 26, "west", 3)
    q.pontos(10.9)
    for z in (4, 13, 25, 34):
        p.marcar("ponto", 6, 1, z)
    p = q.pronta()
    for z, k in ((2, "sorteada_a"), (8, "quitutes"), (14, "bodega"), (24, "racao"), (30, "ferraria"), (36, "sorteada_b")):
        vaga(p, 1, z, "east", pools[k])
    soquete(p, 17, 1, 0, "north", LOTE, pools["norte_a"]), soquete(p, 30, 1, 0, "north", CANTO, pools["norte_b"])
    soquete(p, 17, 1, 38, "south", LOTE, pools["sul_a"]), soquete(p, 30, 1, 38, "south", CANTO, pools["sul_b"])
    soquete(p, 38, 1, m, "east", LOTE, pools["marco"])
    soquete(p, 38, 1, 4, "east", LOTE, pools["bosque"]), soquete(p, 38, 1, 34, "east", LOTE, pools["bosque"])
    soquete(p, 0, 1, m, "west", LOTE, pools["quintais"])
    soquete(p, 6, 1, 0, "north", RUA, pools["rua_norte"]), soquete(p, 6, 1, 38, "south", RUA, pools["rua_sul"])
    return p


def praca_da_cidade(e, pools):
    """Praça calçada entre duas ruas: feira de um lado, marco do outro, chafariz e jardins, armazém e casas de parede-meia nas pontas."""
    q = Praca(e, 57, 49, gente=5)
    p, mx, mz = q.p, 28, 24
    calcada = e.praca
    for x in range(57):
        for z in range(49):
            q.chao[x, z] = calcada(x - mx, z - mz, q.longe(x, z))
    for x0 in (4, 50):
        q.faixa(x0, 0, x0 + 4, 48, e.pedra)
    q.faixa(0, 23, 3, 25, e.pedra)
    verdes = ((11, 3, 20, 12), (36, 3, 45, 12), (11, 36, 20, 45), (36, 36, 45, 45))
    for x0, z0, x1, z1 in verdes:
        q.faixa(x0, z0, x1, z1, e.canteiro)
    # a beira da roda e a onda da calçada ficam por conta do estilo
    for x in range(57):
        for z in range(49):
            d = q.longe(x, z)
            p.por(x, 0, z, q.barro(d) if d <= RODA + .2 else q.chao[x, z])
    q.meio()
    for (x0, z0, x1, z1), k in zip(verdes, "aspa"):
        x, z = (x0 + x1) // 2, (z0 + z1) // 2
        for a in range(x0, x1 + 1):
            for b in range(z0, z1 + 1):
                if (a in (x0, x1) or b in (z0, z1)) and not (a in (x, x + 1) or b in (z, z + 1)):
                    p.por(a, 1, b, sortear(e.guia, acaso(a, 0, b, 2)) + "_slab[type=bottom]")
        if k == "p":
            poco(p, e, x, 1, z, abaixo=0)
        else:
            banco_da_arvore(p, e, x, 1, z, x + z, e.arvore if k == "a" else e.sombra)
        for i, (a0, b0, a1, b1) in enumerate(((x0 + 1, z0 + 1, x - 2, z - 2), (x + 3, z0 + 1, x1 - 1, z - 2), (x0 + 1, z + 3, x - 2, z1 - 1), (x + 3, z + 3, x1 - 1, z1 - 1))):
            jardim(p, e, a0, b0, a1, b1, 1, i + x, .75)
    (e.fonte or chafariz)(p, e, 28, 1, 6)
    sineira(p, e, 28, 1, 43)
    arquibancada(p, e, 24, 26, 1, 40, "north"), arquibancada(p, e, 30, 32, 1, 40, "north")
    for x in (23, 24, 32, 33):
        banco(p, x, 1, 9, "south", e.madeira)
    for z in (17, 18, 30, 31):
        banco(p, 47, 1, z, "west", e.madeira)
    q.lampioes(15.6)
    for x, z in ((10, 1), (22, 1), (34, 1), (46, 1), (10, 47), (22, 47), (34, 47), (46, 47), (10, 15), (10, 33), (47, 15), (47, 33)):
        lampiao(p, e, x, 1, z)
    canto_dos_galetos(p, e, 13, 17, "east", 3)
    q.pontos(12.5)
    for z in (4, 15, 34, 44):
        p.marcar("ponto", 6, 1, z).marcar("ponto", 52, 1, z)
    p = q.pronta()
    for z, k in ((2, "raizes"), (8, "armarinho"), (14, "quitutes"), (20, "bodega"), (28, "racao"), (34, "cordel"), (40, "olaria"), (46, "barbearia")):
        vaga(p, 1, z, "east", pools[k])
    vaga(p, 14, 24, "east", pools["ferraria"]), vaga(p, 44, 20, "west", pools["garimpo"]), vaga(p, 44, 28, "west", pools["botequim"])
    soquete(p, 19, 1, 0, "north", LOTE, pools["armazem"]), soquete(p, 38, 1, 0, "north", LOTE, pools["geminadas_a"])
    soquete(p, 19, 1, 48, "south", LOTE, pools["sul"]), soquete(p, 38, 1, 48, "south", LOTE, pools["geminadas_b"])
    soquete(p, 56, 1, 6, "east", LOTE, pools["leste_a"]), soquete(p, 56, 1, 24, "east", LOTE, pools["marco"]), soquete(p, 56, 1, 42, "east", LOTE, pools["leste_b"])
    soquete(p, 0, 1, 24, "west", LOTE, pools["quintais"])
    soquete(p, 6, 1, 0, "north", RUA, pools["rua_no"]), soquete(p, 52, 1, 0, "north", RUA, pools["rua_ne"])
    soquete(p, 6, 1, 48, "south", RUA, pools["rua_so"]), soquete(p, 52, 1, 48, "south", RUA, pools["rua_se"])
    return p


# ------------------------------------------------------------------ ruas (seguem o terreno: só blocos soltos, nada que atravesse colunas)
def leito(p, e, comprido, oeste, leste, semente, calcada):
    """A rua comum: cinco de chão e, de cada lado, um canteiro ou a passagem até o lote."""
    piso = e.pedra if calcada else e.rua
    for z in range(comprido):
        for x in range(2, 7):
            if x in (2, 6) and acaso(x, 0, z, semente) < .22 and not calcada:
                continue
            p.por(x, 0, z, piso)
    meio = comprido // 2
    for x, tem in ((0, oeste), (8, leste)):
        dentro = 1 if x == 0 else 7
        if tem:                                                                 # passagem até o portão do lote
            for z in range(max(0, meio - 8), min(comprido, meio + 9)):
                p.por(x, 0, z, e.pedra)
                if acaso(x, 0, z, semente + 5) < .75:
                    p.por(dentro, 0, z, e.pedra)
        else:
            for z in range(1, comprido - 1):
                if z % 7 != 3 and acaso(x, 1, z, semente + 2) < .5:
                    p.por(x, 0, z, e.canteiro).por(x, 1, z, sortear(e.beira, acaso(x, 2, z, semente)))
        for z in range(3 + (3 if x else 0), comprido, 9):
            onde = dentro if tem else x
            p.por(onde, 1, z, e.pe).encher((onde, 2, z), (onde, 3, z), e.cerca).por(onde, 4, z, e.luz)


def rua(e, comprido, oeste=None, leste=None, segue=None, semente=0, calcada=False):
    """Trecho de rua de nove de largura que sai da praça para o norte.

    oeste e leste: o conjunto que preenche o lote daquele lado, no meio do trecho. segue: o que vem depois.
    """
    p = Peca(9, 5, comprido)
    meio = comprido // 2
    (e.leito or leito)(p, e, comprido, oeste, leste, semente, calcada)
    p.fechar()
    p.encaixe(4, 1, comprido - 1, "south", RUA, RUA, "minecraft:empty")
    if segue:
        soquete(p, 4, 1, 0, "north", RUA, segue)
    if oeste:
        soquete(p, 0, 1, meio, "west", LOTE, oeste)
    if leste:
        soquete(p, 8, 1, meio, "east", LOTE, leste)
    return p


# ------------------------------------------------------------------ onde a rua começa e onde ela acaba
def porteira(e, calcada=False):
    """A entrada: dois pilares caiados, trave com telhadinho, a placa com o nome e uma fila de árvores altas."""
    C = CHAO
    p = Peca(17, 16, 15)
    piso = e.pedra if calcada else e.rua
    for z in range(15):
        for x in range(6, 11):
            if x in (6, 10) and (acaso(x, 0, z, 4) < .2 or z < 3) or z < 2 and acaso(x, 0, z, 6) < .45:
                continue
            p.por(x, C, z, piso)
    T = 7                                                                       # a linha da porteira
    alicerce(p, e, 1, T, 15, T + 1, C - 1)
    for x in (4, 11):
        p.encher((x, C, T), (x + 1, C, T + 1), e.base).encher((x, C + 1, T), (x + 1, C + 5, T + 1), e.parede)
        p.encher((x, C + 1, T), (x + 1, C + 1, T + 1), e.cores[0].faixa)
        for dz, lado in ((-1, "north"), (2, "south")):
            p.por(x + (x > 8), C + 4, T + dz, "wall_torch[facing=%s]" % lado)
    # trave e telhadinho
    p.encher((2, C + 6, T), (14, C + 6, T + 1), e.esteio + "[axis=x]")
    for x in range(1, 16):
        p.por(x, C + 6, T - 1, e.telha.laje("bottom")).por(x, C + 6, T + 2, e.telha.laje("bottom"))
        p.por(x, C + 7, T, e.telha.escada("south")).por(x, C + 7, T + 1, e.telha.escada("north"))
        p.por(x, C + 8, T, e.cumeeira.laje("bottom")).por(x, C + 8, T + 1, e.cumeeira.laje("bottom"))
    placa(p, 8, C + 5, T, "north")
    for x in (6, 10):
        p.por(x, C + 5, T + 1, e.luz + "[hanging=true]")
    # muros que abrem para os lados
    for x in (1, 2, 3, 13, 14, 15):
        p.por(x, C + 1, T, e.parede).por(x, C + 2, T, e.capa + "_slab[type=bottom]")
    for i, x in enumerate((3, 13)):
        for j, z in enumerate((3, 11)):
            e.alta(p, x, C + 1, z, i + j)
    for x0, x1 in ((4, 5), (11, 12)):
        plantar(p, e, x0, 3, x1, 5, C + 1, e.jardim, x0, .8)
        plantar(p, e, x0, 10, x1, 13, C + 1, e.jardim, x0 + 1, .7)
    assentar(p, e)
    return p.encaixe(8, C + 1, 14, "south", RUA, RUA, "minecraft:empty")


def fim_de_rua(p, e, piso):
    """O redondo onde a rua dá a volta."""
    C = CHAO
    for x in range(17):
        for z in range(17):
            d = math.hypot(x - 8, z - 7)
            if d < 6.6 or abs(x - 8) <= 2 and z > 7:
                p.por(x, C, z, piso if d < 5.4 or z > 12 else e.pedra)


def fim_do_poco(e, calcada=False):
    """Rua que acaba num poço, com bancos e uma árvore de sombra."""
    C = CHAO
    p = Peca(17, 15, 17)
    fim_de_rua(p, e, e.pedra if calcada else e.rua)
    poco(p, e, 8, C + 1, 6)
    for x, z, lado in ((3, 6, "east"), (3, 7, "east"), (13, 6, "west"), (13, 7, "west")):
        banco(p, x, C + 1, z, lado, e.madeira)
    e.sombra(p, 2, C + 1, 2, 8), e.arvore(p, 14, C + 1, 2, 9)
    lampiao(p, e, 4, C + 1, 11), lampiao(p, e, 12, C + 1, 3)
    plantar(p, e, 0, 9, 3, 15, C + 1, e.jardim, 3, .5), plantar(p, e, 13, 9, 16, 15, C + 1, e.jardim, 4, .5), plantar(p, e, 5, 0, 11, 0, C + 1, e.arbusto, 5, .8)
    p.marcar("ponto", 8, C + 1, 9).marcar("ponto", 5, C + 1, 4)
    ladrilho(p, 8, C, 11)
    assentar(p, e)
    return p.encaixe(8, C + 1, 16, "south", RUA, RUA, "minecraft:empty")


def mirante(e, calcada=False):
    """Rua que acaba num tablado alto com bancos virados para longe."""
    C = CHAO
    p = Peca(17, 15, 17)
    fim_de_rua(p, e, e.pedra if calcada else e.rua)
    M = e.madeira
    alicerce(p, e, 4, 0, 12, 4)
    p.encher((4, C + 1, 0), (12, C + 1, 4), e.base).encher((4, C + 2, 0), (12, C + 2, 4), M + "_planks")
    p.encher((7, C + 1, 6), (9, C + 1, 6), M + "_stairs[facing=north]").encher((7, C + 1, 5), (9, C + 1, 5), e.base).encher((7, C + 2, 5), (9, C + 2, 5), M + "_stairs[facing=north]")
    for x in range(4, 13):
        p.por(x, C + 3, 0, e.cerca)
        if x not in (7, 8, 9):
            p.por(x, C + 3, 4, e.cerca)
    for z in range(1, 4):
        p.por(4, C + 3, z, e.cerca).por(12, C + 3, z, e.cerca)
    for x in (4, 12):
        for z in (0, 4):
            p.encher((x, C + 3, z), (x, C + 5, z), e.esteio)
    t = Telhado(e)
    t.quatro_aguas(3, 13, 0, 5, C + 6, "bt")
    t.por(p)
    for x in range(4, 13):
        if p.ver(x, C + 6, 2) is None:
            p.por(x, C + 6, 2, e.esteio + "[axis=x]")
    p.por(8, C + 5, 2, e.luz + "[hanging=true]")
    for x in (5, 6, 7, 9, 10, 11):
        banco(p, x, C + 3, 2, "north", M)
    e.sombra(p, 2, C + 1, 9, 12), e.arvore(p, 14, C + 1, 9, 14)
    lampiao(p, e, 4, C + 1, 12)
    plantar(p, e, 0, 12, 3, 15, C + 1, e.jardim, 3, .5), plantar(p, e, 13, 12, 16, 15, C + 1, e.jardim, 4, .5)
    p.marcar("ponto", 8, C + 3, 1).marcar("ponto", 8, C + 1, 9)
    ladrilho(p, 8, C, 12)
    assentar(p, e)
    return p.encaixe(8, C + 1, 16, "south", RUA, RUA, "minecraft:empty")


# ------------------------------------------------------------------ lotes compostos
def bosque(e, semente=0):
    """Nove de frente: uma árvore grande com bancos, para o lado do marco."""
    C = CHAO
    p = Peca(9, 14, 13)
    p.encher((4, C, 0), (4, C, 3), e.pedra)
    for x in range(1, 8):
        for z in range(3, 10):
            if math.hypot(x - 4, z - 6) < 3.4:
                p.por(x, C, z, e.pedra)
    banco_da_arvore(p, e, 4, C + 1, 6, 5 + semente, e.sombra)
    jardim(p, e, 0, 0, 2, 2, C + 1, semente), jardim(p, e, 6, 0, 8, 2, C + 1, semente + 1), jardim(p, e, 0, 10, 8, 12, C + 1, semente + 2)
    lampiao(p, e, 7, C + 1, 2)
    ladrilho(p, 4, C, 1)
    p.marcar("ponto", 4, C + 1, 2)
    return lote(p.fechar(), e)


def quintais(e, terreiro, verde, frente, saida=None):
    """O lote atrás da feira: o terreiro dos galetos de um lado, uma roça do outro e uma trilha no meio.

    Os portões dão para a trilha, porque a frente é tomada pelas barracas. saida: o conjunto do fim da trilha; sem ele, a trilha acaba
    num banco embaixo de uma árvore.
    """
    C = CHAO
    p = Peca(frente, 14, 19)
    m = frente // 2
    for z in range(19):
        for x in range(m - 1, m + 2):
            p.por(x, C, z, e.rua)
    folga = m - 2 - 15                                                          # o que sobra para fora de cada quintal
    p.colar(terreiro, folga, 0, 2, giro=1).colar(verde, m + 3, 0, 2, giro=3)
    for x0, x1 in ((0, m - 2), (m + 2, frente - 1)):
        for x in range(x0, x1 + 1):                                             # sebe atrás das barracas
            p.por(x, C, 0, e.canteiro).por(x, C + 1, 0, sortear(e.sebe, acaso(x, 0, 0, 8)))
    if folga > 5:                                                               # sobra lugar para uma árvore de cada lado
        e.sombra(p, folga // 2, C + 1, 6, 21), e.arvore(p, folga // 2, C + 1, 13, 22)
        e.arvore(p, frente - 1 - folga // 2, C + 1, 6, 23), e.sombra(p, frente - 1 - folga // 2, C + 1, 13, 24)
    for k in (*range(folga), *range(frente - folga, frente)):
        for z in range(2, 17):
            if acaso(k, 0, z, 9) < .5 and p.ver(k, C + 1, z) is None:
                p.por(k, C + 1, z, sortear(e.mato, acaso(k, 1, z, 9)))
    if not saida:
        for x in (m - 1, m, m + 1):
            banco(p, x, C + 1, 17, "north", e.madeira)
        p.encher((m - 2, C, 16), (m + 2, C, 18), e.pedra)
        lampiao(p, e, m - 2, C + 1, 17)
        p.por(m + 2, C + 1, 17, "barrel[facing=up]").por(m + 2, C + 2, 17, "potted_poppy")
    p.marcar("ponto", m, C + 1, 9).marcar("ponto", m, C + 1, 2)
    ladrilho(p, m, C, 1)
    assentar(p, e)
    if saida:
        soquete(p, m, C + 1, 18, "south", LOTE, saida)
    return p.encaixe(m, C + 1, 0, "north", LOTE, LOTE, "minecraft:empty")
