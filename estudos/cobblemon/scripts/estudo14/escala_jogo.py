"""Corpo inteiro na ESCALA DO JOGO: todos com o mesmo nº de pixels de tela por pixel do Minecraft (1/16 de bloco),
alinhados pelo chão, com régua de blocos. É o que o jogador vê. É a prancha do portão nº 1 (escala) da skill galeto-3d.

Uso (de dentro desta pasta, com COBBLEMON_EXTRAIDO e E14_SAIDA apontados; ver comum.py):

  python escala_jogo.py <lista> <saida.png> [zoom] [giro inclinação]
      [--rascunho RÓTULO GEO PNG BLOCOS] [--anim RÓTULO ARQUIVO NOME]

  <lista>     nomes separados por vírgula, na ordem em que aparecem: um dos 5 oficiais (cocorak, cocorion, pirococo,
              cocorrego, esporoco), um modelo do Cobblemon (blaziken, staraptor…) ou o RÓTULO de um rascunho
  --rascunho  um modelo que ainda não está no mod: rótulo, geo.json, png e a altura decidida no jogo, em blocos
              (pode repetir para comparar duas versões)
  --anim      põe o rascunho na pose de uma animação (arquivo e nome, ex.: animation.cocorion.idle)

Exemplo (galeto novo de 2 blocos ao lado de duas aves do Cobblemon e de um oficial):

  python escala_jogo.py staraptor,novo,blaziken,cocorrego escala.png 6 \
      --rascunho novo ../../../../modelos/x/v1/saida/x.geo.json ../../../../modelos/x/v1/saida/x.png 2.0

A prancha tem render do Cobblemon: fica em E14_SAIDA, nunca no repositório.
"""
import argparse
import glob
import json
import os

import numpy as np
from PIL import Image, ImageDraw

from comum import COB, NOSSOS, SAIDA, carregar, cob, fonte, nosso, render
from medir_divergencia import ESCALA_NOSSA, cantos, cubos


def altura_u(m):
    geo, _, an = carregar(m, pose=True)
    cs, _ = cubos(geo, an)
    ys = np.vstack([cantos(c) for c in cs])[:, 1]
    return float(ys.max() - min(0.0, ys.min()))


def escala_de(m):
    if m.get("blocos"):
        return m["blocos"] * 16 / altura_u(m)
    if m["nosso"]:
        return ESCALA_NOSSA[m["id"]]
    sp = glob.glob(os.path.join(COB, "S", "**", m["id"] + ".json"), recursive=True)
    return json.load(open(sp[0], encoding="utf-8")).get("baseScale", 1.0) if sp else 1.0


ap = argparse.ArgumentParser(description="Prancha de escala do jogo")
ap.add_argument("lista")
ap.add_argument("saida")
ap.add_argument("zoom", nargs="?", type=float, default=6.0)
ap.add_argument("giro", nargs="?", type=float, default=30.0)
ap.add_argument("inclinacao", nargs="?", type=float, default=-12.0)
ap.add_argument("--rascunho", nargs=4, action="append", default=[], metavar=("ROTULO", "GEO", "PNG", "BLOCOS"))
ap.add_argument("--anim", nargs=3, action="append", default=[], metavar=("ROTULO", "ARQUIVO", "NOME"))
a = ap.parse_args()

rasc = {}
for rot, geo, png, blocos in a.rascunho:
    rasc[rot] = dict(id=rot, nome=rot, nosso=True, geo=geo, png=png, anim=None, idle=None, blocos=float(blocos))
for rot, arq, nome in a.anim:
    rasc[rot].update(anim=arq, idle=nome)

k = a.zoom
ims = []
for n in a.lista.split(","):
    m = rasc[n] if n in rasc else (nosso(n) if n in NOSSOS else cob(n))
    e = escala_de(m)
    im = render(m, a.giro, a.inclinacao, k * e)
    tipo = "RASCUNHO " if n in rasc else ("NOSSO " if m["nosso"] else "cobblemon ")
    ims.append((im, tipo + n, "%.2f texel por pixel do jogo" % (1 / e)))
H = max(i.height for i, _, _ in ims) + 60
W = sum(i.width for i, _, _ in ims) + 12 * (len(ims) + 1) + 40
out = Image.new("RGB", (W, H), (235, 235, 230))
d = ImageDraw.Draw(out)
chao = H - 14
# régua de blocos
for b in range(0, 6):
    y = chao - int(b * 16 * k)
    if y < 40:
        break
    d.line([(30, y), (W, y)], fill=(205, 205, 200), width=1)
    d.text((2, y - 14), "%d bl" % b, fill=(90, 90, 90), font=fonte(12))
x = 44
for im, r1, r2 in ims:
    out.paste(im, (x, chao - im.height + 10))
    d.text((x, 4), r1, fill=(20, 20, 20), font=fonte(13))
    d.text((x, 22), r2, fill=(150, 30, 30) if float(r2.split()[0].replace(",", ".")) > 1.67 else (60, 60, 60), font=fonte(12))
    x += im.width + 12
out.save(os.path.join(SAIDA, a.saida))
print("ok", out.size, os.path.join(SAIDA, a.saida))
