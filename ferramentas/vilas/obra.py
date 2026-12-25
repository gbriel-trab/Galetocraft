"""Junta as plantas de um estilo com o traçado e escreve os arquivos de mundo: peças (.nbt), conjuntos, construções e etiquetas.

Um conjunto é a lista do que pode entrar num encaixe. Peças da praça e lotes são rígidas (escrevem o próprio chão e o próprio ar); as
ruas sobem e descem com o morro, de degrau em degrau (estrada.py).
"""
import json
import shutil

from . import barracas, lida, montagem, tracado as T
from .jogo import NOSSOS
from .kit import CHAO, DO_LUGAR
from .montagem import CHAO_DE_RUA, de_dentro, por_dentro
from .pecas import Peca

NS = "galetocraft:"
VAZIO = "minecraft:empty"
# distância de cada tamanho: até onde uma peça pode chegar, contada do meio da praça (o jogo aceita até 116)
# o que é do mato: aqui a neve fica
MATO = {"minecraft:" + b for b in ("grass_block", "dirt", "podzol", "moss_block", "jigsaw")}
TAMANHOS = dict(sitio=dict(size=3, alcance=64), vila=dict(size=3, alcance=80), cidade=dict(size=4, alcance=104))
PARTE = NS + "parte"
ESPALHA = dict(povoados=dict(spacing=48, separation=20, salt=10387312), cidades=dict(spacing=100, separation=40, salt=77001122))
PESO = dict(sitio=3, vila=2, cidade=1)                                           # dos seis primeiros estilos; o de um povo está no arquivo de dados dele
DADOS = NOSSOS / "galetocraft_dados"


def moram(p):
    """Quantas pessoas esta planta chama."""
    return sum(n.get("gente", 0) for _, _, n in p.b.values() if n)


class Obra:
    def __init__(self, modulo):
        self.m, self.e = modulo, modulo.E
        self.pecas, self.lotes, self.conjuntos, self.solo, self.erros = {}, {}, {}, set(), []
        self.raiz = NS + "vila/%s/" % self.e.id
        self.do_lugar = self.e.chao == DO_LUGAR

    # ---- cadastro
    def peca(self, nome, p, solta=False, **praca):
        """solta: a peça sobe e desce com o morro (rua)."""
        if any(t in ("capacho", "banca", "ladrilho") for t, *_ in p.marcas):
            lida.marcar(p, de_dentro(self, p)).lembrar(self.e.id, **praca)
        try:                                                                    # tudo o que está errado sai de uma vez só
            fora = () if p.pronta else p.fechar().vaza()                         # um pedaço de peça já foi conferido inteiro
            if fora:
                self.erros.append("a água de %s escorreria para fora em %s" % (nome, fora[:4]))
            caem = p.sem_apoio()
            if caem:
                self.erros.append("%s: cai ou se solta quando alguém mexe do lado: %s" % (nome, caem[:4]))
            ruins = montagem.sem_assento(p)
            if ruins:
                self.erros.append("%s: ninguém senta direito em %s" % (nome, ruins))
        except AssertionError as e:
            self.erros.append("%s: %s" % (nome, e))
        self.pecas[nome] = p
        if solta:
            self.solo.add(nome)
        return nome

    def conjunto(self, nome, *pecas):
        """pecas: nomes, ou pares (nome, peso). Devolve o endereço do conjunto."""
        self.conjuntos[nome] = [p if isinstance(p, tuple) else (p, 1) for p in pecas]
        assert self.conjuntos[nome], "conjunto vazio: " + nome
        return self.raiz + nome

    def casas(self, nome, plantas, cores, canto=None):
        """Um conjunto de casas. canto: "d" (sobra espaço para o lado de maior x), "e" (para o de menor) ou None (tanto faz)."""
        pecas = []
        for k in plantas:
            for c in cores:
                for lado in (canto,) if canto else ("d", "e"):
                    pecas.append(self.casa(k, c % len(self.e.cores), lado))
        return self.conjunto(nome, *pecas)

    def casa(self, planta, cor, lado="d"):
        """O nome da peça diz quantos moram nela (casa/2/ipe_0d): é por ele que o jogo sabe onde a casa entra na fila dos vizinhos. Vale para
        toda peça com gente (o marco com o moleiro é casa/1/marco), menos a praça, que tem lugar guardado no começo da fila."""
        if (planta, cor, lado) not in self.lotes:
            p = self.m.CASAS[planta](self.e.cores[cor])
            assert p.tam[0] <= 17 and p.tam[2] <= 21, "a casa %s não cabe no lote: %s" % (planta, p.tam)
            self.lotes[planta, cor, lado] = self.peca("casa/%d/%s_%d%s" % (moram(p), planta, cor, lado), (T.lote if lado == "d" else T.lote_espelhado)(p, self.e))
        return self.lotes[planta, cor, lado]

    def grande(self, planta, cor):
        p = self.m.GRANDES[planta](self.e.cores[cor])
        return self.peca("casa/%d/%s_%d" % (moram(p), planta, cor), T.lote(p, self.e))

    def larga(self, planta):
        return self.m.CASAS[planta](self.e.cores[0]).tam[0]

    # ---- os três tamanhos
    def tudo(self):
        e, m = self.e, self.m
        nomes = list(m.CASAS)
        g1, g2 = nomes[0::2], nomes[1::2]                                       # vizinhas nunca saem do mesmo grupo
        estreitas = [n for n in nomes if self.larga(n) <= 13]
        a1, a2 = [n for n in g1 if n in estreitas] or estreitas, [n for n in g2 if n in estreitas] or estreitas
        rasas = [n for n in estreitas if m.CASAS[n](e.cores[0]).tam[2] <= 17] or estreitas[-1:]
        sede = max(nomes, key=self.larga)
        cores = range(len(e.cores))
        # o que serve aos três
        for o in barracas.OFICIOS:
            self.conjunto("banca/" + o, self.peca("banca/" + o, T.barraca(e, o)))
        feira = {o: self.raiz + "banca/" + o for o in barracas.OFICIOS}
        marco = T.lote(m.MARCO(e.cores[0]), e)
        self.conjunto("marco", self.peca("casa/%d/marco" % moram(marco) if moram(marco) else "marco", marco))
        self.conjunto("bosque", *(self.peca("bosque_%d" % i, T.bosque(e, i)) for i in (0, 1)))
        self.conjunto("benzedeira", *(self.peca("benzedeira_%d" % c, T.lote(m.BENZEDEIRA(e.cores[c]), e)) for c in (1, 3)))
        self.conjunto("terreiro", self.peca("terreiro", T.lote(m.TERREIRO(e.cores[0]), e)))
        self.conjunto("verde", *(self.peca("verde_" + k, T.lote(f(e.cores[0]), e)) for k, f in m.VERDES.items()))
        self.conjunto("porteira", self.peca("porteira", (e.porteira or T.porteira)(e)))
        # sítio
        self.casas("sitio/sede", [sede], cores)
        self.casas("sitio/casa_a", a1, (0, 2)), self.casas("sitio/casa_b", [n for n in a2 if n != sede] or a1, (1, 3))
        self.conjunto("sitio/trilha", self.peca("sitio/trilha", T.rua(e, 13, segue=self.raiz + "porteira", semente=3), solta=True))
        self.conjunto("sitio/praca", self.peca("sitio/praca", T.praca_do_sitio(e, self._conjuntos("sitio", ("sede", "casa_a", "casa_b", "trilha"), feira)), tamanho="sitio"))
        # vila
        self.casas("vila/norte_a", a1, (0, 2)), self.casas("vila/norte_b", g2, (1, 3), "e")
        self.casas("vila/sul_a", a2, (0, 1, 2)), self.casas("vila/sul_b", g1, (3, 1), "d")
        self.casas("vila/fora", nomes, cores)
        self.conjunto("vila/sorteada_a", "banca/raizes", "banca/armarinho", "banca/olaria"), self.conjunto("vila/sorteada_b", "banca/barbearia", "banca/cordel", "banca/garimpo")
        self.conjunto("vila/quintais", *(self.peca("vila/quintais_" + k, T.quintais(e, m.TERREIRO(e.cores[0]), f(e.cores[0]), 39)) for k, f in m.VERDES.items()))
        self.conjunto("vila/rua_norte", self.peca("vila/rua_norte", T.rua(e, 21, oeste=self.raiz + "vila/fora", segue=self.raiz + "porteira", semente=1), solta=True))
        self.conjunto("vila/rua_sul", self.peca("vila/rua_sul", T.rua(e, 21, leste=self.raiz + "benzedeira", segue=self.raiz + "porteira", semente=2), solta=True))
        k = self._conjuntos("vila", ("norte_a", "norte_b", "sul_a", "sul_b", "sorteada_a", "sorteada_b", "quintais", "rua_norte", "rua_sul"), feira)
        self.conjunto("vila/praca", self.peca("vila/praca", T.praca_da_vila(e, k), tamanho="vila"))
        # cidade
        largas = list(m.GRANDES)
        self.conjunto("cidade/armazem", *(self.grande(largas[0], c) for c in cores))
        for lado, cs in (("a", (0, 2)), ("b", (1, 3))):
            self.conjunto("cidade/geminadas_" + lado, *(self.grande(largas[1], c) for c in cs))
        self.casas("cidade/sul", [sede], cores)
        self.casas("cidade/leste_a", a1, (1, 3)), self.casas("cidade/leste_b", a2, (0, 2))
        self.casas("cidade/fora_a", g1, (0, 1)), self.casas("cidade/fora_b", g2, (2, 3))
        fundas = [n for n in estreitas if m.CASAS[n](e.cores[0]).tam[2] <= 20]
        self.casas("cidade/dentro_o", [n for n in fundas if n not in rasas] or fundas, (2, 3)), self.casas("cidade/dentro_e", rasas, cores)
        self.conjunto("cidade/pracinha", self.peca("cidade/pracinha", T.lote(m.PRACINHA(e.cores[0]), e)))
        self.conjunto("cidade/quintais", *(self.peca("cidade/quintais_" + k, T.quintais(e, m.TERREIRO(e.cores[0]), f(e.cores[0]), 49, saida=self.raiz + "cidade/pracinha")) for k, f in m.VERDES.items()))
        self.conjunto("cidade/porteira", self.peca("cidade/porteira", (e.porteira or T.porteira)(e, True)))
        self.conjunto("cidade/mirante", self.peca("cidade/mirante", (e.mirante or T.mirante)(e, True)))
        self.conjunto("cidade/poco", self.peca("cidade/poco", (e.poco or T.fim_do_poco)(e, True)))
        r = lambda n: self.raiz + "cidade/" + n
        # (braço, lado de fora, fora do segundo trecho, dentro do segundo trecho, fim)
        for braco, fora, dentro, fim in (("no", "oeste", r("dentro_o"), r("porteira")), ("ne", "leste", r("dentro_e"), r("mirante")),
                                         ("so", "leste", r("dentro_o"), r("poco")), ("se", "oeste", self.raiz + "benzedeira", r("porteira"))):
            outro = "leste" if fora == "oeste" else "oeste"
            s = "no ne so se".split().index(braco)
            self.conjunto("cidade/rua_%s_2" % braco, self.peca("cidade/rua_%s_2" % braco, T.rua(e, 21, **{fora: r("fora_b"), outro: dentro}, segue=fim, semente=20 + s, calcada=True), solta=True))
            self.conjunto("cidade/rua_" + braco, self.peca("cidade/rua_" + braco, T.rua(e, 21, **{fora: r("fora_a")}, segue=r("rua_%s_2" % braco), semente=10 + s, calcada=True), solta=True))
        k = self._conjuntos("cidade", ("armazem", "geminadas_a", "geminadas_b", "sul", "leste_a", "leste_b", "quintais", "rua_no", "rua_ne", "rua_so", "rua_se"), feira)
        self.conjunto("cidade/praca", self.peca("cidade/praca", T.praca_da_cidade(e, k), tamanho="cidade"))
        return self.aliviar()

    def aliviar(self):
        """O jogo passa por todo bloco de cada peça, uma vez por pedaço de mundo que ela toca: sai o ar que sobra, e a peça larga se reparte."""
        for nome, p in list(self.pecas.items()):
            if nome in self.solo or nome.startswith("banca/"):
                continue
            p.podar(0 if nome.endswith("/praca") else T.CHAO)
            if max(p.tam[0], p.tam[2]) > 24:
                for i, (aqui, q, la) in enumerate(p.repartir(20, por_dentro(self, nome))):
                    parte = "%s/parte_%d" % (nome, i)
                    p.encaixe(*aqui, "up", VAZIO, PARTE, self.conjunto(parte, self.peca(parte, q)), topo="north")
                    q.encaixe(*la, "down", PARTE, VAZIO, VAZIO, topo="north")
        return self

    def _conjuntos(self, tamanho, proprios, feira):
        comuns = {k: self.raiz + k for k in ("marco", "bosque", "terreiro", "verde", "benzedeira")}
        return {**comuns, **feira, **{k: self.raiz + tamanho + "/" + k for k in proprios}}

    def plantas(self):
        """As casas soltas que um galeto levanta na base de alguém: {nome: peça}. Só o que se vê: sem alicerce, sem ar e sem nada que chame gente.

        A camada 0 é a do chão, a que troca a grama: ali só há bloco onde a casa pisa.
        """
        r = {}
        for nome, f in getattr(self.m, "PLANTAS", {}).items():
            p = f(self.e.cores[0]).fechar()
            b = {k: v for k, v in p.b.items() if k[1] >= CHAO and v[0] != "minecraft:air"}
            chama = [k for k, v in b.items() if v[0].split(":")[1] in ("capacho", "ladrilho", "banca", "poleiro", "waxed_copper_bulb") or "LootTable" in (v[2] or {})]
            assert not chama, "a planta %s chama gente ou guarda coisa em %s" % (nome, chama[:4])
            assert 150 <= len(b) <= 400, "a planta %s tem %d blocos (o combinado é de 150 a 400)" % (nome, len(b))
            de = [min(k[i] for k in b) for i in (0, 2)]
            r[nome] = q = Peca(max(k[0] for k in b) - de[0] + 1, max(k[1] for k in b) - CHAO + 1, max(k[2] for k in b) - de[1] + 1)
            q.b, q.pronta = {(x - de[0], y - CHAO, z - de[1]): v for (x, y, z), v in b.items()}, True
            assert not q.sem_apoio(), "a planta %s tem coisa que cai: %s" % (nome, q.sem_apoio()[:4])
        return r

    # ---- arquivos
    def calcada(self):
        """O que se pisa nas ruas e na praça, fora o mato: disto o povo varre a neve (vila/Varrida.java)."""
        r = {p.estrada["ponte"][0] for p in (self.pecas[n] for n in self.solo)}
        for nome, p in self.pecas.items():
            if nome in self.solo or "/praca" in nome:                            # nestas o chão é a primeira camada
                r |= {b[0] for (x, y, z), b in p.b.items() if y == 0 and montagem._pisa(b) and montagem._livre(p.b.get((x, 1, z)))}
        return r - MATO - ({"minecraft:" + DO_LUGAR} if self.do_lugar else set())

    def elemento(self, nome):
        if nome in self.solo:
            p = self.pecas[nome]
            capim = dict(input_predicate=dict(block="minecraft:dirt_path", predicate_type="minecraft:random_block_match", probability=.06),
                location_predicate=dict(predicate_type="minecraft:always_true"), output_state=dict(Name="minecraft:grass_block", Properties=dict(snowy="false")))
            estrada = dict(processor_type=NS + "calcamento", comprido=p.tam[2], **{k: dict(Name=n, **(dict(Properties=v) if v else {})) for k, (n, v) in p.estrada.items()})
            return dict(element_type="minecraft:legacy_single_pool_element", location=self.raiz + nome, processors=dict(processors=[dict(processor_type="minecraft:rule", rules=[capim]), estrada]),
                projection="terrain_matching")
        chao = [dict(processor_type=NS + "chao_do_lugar", no_lugar_de=dict(Name="minecraft:" + DO_LUGAR))] if self.do_lugar else []
        return dict(element_type="minecraft:single_pool_element", location=self.raiz + nome, processors=dict(processors=chao), projection="rigid")

    def arquivos(self):
        """{caminho dentro de data/: dicionário ou bytes}"""
        r = {}
        for nome, p in self.pecas.items():
            r["galetocraft/structure/vila/%s/%s.nbt" % (self.e.id, nome)] = p.bytes()
        for nome, p in self.plantas().items():
            r["galetocraft/structure/planta/%s/%s.nbt" % (self.e.id, nome)] = p.bytes()
        for nome, l in self.conjuntos.items():
            r["galetocraft/worldgen/template_pool/vila/%s/%s.json" % (self.e.id, nome)] = dict(fallback=VAZIO, elements=[dict(element=self.elemento(n), weight=w) for n, w in l])
        for t, v in TAMANHOS.items():
            r["galetocraft/worldgen/structure/%s_%s.json" % (t, self.e.id)] = dict(
                type="minecraft:jigsaw", biomes="#galetocraft:has_structure/vila_" + self.e.id, step="surface_structures", spawn_overrides={},
                terrain_adaptation="beard_box",                                  # o morro é cortado até a altura dos telhados: com beard_thin ele passava por cima das casas
                start_pool=self.raiz + t + "/praca", size=v["size"], start_height=dict(absolute=0),
                project_start_to_heightmap="WORLD_SURFACE_WG", max_distance_from_center=v["alcance"], use_expansion_hack=False)
        r["galetocraft/tags/worldgen/biome/has_structure/vila_%s.json" % self.e.id] = dict(values=list(self.m.BIOMAS))
        return r


def peso(estilo):
    """De quantas em quantas vezes sai uma vila deste estilo, entre os que moram no mesmo bioma."""
    f = DADOS / "povos" / (estilo + ".json")
    return json.loads(f.read_text(encoding="utf-8"))["peso"] if f.is_file() else PESO


def gerais(estilos, calcada, tambem_rua=()):
    """O que não é de um estilo só. calcada: os blocos calçados de todos eles; tambem_rua: os de rua e degrau que algum deles pôs a mais."""
    def espalha(quem, **mais):
        return dict(type="minecraft:random_spread", **ESPALHA[quem], **mais)

    construcoes = [NS + t + "_" + e for e in estilos for t in TAMANHOS]
    return {
        # as nossas vilas tomam o lugar das do jogo; as antigas continuam nos arquivos
        "minecraft/worldgen/structure_set/villages.json": dict(placement=espalha("povoados", exclusion_zone=dict(chunk_count=10, other_set=NS + "cidades")),
            structures=[dict(structure=NS + t + "_" + e, weight=peso(e)[t]) for e in estilos for t in ("sitio", "vila")]),
        "galetocraft/worldgen/structure_set/cidades.json": dict(placement=espalha("cidades"), structures=[dict(structure=NS + "cidade_" + e, weight=peso(e)["cidade"]) for e in estilos]),
        "galetocraft/tags/worldgen/structure/vilas.json": dict(values=construcoes),
        "minecraft/tags/worldgen/structure/village.json": dict(values=["#galetocraft:vilas"]),
        "galetocraft/tags/block/chao_de_rua.json": dict(values=[*CHAO_DE_RUA, *sorted(set(tambem_rua) - set(CHAO_DE_RUA))]),
        "galetocraft/tags/block/calcada.json": dict(values=sorted(calcada)),
        "galetocraft/loot_table/chests/vila/casa.json": BAU,
    }


def _item(nome, peso, de=1, ate=1):
    return {"type": "minecraft:item", "name": "minecraft:" + nome, "weight": peso, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": de, "max": ate}}]}


# coisas de casa: nada que valha uma viagem
BAU = {"type": "minecraft:chest", "random_sequence": "galetocraft:chests/vila/casa", "pools": [{"rolls": {"type": "minecraft:uniform", "min": 3, "max": 6}, "bonus_rolls": 0, "entries": [
    _item("bread", 10, 1, 3), _item("apple", 8, 1, 3), _item("wheat", 8, 1, 4), _item("wheat_seeds", 8, 2, 5), _item("carrot", 6, 1, 3), _item("potato", 6, 1, 3), _item("beetroot_seeds", 5, 1, 3),
    _item("pumpkin_seeds", 4, 1, 2), _item("melon_seeds", 4, 1, 2), _item("sugar_cane", 4, 1, 3), _item("cookie", 4, 1, 3), _item("string", 5, 1, 3), _item("paper", 4, 1, 2), _item("stick", 4, 1, 4),
    _item("candle", 3, 1, 2), _item("clay_ball", 3, 1, 4), _item("flower_pot", 2), _item("white_wool", 2, 1, 2), _item("feather", 3, 1, 3), _item("iron_nugget", 2, 1, 4)]}]}


def escrever(arquivos, feitos, estilos, raiz=NOSSOS / "data"):
    """Troca os arquivos das vilas feitas agora; peça que saiu do desenho some da pasta, e a do estilo que não existe mais também.

    O resto da pasta é de outros (construção que não é vila, planta solta de quem faz obra): ninguém mexe.
    """
    nossa = raiz / "galetocraft"
    for e in {*feitos, *(p.name for p in (nossa / "structure/vila").glob("*") if p.name not in estilos)}:
        for pasta in ("structure/vila/", "structure/planta/", "worldgen/template_pool/vila/"):
            shutil.rmtree(nossa / (pasta + e), ignore_errors=True)
        for f in [*(nossa / "worldgen/structure" / ("%s_%s.json" % (t, e)) for t in TAMANHOS), nossa / "tags/worldgen/biome/has_structure" / ("vila_%s.json" % e)]:
            f.unlink(missing_ok=True)
    for cam, d in arquivos.items():
        f = raiz / cam
        f.parent.mkdir(parents=True, exist_ok=True)
        f.write_bytes(d if isinstance(d, bytes) else (json.dumps(d, ensure_ascii=False, indent="\t") + "\n").encode())
