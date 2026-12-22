"""Esporocó: prancha ficha | modelo nas 4 vistas.
Uso: python prancha_x_ficha.py <nome> <frente> <lado> <costas> <3-4> [anterior_frente anterior_lado anterior_costas anterior_34]
Os argumentos das vistas são os identificadores dos renders do Blockbench (mcp-blockbench-blob-<id>.png)."""
import sys
from PIL import Image, ImageDraw, ImageFont

T = r'C:/Users/rafae/.claude/projects/C--Users-rafae-Desktop-GALETOCRAFT/f66f09a7-240b-4237-b64f-7d28c86830bc/tool-results/mcp-blockbench-blob-'
R = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/'
nome = sys.argv[1]
novos = sys.argv[2:6]
antigos = sys.argv[6:10] if len(sys.argv) >= 10 else None
FUNDO = (238, 238, 238)


def limpa(i):
    img = Image.open(T + i + '.png').convert('RGBA')
    px = img.load(); w, h = img.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if abs(r - 238) < 4 and abs(g - 238) < 4 and abs(b - 238) < 4: px[x, y] = (0, 0, 0, 0)
    return img.crop(img.getbbox())


fic = Image.open(R + 'referencias/003_esporoco_ficha_galetario.png').convert('RGB')
recortes = [("frente", (596, 152, 772, 432)), ("lado", (786, 152, 1024, 432)), ("costas", (1022, 152, 1254, 432)), ("3/4", (0, 130, 650, 960))]
S = 420
ncol = 3 if antigos else 2
f = ImageFont.truetype('arialbd.ttf', 22)
im = Image.new('RGB', (S * ncol + 10 * (ncol + 1), (S + 40) * 4), FUNDO); d = ImageDraw.Draw(im)


def cola(img, x, y, modo):
    img = img.convert('RGBA'); sc = min(S / img.width, S / img.height)
    img = img.resize((max(1, int(img.width * sc)), max(1, int(img.height * sc))), modo)
    bg = Image.new('RGBA', img.size, FUNDO + (255,)); bg.alpha_composite(img)
    im.paste(bg.convert('RGB'), (x + (S - img.width) // 2, y + (S - img.height) // 2))


for k, (t, box) in enumerate(recortes):
    y = k * (S + 40)
    titulo = t + ":   ficha   |   " + (("anterior   |   " + nome) if antigos else nome)
    d.text((10, y + 8), titulo, fill='black', font=f)
    cola(fic.crop(box), 10, y + 38, Image.LANCZOS)
    c = 1
    if antigos:
        cola(limpa(antigos[k]), 10 + (S + 10), y + 38, Image.NEAREST); c = 2
    cola(limpa(novos[k]), 10 + c * (S + 10), y + 38, Image.NEAREST)
saida = R + 'esporoco/v6/revisao/' + nome + '_x_ficha.png'
im.save(saida); print(saida, im.size)
