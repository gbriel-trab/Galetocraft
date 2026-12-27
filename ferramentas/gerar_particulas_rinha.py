"""Partículas do fim da Rinha, em pixel art: as estrelas de quem caiu e as penas que voam quando ele se sacode.

Saída (galetocraft/src/main/resources/assets/galetocraft):
    textures/particle/estrela_tonta.png   16x16, estrela dourada do bico
    textures/particle/pena_solta.png      16x16, pena em tons de branco (o jogo pinta com a cor da espécie)
    particles/<nome>.json                 qual textura cada partícula usa

Para mudar um desenho, mude o mapa de letras (cada letra é uma cor da paleta) e rode de novo.

Uso: python3 ferramentas/gerar_particulas_rinha.py [--previa arquivo.png]   (a prévia mostra os desenhos ampliados)
"""
import json
import sys
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft"

DESENHOS = {
    "estrela_tonta": ({"o": "#8A4A10", "s": "#E8911C", "y": "#FFC93C", "l": "#FFE88A", "w": "#FFFDEB"}, """
        ................
        .......oo.......
        .......oo.......
        ......owlo......
        ......owlo......
        .....owllyo.....
        .oooowwllyyoooo.
        .owwwwlllyyyyso.
        ..owllllyyyyso..
        ...ollllyyyso...
        ....olllyyyo....
        ....ollyyyso....
        ...olllyyyyso...
        ...ollyoosyso...
        ..olyoo..oosso..
        ..ooo......ooo..
    """),
    "pena_solta": ({"w": "#FFFFFF", "c": "#E6E6E6", "h": "#C4C4C4", "e": "#9C9C9C", "t": "#7E7E7E"}, """
        ................
        ..........www...
        ........wwwwcw..
        .......wwwwcwc..
        ......wwwwchww..
        ......wwwchwwc..
        .....wwwchwwcc..
        .....wwchwwcc...
        ....wwwhwwcce...
        ....wwhwwcce....
        ....wchwcce.....
        ....wheccc......
        ....heee........
        ...tt...........
        ..tt............
        ..t.............
    """),
}


def desenhar(paleta, mapa):
    linhas = [l.strip() for l in mapa.strip().splitlines()]
    assert len(linhas) == 16 and all(len(l) == 16 for l in linhas), [len(l) for l in linhas]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, linha in enumerate(linhas):
        for x, letra in enumerate(linha):
            if letra != ".":
                c = paleta[letra].lstrip("#")
                img.putpixel((x, y), tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,))
    return img


def main():
    feitos = {nome: desenhar(*d) for nome, d in DESENHOS.items()}
    if "--previa" in sys.argv:
        folha = Image.new("RGB", (len(feitos) * 260, 260), (96, 120, 84))
        for i, img in enumerate(feitos.values()):
            grande = img.resize((240, 240), Image.Resampling.NEAREST)
            folha.paste(grande, (i * 260 + 10, 10), grande)
            folha.paste(img, (i * 260 + 238, 238), img)
        folha.save(sys.argv[sys.argv.index("--previa") + 1])
        return
    for nome, img in feitos.items():
        (ASSETS / "textures/particle").mkdir(parents=True, exist_ok=True)
        (ASSETS / "particles").mkdir(parents=True, exist_ok=True)
        img.save(ASSETS / f"textures/particle/{nome}.png")
        (ASSETS / f"particles/{nome}.json").write_text(json.dumps({"textures": [f"galetocraft:{nome}"]}, indent=2) + "\n", encoding="utf-8")
    print(f"{len(feitos)} partículas")


if __name__ == "__main__":
    main()
