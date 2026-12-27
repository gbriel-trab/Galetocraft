"""O papel quadriculado das vilas: uma Peca guarda blocos e vira um .nbt de estrutura.

Todas são desenhadas de frente para a rua: a rua fica no norte (z = 0), o fundo no sul, e x cresce para a esquerda de quem olha da
rua. O jogo gira a peça sozinho na hora de montar a vila.

Bloco se escreve como no jogo, "brick_stairs[facing=north,half=top]"; o que não for dito fica no padrão. Cerca, grade, vidro, muro,
canto de escada e baú duplo se ligam sozinhos em fechar(). Posição em que ninguém pôs nada fica como o terreno estiver; ar tem de ser
posto ("air") para limpar o que houver ali.
"""
import math
from functools import cache

from . import jogo, nbt

DADOS = 4671                                                                    # DataVersion da 1.21.11
GIRO = ("north", "east", "south", "west")
PASSO = {"north": (0, -1), "east": (1, 0), "south": (0, 1), "west": (-1, 0)}
OPOSTO = {"north": "south", "south": "north", "east": "west", "west": "east", "up": "down", "down": "up"}


def estado(texto):
    """'oak_log[axis=x]' -> ('minecraft:oak_log', {'axis': 'x'})"""
    nome, _, resto = texto.partition("[")
    props = dict(par.split("=") for par in resto.rstrip("]").split(",")) if resto else {}
    return jogo.ident(nome), props


def horario(lado, vezes=1):
    return GIRO[(GIRO.index(lado) + vezes) % 4] if lado in GIRO else lado


def girar(x, z, vezes):
    """(x, z) girado vezes x 90 graus no sentido do relógio visto de cima."""
    for _ in range(vezes % 4):
        x, z = -z, x
    return x, z


def _girar(props, giro, espelho):
    """Os mesmos valores com o desenho espelhado (leste troca com oeste) e depois girado no sentido do relógio."""
    p = dict(props)
    if espelho:
        if p.get("facing") in ("east", "west"):
            p["facing"] = OPOSTO[p["facing"]]
        if "hinge" in p:
            p["hinge"] = {"left": "right", "right": "left"}[p["hinge"]]
        if "rotation" in p:
            p["rotation"] = str(-int(p["rotation"]) % 16)
    if giro:
        if "facing" in p:
            p["facing"] = horario(p["facing"], giro)
        if p.get("axis") in ("x", "z") and giro % 2:
            p["axis"] = "z" if p["axis"] == "x" else "x"
        if "rotation" in p:
            p["rotation"] = str((int(p["rotation"]) + 4 * giro) % 16)
    return p


# o que não segura água: ela entra no lugar do bloco e segue
_A_AGUA_LEVA = ("air", "structure_void", "_carpet", "_grass", "fern", "torch", "_button", "_pressure_plate", "poppy", "dandelion", "_daisy", "_tulip", "cornflower", "allium", "bluet", "orchid", "lilac", "peony",
                "rose_bush", "sunflower", "torchflower", "petals", "wildflowers", "leaf_litter", "_bush", "vine", "vines", "_sapling", "hanging_roots", "lily_pad", "potted_poppy")


# as plantas que só ficam em pé na terra, e o que serve de terra para elas
_SO_NA_TERRA = {"short_grass", "tall_grass", "fern", "large_fern", "bush", "poppy", "dandelion", "oxeye_daisy", "cornflower", "allium", "azure_bluet", "blue_orchid", "lily_of_the_valley", "lilac", "peony",
                "rose_bush", "sunflower", "torchflower", "red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "pink_petals", "wildflowers", "firefly_bush"}
_E_TERRA = ("grass_block", "dirt", "podzol", "mycelium", "moss_block", "farmland", "mud", "muddy_mangrove_roots", "clay")


_OUVE_SINAL = ("_door", "trapdoor", "_gate", "copper_bulb", "bell", "note_block", "redstone_lamp", "rail", "hopper", "piston", "dispenser", "dropper")


class Pincel:
    """Quem põe blocos. O mesmo desenho serve direto na Peca ou num canto dela, virado e espelhado, com {@link em}."""

    def por(self, x, y, z, bloco, nbt=None):
        raise NotImplementedError

    def ver(self, x, y, z):
        raise NotImplementedError

    def na_roda(self, x, z):
        """Se este lugar é do meio da praça, que fica livre para a Rinha."""
        raise NotImplementedError

    def dentro(self, x, y, z):
        raise NotImplementedError

    def gramado(self, x, y, z):
        """Ali é terra de planta: grama posta ou o próprio terreno."""
        b = self.ver(x, y, z)
        return b is None or b[0] == "minecraft:grass_block"

    def em(self, x, y, z, giro=0, espelho=False):
        """Um pincel com a origem em (x, y, z), girado giro x 90 graus no sentido do relógio visto de cima."""
        return _Virado(self, x, y, z, giro, espelho)

    def marcar(self, tipo, x, y, z, lado=None):
        """Um lugar que o jogo precisa conhecer (assento, luz, chaminé, passeio). Vai na memória do capacho ou da banca."""
        raise NotImplementedError

    def encher(self, a, b, bloco):
        for x in range(min(a[0], b[0]), max(a[0], b[0]) + 1):
            for y in range(min(a[1], b[1]), max(a[1], b[1]) + 1):
                for z in range(min(a[2], b[2]), max(a[2], b[2]) + 1):
                    self.por(x, y, z, bloco)
        return self

    def paredes(self, a, b, bloco):
        """Só as quatro paredes da caixa, sem chão nem teto."""
        (x0, y0, z0), (x1, y1, z1) = a, b
        self.encher((x0, y0, z0), (x1, y1, z0), bloco).encher((x0, y0, z1), (x1, y1, z1), bloco)
        return self.encher((x0, y0, z0), (x0, y1, z1), bloco).encher((x1, y0, z0), (x1, y1, z1), bloco)

    def limpar(self, a, b):
        """Ar onde ninguém pôs nada: para o morro não entrar na casa."""
        for x in range(a[0], b[0] + 1):
            for y in range(a[1], b[1] + 1):
                for z in range(a[2], b[2] + 1):
                    if self.ver(x, y, z) is None:
                        self.por(x, y, z, "air")
        return self

    def abrir(self, a, b):
        """O mesmo, onde se anda no alto (terraço, escada de fora): este ar fica até em cima de telhado (podar)."""
        self.limpar(a, b)
        for x in range(a[0], b[0] + 1):
            for y in range(a[1], b[1] + 1):
                for z in range(a[2], b[2] + 1):
                    if self.ver(x, y, z)[0] == "minecraft:air":
                        self.marcar("livre", x, y, z)
        return self


class _Virado(Pincel):
    def __init__(self, base, x, y, z, giro, espelho):
        self.base, self.o, self.giro, self.espelho = base, (x, y, z), giro % 4, espelho

    def _onde(self, x, z):
        x, z = girar(-x if self.espelho else x, z, self.giro)
        return x + self.o[0], z + self.o[2]

    def por(self, x, y, z, bloco, nbt=None):
        if callable(bloco):
            bloco = bloco(x, y, z)
        nome, props = estado(bloco) if isinstance(bloco, str) else bloco
        wx, wz = self._onde(x, z)
        self.base.por(wx, y + self.o[1], wz, (nome, _girar(props, self.giro, self.espelho)), nbt)
        return self

    def ver(self, x, y, z):
        wx, wz = self._onde(x, z)
        return self.base.ver(wx, y + self.o[1], wz)

    def dentro(self, x, y, z):
        wx, wz = self._onde(x, z)
        return self.base.dentro(wx, y + self.o[1], wz)

    def na_roda(self, x, z):
        return self.base.na_roda(*self._onde(x, z))

    def marcar(self, tipo, x, y, z, lado=None):
        wx, wz = self._onde(x, z)
        self.base.marcar(tipo, wx, y + self.o[1], wz, lado and _girar({"facing": lado}, self.giro, self.espelho)["facing"])
        return self


class Peca(Pincel):
    def __init__(self, larg, alt, fundo):
        self.tam = (larg, alt, fundo)
        self.b = {}
        self.marcas = []
        self.roda = None                                                        # numa praça: (x, z, raio) do meio
        self.pronta = False                                                     # já ligada: um pedaço de peça não sabe quem é o vizinho da beira

    def por(self, x, y, z, bloco, nbt=None):
        """bloco: texto, par (nome, props) ou função de (x, y, z), para as misturas."""
        if callable(bloco):
            bloco = bloco(x, y, z)
        assert 0 <= x < self.tam[0] and 0 <= y < self.tam[1] and 0 <= z < self.tam[2], "fora da peça: %s em %s" % ((x, y, z), self.tam)
        nome, props = estado(bloco) if isinstance(bloco, str) else bloco
        self.b[x, y, z] = (nome, dict(props), nbt)
        return self

    def ver(self, x, y, z):
        return self.b.get((x, y, z))

    def dentro(self, x, y, z):
        return 0 <= x < self.tam[0] and 0 <= y < self.tam[1] and 0 <= z < self.tam[2]

    def na_roda(self, x, z):
        return self.roda is not None and math.hypot(x - self.roda[0], z - self.roda[1]) <= self.roda[2]

    def marcar(self, tipo, x, y, z, lado=None):
        self.marcas.append((tipo, x, y, z, lado))
        if tipo in ("ponto", "quintal") and self.b.get((x, y, z), ("",))[0].endswith("azalea"):      # a moita que nasceu bem onde alguém para
            self.por(x, y, z, "short_grass")
        return self

    def tirar(self, x, y, z):
        """Volta a ser do terreno."""
        self.b.pop((x, y, z), None)
        return self

    def colar(self, q, x, y, z, giro=0, espelho=False):
        """Desenha outra peça dentro desta, com o canto de menor x e z em (x, y, z) depois de virada."""
        larg, _, fundo = q.tam
        cantos = [girar(-a if espelho else a, b, giro) for a in (0, larg - 1) for b in (0, fundo - 1)]
        v = self.em(x - min(c[0] for c in cantos), y, z - min(c[1] for c in cantos), giro, espelho)
        for (a, b, c), (nome, props, extra) in q.b.items():
            v.por(a, b, c, (nome, props), extra)
        for tipo, a, b, c, lado in q.marcas:
            v.marcar(tipo, a, b, c, lado)
        return self

    def espelhada(self):
        """Uma cópia com a esquerda no lugar da direita."""
        return Peca(*self.tam).colar(self, 0, 0, 0, espelho=True).fechar()

    def lembrar(self, estilo, **praca):
        """Escreve as marcas na memória do capacho, da banca ou do ladrilho mais perto de cada uma.

        Lá dentro a posição é contada a partir do bloco, como se ele olhasse para o norte: o jogo gira a peça, e o bloco sabe quanto.
        """
        donos = {(x, y, z): (tipo, lado, []) for tipo, x, y, z, lado in self.marcas if tipo in ("capacho", "banca", "ladrilho")}
        soltas = [m for m in self.marcas if m[0] not in ("capacho", "banca", "ladrilho", "livre")]
        guardam = [k for k, v in donos.items() if v[0] != "banca"]
        assert guardam or not soltas, "marca sem dono: %s" % soltas
        for tipo, x, y, z, lado in soltas:
            k = min(guardam, key=lambda k: (x - k[0]) ** 2 + 4 * (y - k[1]) ** 2 + (z - k[2]) ** 2)
            volta = -GIRO.index(donos[k][1])
            dx, dz = girar(x - k[0], z - k[2], volta)
            donos[k][2].append(dict(tipo=tipo, x=dx, y=y - k[1], z=dz, **({"lado": horario(lado, volta)} if lado else {})))
        for (x, y, z), (tipo, lado, marcas) in donos.items():
            nome, props, extra = self.b[x, y, z]
            memoria = dict(id="galetocraft:lugar_da_vila", estilo=estilo, **(extra or {}))
            if marcas:
                memoria["marcas"] = sorted(marcas, key=lambda m: (m["tipo"], m["y"], m["z"], m["x"]))
            if tipo == "ladrilho":
                memoria.update(praca)
            self.b[x, y, z] = (nome, props, memoria)
        return self

    def encaixe(self, x, y, z, frente, nome, alvo, conjunto, topo=None, ordem=0, escolha=0):
        """Um bloco de quebra-cabeça. Depois de montada a vila, no lugar dele fica o que já estava desenhado ali (ou o terreno).

        topo só vale para encaixe em pé (up, down): a peça de cima vira até os dois topos baterem; sem topo, ela sai para qualquer lado.
        """
        self.fechar()
        antes = self.b.get((x, y, z))
        fica = "minecraft:structure_void" if antes is None else antes[0] + ("[%s]" % ",".join("%s=%s" % i for i in sorted(antes[1].items())) if antes[1] else "")
        assert antes is None or antes[2] is None, "encaixe em cima de bloco com memória: %s" % ((x, y, z),)
        junta = "aligned" if topo or frente in GIRO else "rollable"
        return self.por(x, y, z, "jigsaw[orientation=%s_%s]" % (frente, "up" if frente in GIRO else topo or "north"), dict(id="minecraft:jigsaw", name=nome,
                        target=alvo, pool=conjunto, final_state=fica, joint=junta, placement_priority=ordem, selection_priority=escolha))

    def fechar(self):
        """Liga cercas, grades, muros e cantos de escada, como o jogo faria se alguém pusesse bloco por bloco, e firma o que pende."""
        if not self.pronta:
            _firmar(self.b)
            _ligar(self.b)
            self._contar_moradores()
        return self

    def _contar_moradores(self):
        """Em casa de várias portas, cada uma começa a contar onde a de antes acabou: senão a mesma pessoa mora em duas."""
        portas = sorted((m.get("porta", 0), x, z, y) for (x, y, z), (nome, _, m) in self.b.items()
                        if nome in ("galetocraft:capacho", "galetocraft:ladrilho") and m and m.get("gente", 0) > 0)
        n = 0
        for porta, x, z, y in portas:
            m = self.b[x, y, z][2]
            if porta < n:
                m["porta"] = porta = n
            n = porta + m["gente"]

    def vaza(self):
        """Onde a água parada desta peça escaparia: na beira dela, onde o morro pode estar mais baixo, ou para um lugar vazio de dentro. Água que já corre (a queda da roda d'água) foi posta assim."""
        r = []
        for (x, y, z), (nome, props, _) in self.b.items():
            if nome == "minecraft:water" and props.get("level", "0") == "0" or props.get("waterlogged") == "true":
                for d in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, -1, 0)):
                    v = self.b.get((x + d[0], y + d[1], z + d[2]))
                    if v is None or v[0].endswith(_A_AGUA_LEVA):
                        r.append((x, y, z))
                        break
        return sorted(r)

    def sem_apoio(self):
        """O que cai assim que alguém mexe num bloco do lado: o lampião pendurado em folha, no ar ou em alçapão erguido, e a planta em cima do que não é terra."""
        r = []
        for (x, y, z), (nome, props, _) in self.b.items():
            curto = nome.replace("minecraft:", "")
            if curto.endswith("lantern") and curto != "jack_o_lantern" and curto != "sea_lantern":
                segura = self.b.get((x, y + 1, z)) if props.get("hanging") == "true" else self.b.get((x, y - 1, z), ("minecraft:stone", {}, None))
                if segura is None or segura[0].endswith(("air", "leaves", "water")) or props.get("hanging") == "true" and (
                        segura[0].endswith("_trapdoor") and (segura[1].get("open") == "true" or segura[1].get("half") == "top")
                        or segura[0].endswith("_stairs") and segura[1].get("half") == "top"):
                    r.append((curto, x, y, z))
            elif curto in _SO_NA_TERRA and props.get("half") != "upper":
                chao = self.b.get((x, y - 1, z))
                if chao is not None and not chao[0].endswith(_E_TERRA):
                    r.append((curto, x, y, z))
            elif curto.endswith("_bed") or curto.endswith("_door") and props.get("half") == "lower":      # meia cama e meia porta somem
                d = ((0, 1, 0) if curto.endswith("_door") else (lambda a, b: (a, 0, b))(*PASSO[props["facing"] if props["part"] == "foot" else OPOSTO[props["facing"]]]))
                if self.b.get((x + d[0], y + d[1], z + d[2]), ("",))[0] != nome:
                    r.append(("meia " + curto, x, y, z))
            elif curto == "sugar_cane":
                chao = self.b.get((x, y - 1, z))
                if chao is not None and chao[0] != nome and not any(self.b.get((x + a, y - 1, z + b), ("",))[0] == "minecraft:water" for a, b in PASSO.values()):
                    r.append(("sugar_cane sem agua", x, y, z))
            elif curto == "farmland" and (x, y + 1, z) in self.b and cubo(self.b[x, y + 1, z][0]):
                r.append(("farmland tampada", x, y, z))
            elif curto == "ladder" and not cubo(self.b.get(tuple(a + b for a, b in zip((x, y, z), (lambda d: (d[0], 0, d[1]))(PASSO[OPOSTO[props["facing"]]]))), ("minecraft:air",))[0]):
                r.append(("escada de mão sem parede", x, y, z))
            elif curto == "daylight_detector" and any(self.b.get((x + a, y + h, z + b), ("",))[0].endswith(_OUVE_SINAL) for a, h, b in ((0, 1, 0), (0, -1, 0), *((i, 0, k) for i, k in PASSO.values()))):
                r.append(("painel de sol ligando o que está encostado nele", x, y, z))
        return sorted(r)

    def podar(self, chao):
        """Tira o ar que ninguém usa, em cima de telhado e de copa: o jogo passa por todo bloco da peça, até pelos de ar."""
        topo, livres = {}, {m[1:4] for m in self.marcas if m[0] == "livre"}
        for (x, y, z), (nome, *_) in self.b.items():
            if nome != "minecraft:air":
                topo[x, z] = max(y, topo.get((x, z), -1))
        self.b = {(x, y, z): b for (x, y, z), b in self.b.items() if b[0] != "minecraft:air" or (x, y, z) in livres or not chao + 5 <= topo.get((x, z), -1) < y}
        self.marcas = [m for m in self.marcas if m[0] != "livre"]
        return self

    def repartir(self, lado, ocupados=()):
        """Uma peça larga vira uma moldura quase vazia, com os encaixes da beira e o ladrilho, e pedaços de até lado por lado dentro dela.

        O jogo relê a peça inteira em cada pedaço de mundo (16 por 16) que ela toca, e a praça da cidade toca vinte: repartida, cada
        parte é lida umas quatro vezes. ocupados: caixas (x0, z0, x1, z1) que não podem ficar entre dois pedaços. Devolve, de cada
        pedaço, (onde ele se encaixa aqui, a peça dele, onde fica o encaixe nela).
        """
        self.fechar()
        cortes = [_cortes(self.tam[i], lado, [(o[j], o[j + 2]) for o in ocupados]) for i, j in ((0, 0), (2, 1))]
        fora = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
        def da_beira(k):
            nome, props, extra = self.b[k]
            if nome != "minecraft:jigsaw":
                return nome == "galetocraft:ladrilho" and extra is not None
            dx, dz = fora.get(props["orientation"].split("_")[0], (0, 0))
            return (dx or dz) and not self.dentro(k[0] + dx, k[1], k[2] + dz)
        moldura = {k: b for k, b in self.b.items() if da_beira(k)}
        partes = []
        for x0, x1 in cortes[0]:
            for z0, z1 in cortes[1]:
                q = Peca(x1 - x0 + 1, self.tam[1], z1 - z0 + 1)
                q.b = {(x - x0, y, z - z0): b for (x, y, z), b in self.b.items() if x0 <= x <= x1 and z0 <= z <= z1 and (x, y, z) not in moldura}
                meio = (q.tam[0] - 1) / 2, (q.tam[2] - 1) / 2
                liso = lambda x, z: all(q.b.get((x, y, z), ("",) * 3)[2] is None for y in (0, 1)) and (x, 0, z) in q.b and (x, 1, z) in q.b
                a, c = min((k for k in ((x, z) for x in range(q.tam[0]) for z in range(q.tam[2])) if liso(*k)), key=lambda k: abs(k[0] - meio[0]) + abs(k[1] - meio[1]))
                q.pronta, moldura[x0 + a, 0, z0 + c] = True, q.b.pop((a, 0, c))
                partes.append(((x0 + a, 0, z0 + c), q, (a, 1, c)))
        self.b, self.pronta = moldura, True
        return partes

    def bytes(self):
        self.fechar()
        paleta, indice, blocos = [], {}, []
        for (x, y, z), (nome, props, extra) in sorted(self.b.items(), key=lambda i: (i[0][1], i[0][2], i[0][0])):    # ordem fixa = commit limpo
            chave = nome, tuple(sorted(props.items()))
            if chave not in indice:
                indice[chave] = len(paleta)
                paleta.append(dict(Name=nome, **({"Properties": dict(sorted(props.items()))} if props else {})))
            blocos.append(dict(pos=[x, y, z], state=indice[chave], **({"nbt": extra} if extra else {})))
        return nbt.escrever(dict(DataVersion=DADOS, size=list(self.tam), palette=paleta, blocks=blocos, entities=[]))


def _cortes(tam, lado, ocupados):
    """Reparte 0..tam-1 em trechos parecidos de até lado blocos, sem cortar nenhum dos trechos ocupados."""
    n, r, de = -(-tam // lado), [], 0
    for i in range(1, n):
        bons = [c for c in range(de + 1, tam) if all(not a < c <= b for a, b in ocupados)]    # c: o primeiro bloco do trecho seguinte
        assert bons, "não há por onde cortar"
        c = min(bons, key=lambda c: abs(c - tam * i / n))
        r.append((de, c - 1))
        de = c
    return r + [(de, tam - 1)]


# ------------------------------------------------------------------ o que se liga em quê
@cache
def cubo(nome):
    """Bloco de um metro inteiro: cerca encosta nele."""
    curto = nome.split(":")[1]
    if curto.endswith("_leaves") or curto in ("carved_pumpkin", "jack_o_lantern", "melon", "pumpkin", "barrier") or curto.endswith("shulker_box"):
        return False
    if curto in ("mushroom_stem", "red_mushroom_block", "brown_mushroom_block"):    # o desenho deles é feito de seis faces soltas
        return True
    d = jogo.aparencia("blockstates", nome)
    if d is None or "variants" not in d:
        return False
    v = next(iter(d["variants"].values()))
    from .desenho import modelo
    return any(list(e["from"]) == [0, 0, 0] and list(e["to"]) == [16, 16, 16] for e in modelo((v[0] if isinstance(v, list) else v)["model"])[1])


def _fim(nome, *fins):
    return nome.endswith(fins)


def _firme(b, lado):
    """A face desse lado é inteira?"""
    if b is None:
        return False
    nome, props = b[0], b[1]
    if nome.endswith("_stairs"):
        return lado == props.get("facing", "north") or lado == {"top": "up"}.get(props.get("half"), "down")
    if nome.endswith("_slab"):
        return props.get("type") == "double" or lado == {"top": "up"}.get(props.get("type"), "down")
    return cubo(nome)


CERCA, PORTAO, MURO = "_fence", "_fence_gate", "_wall"


def _vidro(nome):
    return nome.endswith(("glass_pane", "_bars"))


def _portao_liga(b, lado):
    return b is not None and b[0].endswith(PORTAO) and (b[1].get("facing", "north") in ("north", "south")) == (lado in ("east", "west"))


def _escada(b):
    return b is not None and b[0].endswith("_stairs")


def _firmar(b):
    """O lampião pendurado numa laje de cima ficaria meio bloco solto no ar: ali a laje engrossa. A vitória-régia em água funda ganha o talo até o fundo."""
    for (x, y, z), (nome, props, _) in list(b.items()):
        if nome.endswith("lantern") and props.get("hanging") == "true":
            cima = b.get((x, y + 1, z))
            if cima and cima[0].endswith("_slab") and cima[1].get("type") == "top":
                b[x, y + 1, z] = (cima[0], {**cima[1], "type": "double"}, cima[2])
        elif nome == "minecraft:big_dripleaf":
            h = y - 1
            while b.get((x, h, z), ("",))[0] == "minecraft:water":
                b[x, h, z] = ("minecraft:big_dripleaf_stem", {"facing": props["facing"], "waterlogged": "true"}, None)
                h -= 1


def _ligar(b):
    def viz(k, lado):
        d = PASSO[lado]
        return b.get((k[0] + d[0], k[1], k[2] + d[1]))

    for k, (nome, props, extra) in b.items():
        if nome.endswith(CERCA):
            for l in GIRO:
                v = viz(k, l)
                liga = _firme(v, OPOSTO[l]) or _portao_liga(v, l) or v is not None and v[0].endswith(CERCA) and ("nether" in v[0]) == ("nether" in nome)
                props[l] = str(liga).lower()
        elif _vidro(nome):
            for l in GIRO:
                v = viz(k, l)
                props[l] = str(_firme(v, OPOSTO[l]) or v is not None and (_vidro(v[0]) or v[0].endswith(MURO))).lower()
        elif nome.endswith(PORTAO):
            lados = ("east", "west") if props.get("facing", "north") in ("north", "south") else ("north", "south")
            props["in_wall"] = str(any((viz(k, l) or ("",))[0].endswith(MURO) for l in lados)).lower()
        elif nome.endswith("_stairs"):
            props["shape"] = _canto(k, props, viz)
    # muro de cima para baixo: o de baixo depende do de cima
    for k in sorted((k for k, v in b.items() if v[0].endswith(MURO)), key=lambda k: -k[1]):
        nome, props, extra = b[k]
        cima = b.get((k[0], k[1] + 1, k[2]))
        muro_em_cima = cima is not None and cima[0].endswith(MURO)
        tampa = _firme(cima, "down")
        n = 0
        for l in GIRO:
            v = viz(k, l)
            liga = _firme(v, OPOSTO[l]) or _portao_liga(v, l) or v is not None and (v[0].endswith(MURO) or _vidro(v[0]))
            alto = tampa or muro_em_cima and cima[1].get(l, "none") != "none"
            props[l] = "none" if not liga else "tall" if alto else "low"
        a = {l: props[l] != "none" for l in GIRO}
        if muro_em_cima and cima[1].get("up") == "true" or not any(a.values()) or a["north"] != a["south"] or a["east"] != a["west"]:
            poste = True
        elif props["north"] == props["south"] == "tall" or props["east"] == props["west"] == "tall":
            poste = False
        else:
            poste = tampa or cima is not None and ("torch" in cima[0] or cima[0].endswith(("_sign", "_banner", "_pressure_plate")))
        props["up"] = str(poste).lower()


def _canto(k, props, viz):
    frente, half = props.get("facing", "north"), props.get("half", "bottom")

    def cabe(lado):
        v = viz(k, lado)
        return not _escada(v) or v[1].get("facing", "north") != frente or v[1].get("half", "bottom") != half

    for lado, nome in ((frente, "outer"), (OPOSTO[frente], "inner")):
        v = viz(k, lado)
        if _escada(v) and v[1].get("half", "bottom") == half:
            d = v[1].get("facing", "north")
            if GIRO.index(d) % 2 != GIRO.index(frente) % 2 and cabe(OPOSTO[d] if nome == "outer" else d):
                return nome + ("_left" if d == horario(frente, 3) else "_right")
    return "straight"
