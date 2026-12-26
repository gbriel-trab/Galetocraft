"""O barro pintado à mão: a parede das casas kassena, um bloco só com muitos desenhos (a propriedade desenho).

A tinta é a de lá: o branco do caulim, o preto do grafite e o vermelho da terra, em cima do barro alisado com a mão. Os desenhos são nossos, feitos do
mesmo jeito (triângulo, losango, zigue-zague, rede, meia cuia): nenhum é cópia de parede de alguém. As quinas (baixo_e, baixo_d, cima_e, cima_d) são
meio a meio na diagonal, e a ponta e o bico são o triângulo de um bloco só: juntas, elas fazem triângulo e losango do tamanho que se quiser.

Cada desenho é visto de fora, igual dos quatro lados. Em cima e embaixo o bloco é barro liso.

Uso: python3 ferramentas/gerar_barro.py          grava textura, modelo, estado, item, receitas e o que cai ao quebrar
     python3 ferramentas/gerar_barro.py --ver FOLHA.png
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

RECURSOS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources"
NOSSO, DADOS = RECURSOS / "assets/galetocraft", RECURSOS / "data/galetocraft"
NOME, CRU = "barro_pintado", "minecraft:packed_mud"

BRANCO, PRETO, VERMELHO, BARRO = (222, 208, 184), (42, 33, 30), (146, 62, 42), (142, 107, 80)
X, Y = np.meshgrid(np.arange(16), np.arange(16))                                  # x para a direita, y para baixo


def tinta(cor, semente):
    """A cor passada à mão: pinceladas deitadas, com um grão miúdo por cima."""
    r = np.random.default_rng(semente)
    faixas = np.repeat(np.repeat(r.normal(0, 1, (8, 4)), 2, 0), 4, 1)
    k = 1 + (faixas * .018 + r.normal(0, 1, (16, 16)) * .02) * (1.7 if sum(cor) < 200 else 1)
    return np.clip(np.array(cor)[None, None, :] * k[:, :, None], 0, 255)


def pintar(fundo, *camadas):
    """fundo: a cor de baixo. camadas: (onde, cor), da de baixo para a de cima."""
    im = tinta(fundo, 11)
    for i, (onde, cor) in enumerate(camadas):
        im = np.where(np.asarray(onde)[:, :, None], tinta(cor, 23 + i * 7), im)
    return im


QUINA = dict(baixo_e=X <= Y, baixo_d=15 - X <= Y, cima_e=X + Y <= 15, cima_d=X >= Y, ponta=np.abs(X - 7.5) <= Y / 2 + .5, bico=np.abs(X - 7.5) <= (15 - Y) / 2 + .5)
_volta = np.abs((X + .5) % 16 - 8)                                                # 8 nas beiras do bloco, 0 no meio
_losango = np.abs(X - 7.5) + np.abs(Y - 7.5)


def dentes():
    ponta = np.abs((X + .5) % 8 - 4) <= (Y - 3) * .41
    return pintar(BRANCO, (ponta & (Y >= 4) & (Y <= 12), PRETO), ((Y <= 1) | (Y >= 14), VERMELHO), (Y == 13, PRETO))


def losangos():
    return pintar(BRANCO, (_losango <= 7.1, PRETO), (_losango <= 4.1, BRANCO), (_losango <= 2.1, VERMELHO))


def raios():
    c = np.floor(Y + _volta).astype(int) % 8
    return pintar(BRANCO, (c <= 2, PRETO), (c == 5, VERMELHO))


def xadrez():
    return pintar(BRANCO, ((X // 4 + Y // 4) % 2 == 0, PRETO))


def rede():
    no = ((X % 8 == 3) | (X % 8 == 4)) & ((Y % 8 == 3) | (Y % 8 == 4))            # um nó de tinta no meio de cada malha
    return pintar(BRANCO, (((X + Y) % 8 == 7) | ((X - Y) % 8 == 0), PRETO), (no & (((X + Y) % 8 != 7) & ((X - Y) % 8 != 0)), VERMELHO))


def cuias():
    r = np.hypot(X - 7.5, (Y - 4.5).clip(0))
    dentro = (Y >= 5)
    return pintar(BRANCO, (dentro & (r <= 7.7), PRETO), (dentro & (r <= 5.6), BRANCO), (dentro & (r <= 3.7), VERMELHO), ((Y <= 1) | (Y >= 14), VERMELHO), (Y == 4, PRETO))


def asa():
    """A asa do gavião aberta: nas casas de lá ela avisa que é para cuidar dos pintinhos."""
    pena, compr = X // 4, np.array([6, 9, 11, 13])[X // 4]
    cai = (Y >= 3) & (Y <= compr) & (X % 4 != 3) & ~((Y == compr) & (X % 4 != 1))
    return pintar(BRANCO, (Y <= 2, PRETO), (cai, PRETO), (cai & (X % 4 == 1) & (Y <= compr - 2) & (Y >= 4), VERMELHO), (Y == 15, VERMELHO))


PE = ("#..#..#", "#..#..#", ".#.#.#.", "..###..", "...#...", "...#...")


def pegadas():
    pe = np.zeros((16, 16), bool)
    for x0, y0 in ((0, 1), (8, 9)):
        for y, linha in enumerate(PE):
            for x, c in enumerate(linha):
                pe[y0 + y, x0 + x] |= c == "#"
    return pintar(VERMELHO, (pe, BRANCO))


def riscos():
    return pintar(BRANCO, ((Y <= 2) | (Y >= 13), PRETO), ((Y >= 6) & (Y <= 9), VERMELHO))


def rascunho():
    """A parede que ainda vai ser pintada: o desenho riscado de giz no barro."""
    traco = (np.abs(_losango - 6.5) < .6) | (Y == 0) | (Y == 15)
    falha = np.random.default_rng(5).random((16, 16)) < .2
    return pintar(BARRO, (traco & ~falha, (196, 178, 150)))


DESENHOS = dict(dentes=dentes, losangos=losangos, raios=raios, xadrez=xadrez, rede=rede, cuias=cuias, asa=asa, pegadas=pegadas, riscos=riscos,
                branco=lambda: pintar(BRANCO), preto=lambda: pintar(PRETO), vermelho=lambda: pintar(VERMELHO), rascunho=rascunho)
DESENHOS.update({"preto_" + q: (lambda m=m: pintar(BRANCO, (m, PRETO))) for q, m in QUINA.items()})
DESENHOS.update({"vermelho_" + q: (lambda m=m: pintar(BRANCO, (m, VERMELHO))) for q, m in QUINA.items()})


def imagem(nome):
    return Image.fromarray(np.round(DESENHOS[nome]()).astype("uint8"), "RGB")


def escrever(arquivo, d):
    arquivo.parent.mkdir(parents=True, exist_ok=True)
    arquivo.write_text(json.dumps(d, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def gravar():
    modelo = lambda n: "galetocraft:block/barro/" + n
    for n in DESENHOS:
        alvo = NOSSO / "textures/block/barro" / (n + ".png")
        alvo.parent.mkdir(parents=True, exist_ok=True)
        imagem(n).save(alvo, optimize=True)
        escrever(NOSSO / "models/block/barro" / (n + ".json"), {"parent": "minecraft:block/cube_column", "textures": {"end": "minecraft:block/packed_mud", "side": modelo(n)}})
        # o cortador de pedra mostra todos; quem não gostou de um troca por outro
        escrever(DADOS / "recipe" / ("%s_%s.json" % (NOME, n)), {"type": "minecraft:stonecutting", "ingredient": [CRU, "galetocraft:" + NOME],
                                                                 "result": {"id": "galetocraft:" + NOME, "count": 1, "components": {"minecraft:block_state": {"desenho": n}}}})
        receita = "galetocraft:%s_%s" % (NOME, n)
        escrever(DADOS / "advancement/recipes" / ("%s_%s.json" % (NOME, n)), {                # quem pega o barro aprende a receita
            "parent": "minecraft:recipes/root",
            "criteria": {"tem_a_receita": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": receita}},
                         "tem_barro": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [CRU, "galetocraft:" + NOME]}]}}},
            "requirements": [["tem_a_receita", "tem_barro"]], "rewards": {"recipes": [receita]}})
    escrever(NOSSO / "blockstates" / (NOME + ".json"), {"variants": {"desenho=" + n: {"model": modelo(n)} for n in DESENHOS}})
    um = lambda n: {"type": "minecraft:model", "model": modelo(n)}
    escrever(NOSSO / "items" / (NOME + ".json"), {"model": {"type": "minecraft:select", "property": "minecraft:block_state", "block_state_property": "desenho",
                                                            "cases": [{"when": n, "model": um(n)} for n in DESENHOS], "fallback": um(next(iter(DESENHOS)))}})
    escrever(DADOS / "loot_table/blocks" / (NOME + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "conditions": [{"condition": "minecraft:survives_explosion"}],
        "entries": [{"type": "minecraft:item", "name": "galetocraft:" + NOME, "functions": [{"function": "minecraft:copy_state", "block": "galetocraft:" + NOME, "properties": ["desenho"]}]}]}]})
    return len(DESENHOS)


def ver(saida):
    """Cada desenho repetido três por dois, como fica numa parede, e as quinas montadas em triângulo e losango."""
    k, nomes = 8, list(DESENHOS)
    f = Image.new("RGB", (6 * (3 * 16 * k + 12), 4 * (2 * 16 * k + 12) + 4 * 16 * k + 12), (110, 84, 64))
    for i, n in enumerate(nomes):
        im = imagem(n).resize((16 * k, 16 * k), Image.NEAREST)
        x0, y0 = i % 6 * (3 * 16 * k + 12), i // 6 * (2 * 16 * k + 12)
        for a in range(3):
            for b in range(2):
                f.paste(im, (x0 + a * 16 * k, y0 + b * 16 * k))
    y0 = 4 * (2 * 16 * k + 12)
    B, K, R = "branco", "preto", "vermelho"
    quadro = (("raios",) * 12, (B, "preto_baixo_d", "preto_baixo_e", B) * 3, ("preto_baixo_d", K, K, "preto_baixo_e") * 3, ("riscos",) * 12)
    quadro2 = (("vermelho_baixo_d", "vermelho_baixo_e") * 3, ("vermelho_cima_d", "vermelho_cima_e") * 3, ("dentes",) * 6, (R,) * 6)
    for q, x0 in ((quadro, 0), (quadro2, 12 * 16 * k + 12)):
        for b, linha in enumerate(q):
            for a, n in enumerate(linha):
                f.paste(imagem(n).resize((16 * k, 16 * k), Image.NEAREST), (x0 + a * 16 * k, y0 + b * 16 * k))
    f.resize((f.width // 2, f.height // 2), Image.NEAREST).save(saida)
    print(saida, f.size, len(nomes), "desenhos")


if __name__ == "__main__":
    if sys.argv[1:2] == ["--ver"]:
        ver(sys.argv[2])
    else:
        print(gravar(), "desenhos de barro pintado")
