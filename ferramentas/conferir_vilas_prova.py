"""Prova do conferidor: estraga os arquivos das vilas de vários jeitos, um de cada vez, e vê se conferir_vilas.py recusa cada um.

Uso: python3 ferramentas/conferir_vilas_prova.py          (trabalha em cópias, várias ao mesmo tempo; ConferirVilasTest também roda isto)
"""
import json
import os
import shutil
import sys
import tempfile
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import conferir_vilas
from vilas import jogo, nbt

W, P = "galetocraft/worldgen/", "galetocraft/structure/vila/fazenda/"
VILAS = "minecraft/worldgen/structure_set/villages.json"


def js(arquivo, fn):
    """Mexe num JSON."""
    def estraga(p):
        d = json.loads(p.read_text(encoding="utf-8"))
        fn(d)
        p.write_text(json.dumps(d), encoding="utf-8")
    return arquivo, estraga


def peca(arquivo, fn):
    """Mexe numa peça."""
    def estraga(p):
        d = nbt.ler(p.read_bytes())
        fn(d)
        p.write_bytes(nbt.escrever(d))
    return arquivo, estraga


def encaixes(d):
    return [b for b in d["blocks"] if d["palette"][b["state"]]["Name"] == "minecraft:jigsaw"]


def pondo(**k):
    """Muda o primeiro encaixe que puxa outra peça."""
    return lambda d: next(b for b in encaixes(d) if b["nbt"].get("pool", "minecraft:empty") != "minecraft:empty")["nbt"].update(k)


def casos(raiz):
    casa = next(p for p in sorted((raiz / P / "casa").rglob("*.nbt")) if any("LootTable" in b.get("nbt", {}) for b in nbt.ler(p.read_bytes())["blocks"])).relative_to(raiz).as_posix()
    praca, rua = P + "vila/praca.nbt", W + "template_pool/vila/fazenda/vila/rua_norte.json"
    processador = lambda d, i: d["elements"][0]["element"]["processors"]["processors"][i]
    conjunto = next(p for p in sorted((raiz / W / "template_pool").rglob("*.json")) if len(json.loads(p.read_text())["elements"]) > 1).relative_to(raiz).as_posix()
    return {
        "distância grande demais para terreno ajeitado": js(W + "structure/cidade_fazenda.json", lambda d: d.update(max_distance_from_center=117)),
        "size 21": js(W + "structure/vila_fazenda.json", lambda d: d.update(size=21)),
        "size escrito como texto": js(W + "structure/vila_fazenda.json", lambda d: d.update(size="3")),
        "sem start_height": js(W + "structure/vila_fazenda.json", lambda d: d.pop("start_height")),
        "start_pool que não existe": js(W + "structure/vila_fazenda.json", lambda d: d.update(start_pool="galetocraft:nada")),
        "etiqueta de bioma que não existe": js(W + "structure/vila_fazenda.json", lambda d: d.update(biomes="#galetocraft:nada")),
        "separation maior que spacing": js(VILAS, lambda d: d["placement"].update(separation=48)),
        "peso zero": js(conjunto, lambda d: d["elements"][0].update(weight=0)),
        "conjunto sem fallback": js(conjunto, lambda d: d.pop("fallback")),
        "conjunto vazio": js(conjunto, lambda d: d.update(elements=[])),
        "peça que não existe": js(conjunto, lambda d: d["elements"][0]["element"].update(location="galetocraft:x")),
        "processador que não existe": js(conjunto, lambda d: d["elements"][0]["element"].update(processors="galetocraft:x")),
        "projeção errada": js(conjunto, lambda d: d["elements"][0]["element"].update(projection="plana")),
        "regra com bloco que não existe": js(rua, lambda d: processador(d, 0)["rules"][0]["output_state"].update(Name="minecraft:barro")),
        "rua sem a estrada": js(rua, lambda d: d["elements"][0]["element"]["processors"]["processors"].pop()),
        "rua de outro comprimento": js(rua, lambda d: processador(d, 1).update(comprido=13)),
        "degrau que não é escada": js(rua, lambda d: processador(d, 1)["degrau"].update(Name="minecraft:cobblestone")),
        "ponte de um bloco que não existe": js(rua, lambda d: processador(d, 1)["ponte"].update(Name="minecraft:tabua")),
        "chão do lugar sem dizer no lugar de quê": js(W + "template_pool/vila/sertao/marco.json", lambda d: processador(d, 0).pop("no_lugar_de")),
        "exclusão de um conjunto que não existe": js(VILAS, lambda d: d["placement"]["exclusion_zone"].update(other_set="galetocraft:cidadez")),
        "exclusão dos dois lados": js(W + "structure_set/cidades.json", lambda d: d["placement"].update(exclusion_zone=dict(other_set="minecraft:villages", chunk_count=10))),
        "etiqueta de vila que não existe": js("galetocraft/tags/worldgen/structure/vilas.json", lambda d: d["values"].append("galetocraft:vila_lua")),
        "vírgula sobrando": (conjunto, lambda p: p.write_text(p.read_text() + ",")),
        "bloco digitado errado": peca(casa, lambda d: d["palette"][1].update(Name="minecraft:mud_brick")),
        "propriedade com valor errado": peca(casa, lambda d: [p["Properties"].update(facing="leste") for p in d["palette"] if p["Name"].endswith("_door")]),
        "gente gravada na peça": peca(casa, lambda d: d["entities"].append(dict(pos=[nbt.Duplo(1.5)] * 3, blockPos=[1, 1, 1], nbt=dict(id="minecraft:villager")))),
        "casa com mais gente do que o nome diz": peca(casa, lambda d: [b["nbt"].update(gente=9) for b in d["blocks"] if b.get("nbt", {}).get("gente")]),
        "gente fora da fila dos vizinhos": peca(P + "marco.nbt", lambda d: [b["nbt"].update(gente=1) for b in d["blocks"] if "gente" in b.get("nbt", {})]),
        "tabela de baú errada": peca(casa, lambda d: [b["nbt"].update(LootTable="galetocraft:x") for b in d["blocks"] if "LootTable" in b.get("nbt", {})]),
        "dois blocos no mesmo lugar": peca(casa, lambda d: d["blocks"].append(dict(d["blocks"][0]))),
        "bloco fora da peça": peca(casa, lambda d: d["blocks"][0].update(pos=[0, 0, 99])),
        "peça de outra versão do jogo": peca(casa, lambda d: d.update(DataVersion=3000)),
        "alvo de encaixe errado": peca(praca, pondo(target="galetocraft:ruaa")),
        "conjunto de encaixe errado": peca(praca, pondo(pool="galetocraft:ruaa")),
        "encaixe sem memória": peca(praca, lambda d: encaixes(d)[0].pop("nbt")),
        "encaixe que deixa um bloco que não existe": peca(praca, pondo(final_state="minecraft:chao")),
        "peça que ninguém usa": (P + "sobrou.nbt", lambda p: shutil.copy(p.parent / "marco.nbt", p)),
    }


def estragar(parte, partes):
    """Uma parte dos estragos, numa cópia só dela: os erros achados em cada um."""
    achados = {}
    with tempfile.TemporaryDirectory() as pasta:
        raiz = Path(pasta) / "data"
        shutil.copytree(jogo.NOSSOS / "data", raiz)
        base = conferir_vilas.Conferidor(raiz)
        if base.tudo():
            return "os arquivos já estavam errados antes de estragar: %s" % base.erros[:3]
        for nome, (arquivo, estraga) in list(casos(raiz).items())[parte::partes]:
            p = raiz / arquivo
            antes = p.read_bytes() if p.exists() else None
            estraga(p)
            c = conferir_vilas.Conferidor(raiz)
            i = "galetocraft:" + arquivo.removeprefix("galetocraft/structure/").removesuffix(".nbt")
            c.plantas = {k: v for k, v in base.plantas.items() if k != i}            # as outras peças não mudaram
            achados[nome] = c.tudo()
            p.unlink() if antes is None else p.write_bytes(antes)
    return achados


def main():
    quantos = len(casos(jogo.NOSSOS / "data"))
    partes = min(quantos, os.cpu_count() or 1, 4)
    with ProcessPoolExecutor(partes) as turma:
        voltas = list(turma.map(estragar, range(partes), [partes] * partes))
    for v in voltas:
        if isinstance(v, str):
            sys.exit(v)
    achados = {nome: erros for v in voltas for nome, erros in v.items()}
    for nome, erros in achados.items():
        print("%s %s: %s" % ("recusou" if erros else "PASSOU ", nome, erros[0] if erros else ""))
    passaram = [nome for nome, erros in achados.items() if not erros]
    print("%d estragos, %d passaram" % (len(achados), len(passaram)))
    sys.exit(1 if passaram or len(achados) != quantos else 0)


if __name__ == "__main__":
    main()
