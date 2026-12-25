"""Olha as vilas sem abrir o Minecraft: uma peça sozinha (maquete, rua e corte por dentro) ou a vila inteira montada.

Uso: python3 ferramentas/ver_vila.py <estilo> <planta> [cor] [saida.png] [dia|tarde|noite]
     python3 ferramentas/ver_vila.py <estilo> sitio|vila|cidade [semente] [saida.png] [dia|tarde|noite] [plano|ladeira|morro|rio]
     python3 ferramentas/ver_vila.py <estilo> folha [saida.png] [dia|tarde|noite] [peça ...]     (todas as peças do estilo numa folha, ou só as ditas)
     python3 ferramentas/ver_vila.py formas [saida.png]                  (as formas prontas de vilas/formas.py)

Na folha, uma peça é uma função do arquivo do estilo (com :1, :2 ou :3, a segunda, a terceira ou a quarta cor), "banca:quitutes", "porteira", "poco", "mirante",
"fonte", "parado", "poste", ou "arvore", "sombra" e "alta" (com :semente).

No fim pode vir o chão do lugar (sand, red_sand, grass_block…): o estilo que mora em mais de um chão se vê em cada um deles.
"""
import importlib
import math
import sys

from vilas import barracas, desenho as D, formas, montagem, tracado
from vilas.kit import CHAO, DO_LUGAR, lampiao_duplo
from vilas.pecas import Peca


def acesa(blocos, hora):
    """De tarde e de noite as luzes marcadas acendem, como no jogo."""
    if hora == "dia":
        return blocos
    return {k: (v[0], dict(v[1], lit="true")) if "copper_bulb" in v[0] else v[:2] for k, v in blocos.items()}


def chao_de(e):
    return "sand" if e.chao == DO_LUGAR else e.chao


def no_chao_de(blocos, e, solo):
    """O que o jogo faz quando a vila nasce (vila/ChaoDoLugar.java)."""
    de, para = "minecraft:" + DO_LUGAR, ("minecraft:" + solo, {"snowy": "false"} if solo == "grass_block" else {})
    return {k: para if v[0] == de else v for k, v in blocos.items()} if e.chao == DO_LUGAR else blocos


def olhar(p, e, saida, hora="dia", solo="", larg=560, alto=420, colunas=3):
    p.fechar()
    solo = solo or chao_de(e)
    b = acesa(no_chao_de({k: v[:2] for k, v in p.b.items() if v[0] != "minecraft:air"}, e, solo), hora)
    cena = D.Cena(b, chao=CHAO, folga=4, solo=solo)
    X, Y, Z = p.tam
    meio = (X / 2, CHAO + 3, Z / 2)
    k = min(larg / (X + Z) / .78, alto / ((X + Z) * .4 + Y * .8))
    fotos = [cena.pintar(D.aerea(meio, g, 30, k, larg, alto), larg, alto, hora) for g in (35, -35, 215, 145)]
    fotos.append(cena.pintar(D.olho((X * .75, CHAO + 2.7, -8), (X / 2, CHAO + 3.4, Z / 3), larg, alto), larg, alto, hora))
    dentro = D.Cena({q: v for q, v in b.items() if q[1] <= CHAO + 4}, chao=CHAO, folga=2, solo=solo)
    fotos.append(dentro.pintar(D.aerea((X / 2, CHAO + 1, Z / 2), 20, 58, k * 1.1, larg, alto), larg, alto, "dia"))
    # de dentro: de quem acabou de passar por cada porta e de quem está no fundo da sala
    for tipo, x, y, z, _ in p.marcas:
        if tipo == "capacho":
            for de, para in (((x + .5, y + 1.6, z + 2.2), (x - 1.5, y + .9, z + 7)), ((x + .5, y + 1.6, z + 2.2), (x + 5, y + .9, z + 5)), ((x + .5, y + 1.6, z + 5.4), (x - 3, y + .9, z + 1))):
                fotos.append(cena.pintar(D.olho(de, para, larg, alto), larg, alto, "dia"))
    D.folha(fotos, colunas).save(saida)


def olhar_vila(obra, tamanho, semente, saida, hora="dia", terreno="plano", solo="", larg=1200, alto=800):
    solo = solo or chao_de(obra.e)
    altura, fundo = montagem.TERRENO[terreno]
    postas, _ = montagem.montar(obra, tamanho, semente, altura, giro=0, mar=0 if fundo else montagem.estrada.SEM_MAR)
    blocos = {k: v for k, v in montagem.blocos(postas, altura, "minecraft:" + solo, fundo=fundo).items() if v[0] != "minecraft:air"}
    cena = D.Cena(acesa(no_chao_de(blocos, obra.e, solo), hora), folga=1)
    c = postas[0].caixa
    mx, mz, y = (c[0] + c[3]) / 2, (c[2] + c[5]) / 2, c[1] + 1
    lado = max(max(p.caixa[3] for p in postas) - min(p.caixa[0] for p in postas), max(p.caixa[5] for p in postas) - min(p.caixa[2] for p in postas))
    fotos = [cena.pintar(D.aerea((mx, y + 4, mz), g, 35, larg / lado * .78, larg, alto), larg, alto, hora) for g in (40, 220)]
    for de, para in (((c[0] + 6, y + 1.7, c[2] - 12), (mx, y + 3, mz)), ((mx, y + 1.7, c[5] - 8), (mx + 4, y + 4, c[2])), ((c[0] + 6, y + 1.7, c[5] - 2), (c[3], y + 5, mz)), ((mx, y + 22, c[5] + 26), (mx, y, mz))):
        fotos.append(cena.pintar(D.olho(de, para, larg, alto), larg, alto, hora))
    D.folha(fotos, 2).save(saida)


def peca_de(m, nome):
    """Uma peça pelo nome: (peça, altura do chão dela)."""
    e, (nome, _, qual) = m.E, nome.partition(":")
    if nome == "banca":
        return tracado.barraca(e, qual), -1
    if nome in ("porteira", "poco", "mirante"):
        return (getattr(e, nome) or getattr(tracado, dict(poco="fim_do_poco").get(nome, nome)))(e), CHAO
    if nome in ("fonte", "parado", "poste", "arvore", "sombra", "alta"):
        p = Peca(15, 24, 15)
        if nome in ("fonte", "parado"):
            (getattr(e, nome) or dict(fonte=tracado.chafariz, parado=tracado.carro_de_boi)[nome])(p, e, 7, CHAO + 1, 7)
        elif nome == "poste":
            (e.poste or lampiao_duplo)(p, e, 7, CHAO + 1, 7, "x")
        else:
            getattr(e, nome)(p, 7, CHAO + 1, 7, int(qual or 0))
        return p, CHAO
    f = getattr(m, "PLANTAS", {}).get(nome) or getattr(m, nome)
    return f(e.cores[int(qual or 0)]), CHAO


def olhar_folha(m, saida, hora="dia", *quais, larg=400, alto=300):
    """Uma linha por peça: de frente, de trás e de quem está na rua."""
    todas = [f.__name__ for f in (*m.CASAS.values(), *m.GRANDES.values(), m.MARCO, m.TERREIRO, *m.VERDES.values(), m.BENZEDEIRA, m.PRACINHA)]
    fotos, solo = [], chao_de(m.E)
    for nome in quais or [*todas, *getattr(m, "PLANTAS", {}), "porteira", "poco", "mirante", "fonte", *("banca:" + o for o in barracas.OFICIOS)]:
        p, chao = peca_de(m, nome)
        p.fechar()
        b = acesa(no_chao_de({k: v[:2] for k, v in p.b.items() if v[0] != "minecraft:air"}, m.E, solo), hora)
        X, _, Z = p.tam
        cena, y = D.Cena(b, chao=chao, folga=2, solo=solo), max(k[1] for k in b) - chao
        k = min(larg / (X + Z) / .74, alto / ((X + Z) * .36 + y * .88))
        fotos += [cena.pintar(D.aerea((X / 2, chao + y * .45, Z / 2), g, 28, k, larg, alto), larg, alto, hora) for g in (35, 215)]
        fotos.append(cena.pintar(D.olho((X * .8, chao + 2.7, -max(4, X * .55)), (X / 2, chao + 1 + y * .42, Z / 2), larg, alto), larg, alto, hora))
    D.folha(fotos, 6 if len(fotos) > 9 else 3).save(saida)


def olhar_formas(saida, larg=460, alto=340):
    fotos = []
    for p in formas.amostras().values():
        X, Y, Z = p.tam
        cena = D.Cena({k: v[:2] for k, v in p.b.items() if v[0] != "minecraft:air"}, chao=CHAO, folga=2)
        k = min(larg / (X + Z) / .75, alto / ((X + Z) * .36 + (max(y for _, y, _ in p.b) - CHAO) * .9))
        fotos.append(cena.pintar(D.aerea((X / 2, CHAO + (max(y for _, y, _ in p.b) - CHAO) * .42, Z / 2), 30, 28, k, larg, alto), larg, alto, "dia"))
    D.folha(fotos, 4).save(saida)


if __name__ == "__main__":
    if sys.argv[1:2] == ["formas"]:
        olhar_formas(*sys.argv[2:3] or ["formas.png"])
        sys.exit()
    if sys.argv[2:3] == ["folha"]:
        olhar_folha(importlib.import_module("vilas.estilos." + sys.argv[1]), *(sys.argv[3:] or ["folha.png"]))
        sys.exit()
    estilo, planta, n, saida, hora, *resto = sys.argv[1:] + ["", "", "0", "vila.png", "dia"][len(sys.argv) - 1:]
    if planta in ("sitio", "vila", "cidade"):
        from gerar_vilas import obra
        olhar_vila(obra(estilo), planta, int(n), saida, hora, *resto)
    else:
        m = importlib.import_module("vilas.estilos." + estilo)
        olhar(getattr(m, planta)(m.E.cores[int(n)]), m.E, saida, hora, *resto)
