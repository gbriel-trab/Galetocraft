"""Desenha o que é de cada povo do mundo, a partir de povos/<id>.py: a gente, o prato e a parede das lojas.

Uso: python3 ferramentas/gerar_povos.py                             (grava o de todos)
     python3 ferramentas/gerar_povos.py estepe                      (só o dele)
     python3 ferramentas/gerar_povos.py --ver folha.png estepe      (só a folha de conferência: a gente, o prato, e a loja de dia e de noite)
     python3 ferramentas/gerar_povos.py --ver folha.png estepe 4    (só a pessoa 4, grande)

O arquivo do povo tem {@code GENTE} (roupeiro.py), {@code prato()} (itens.py), {@code parede()} e {@code parede_de_noite()} (gerar_lojas.py). O roteiro
inteiro está em vilas/POVO_NOVO.md. O jogo põe a pessoa, a banca e o toldo do ofício na frente da parede: um povo pede uma imagem, e não onze.
"""
import json
import sys
from pathlib import Path

from PIL import Image

import gerar_lojas as loja
import itens
import roupeiro

AQUI = Path(__file__).resolve().parent


def todos():
    return sorted(p.stem for p in (AQUI / "povos").glob("*.py") if p.stem != "__init__")


def paredes(id_):
    """A imagem que o jogo lê: 256 por 128, com o dia à esquerda e a noite à direita."""
    folha = loja.Tela(2 * loja.L, loja.L)
    folha.colar(roupeiro.povo(id_).parede(), 0, 0), folha.colar(roupeiro.povo(id_).parede_de_noite(), loja.L, 0)
    return folha.im


def prato(id_):
    i, dele = roupeiro.povo(id_).prato(), json.loads((roupeiro.DADOS / (id_ + ".json")).read_text(encoding="utf-8"))["prato"]["id"]
    assert i.nome == dele, "o prato desenhado é %s, e o do arquivo de dados é %s" % (i.nome, dele)
    return i


def gravar(id_):
    quantos = roupeiro.gravar(id_)
    prato(id_).salvar()
    loja.salvar(paredes(id_), "povos/" + id_)
    return quantos


def ver(saida, id_, qual=None):
    gente = roupeiro.folha(roupeiro.gente(id_, qual), saida, 14 if qual is not None else 7)
    if qual is not None:
        return
    lojas = paredes(id_).convert("RGB").resize((1024, 512), 0)
    itens.prancha([prato(id_)], saida, 1, e=12)
    comida = Image.open(saida).convert("RGB")
    folha = Image.new("RGB", (max(gente.width, lojas.width + comida.width + 20), gente.height + 532), (150, 176, 140))
    folha.paste(gente, (0, 0)), folha.paste(lojas, (0, gente.height + 10)), folha.paste(comida, (lojas.width + 20, gente.height + 10))
    folha.save(saida)


if __name__ == "__main__":
    if "--ver" in sys.argv:
        _, saida, id_, *n = sys.argv[sys.argv.index("--ver"):]
        ver(saida, id_, int(n[0]) if n else None)
    else:
        for id_ in sys.argv[1:] or todos():
            print("%-10s %d pessoas, o prato e a parede da loja" % (id_, gravar(id_)))
