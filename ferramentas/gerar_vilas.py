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
    """Um estilo inteiro, montado e conferido: (os arquivos, o que é calçada nele, o resumo, o que está errado)."""
    o, resumo = obra(estilo), []

    def erro(t, semente, o_que):
        return {}, set(), resumo, "%s de %s, semente %d: %s" % (t, estilo, semente, o_que)

    for t in TAMANHOS:                                                          # toda vila tem de sair inteira
        for semente in range(60):
            postas, vazios = montagem.montar(o, t, semente)
            if vazios:
                return erro(t, semente, "ficou encaixe vazio: %s" % vazios)
            for terreno in ("plano", ("ladeira", "morro", "rio")[semente % 3]) if semente < 4 else ():
                altura, fundo = montagem.TERRENO[terreno]
                presos = montagem.presos(montagem.montar(o, t, semente, altura, mar=0 if fundo else montagem.estrada.SEM_MAR)[0], altura)
                if presos:
                    return erro(t, semente, "no terreno %s ninguém chega a pé a %s" % (terreno, presos))
        c = montagem.contar(postas)
        if not 2 <= c["galetos"] <= 6:
            return erro(t, semente, "%d galetos da terra (o combinado é de 2 a 6)" % c["galetos"])
        xs, zs = [p.caixa[i] for p in postas for i in (0, 3)], [p.caixa[i] for p in postas for i in (2, 5)]
        resumo.append("%-7s %-8s %3d peças, %2d portas, %2d bancas, %2d moradores, %d galetos, %d por %d blocos" % (t, estilo, c["peças"], c["casas"], c["banca"], c["gente"], c["galetos"], max(xs) - min(xs) + 1, max(zs) - min(zs) + 1))
    return o.arquivos(), o.calcada(), resumo, None


def main():
    arquivos, calcada, erros = {}, set(), []
    with multiprocessing.Pool() as varios:                                      # cada estilo num processador
        for feitos, dele, resumo, erro in varios.imap(provar, ESTILOS):
            print("\n".join(resumo), flush=True)
            arquivos.update(feitos)
            calcada |= dele
            erros += [erro] if erro else []
    if erros:
        sys.exit("\n".join(erros))
    arquivos.update(gerais(ESTILOS, calcada))
    escrever(arquivos)
    nbt = [v for k, v in arquivos.items() if k.endswith(".nbt")]
    print("%d peças, %d KB; %d arquivos ao todo" % (len(nbt), sum(map(len, nbt)) // 1024, len(arquivos)))
    sys.exit(conferir_vilas.main())


if __name__ == "__main__":
    main()
