from PIL import Image, ImageDraw, ImageFont
T = r'C:/Users/rafae/.claude/projects/C--Users-rafae-Desktop-GALETOCRAFT/f66f09a7-240b-4237-b64f-7d28c86830bc/tool-results/mcp-blockbench-blob-'
OUT = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/v5/revisao/estudo_escala_no_jogo.png'


def limpa(i):
    img = Image.open(T + i + '.png').convert('RGBA')
    px = img.load(); w, h = img.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if r > 245 and g > 245 and b > 245: px[x, y] = (0, 0, 0, 0)
    return img.crop(img.getbbox())


# (nome, imagem, escala no jogo relativa ao render, blocos, unidades, texels por pixel do Minecraft, cubos)
M = 1.0
itens = [
    ("Cocórrego v17 (o nosso)", '1795136499076-ld6ij6', 0.463 * 2, 2.75, 95, 2.16, 92),
    ("Pirococó r57 (aprovado)", '1795136483670-h5dtrw', 0.568, 2.04, 57.5, 1.76, 155),
    ("Empoleon", '1795136456437-scv1cm', 0.80, 2.60, 52, 1.25, 106),
    ("Snorlax", '1795136466308-ycfye7', 1.00, 3.62, 58, 1.00, 63),
    ("Emboar", '1795136465355-2l4yfv', 1.15, 3.04, 42.3, 0.87, 106),
    ("Hariyama", '1795136464372-6afnp7', 1.30, 2.44, 30, 0.77, 50),
]
CW, CH = 600, 560
f = ImageFont.truetype('arialbd.ttf', 24); f2 = ImageFont.truetype('arial.ttf', 20)
im = Image.new('RGB', (CW * 3, CH * 2 + 70), (238, 238, 238)); d = ImageDraw.Draw(im)
d.text((12, 10), "Todos no tamanho que têm DENTRO DO JOGO (mesma régua de blocos). Repare no tamanho do pixel de cada um.", fill=(150, 20, 20), font=f)
for k, (nome, i, esc, blocos, u, dens, cubos) in enumerate(itens):
    img = limpa(i)
    s = esc * M
    img = img.resize((max(1, round(img.width * s)), max(1, round(img.height * s))), Image.NEAREST)
    cx = (k % 3) * CW; cy = 60 + (k // 3) * CH
    d.text((cx + 12, cy + 4), nome, fill='black', font=f)
    d.text((cx + 12, cy + 34), "%.1f blocos  |  modelo com %s unidades  |  %d cubos" % (blocos, ('%g' % u), cubos), fill=(40, 40, 40), font=f2)
    cor = (170, 20, 20) if dens > 1.8 else (20, 110, 40)
    d.text((cx + 12, cy + 60), "%.2f pixel de textura por pixel do Minecraft" % dens, fill=cor, font=f2)
    im.paste(img, (cx + (CW - img.width) // 2, cy + CH - 12 - img.height), img)
im.save(OUT); print(im.size)
