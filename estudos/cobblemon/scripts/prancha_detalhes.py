from PIL import Image, ImageDraw, ImageFont
T = r'C:/Users/rafae/.claude/projects/C--Users-rafae-Desktop-GALETOCRAFT/f66f09a7-240b-4237-b64f-7d28c86830bc/tool-results/mcp-blockbench-blob-'
R = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/'
fic = Image.open(R + 'referencias/002_cocorrego_ficha_galetario.png').convert('RGB')
m = lambda i: Image.open(T + i + '.png')
pares = [
    ("1 rosto de frente", fic.crop((632, 186, 712, 262)), m('1795141924652-2s6b87')),
    ("2 rosto 3/4", fic.crop((830, 920, 1254, 1180)), m('1795141867052-jzeynn')),
    ("3 crista e capuz (3/4 de trás)", fic.crop((930, 186, 1050, 300)), m('1795141831474-xsveln')),
    ("4 peito, gola, símbolo, faixa e nó", fic.crop((600, 240, 740, 345)), m('1795141874086-m1d4d3')),
    ("5 manga e mão", fic.crop((800, 280, 875, 360)), m('1795141831488-lallfg')),
    ("6 barra, calça e patas", fic.crop((585, 330, 760, 392)), m('1795141874110-mvyr5n')),
]
S = 380; f = ImageFont.truetype('arialbd.ttf', 22)
im = Image.new('RGB', ((S * 2 + 30) * 2 + 20, (S + 40) * 3), (238, 238, 238)); d = ImageDraw.Draw(im)


def cola(img, x, y, modo):
    img = img.convert('RGBA'); sc = min(S / img.width, S / img.height)
    img = img.resize((int(img.width * sc), int(img.height * sc)), modo)
    bg = Image.new('RGBA', img.size, (238, 238, 238, 255)); bg.alpha_composite(img)
    im.paste(bg.convert('RGB'), (x + (S - img.width) // 2, y + (S - img.height) // 2))


for k, (t, a, b) in enumerate(pares):
    x = (k % 2) * (S * 2 + 50); y = (k // 2) * (S + 40)
    d.text((x + 6, y + 6), t + "  (ficha | modelo v20)", fill='black', font=f)
    cola(a, x, y + 36, Image.LANCZOS); cola(b, x + S + 10, y + 36, Image.NEAREST)
im.save(R + 'cocorrego/v6/revisao/v20_detalhes.png'); print(im.size)
