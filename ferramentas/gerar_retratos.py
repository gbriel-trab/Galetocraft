"""Retratos dos galetos que ainda não têm ícone oficial, tirados do modelo aprovado (só lê o modelo, não mexe nele).

O Plantel é todo em figuras. Quem tem arte do dono (modelos/referencias_jogo/icones, ver gerar_icones.py) usa a arte; quem não
tem usa este retrato: o modelo do jogo parado, virado para a direita como nas artes, com o mesmo contorno marrom. Quando a arte
oficial chegar, ela toma o lugar sozinha e este gerador apaga o retrato que sobrou.

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/retrato/<id>.png (128×128) + .mcmeta (suaviza ao reduzir).
Uso: python3 ferramentas/gerar_retratos.py [id…]
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageEnhance

sys.path.insert(0, str(Path(__file__).resolve().parent))
import render_geo

RAIZ = Path(__file__).resolve().parent.parent
RECURSOS = RAIZ / "galetocraft/src/main/resources/assets/galetocraft"
ICONES, SAIDA = RECURSOS / "textures/gui/icone", RECURSOS / "textures/gui/retrato"
LADO, CONTORNO = 128, 3
COR_CONTORNO = (52, 24, 10)
FUNDO = (255, 0, 255)  # cor que nenhum galeto usa: vira transparente
GIRO, INCLINACAO = 35, -12


def foto(id_):
    """O modelo na pose de descanso, recortado do fundo."""
    geo = json.loads((RECURSOS / f"geckolib/models/entity/{id_}.geo.json").read_text(encoding="utf-8-sig"))
    pele = np.asarray(Image.open(RECURSOS / f"textures/entity/{id_}.png").convert("RGBA")).astype(np.float32)
    clipes = RECURSOS / f"geckolib/animations/entity/{id_}.animation.json"
    nomes = json.loads(clipes.read_text(encoding="utf-8-sig"))["animations"]
    parado = next((n for n in nomes if n.endswith("idle")), "")
    faces = render_geo.faces_do_modelo(geo, render_geo.carregar_animacao(clipes, parado))
    escala = 4 * 640 / max(render_geo.desenhar(faces, pele, GIRO, INCLINACAO, 4, FUNDO, 2, 1).size)
    cor = np.asarray(render_geo.desenhar(faces, pele, GIRO, INCLINACAO, escala, FUNDO, 4, 1).convert("RGB"))
    vazio = (np.abs(cor.astype(int) - FUNDO).sum(2) < 12)
    im = Image.fromarray(np.dstack([cor, np.where(vazio, 0, 255).astype(np.uint8)]), "RGBA")
    return im.crop(im.getchannel("A").getbbox())


def retrato(id_):
    im = foto(id_)
    # o sombreado do jogo escurece os lados: um pouco de luz e cor deixa o retrato na altura das artes
    alfa = im.getchannel("A")
    im = ImageEnhance.Color(ImageEnhance.Brightness(im.convert("RGB")).enhance(1.18)).enhance(1.12).convert("RGBA")
    im.putalpha(alfa)
    miolo = LADO - 2 * CONTORNO
    k = miolo / max(im.size)
    im = im.convert("RGBa").resize((max(1, round(im.width * k)), max(1, round(im.height * k))), Image.LANCZOS).convert("RGBA")
    quadro = Image.new("RGBA", (LADO, LADO), (0, 0, 0, 0))
    # os pés no mesmo chão das artes: a figura encosta em baixo
    quadro.paste(im, ((LADO - im.width) // 2, LADO - CONTORNO - im.height))
    a = np.asarray(quadro.getchannel("A")).astype(float)
    borda = np.zeros_like(a)
    for dy in range(-CONTORNO, CONTORNO + 1):
        for dx in range(-CONTORNO, CONTORNO + 1):
            peso = np.clip(CONTORNO + 0.5 - (dx * dx + dy * dy) ** 0.5, 0, 1)
            if peso > 0:
                borda = np.maximum(borda, np.roll(a, (dy, dx), (0, 1)) * peso)
    fundo = Image.new("RGBA", (LADO, LADO), COR_CONTORNO + (0,))
    fundo.putalpha(Image.fromarray(borda.clip(0, 255).astype(np.uint8)))
    fundo.alpha_composite(quadro)
    return fundo


if __name__ == "__main__":
    SAIDA.mkdir(parents=True, exist_ok=True)
    for modelo in sorted((RECURSOS / "geckolib/models/entity").glob("*.geo.json")):
        id_ = modelo.name.removesuffix(".geo.json")
        if sys.argv[1:] and id_ not in sys.argv[1:]:
            continue
        arquivo = SAIDA / f"{id_}.png"
        if (ICONES / f"{id_}.png").exists():
            arquivo.unlink(missing_ok=True)
            arquivo.with_suffix(".png.mcmeta").unlink(missing_ok=True)
            continue
        retrato(id_).save(arquivo, optimize=True)
        arquivo.with_suffix(".png.mcmeta").write_text(json.dumps({"texture": {"blur": True}}) + "\n", encoding="utf-8")
        print("retrato", id_)
