"""Confere os arquivos de mundo (JSON e .nbt) com as regras da 1.21.11, sem abrir o Minecraft.

Um JSON errado aqui impede QUALQUER mundo de abrir, e um nome de bloco ou de encaixe errado some calado: por isso gerar_vilas.py roda isto
no fim, e ConferirVilasTest repete a parte dos JSON com o leitor do próprio jogo.

Uso: python3 ferramentas/conferir_vilas.py [pasta data]
"""
import json
import re
import sys
from collections import Counter, defaultdict
from functools import cache
from pathlib import Path

from vilas import jogo, nbt
from vilas.pecas import DADOS, GIRO, OPOSTO

ALTURAS = {"WORLD_SURFACE_WG", "WORLD_SURFACE", "OCEAN_FLOOR_WG", "OCEAN_FLOOR", "MOTION_BLOCKING", "MOTION_BLOCKING_NO_LEAVES"}
ETAPAS = {"raw_generation", "lakes", "local_modifications", "underground_structures", "surface_structures", "strongholds", "underground_ores", "underground_decoration", "fluid_springs",
          "vegetal_decoration", "top_layer_modification"}
SOLTO = (("down", "south"), {"name": "minecraft:bottom", "target": "minecraft:empty", "joint": "rollable"}, None)       # o encaixe de uma planta solta (feature)
VAZIO = "minecraft:empty"
ident = jogo.ident


def inteiro(v, a, b):
    return isinstance(v, int) and not isinstance(v, bool) and a <= v <= b


class Conferidor:
    def __init__(self, data):
        self.data = Path(data)
        self.nossos = self.data.parent                                          # jogo.ler procura em <nossos>/data
        self.erros, self.contas = [], Counter()
        self.lidos, self.plantas = {}, {}

    def erro(self, onde, texto):
        self.erros.append("%s: %s" % (onde, texto))

    # ---- onde estão as coisas (as nossas vencem as do jogo, como no jogo)
    def bytes(self, tipo, i, fim=".json"):
        return jogo.ler("data", tipo, i, fim, self.nossos)

    def existe(self, tipo, i, fim=".json"):
        return isinstance(i, str) and self.bytes(tipo, i, fim) is not None

    def json(self, tipo, i):
        k = tipo, ident(i)
        if k not in self.lidos:
            dados = self.bytes(*k)
            try:
                self.lidos[k] = None if dados is None else json.loads(dados)
            except ValueError as e:
                self.lidos[k] = None
                self.erro("%s %s" % k, "JSON quebrado (nenhum mundo abriria): %s" % e)
        return self.lidos[k]

    def todos(self, tipo, fim=".json"):
        for ns in sorted(p.name for p in self.data.iterdir() if p.is_dir()):
            pasta = self.data / ns / tipo
            for f in sorted(pasta.rglob("*" + fim)) if pasta.is_dir() else ():
                yield ns + ":" + f.relative_to(pasta).as_posix()[:-len(fim)]

    # ---- JSON
    def estrutura(self, nome, d):
        for k in ("type", "biomes", "step", "spawn_overrides"):
            if k not in d:
                self.erro(nome, 'falta "%s"' % k)
        if d.get("step") not in ETAPAS:
            self.erro(nome, "step desconhecido")
        terreno = d.get("terrain_adaptation", "none")
        if terreno not in ("none", "bury", "beard_thin", "beard_box", "encapsulate"):
            self.erro(nome, "terrain_adaptation desconhecido")
        b = d.get("biomes")
        if isinstance(b, str) and b.startswith("#") and not self.existe("tags/worldgen/biome", b[1:]):
            self.erro(nome, "etiqueta de bioma que não existe: " + b)
        if ident(d.get("type", "")) != "minecraft:jigsaw":
            return
        for k in ("start_pool", "size", "start_height", "use_expansion_hack", "max_distance_from_center"):
            if k not in d:
                self.erro(nome, 'falta "%s"' % k)
        if not inteiro(d.get("size"), 0, 20):
            self.erro(nome, "size fora de 0 a 20")
        m = d.get("max_distance_from_center")
        m = m if not isinstance(m, dict) else m.get("horizontal")
        if not inteiro(m, 1, 116 if terreno != "none" else 128):
            self.erro(nome, "max_distance_from_center vai de 1 a 116 quando o terreno se ajeita, e até 128 quando não (veio %s)" % m)
        if d.get("project_start_to_heightmap", "WORLD_SURFACE_WG") not in ALTURAS:
            self.erro(nome, "project_start_to_heightmap desconhecido")
        if not isinstance(d.get("use_expansion_hack"), bool):
            self.erro(nome, "use_expansion_hack tem de ser true ou false")
        if not self.existe("worldgen/template_pool", d.get("start_pool")):
            self.erro(nome, "start_pool que não existe")

    def espalha(self, nome, d):
        p = d.get("placement", {})
        for s in d.get("structures", []):
            if not self.existe("worldgen/structure", s["structure"]):
                self.erro(nome, "construção que não existe: " + s["structure"])
            if not inteiro(s.get("weight"), 1, 2 ** 31 - 1):
                self.erro(nome, "peso tem de ser 1 ou mais")
        if not inteiro(p.get("salt"), 0, 2 ** 31 - 1):
            self.erro(nome, "salt tem de ser inteiro de 0 para cima")
        if p.get("type") != "minecraft:random_spread":
            return
        if not inteiro(p.get("spacing"), 0, 4096) or not inteiro(p.get("separation"), 0, 4096):
            self.erro(nome, "spacing e separation vão de 0 a 4096")
        elif p["spacing"] <= p["separation"]:
            self.erro(nome, "spacing tem de ser maior que separation")
        z = p.get("exclusion_zone")
        if z and (not self.existe("worldgen/structure_set", z.get("other_set")) or not inteiro(z.get("chunk_count"), 1, 16)):
            self.erro(nome, "exclusion_zone errada: other_set que exista e chunk_count de 1 a 16 (veio %s)" % z)
        # de conjunto em conjunto sem voltar: em círculo, o jogo pergunta de um para o outro até cair
        visto, a = {nome}, nome
        while a:
            z = ((self.json("worldgen/structure_set", a) or {}).get("placement") or {}).get("exclusion_zone") or {}
            a = ident(z["other_set"]) if isinstance(z.get("other_set"), str) else None
            if a in visto:
                self.erro(nome, "a zona de exclusão dá a volta e chega nela mesma")
                break
            visto.add(a)

    def fabrica(self, nome, d):
        l = d.get("processors") if isinstance(d, dict) else d
        if not isinstance(l, list):
            return self.erro(nome, 'falta a lista "processors"')
        for p in l:
            if "processor_type" not in p:
                self.erro(nome, 'processador sem "processor_type"')
            if p.get("processor_type") == "galetocraft:calcamento":
                if not inteiro(p.get("comprido"), 1, 48):
                    self.erro(nome, "a estrada diz o comprido da rua")
                for k in ("degrau", "aterro", "arrimo", "ponte", "estaca"):
                    b = p.get(k, {}).get("Name", "")
                    if ident(b) not in jogo.blocos() or k == "degrau" and not b.endswith("_stairs"):
                        self.erro(nome, "bloco que não serve de %s: %s" % (k, b))
            if p.get("processor_type") == "galetocraft:chao_do_lugar" and ident(p.get("no_lugar_de", {}).get("Name", "")) not in jogo.blocos():
                self.erro(nome, "o chão do lugar diz no lugar de que bloco ele entra")
            for r in p.get("rules", []) if ident(p.get("processor_type", "")) == "minecraft:rule" else []:
                for k in ("input_predicate", "location_predicate", "output_state"):
                    if k not in r:
                        self.erro(nome, 'regra sem "%s"' % k)
                for b in (r.get("output_state", {}).get("Name"), r.get("input_predicate", {}).get("block"), r.get("location_predicate", {}).get("block")):
                    if b is not None and ident(b) not in jogo.blocos():
                        self.erro(nome, "bloco que não existe: " + b)
                if not 0 <= r.get("input_predicate", {}).get("probability", 0) <= 1:
                    self.erro(nome, "probability vai de 0 a 1")

    def conjunto(self, nome, d):
        if "fallback" not in d:
            self.erro(nome, 'falta "fallback" (use minecraft:empty)')
        elif not self.existe("worldgen/template_pool", d["fallback"]):
            self.erro(nome, "fallback que não existe: %s" % d["fallback"])
        if not d.get("elements"):
            self.erro(nome, "conjunto vazio")
        for w in d.get("elements", []):
            if not inteiro(w.get("weight"), 1, 150):
                self.erro(nome, "peso fora de 1 a 150")
            e = w["element"]
            if ident(e["element_type"]) not in ("minecraft:single_pool_element", "minecraft:legacy_single_pool_element"):
                self.erro(nome, "element_type que não usamos: " + e["element_type"])
                continue
            for k in ("location", "processors", "projection"):
                if k not in e:
                    self.erro(nome, 'elemento sem "%s"' % k)
            rua = [p for p in (e.get("processors") or {}).get("processors", ()) if p.get("processor_type") == "galetocraft:calcamento"] if isinstance(e.get("processors"), dict) else []
            if (e.get("projection") == "terrain_matching") != bool(rua):
                self.erro(nome, "peça que sobe o morro tem o processador da estrada, e só ela")
            elif rua and self.existe("structure", e.get("location"), ".nbt"):
                larg, alto, comp = self.planta(e["location"])[0]["size"]
                if (larg, comp) != (9, rua[0].get("comprido")) or not 5 <= alto <= 9:      # a de lanternas ou de arcos de um lado ao outro é mais alta (alto_da_rua)
                    self.erro(nome, "a estrada não é do tamanho da rua " + e["location"])
            if e.get("projection") not in ("rigid", "terrain_matching"):
                self.erro(nome, "projection desconhecida")
            if not self.existe("structure", e.get("location"), ".nbt"):
                self.erro(nome, "peça .nbt que não existe: %s" % e.get("location"))
            if isinstance(e.get("processors"), str):
                if not self.existe("worldgen/processor_list", e["processors"]):
                    self.erro(nome, "processor_list que não existe: " + e["processors"])
            else:
                self.fabrica(nome, e.get("processors"))

    def etiqueta(self, tipo, nome, d):
        for v in d["values"]:
            v = v if isinstance(v, str) else v["id"]
            if not self.existe(("tags/worldgen/" if v.startswith("#") else "worldgen/") + tipo, v.lstrip("#")):
                self.erro(nome, "valor de etiqueta que não existe: " + v)

    # ---- .nbt
    def planta(self, i):
        i = ident(i)
        if i not in self.plantas:
            dados = self.bytes("structure", i, ".nbt")
            d = dados and nbt.ler(dados)
            js = []
            for b in d["blocks"] if d else ():
                p = d["palette"][b["state"]] if 0 <= b["state"] < len(d["palette"]) else {"Name": ""}
                if p["Name"] == "minecraft:jigsaw":
                    js.append((tuple(p["Properties"]["orientation"].split("_")), b.get("nbt"), tuple(b["pos"])))
            self.plantas[i] = d, js
        return self.plantas[i]

    def peca(self, nome):
        d, js = self.planta(nome)
        if d.get("DataVersion") != DADOS:
            self.erro(nome, "DataVersion %s, e o jogo é %d" % (d.get("DataVersion"), DADOS))
        for p in d["palette"]:
            if p["Name"] not in jogo.blocos():
                self.erro(nome, "bloco que não existe (viraria ar calado): " + p["Name"])
                continue
            certos = valores(p["Name"])
            for k, v in p.get("Properties", {}).items():
                if k in certos and v not in certos[k]:
                    self.erro(nome, "valor que não existe: %s %s=%s (vale %s)" % (p["Name"], k, v, "/".join(sorted(certos[k]))))
        ja = set()
        for b in d["blocks"]:
            q = tuple(b["pos"])
            if any(not 0 <= q[i] < d["size"][i] for i in range(3)):
                self.erro(nome, "bloco fora do tamanho: %s" % (q,))
            if q in ja:
                self.erro(nome, "dois blocos no mesmo lugar: %s" % (q,))
            ja.add(q)
            if not 0 <= b["state"] < len(d["palette"]):
                self.erro(nome, "state fora da paleta")
            tabela = b.get("nbt", {}).get("LootTable")
            if tabela and not self.existe("loot_table", tabela):
                self.erro(nome, "tabela de baú que não existe: " + tabela)
        if d.get("entities"):
            self.erro(nome, "tem entidade gravada: gente e galeto quem chama é o bloco")
        moram, diz = sum(b.get("nbt", {}).get("gente", 0) for b in d["blocks"]), re.search(r"/casa/(\d+)/", nome)
        if diz and int(diz[1]) != moram:
            self.erro(nome, "o nome da peça diz que moram %s, e ela chama %d: a fila dos vizinhos sai errada" % (diz[1], moram))
        if not diz and moram > (8 if "/praca" in nome else 0):
            self.erro(nome, "ela chama %d, e o nome não diz casa/%d: sairiam com o nome e o corpo de quem é da praça" % (moram, moram))
        for (frente, topo), n, q in js:
            if n is None:
                self.erro(nome, "encaixe sem memória em %s: derruba a geração" % (q,))
                continue
            for k in ("name", "target", "pool", "final_state"):
                if k not in n:
                    self.erro(nome, 'encaixe sem "%s" em %s' % (k, q))
            fica = n.get("final_state", "")
            if ident(fica.split("[")[0]) not in jogo.blocos():
                self.erro(nome, "final_state desconhecido: " + fica)
            if ident(n.get("pool", VAZIO)) == VAZIO:
                continue
            alvo = self.json("worldgen/template_pool", n["pool"])
            if alvo is None:
                self.erro(nome, "encaixe pede conjunto que não existe: " + n["pool"])
                continue
            for w in alvo["elements"]:
                loc = w["element"].get("location")
                if loc and self.existe("structure", loc, ".nbt") and not any(casa_com(((frente, topo), n, q), a) for a in self.planta(loc)[1]):
                    self.erro(nome, "o encaixe em %s nunca casa com %s (alvo %s)" % (q, loc, n["target"]))

    def orfas(self):
        """Peça que nenhum encaixe puxa: existe no conjunto e nunca aparece no mundo."""
        pedidos = {ident((self.json("worldgen/structure", s) or {}).get("start_pool", VAZIO)) for s in self.todos("worldgen/structure")}
        for i in self.todos("structure", ".nbt"):
            pedidos |= {ident(n["pool"]) for _, n, _ in self.planta(i)[1] if n and "pool" in n}
        usadas = set()
        for c in self.todos("worldgen/template_pool"):
            if c not in pedidos:
                self.erro(c, "conjunto que ninguém pede")
            usadas |= {ident(w["element"].get("location", "")) for w in (self.json("worldgen/template_pool", c) or {"elements": []})["elements"]}
        for i in self.todos("structure", ".nbt"):
            if i not in usadas and i.startswith("galetocraft:vila/"):            # planta solta e lugar de outro tipo não são de vila
                self.erro(i, "peça que não está em conjunto nenhum")

    def tudo(self):
        for tipo, fn in (("worldgen/structure", self.estrutura), ("worldgen/structure_set", self.espalha), ("worldgen/processor_list", self.fabrica), ("worldgen/template_pool", self.conjunto),
                         ("tags/worldgen/biome", lambda n, d: self.etiqueta("biome", n, d)), ("tags/worldgen/structure", lambda n, d: self.etiqueta("structure", n, d))):
            for nome in self.todos(tipo):
                d = self.json(tipo, nome)
                self.contas[tipo] += 1
                if d is not None:
                    fn(nome, d)
        for nome in self.todos("structure", ".nbt"):
            self.contas["peças"] += 1
            self.peca(nome)
        self.orfas()
        return self.erros


@cache
def valores(bloco):
    """propriedade -> valores que existem, tirados da aparência do bloco (cerca e muro, que são montados por partes, ficam de fora)."""
    r = defaultdict(set)
    for chave in (jogo.aparencia("blockstates", bloco) or {}).get("variants", {}):
        for par in filter(None, chave.split(",")):
            k, v = par.split("=")
            r[k].add(v)
    return r


def casa_com(a, b):
    (fa, ta), na, _ = a
    (fb, tb), nb, _ = b
    if na is None or nb is None or na.get("target") != nb.get("name"):
        return False
    if fa in GIRO:
        return fb in GIRO and (na.get("joint", "aligned") == "rollable" or ta == tb)
    return fb == OPOSTO[fa]                                                     # em pé: gira até o topo bater


def main(data=None):
    c = Conferidor(data or jogo.NOSSOS / "data")
    erros = c.tudo()
    print("conferidos:", ", ".join("%d %s" % (n, t) for t, n in c.contas.items()))
    for e in erros[:40]:
        print("  ERRO", e)
    print("%d erro(s)" % len(erros))
    return 1 if erros else 0


if __name__ == "__main__":
    sys.exit(main(*sys.argv[1:2]))
