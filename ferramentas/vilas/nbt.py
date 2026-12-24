"""NBT mínimo, só com o Python: lê e escreve os .nbt de estrutura (gzip). A mesma entrada dá sempre os mesmos bytes."""
import gzip
import io
import struct


class Byte(int):
    pass


class Longo(int):
    pass


class Duplo(float):
    pass


def _tipo(v):
    if isinstance(v, (bool, Byte)):
        return 1
    if isinstance(v, Longo):
        return 4
    if isinstance(v, int):
        return 3
    if isinstance(v, Duplo):
        return 6
    if isinstance(v, float):
        return 5
    if isinstance(v, str):
        return 8
    if isinstance(v, (list, tuple)):
        return 9
    if isinstance(v, dict):
        return 10
    raise TypeError(type(v))


def _texto(s):
    b = s.encode("utf-8")
    assert "\0" not in s and all(ord(c) < 0x10000 for c in s)
    return struct.pack(">H", len(b)) + b


NUMEROS = {1: ">b", 3: ">i", 4: ">q", 5: ">f", 6: ">d"}


def _carga(v):
    t = _tipo(v)
    if t in NUMEROS:
        return struct.pack(NUMEROS[t], v)
    if t == 8:
        return _texto(v)
    if t == 9:
        tipos = {_tipo(x) for x in v}
        assert len(tipos) <= 1, ("lista misturada", tipos)
        return struct.pack(">bi", tipos.pop() if tipos else 0, len(v)) + b"".join(_carga(x) for x in v)
    return b"".join(struct.pack(">b", _tipo(x)) + _texto(k) + _carga(x) for k, x in v.items()) + b"\0"


def escrever(raiz):
    return gzip.compress(b"\x0a" + _texto("") + _carga(raiz), 9, mtime=0)


def _ler(f, t):
    def r(fmt):
        return struct.unpack(">" + fmt, f.read(struct.calcsize(">" + fmt)))[0]

    if t in (1, 2, 3, 4, 5, 6):
        return r({1: "b", 2: "h", 3: "i", 4: "q", 5: "f", 6: "d"}[t])
    if t in (7, 11, 12):
        tam, letra = {7: (1, "b"), 11: (4, "i"), 12: (8, "q")}[t]
        n = r("i")
        return list(struct.unpack(">%d%s" % (n, letra), f.read(tam * n)))
    if t == 8:
        return f.read(r("H")).decode("utf-8", "surrogatepass")
    if t == 9:
        tt, n = r("b"), r("i")
        return [_ler(f, tt) for _ in range(n)]
    if t == 10:
        d = {}
        while tt := r("b"):
            k = f.read(r("H")).decode("utf-8", "surrogatepass")
            d[k] = _ler(f, tt)
        return d
    raise ValueError(t)


def ler(dados):
    f = io.BytesIO(gzip.decompress(dados))
    assert f.read(1) == b"\x0a"
    f.read(struct.unpack(">H", f.read(2))[0])
    return _ler(f, 10)
