"""Escreve as vilas do mod: peças, conjuntos, construções e etiquetas de mundo. No fim, roda o conferidor.

Uso: python3 ferramentas/gerar_vilas.py            (escreve em galetocraft/src/main/resources/data)

Para um estilo novo: escreva vilas/estilos/<nome>.py com os mesmos nomes do fim de fazenda.py (CASAS, GRANDES, MARCO, TERREIRO, VERDES,
BENZEDEIRA, PRACINHA e BIOMAS), ponha o nome em ESTILOS e rode isto. Para olhar sem abrir o jogo, ver_vila.py.
"""
import importlib
import multiprocessing
import sys

import conferir_vilas
from vilas import montagem
from vilas.obra import TAMANHOS, Obra, escrever, gerais

ESTILOS = ("fazenda", "praia", "rio", "colonia")


def obra(estilo):
    return Obra(importlib.import_module("vilas.estilos." + estilo)).tudo()


def provar(estilo):
    """Um estilo inteiro, montado e conferido: (os arquivos, o resumo, o que está errado)."""
    o, resumo = obra(estilo), []
    for t in TAMANHOS:                                                          # toda vila tem de sair inteira
        for semente in range(60):
            postas, vazios = montagem.montar(o, t, semente)
            if vazios:
                return {}, resumo, "%s de %s, semente %d: ficou encaixe vazio: %s" % (t, estilo, semente, vazios)
            for terreno in ("plano", ("ladeira", "morro", "rio")[semente % 3]) if semente < 4 else ():
                altura, fundo = montagem.TERRENO[terreno]
                presos = montagem.presos(montagem.montar(o, t, semente, altura, mar=0 if fundo else montagem.estrada.SEM_MAR)[0], altura)
                if presos:
                    return {}, resumo, "%s de %s, semente %d, terreno %s: ninguém chega a pé a %s" % (t, estilo, semente, terreno, presos)
        c = montagem.contar(postas)
        if not 2 <= c["galetos"] <= 6:
            return {}, resumo, "%s de %s: %d galetos da terra (o combinado é de 2 a 6)" % (t, estilo, c["galetos"])
        xs, zs = [p.caixa[i] for p in postas for i in (0, 3)], [p.caixa[i] for p in postas for i in (2, 5)]
        resumo.append("%-7s %-8s %3d peças, %2d portas, %2d bancas, %2d moradores, %d galetos, %d por %d blocos" % (t, estilo, c["peças"], c["casas"], c["banca"], c["gente"], c["galetos"], max(xs) - min(xs) + 1, max(zs) - min(zs) + 1))
    return o.arquivos(), resumo, None


def main():
    arquivos, erros = gerais(ESTILOS), []
    with multiprocessing.Pool() as varios:                                      # cada estilo num processador
        for feitos, resumo, erro in varios.imap(provar, ESTILOS):
            print("\n".join(resumo), flush=True)
            arquivos.update(feitos)
            erros += [erro] if erro else []
    if erros:
        sys.exit("\n".join(erros))
    escrever(arquivos)
    nbt = [v for k, v in arquivos.items() if k.endswith(".nbt")]
    print("%d peças, %d KB; %d arquivos ao todo" % (len(nbt), sum(map(len, nbt)) // 1024, len(arquivos)))
    sys.exit(conferir_vilas.main())


if __name__ == "__main__":
    main()
