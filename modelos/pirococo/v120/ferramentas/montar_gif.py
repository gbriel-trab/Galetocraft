"""Monta um GIF dos quadros revisao/gif3/<pre>_NN.png (GIF_QUADROS no Blockbench).

uso: python -I montar_gif.py <pre> <segundos do laço> [saida.gif]
"""
import sys
from pathlib import Path
from PIL import Image

AQUI = Path(__file__).resolve().parent.parent / 'revisao'


def main():
    pre, L = sys.argv[1], float(sys.argv[2])
    saida = Path(sys.argv[3]) if len(sys.argv) > 3 else AQUI / f'pirococo_{pre}.gif'
    qs = sorted((AQUI / 'gif3').glob(f'{pre}_[0-9][0-9].png'))
    ims = [Image.open(q).convert('RGB') for q in qs]
    dur = round(L * 1000 / len(ims))
    pal = [im.convert('P', palette=Image.ADAPTIVE, colors=255) for im in ims]
    pal[0].save(saida, save_all=True, append_images=pal[1:], duration=dur, loop=0, disposal=2)
    print(saida.name, len(ims), 'quadros', dur, 'ms')


if __name__ == '__main__':
    main()
