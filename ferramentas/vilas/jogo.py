"""O que o Minecraft sabe (blocos, modelos, texturas, dados de mundo), lido do .jar que o Gradle já baixou nesta máquina.

Nada do jogo é copiado para o repositório: quem não tem o .jar roda antes um "gradlew build", ou diz onde ele está em GALETO_JAR.
"""
import json
import os
import re
import zipfile
from functools import cache
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[2]
NOSSOS = RAIZ / "galetocraft/src/main/resources"


def versao():
    return re.search(r"minecraft_version=(\S+)", (RAIZ / "galetocraft/gradle.properties").read_text(encoding="utf-8")).group(1)


@cache
def jar():
    casa = Path(os.environ.get("GRADLE_USER_HOME") or Path.home() / ".gradle")
    onde = Path(os.environ.get("GALETO_JAR") or casa / "caches/fabric-loom" / versao() / "minecraft-client.jar")
    if not onde.is_file():
        raise SystemExit("Não achei o Minecraft em %s. Rode um gradlew build antes, ou diga o caminho em GALETO_JAR." % onde)
    return zipfile.ZipFile(onde)


@cache
def nomes():
    return frozenset(jar().namelist())


def ident(s):
    return s if ":" in s else "minecraft:" + s


def caminho(raiz, tipo, i, fim):
    ns, cam = ident(i).split(":")
    return "%s/%s/%s/%s%s" % (raiz, ns, tipo, cam, fim)


def ler(raiz, tipo, i, fim=".json", nossos=NOSSOS):
    """Os bytes de um arquivo (o nosso vence, como no jogo), ou None."""
    cam = caminho(raiz, tipo, i, fim)
    if (nossos / cam).is_file():
        return (nossos / cam).read_bytes()
    return jar().read(cam) if cam in nomes() else None


@cache
def aparencia(tipo, i):
    """Um JSON de assets (blockstates, models), ou None."""
    dados = ler("assets", tipo, i)
    return None if dados is None else json.loads(dados)


@cache
def blocos():
    """Todos os blocos que existem: os do jogo e os do mod."""
    r = {"minecraft:" + n[len("assets/minecraft/blockstates/"):-5] for n in nomes() if n.startswith("assets/minecraft/blockstates/")}
    r |= {"galetocraft:" + f.stem for f in (NOSSOS / "assets/galetocraft/blockstates").glob("*.json")}
    return frozenset(r | {"minecraft:air", "minecraft:cave_air", "minecraft:structure_void"})
