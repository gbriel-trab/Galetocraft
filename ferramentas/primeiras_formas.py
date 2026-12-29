#!/usr/bin/env python3
"""Raridade e atributos das oito primeiras formas (#033 a #040), pela regra do dono (29/12): "de raridade Raro, e se transformam em Míticos ao
evoluir; siga a base de um Raro, com as proporções do que eles já possuem na forma final".

- **Base de um Raro:** a soma dos seis atributos dos Raros do jogo no nível 50 (430, a mesma no Faíscocó, no Esporacus e no Kintsugema).
- **Proporção:** cada atributo pesa na soma o mesmo que pesa na forma adulta (a soma de um Mítico é 550), de 5 em 5. O que sobra do
  arredondamento vai para quem perdeu mais.

O resto da ficha (golpes, peso, lugar) continua o de `completar_dados.py`. Uso: python3 ferramentas/primeiras_formas.py [--conferir]
"""
import json
import sys
from pathlib import Path

ARQUIVO = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/galetocraft_dados/especies.json"
RARIDADE, PASSO = "Raro", 5


def base(especies):
    """A soma dos Raros adultos, que é uma só."""
    somas = {sum(e["atributos_nivel_50"].values()) for e in especies if e["raridade"] == RARIDADE and "forma_adulta" not in e}
    assert len(somas) == 1, somas
    return somas.pop()


def na_proporcao(adulta, soma):
    total = sum(adulta.values())
    exato = {k: v * soma / total for k, v in adulta.items()}
    fica = {k: int(v // PASSO) * PASSO for k, v in exato.items()}
    for k in sorted(exato, key=lambda k: fica[k] - exato[k])[:(soma - sum(fica.values())) // PASSO]:
        fica[k] += PASSO
    assert sum(fica.values()) == soma, fica
    return fica


def acertar(especies):
    por_id, soma = {e["id"]: e for e in especies}, base(especies)
    for e in especies:
        if "forma_adulta" in e:
            e["raridade"] = RARIDADE
            e["atributos_nivel_50"] = na_proporcao(por_id[e["forma_adulta"]]["atributos_nivel_50"], soma)
    return especies


def main():
    antes = ARQUIVO.read_text(encoding="utf-8")
    dados = json.loads(antes)
    acertar(dados["especies"])
    depois = json.dumps(dados, ensure_ascii=False, indent=1)
    for e in dados["especies"]:
        if "forma_adulta" in e:
            print(e["numero"], e["nome"].ljust(10), e["raridade"], list(e["atributos_nivel_50"].values()), sum(e["atributos_nivel_50"].values()))
    if "--conferir" in sys.argv:
        sys.exit(0 if antes.strip() == depois else "especies.json não está pela regra: rode sem --conferir")
    ARQUIVO.write_text(depois, encoding="utf-8")


if __name__ == "__main__":
    main()
