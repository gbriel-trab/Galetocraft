"""Escreve as vilas do mod: peças, conjuntos, construções e etiquetas de mundo. No fim, roda o conferidor.

Uso: python3 ferramentas/gerar_vilas.py            (escreve em galetocraft/src/main/resources/data)

Para um estilo novo: escreva vilas/estilos/<nome>.py com os mesmos nomes do fim de fazenda.py (CASAS, GRANDES, MARCO, TERREIRO, VERDES,
BENZEDEIRA, PRACINHA e BIOMAS), ponha o nome em ESTILOS e rode isto. Para olhar sem abrir o jogo, ver_vila.py.
"""
import importlib
import sys

import conferir_vilas
from vilas import montagem
from vilas.obra import TAMANHOS, Obra, escrever, gerais

ESTILOS = ("fazenda", "praia", "rio")


def obra(estilo):
    return Obra(importlib.import_module("vilas.estilos." + estilo)).tudo()


def main():
    arquivos = gerais(ESTILOS)
    for estilo in ESTILOS:
        o = obra(estilo)
        for t in TAMANHOS:                                                      # toda vila tem de sair inteira
            for semente in range(60):
                postas, vazios = montagem.montar(o, t, semente)
                if vazios:
                    sys.exit("%s de %s, semente %d: ficou encaixe vazio: %s" % (t, estilo, semente, vazios))
                presos = montagem.presos(postas) if semente < 4 else ()
                if presos:
                    sys.exit("%s de %s, semente %d: ninguém chega a pé a %s" % (t, estilo, semente, presos))
            c = montagem.contar(postas)
            if not 2 <= c["galetos"] <= 6:
                sys.exit("%s de %s: %d galetos da terra (o combinado é de 2 a 6)" % (t, estilo, c["galetos"]))
            xs, zs = [p.caixa[i] for p in postas for i in (0, 3)], [p.caixa[i] for p in postas for i in (2, 5)]
            print("%-7s %-8s %3d peças, %2d portas, %2d bancas, %2d moradores, %d galetos, %d por %d blocos" % (t, estilo, c["peças"], c["casas"], c["banca"], c["gente"], c["galetos"], max(xs) - min(xs) + 1, max(zs) - min(zs) + 1))
        arquivos.update(o.arquivos())
    escrever(arquivos)
    nbt = [v for k, v in arquivos.items() if k.endswith(".nbt")]
    print("%d peças, %d KB; %d arquivos ao todo" % (len(nbt), sum(map(len, nbt)) // 1024, len(arquivos)))
    sys.exit(conferir_vilas.main())


if __name__ == "__main__":
    main()
