"""Monta uma vila inteira como o jogo monta (JigsawPlacement da 1.21.11), sem abrir o jogo: para ver, contar e achar encaixe errado.

O sorteio não é o do Java: a mesma semente dá outra vila no jogo. As regras de encaixe, distância e colisão são as mesmas. O terreno é
uma função altura(x, z), a primeira altura livre; o jogo ainda ajeita o morro em volta das peças, e isso aqui não aparece.
"""
import heapq
import itertools
import json
import math
import random
from collections import Counter

from . import estrada
from .jogo import NOSSOS
from .pecas import GIRO, OPOSTO, PASSO, _girar, estado, girar

VAZIO = "minecraft:empty"
SOBE = {"up": 1, "down": -1}


def _dir(lado):
    return (PASSO[lado][0], 0, PASSO[lado][1]) if lado in PASSO else (0, SOBE[lado], 0)


def _vira(lado, giro):
    return GIRO[(GIRO.index(lado) + giro) % 4] if lado in GIRO else lado


class Peca:
    """Uma peça já posta no mundo."""

    def __init__(self, nome, planta, rigida, pos, giro, prof, caixa):
        self.nome, self.planta, self.rigida, self.pos, self.giro, self.prof, self.caixa = nome, planta, rigida, pos, giro, prof, caixa
        self.rua = None                                                         # a altura de cada passo, se ela é rua

    def livre(self, encaixe):
        """O primeiro bloco livre nesta saída da peça: é nele que a de lá se apoia."""
        x, y, z = encaixe["pos"]
        return y if self.rua is None else self.rua[estrada.passo(self.pos, self.giro, self.planta.tam[2], x, z)]


def _encaixes(planta):
    if getattr(planta, "_de", None) is not planta.b:                            # peça repartida troca de blocos: conta de novo
        planta._de, planta._encaixes = planta.b, []
        for (x, y, z), (nome, props, n) in planta.b.items():
            if nome == "minecraft:jigsaw":
                frente, topo = props["orientation"].split("_")
                planta._encaixes.append(dict(pos=(x, y, z), frente=frente, topo=topo, nome=n["name"], alvo=n["target"], pool=n["pool"], junta=n["joint"],
                                             ordem=n["placement_priority"], escolha=n["selection_priority"]))
    return planta._encaixes


def _virados(planta, pos, giro, sorte):
    l = []
    for j in _encaixes(planta):
        x, z = girar(j["pos"][0], j["pos"][2], giro)
        l.append(dict(j, pos=(x + pos[0], j["pos"][1] + pos[1], z + pos[2]), frente=_vira(j["frente"], giro), topo=_vira(j["topo"], giro)))
    sorte.shuffle(l)
    l.sort(key=lambda j: -j["escolha"])
    return l


def _caixa(planta, pos, giro):
    x, z = girar(planta.tam[0] - 1, planta.tam[2] - 1, giro)
    return (min(0, x) + pos[0], pos[1], min(0, z) + pos[2], max(0, x) + pos[0], pos[1] + planta.tam[1] - 1, max(0, z) + pos[2])


def _casam(a, b):
    return b["frente"] == OPOSTO[a["frente"]] and a["alvo"] == b["nome"] and (a["junta"] == "rollable" or a["topo"] == b["topo"])


def por_dentro(obra, nome):
    """O chão (x0, z0, x1, z1) de tudo que pode entrar pelos encaixes de dentro desta peça: as barracas da praça."""
    p, r = obra.pecas[nome], set()
    for a in _encaixes(p):
        q = tuple(u + v for u, v in zip(a["pos"], _dir(a["frente"])))
        if a["pool"] == VAZIO or not all(0 <= q[i] < p.tam[i] for i in range(3)):
            continue
        for n, _ in obra.conjuntos[a["pool"][len(obra.raiz):]]:
            for g in range(4):
                for b in _virados(obra.pecas[n], (0, 0, 0), g, random):
                    if _casam(a, b):
                        c = _caixa(obra.pecas[n], (q[0] - b["pos"][0], 0, q[2] - b["pos"][2]), g)
                        r.add((c[0], c[2], c[3], c[5]))
    return r


def de_dentro(obra, p):
    """Os blocos das barracas que se encaixam sempre no mesmo lugar desta praça, na posição delas; a vaga em que se sorteia o ofício fica de fora."""
    r = {}
    for a in _encaixes(p):
        q = tuple(u + v for u, v in zip(a["pos"], _dir(a["frente"])))
        if a["frente"] not in SOBE or a["pool"] == VAZIO or not p.dentro(*q) or len(obra.conjuntos[a["pool"][len(obra.raiz):]]) > 1:
            continue
        nova = obra.pecas[obra.conjuntos[a["pool"][len(obra.raiz):]][0][0]]
        for g in range(4):
            for b in _virados(nova, (0, 0, 0), g, random.Random(0)):
                if _casam(a, b):
                    r.update({(x + q[0], y + q[1], z + q[2]): v for (x, y, z), v in blocos([Peca(None, nova, True, tuple(-i for i in b["pos"]), g, 0, None)], morro=None).items()})
    return r


def servicos(postas, raio=20):
    """Os trabalhos que há nesta vila: (todos eles, os que ficam a até raio blocos do poleiro mais bem servido)."""
    onde, poleiros = [], []
    for p in postas:
        for (x, y, z), (nome, props, n) in p.planta.b.items():
            dx, dz = girar(x, z, p.giro)
            if nome == "galetocraft:poleiro" and n and n.get("da_vila"):
                poleiros.append((dx + p.pos[0], dz + p.pos[2]))
    for _, tipo, (x, _, z), _ in lugares(postas):
        if tipo.startswith("lida_"):
            onde.append((tipo[5:], x, z))
    return {t for t, *_ in onde}, max(({t for t, x, z in onde if math.hypot(x - a, z - b) <= raio} for a, b in poleiros), key=len, default=set())


class _Livre:
    def __init__(self, limite):
        self.limite, self.postas = limite, []

    def cabe(self, c):
        l = self.limite
        return all(c[i] >= l[i] and c[i + 3] <= l[i + 3] for i in range(3)) and not any(all(c[i] <= p[i + 3] and c[i + 3] >= p[i] for i in range(3)) for p in self.postas)


def montar(obra, tamanho, semente=0, altura=lambda x, z: 0, giro=None, mar=estrada.SEM_MAR):
    """Devolve (peças postas, encaixes que ficaram vazios). altura: o primeiro bloco livre do terreno, ou da água onde há; mar: o dela."""
    from .obra import TAMANHOS
    sorte = random.Random(semente)
    fundo, alcance = TAMANHOS[tamanho]["size"], TAMANHOS[tamanho]["alcance"]
    curto = lambda pool: None if pool == VAZIO else pool[len(obra.raiz):]
    sortear = lambda pool: sorte.sample(l := [n for n, w in obra.conjuntos[pool] for _ in range(w)], len(l))
    nome = sortear(tamanho + "/praca")[0]
    planta, giro = obra.pecas[nome], sorte.randrange(4) if giro is None else giro
    c = _caixa(planta, (0, 0, 0), giro)
    j, k = (c[3] + c[0]) // 2, (c[5] + c[2]) // 2
    y = altura(j, k) - 1
    primeira = Peca(nome, planta, True, (0, y, 0), giro, 0, _caixa(planta, (0, y, 0), giro))
    fora = _Livre((j - alcance, y + 1 - alcance, k - alcance, j + alcance, y + 1 + alcance, k + alcance))
    fora.postas.append(primeira.caixa)
    postas, vazios, fila, vez = [primeira], [], [], itertools.count()

    def filhos(p, livre):
        dentro = None
        for a in _virados(p.planta, p.pos, p.giro, sorte):
            pool = curto(a["pool"])
            if pool is None:
                continue
            d = _dir(a["frente"])
            q = tuple(u + v for u, v in zip(a["pos"], d))
            interno = all(p.caixa[i] <= q[i] <= p.caixa[i + 3] for i in range(3))
            if interno and dentro is None:
                dentro = _Livre(p.caixa)
            espaco = dentro if interno else livre
            if p.prof != fundo and _por(p, a, q, d, pool, espaco):
                continue
            vazios.append((p.nome, a["alvo"], pool))

    def _por(p, a, q, d, pool, espaco):
        for n in dict.fromkeys(sortear(pool)):
            nova = obra.pecas[n]
            rigida = n not in obra.solo
            for g in sorte.sample(range(4), 4):
                for b in _virados(nova, (0, 0, 0), g, sorte):
                    if not _casam(a, b):
                        continue
                    base = p.livre(a) - b["pos"][1] + d[1]
                    pos = (q[0] - b["pos"][0], base, q[2] - b["pos"][2])
                    c = _caixa(nova, pos, g)
                    if espaco.cabe(c):
                        espaco.postas.append(c)
                        posta = Peca(n, nova, rigida, pos, g, p.prof + 1, c)
                        if not rigida:
                            posta.rua = estrada.da_rua(pos, g, nova.tam[2], altura, mar)
                        postas.append(posta)
                        if posta.prof <= fundo:
                            heapq.heappush(fila, (-a["ordem"], next(vez), posta, espaco))
                        return True
        return False

    filhos(primeira, fora)
    while fila:
        _, _, p, livre = heapq.heappop(fila)
        filhos(p, livre)
    return postas, vazios


def blocos(postas, altura=lambda x, z: 0, chao="minecraft:grass_block", folga=8, morro=True, fundo=None):
    """O que se veria no mundo: {(x, y, z): (nome, props)}, com o terreno em volta. fundo: o primeiro bloco livre embaixo d'água, onde há água."""
    fundo = fundo or altura
    mundo = {}

    def em(x, y, z):
        return ("minecraft:air", {}) if y >= altura(x, z) else ("minecraft:water", {"level": "0"}) if y >= fundo(x, z) else (chao, {"snowy": "false"} if chao.endswith("grass_block") else {}) if y == fundo(x, z) - 1 else ("minecraft:dirt", {})

    if morro:
        xs = [p.caixa[i] for p in postas for i in (0, 3)]
        zs = [p.caixa[i] for p in postas for i in (2, 5)]
        for x in range(min(xs) - folga, max(xs) + folga + 1):
            for z in range(min(zs) - folga, max(zs) + folga + 1):
                for y in range(fundo(x, z) - 5, altura(x, z)):
                    mundo[x, y, z] = em(x, y, z)
    for p in postas:
        if not p.rigida:
            for onde, (nome, props) in estrada.escrever(p.planta, p.rua, p.pos, p.giro, altura, em, p.planta.estrada).items():
                mundo[onde] = nome, _no_mundo(props, p.giro)
            continue
        for (x, y, z), (nome, props, n) in p.planta.b.items():
            if nome == "minecraft:jigsaw":
                if n["final_state"] == "minecraft:structure_void":
                    continue
                nome, props = estado(n["final_state"])
            dx, dz = girar(x, z, p.giro)
            mundo[dx + p.pos[0], y + p.pos[1], dz + p.pos[2]] = nome, _no_mundo(props, p.giro)
    return mundo


def _no_mundo(props, giro):
    """O bloco virado junto com a peça, com os braços das cercas e dos muros também."""
    p = _girar(props, giro, False)
    return {**p, **{_vira(l, giro): props[l] for l in GIRO if l in props}} if giro else p


def contar(postas):
    r = Counter()
    for p in postas:
        r["peças"] += 1
        for tipo, *_ in p.planta.marcas:
            r[tipo] += 1
        for quem, chave in (("gente", "gente"), ("galetos", "da_vila")):
            r[quem] += sum(n.get(chave, 0) for _, _, n in p.planta.b.values() if n)
        r["casas"] += sum(t == "capacho" for t, *_ in p.planta.marcas)
    return r


# ------------------------------------------------------------------ terrenos de prova
def _beira_do_rio(x, z):
    """O chão de um morro com um rio que passa de lado a lado."""
    return round(4 - 14 * math.exp(-((z + 34 + 6 * math.sin(x / 15)) / 7) ** 2) + x * .05)


# o primeiro bloco livre do terreno e, onde há água, o do fundo dela
TERRENO = dict(plano=(lambda x, z: 0, None), ladeira=(lambda x, z: round(x * .16 + 3 * math.sin(z / 17)), None), morro=(lambda x, z: round(x * .3 + 6 * math.sin(z / 11) + 4 * math.cos(x / 9)), None),
               rio=(lambda x, z: max(0, _beira_do_rio(x, z)), _beira_do_rio))


# ------------------------------------------------------------------ dá para andar?
_FIM_LIVRE = ("air", "_carpet", "short_grass", "tall_grass", "_pressure_plate", "_button", "_sapling", "_wall_sign", "_wall_banner", "_banner", "torch", "poppy", "dandelion", "daisy", "tulip",
              "cornflower", "allium", "bluet", "orchid", "lilac", "peony", "rose_bush", "sunflower", "wheat", "carrots", "potatoes", "beetroots", "petals", "wildflowers", "leaf_litter", "bush",
              "firefly_bush", "fern", "vine", "vines", "vines_plant", "sugar_cane", "lily_of_the_valley", "tripwire", "ladder", "capacho", "_stem", "structure_void", "hanging_roots", "torchflower",
              "mangrove_propagule", "pitcher_plant", "small_dripleaf",
              "dry_grass", "cactus_flower", "crimson_roots", "warped_roots")
# em que o povo sobe um bloco inteiro: chão do mundo, calçada e degrau (vira a etiqueta chao_de_rua, que o jogo lê). O resto ele contorna
CHAO_DE_RUA = ("#minecraft:dirt", "minecraft:dirt_path", "#minecraft:sand", "minecraft:gravel", "minecraft:clay", "#minecraft:base_stone_overworld", "minecraft:sandstone", "minecraft:red_sandstone",
               "minecraft:cobblestone", "minecraft:mossy_cobblestone", "#minecraft:stone_bricks", "#minecraft:stairs",
               # a passarela e o calçadão da praia
               "minecraft:spruce_planks", "minecraft:oak_planks", "minecraft:smooth_sandstone", "minecraft:cut_sandstone", "minecraft:smooth_quartz", "minecraft:polished_blackstone", "minecraft:polished_blackstone_bricks",
               # a estiva da beira do rio, as tábuas e o barro pintado da cidade
               "minecraft:jungle_planks", "minecraft:jungle_log", "minecraft:stripped_jungle_log", "minecraft:mangrove_log", "minecraft:stripped_mangrove_log", "minecraft:stripped_oak_log",
               "minecraft:brown_terracotta", "minecraft:red_terracotta", "minecraft:white_terracotta", "minecraft:packed_mud", "minecraft:mud_bricks",
               # o ziguezague das ruas do sertão, o sol da praça, a terra vermelha em volta e a ponte
               "#minecraft:terracotta", "minecraft:acacia_planks",
               # a faixa lisa, a pedra-sabão e a flor de pedra da serra
               "minecraft:polished_andesite", "minecraft:tuff_bricks", "minecraft:polished_tuff", "minecraft:pink_concrete", "minecraft:yellow_concrete")
CHAO = {b.split(":")[1] for b in CHAO_DE_RUA if b[0] != "#"} | set("dirt grass_block podzol coarse_dirt mycelium rooted_dirt moss_block pale_moss_block mud muddy_mangrove_roots sand red_sand suspicious_sand"
                                                                     " stone granite diorite andesite tuff deepslate stone_bricks mossy_stone_bricks cracked_stone_bricks chiseled_stone_bricks"
                                                                     " terracotta orange_terracotta yellow_terracotta light_gray_terracotta".split())
_NAO_PISA = ("_fence", "_fence_gate", "_wall", "water", "lava", "campfire", "cactus", "_door", "_trapdoor", "_pane", "_bars", "dripleaf", "lily_pad", "azalea", "_leaves", "cauldron")


def _livre(b):
    return b is None or b[0].endswith(_FIM_LIVRE) or b[0].endswith(("_trapdoor", "_fence_gate")) and b[1].get("open") == "true"


def _pisa(b):
    return b is not None and not _livre(b) and not b[0].endswith(_NAO_PISA)


def sem_assento(planta):
    """Os bancos marcados em que ninguém senta direito: falta o assento (degrau ou laje de baixo, a rede), ou há um vaso na altura do peito."""
    r = []
    for tipo, x, y, z, _ in planta.marcas:
        if tipo == "banco":
            b = planta.b.get((x, y, z), ("",) * 2)
            if not (b[0].endswith("_stairs") and b[1].get("half", "bottom") == "bottom" or b[0].endswith("_slab") and b[1].get("type", "bottom") == "bottom") or not _livre(planta.b.get((x, y + 1, z))):
                r.append((x, y, z))
    return r


def _sobe(b, depois):
    """O mesmo que PassoDeGente faz no jogo: degrau, meio bloco, ou chão que continua lá em cima. Balcão, canteiro e beira de poço, não."""
    n = b[0].split(":")[1]
    return n.endswith("_stairs") or n.endswith("_slab") and b[1].get("type", "bottom") == "bottom" or n in CHAO and depois is not None and depois[0].split(":")[1] in CHAO


def _balcao(mundo, x, y, z):
    """A banca e o que está encostado nela na mesma altura: em cima disso ninguém pisa (PassoDeGente.balcao)."""
    return any(mundo.get(p, ("",))[0] == "galetocraft:banca" for p in ((x, y, z), (x + 1, y, z), (x - 1, y, z), (x, y, z + 1), (x, y, z - 1)))


_FOGO = {"minecraft:" + n for n in "fire soul_fire lava magma_block lava_cauldron".split()}
_EM_VOLTA = [(dx, dy, dz) for dx in (-1, 0, 1) for dy in (-1, 0, 1) for dz in (-1, 0, 1) if dx or dz]


def _solta(mundo, x, y, z):
    """Há aqui uma folha de alçapão que não está aberta e encostada numa parede (PassoDeGente.encostada)?"""
    b = mundo.get((x, y, z))
    if b is None or not b[0].endswith("_trapdoor"):
        return False
    dx, dz = PASSO[b[1].get("facing", "north")]
    atras = mundo.get((x - dx, y, z - dz))
    return b[1].get("open") != "true" or _livre(atras) or atras[0].endswith(("_trapdoor", "_door", "water"))


def _evita(mundo, x, y, z):
    """Por onde a gente das vilas não anda, mesmo cabendo (Rotina.pisarComoGente): folha de alçapão no caminho e a beira do fogo. A da água só custa mais."""
    if _solta(mundo, x, y, z) or _solta(mundo, x, y + 1, z):
        return True
    for dx, dy, dz in _EM_VOLTA:
        b = mundo.get((x + dx, y + dy, z + dz))
        if b and (b[0] in _FOGO or b[0].endswith("campfire") and b[1].get("lit", "true") == "true"):
            return True
    return False


def alcance(mundo, de, gente=True):
    """Onde alguém a pé chega saindo daqui: {(x, y, z)} dos pés. Sobe um bloco se ele é chão, desce até três, precisa de dois de altura, não abre porta nem sobe em balcão.
    gente: com os cuidados de quem mora na vila (_evita); os galetos chegam perto do fogo quando o serviço é lá."""
    cabe = lambda x, y, z: _livre(mundo.get((x, y, z))) and _livre(mundo.get((x, y + 1, z))) and _pisa(mundo.get((x, y - 1, z))) and not _balcao(mundo, x, y - 1, z) and not (gente and _evita(mundo, x, y, z))
    visto, fila = {de}, [de]
    while fila:
        x, y, z = fila.pop()
        for dx, dz in PASSO.values():
            for dy in (0, 1, -1, -2, -3):
                q = x + dx, y + dy, z + dz
                if q in visto or not cabe(*q) or dy == 1 and not (_livre(mundo.get((x, y + 2, z))) and _sobe(mundo[q[0], y, q[2]], mundo.get((q[0] + dx, y, q[2] + dz)))) or dy < 0 and not all(_livre(mundo.get((x + dx, y + k, z + dz))) for k in range(dy, 2)):
                    continue
                visto.add(q)
                fila.append(q)
                break
    return visto


def lugares(postas):
    """As marcas de todas as peças, no mundo: (peça, tipo, (x, y, z), lado)."""
    for p in postas:
        for tipo, x, y, z, lado in p.planta.marcas:
            dx, dz = girar(x, z, p.giro)
            yield p, tipo, (dx + p.pos[0], y + p.pos[1], dz + p.pos[2]), lado and _vira(lado, p.giro)


def quadro_ocupado(postas, tamanho):
    """Os lugares do quadro de pedidos, das coisas dele, da chave da Copa, do caixote do canto, da balança e do estúdio do fotógrafo (galetocraft_dados/pedidos.json) que este largo já ocupa: [(o que é, (x, z), o que há ali)]."""
    mundo, c = blocos(postas, morro=False), postas[0].caixa
    mx, y, mz = (c[0] + c[3]) // 2, c[1] + 1, (c[2] + c[5]) // 2
    marcas, ruins = {onde: tipo for _, tipo, onde, _ in lugares(postas) if tipo != "luz"}, []
    dados = json.loads((NOSSOS / "galetocraft_dados/pedidos.json").read_text(encoding="utf-8"))

    def no_caminho(x, z, alto):
        q = mx + x, y, mz + z
        cheio = [mundo[q[0], y + k, q[2]][0] for k in range(alto) if mundo.get((q[0], y + k, q[2]), ("minecraft:air",))[0] not in ("minecraft:air", "minecraft:structure_void")]
        return cheio or marcas.get(q) or (None if _pisa(mundo.get((q[0], y - 1, q[2]))) else "sem chão")

    for o_que, dos_lados, alto in (("quadro", 1, 3), ("cantos", 0, 2), ("copa", 1, 4), ("palco", 0, 3), ("balanca", 1, 3)):
        for x, z, frente in dados.get(o_que, {}).get(tamanho, []):                # só as cidades têm a Copa
            dx, dz = PASSO[_vira(frente, 1)]
            na_frente = [PASSO[frente]] if o_que in ("palco", "balanca") else []
            for a, b in [(i * dx, i * dz) for i in range(-dos_lados, dos_lados + 1)] + na_frente:
                ha = no_caminho(x + a, z + b, alto)
                if ha:
                    ruins.append((o_que, (x, z), ha))
    for x, z, frente in dados.get("estudio", {}).get(tamanho, []):                # o pano, o tapete, dois passos, a máquina e quem está atrás dela
        (dx, dz), (fx, fz) = PASSO[_vira(frente, 1)], PASSO[frente]
        ali = lambda i, k, alto=2: no_caminho(x + i * dx + k * fx, z + i * dz + k * fz, alto)
        for i, k, alto in [(i, k, 3 if k <= 0 else 2) for k in range(-1, 3) for i in (-1, 0, 1)] + [(0, 3, 2), (0, 4, 2)]:
            if ali(i, k, alto):
                ruins.append(("estudio", (x, z), ali(i, k, alto)))
        if ali(-1, 3) and ali(1, 3):                                               # quem fotografa fica de um lado ou do outro da máquina
            ruins.append(("estudio", (x, z), ali(1, 3)))
    return ruins


def presos(postas, altura=lambda x, z: 0):
    """Capacho, banca, ponto ou banco aonde ninguém chega a pé vindo da praça ou de uma porta dos fundos."""
    mundo = blocos(postas, altura)
    c = postas[0].caixa
    meio = (c[0] + c[3]) // 2, c[1] + 1, (c[2] + c[5]) // 2
    chega, ruins = alcance(mundo, meio), []
    marcas = list(lugares(postas))
    for _, tipo, onde, _ in marcas:                                             # o quintal se alcança pela porta dos fundos
        if tipo == "porta":
            chega |= alcance(mundo, onde)
    saidas = {tuple(onde) for _, tipo, onde, _ in marcas if tipo in ("porta", "capacho")}
    for p, tipo, (x, y, z), lado in marcas:                                     # devolve (peça, tipo, onde é no mundo, onde é na peça)
        d = PASSO.get(lado, (0, 0))
        if tipo == "quintal" and (x, y, z) in saidas:                           # quem cuida da roça fecharia a porta para os outros da casa
            ruins.append((p.nome, "quintal bem na saída da porta", (x, y, z), (x - p.pos[0], y - p.pos[1], z - p.pos[2])))
        onde = {"capacho": [(x, y, z)], "ponto": [(x, y, z)], "quintal": [(x, y, z)], "banca": [(x - d[0], y, z - d[1])], "banco": [(x + a, y, z + b) for a, b in PASSO.values()]}.get(tipo)
        if onde and p.rigida and chega.isdisjoint(onde):
            dx, dz = girar(x - p.pos[0], z - p.pos[2], -p.giro % 4)
            ruins.append((p.nome, tipo, (x, y, z), (dx, y - p.pos[1], dz)))
    return ruins
