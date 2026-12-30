#!/usr/bin/env python3
"""Deixa o .jar pronto menor sem mudar nada do que o jogo lê.

    python3 ferramentas/enxugar_jar.py ENTRADA.jar SAIDA.jar

O que ele faz: grava de novo, com um compressor mais caprichado, cada figura, cada construção e cada arquivo. Nenhuma figura perde
cor nem ponto, nenhuma construção perde bloco: no fim ele abre os dois .jar e compara, arquivo por arquivo, o que se lê deles
(a figura ponto a ponto, a construção já aberta, o resto byte a byte). Se algo for diferente, ele não grava nada.

Os arquivos do repositório continuam como estão: isto roda só sobre o .jar. Precisa de `pip install pyoxipng deflate zopfli pillow`.
"""
import concurrent.futures
import gzip
import io
import os
import struct
import sys
import zipfile
import zlib

import deflate
import oxipng
import zopfli.zlib
from PIL import Image

DATA = (0, 0x5821)  # 1.º de janeiro de 2024: a mesma em todos, para o mesmo .jar sair igual toda vez


def figura(dados):
    return oxipng.optimize_from_memory(dados, level=4, strip=oxipng.StripChunks.safe(), deflate=oxipng.Deflaters.libdeflater(12))


def comprimir(dados):
    """O menor jeito de guardar isto num .jar: (método, bytes)."""
    if not dados:
        return 0, dados
    menor = deflate.deflate_compress(dados, 12)
    if len(dados) < 60_000:  # o mais lento só onde ele é rápido
        z = zopfli.zlib.compress(dados)[2:-4]
        menor = min(menor, bytes(z), key=len)
    return (8, bytes(menor)) if len(menor) < len(dados) else (0, dados)


def construcao(dados):
    """Uma construção é um arquivo comprimido dentro do .jar: sai do jeito que ficar menor lá dentro."""
    aberta = gzip.decompress(dados)
    cabeca, pe = b"\x1f\x8b\x08\0\0\0\0\0\0\xff", struct.pack("<II", zlib.crc32(aberta), len(aberta) & 0xFFFFFFFF)
    jeitos = [dados, cabeca + bytes(deflate.deflate_compress(aberta, 12)) + pe]
    if len(aberta) < 200_000:
        jeitos.append(cabeca + bytes(zopfli.zlib.compress(aberta)[2:-4]) + pe)
    for nivel, modo in ((6, zlib.Z_DEFAULT_STRATEGY), (1, zlib.Z_HUFFMAN_ONLY), (0, zlib.Z_DEFAULT_STRATEGY)):
        c = zlib.compressobj(nivel, zlib.DEFLATED, -15, 8, modo)
        jeitos.append(cabeca + c.compress(aberta) + c.flush() + pe)
    return min(((j, *comprimir(j)) for j in jeitos), key=lambda t: len(t[2]))


def enxugar(par):
    nome, dados = par
    if nome.endswith(".nbt") and dados[:2] == b"\x1f\x8b":
        novo, metodo, guardado = construcao(dados)
        return nome, novo, metodo, guardado
    novo = dados
    if nome.endswith(".png"):
        melhor = figura(dados)
        novo = melhor if len(melhor) < len(dados) else dados
    return nome, novo, *comprimir(novo)


def igual(nome, a, b):
    if a == b:
        return True
    if nome.endswith(".nbt"):
        return gzip.decompress(a) == gzip.decompress(b)
    if nome.endswith(".png"):
        x, y = Image.open(io.BytesIO(a)), Image.open(io.BytesIO(b))
        return x.size == y.size and x.convert("RGBA").tobytes() == y.convert("RGBA").tobytes()
    return False


def gravar(prontos):
    fora, indice = io.BytesIO(), io.BytesIO()
    for nome, dados, metodo, guardado in prontos:
        n, crc, onde = nome.encode(), zlib.crc32(dados), fora.tell()
        comum = struct.pack("<HHHHHIIIHH", 20, 0x800, metodo, *DATA, crc, len(guardado), len(dados), len(n), 0)
        fora.write(b"PK\x03\x04" + comum + n + guardado)
        indice.write(b"PK\x01\x02" + struct.pack("<H", 20) + comum + struct.pack("<HHHII", 0, 0, 0, 0, onde) + n)
    onde = fora.tell()
    fora.write(indice.getvalue())
    fora.write(b"PK\x05\x06" + struct.pack("<HHHHIIH", 0, 0, len(prontos), len(prontos), indice.tell(), onde, 0))
    return fora.getvalue()


def main():
    entrada, saida = sys.argv[1:3]
    with zipfile.ZipFile(entrada) as z:
        tudo = [(i.filename, z.read(i)) for i in z.infolist() if not i.is_dir()]
    with concurrent.futures.ProcessPoolExecutor(max(1, min(3, (os.cpu_count() or 2) - 1))) as varios:
        prontos = list(varios.map(enxugar, tudo, chunksize=16))
    novo = gravar(prontos)
    with zipfile.ZipFile(io.BytesIO(novo)) as z:
        if z.testzip() or z.namelist() != [n for n, _ in tudo]:
            sys.exit("o .jar novo não abre direito: nada foi gravado")
        diferentes = [n for n, d in tudo if not igual(n, d, z.read(n))]
    if diferentes:
        sys.exit(f"{len(diferentes)} arquivos ficaram diferentes ({diferentes[:5]}): nada foi gravado")
    with open(saida, "wb") as f:
        f.write(novo)
    antes = os.path.getsize(entrada)
    print(f"{antes / 1e6:.1f} MB viraram {len(novo) / 1e6:.1f} MB; {len(tudo)} arquivos conferidos, todos iguais por dentro")


if __name__ == "__main__":
    main()
