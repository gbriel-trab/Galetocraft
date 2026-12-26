"""Escreve as vilas do mod: peças, conjuntos, construções e etiquetas de mundo. No fim, roda o conferidor.

Uso: python3 ferramentas/gerar_vilas.py                   (todos os estilos, em galetocraft/src/main/resources/data)
     python3 ferramentas/gerar_vilas.py estepe            (só este, e o que é de todos)
     python3 ferramentas/gerar_vilas.py --provar estepe   (só diz tudo o que está errado, sem escrever nada)

Os estilos são os arquivos de vilas/estilos. Um povo novo é um estilo e mais três arquivos: o roteiro está em vilas/POVO_NOVO.md. Cada
tamanho é montado 60 vezes, e a vila que sair com encaixe vazio, banco sem caminho ou pouco serviço para os galetos é recusada. Para olhar
sem abrir o jogo, ver_vila.py.
"""
import importlib
import json
import multiprocessing
import sys
from pathlib import Path

import conferir_vilas
from vilas import montagem
from vilas.jogo import NOSSOS
from vilas.obra import DADOS, TAMANHOS, Obra, escrever, gerais

AQUI = Path(__file__).resolve().parent
DE_HOJE = ("fazenda", "praia", "rio", "colonia", "sertao", "serra")              # os primeiros, na ordem em que nasceram
ESTILOS = (*DE_HOJE, *sorted({f.stem for f in (AQUI / "vilas/estilos").glob("*.py")} - {"__init__", *DE_HOJE}))
SERVICOS = dict(sitio=4, vila=5, cidade=6)                                       # trabalhos diferentes que toda vila oferece aos galetos dela


def modulo(estilo):
    return importlib.import_module("vilas.estilos." + estilo)


def tambem_rua():
    """O que algum estilo pôs na rua fora da lista de todos (E.tambem_rua): a etiqueta do jogo é uma só."""
    return {b for e in ESTILOS for b in modulo(e).E.tambem_rua}


def obra(estilo):
    montagem.CHAO |= {b.split(":")[1] for b in tambem_rua()}
    return Obra(modulo(estilo)).tudo()


def povos():
    """Os povos inteiros, com vila, gente, dados, textos, prato e loja: o índice que o jogo lê. Povo pela metade fica de fora."""
    r, assets = [], NOSSOS / "assets/galetocraft"
    for i in ESTILOS:
        dados = DADOS / "povos" / (i + ".json")
        if (AQUI / "povos" / (i + ".py")).is_file() and (AQUI / "idiomas" / ("povo_%s.json" % i)).is_file() and dados.is_file():
            d = json.loads(dados.read_text(encoding="utf-8"))
            desenhos = ["textures/gui/loja/povos/%s.png" % i, "textures/item/%s.png" % d["prato"]["id"]] + [x % g["corpo"] for g in d["gente"] for x in ("gente/povos/%s.geo.json", "textures/entity/povos/%s.png")]
            if all((assets / a).is_file() for a in desenhos):
                r.append(i)
    return r


def provar(estilo):
    """Um estilo inteiro, montado e conferido: (os arquivos, o que é calçada nele, o resumo, tudo o que está errado)."""
    o, resumo = obra(estilo), []
    erros = dict.fromkeys(o.erros)                                              # em ordem e sem repetir: o mesmo erro aparece em toda vila que tem a peça

    for t in TAMANHOS:                                                          # toda vila tem de sair inteira
        def erro(o_que):
            erros.setdefault("%s de %s: %s" % (t, estilo, o_que))

        trabalhos = []
        for semente in range(60):
            postas, vazios = montagem.montar(o, t, semente)
            if vazios:
                erro("na semente %d ficou encaixe vazio: %s" % (semente, vazios))
                continue
            todos, perto = montagem.servicos(postas)
            trabalhos.append(todos)
            if len(perto) < 4 or len(todos) < SERVICOS[t]:
                erro("pouco serviço para os galetos: perto do poleiro só há %s; na vila, %s" % (sorted(perto), sorted(todos)))
            for terreno in ("plano", ("ladeira", "morro", "rio")[semente % 3]) if semente < 4 else ():
                altura, fundo = montagem.TERRENO[terreno]
                for nome, tipo, _, onde in montagem.presos(montagem.montar(o, t, semente, altura, mar=0 if fundo else montagem.estrada.SEM_MAR)[0], altura):
                    erro("no terreno %s ninguém chega a pé: %s em %s de %s" % (terreno, tipo, onde, nome))
        for semente in range(8):
            for o_que, onde, cheio in montagem.quadro_ocupado(montagem.montar(o, t, semente, giro=0)[0], t):
                erro("o lugar %s do largo é do quadro de pedidos (%s, em pedidos.json), e lá há %s" % (onde, o_que, cheio))
        c = montagem.contar(postas)
        if not 2 <= c["galetos"] <= 6:
            erro("%d galetos da terra (o combinado é de 2 a 6)" % c["galetos"])
        xs, zs = [p.caixa[i] for p in postas for i in (0, 3)], [p.caixa[i] for p in postas for i in (2, 5)]
        resumo.append("%-7s %-8s %3d peças, %2d portas, %2d bancas, %2d moradores, %d galetos, %d por %d blocos" % (t, estilo, c["peças"], c["casas"], c["banca"], c["gente"], c["galetos"], max(xs) - min(xs) + 1, max(zs) - min(zs) + 1))
        resumo[-1] += ", de %d a %d serviços (%s)" % (min(map(len, trabalhos)), max(map(len, trabalhos)), " ".join(sorted(set.intersection(*trabalhos)))) if trabalhos else ""
    return ({}, set(), resumo, list(erros)) if erros else (o.arquivos(), o.calcada(), resumo, [])


def main(*quais):
    so_provar, quais = "--provar" in quais, tuple(q for q in quais if q != "--provar") or ESTILOS
    arquivos, calcada, erros = {}, set(), []
    assert set(quais) <= set(ESTILOS), "estilo que não existe; há %s" % ", ".join(ESTILOS)
    with multiprocessing.Pool() as varios:                                      # cada estilo num processador
        for feitos, dele, resumo, ruins in varios.imap(provar, quais):
            print("\n".join(resumo), flush=True)
            arquivos.update(feitos)
            calcada |= dele
            erros += ruins
    if erros or so_provar:
        sys.exit("\n".join([*erros, "%d erro(s); nada foi escrito" % len(erros)]) if erros else print("0 erro(s); nada foi escrito"))
    antes = NOSSOS / "data/galetocraft/tags/block/calcada.json"
    if set(quais) != set(ESTILOS) and antes.is_file():                          # o que os outros calçam continua como estava
        calcada |= set(json.loads(antes.read_text(encoding="utf-8"))["values"])
    arquivos.update(gerais(ESTILOS, calcada, tambem_rua()))
    escrever(arquivos, quais, ESTILOS)
    (DADOS / "povos.json").write_text(json.dumps(dict(_leia="Os povos do mundo que o jogo conhece. Quem escreve este arquivo é ferramentas/gerar_vilas.py: não mexa nele à mão.", povos=povos()),
        ensure_ascii=False, indent="\t") + "\n", encoding="utf-8")
    nbt = [v for k, v in arquivos.items() if k.endswith(".nbt")]
    print("%d peças, %d KB; %d arquivos ao todo; povos: %s" % (len(nbt), sum(map(len, nbt)) // 1024, len(arquivos), ", ".join(povos()) or "nenhum"))
    sys.exit(conferir_vilas.main())


if __name__ == "__main__":
    main(*sys.argv[1:])
