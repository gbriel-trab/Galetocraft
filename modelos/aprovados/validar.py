"""Confere, sem escrever, os modelos do Galetário. Requer apenas Python 3.9+."""
from pathlib import Path
import hashlib
import json
import struct
import sys

RAIZ = Path(__file__).resolve().parent

def exige(valor, mensagem):
    if not valor:
        raise ValueError(mensagem)

def ler(info):
    nome = info["arquivo"]
    caminho = (RAIZ / nome).resolve()
    exige(RAIZ in caminho.parents, "Arquivo fora da pasta de entrega")
    dados = caminho.read_bytes()
    exige(len(dados) == info["bytes"], "Tamanho incorreto em " + nome)
    exige(hashlib.sha256(dados).hexdigest() == info["sha256"], "SHA-256 divergente em " + nome)
    return dados

def verificar(m):
    fontes, recursos = m["modelos"], m["recursos"]
    exige(set(fontes) == {"blockbench","glb"}, "Modelos incompletos")
    exige(set(recursos) == {"geometria","animacoes","textura","mascara"}, "Recursos incompletos")
    arquivos = {k:ler(v) for k,v in {**fontes,**recursos}.items()}
    for item in recursos.values():
        rel = item["arquivo"]
        exige(rel.startswith("recursos/"), rel)
        exige(item["destino_sugerido"].startswith("src/main/resources/assets/galetocraft/") and Path(rel).name == Path(item["destino_sugerido"]).name, rel)
    bb = json.loads(arquivos["blockbench"])
    exige(bb["model_identifier"] == m["id"], "Identificador do editor divergente")
    geo = json.loads(arquivos["geometria"])["minecraft:geometry"][0]
    exige(geo["description"]["identifier"] == m["identificador_geometria"], "Identificador de geometria divergente")
    ossos = {b["name"] for b in geo["bones"]}
    exige(len(ossos) == m["ossos"] == len(geo["bones"]), "Ossos divergentes")
    exige(all(b.get("parent") is None or b["parent"] in ossos for b in geo["bones"]), "Osso sem pai válido")
    exige(sum(len(b.get("cubes",[])) for b in geo["bones"]) == len(bb["elements"]) == m["pecas"], "Geometria divergente")
    anim = json.loads(arquivos["animacoes"])["animations"]
    exige(set(anim) == set(m["clipes"]) == {x["name"] for x in bb["animations"]}, "Clipes divergentes")
    for clip in anim.values():
        exige(set(clip.get("bones",{})) <= ossos, "Animação referencia osso ausente")
    for chave in ["textura","mascara"]:
        png = arquivos[chave]
        exige(png[:8] == b"\x89PNG\r\n\x1a\n" and list(struct.unpack(">II",png[16:24])) == m["textura_px"], "PNG incompatível")
    glb = arquivos["glb"]
    exige(struct.unpack("<4sII",glb[:12]) == (b"glTF",2,len(glb)), "Cabeçalho GLB incorreto")
    doc = json.loads(glb[20:20+int.from_bytes(glb[12:16],"little")])
    exige({t["name"].split(".")[-1] for t in doc["animations"]} == {t.split(".")[-1] for t in anim}, "GLB com animações divergentes")
    return len(anim)

def main():
    d = json.loads((RAIZ / "manifesto.json").read_bytes())
    lista = d["modelos"]
    exige([m["numero"] for m in lista] == [f"{i:03d}" for i in range(1,25)], "Numeração incompleta")
    exige(len({m["id"] for m in lista}) == d["total"] == 24, "Identificador repetido")
    destinos = [r["destino_sugerido"] for m in lista for r in m["recursos"].values()]
    exige(len(set(destinos)) == d["total_recursos"] == 96, "Destino duplicado")
    exige(len({item["arquivo"] for m in lista for grupo in ("modelos","recursos") for item in m[grupo].values()}) == 144, "Arquivos repetidos")
    erros = 0
    total = 0
    for m in lista:
        desc = f'#{m["numero"]} {m["nome"]} {m["versao"]}'
        try:
            n = verificar(m)
        except (ValueError, KeyError, OSError, TypeError, IndexError, struct.error) as e:
            print(f"FALHA  {desc}  {e}", file=sys.stderr)
            erros += 1
            continue
        print(f"OK  {desc}  {n} clipes")
        total += n
    exige(erros == 0, f"Falha em {erros} modelos")
    exige(total == d["total_clipes"] == 182, "Total de clipes divergente")
    print(f"OK  24 espécies | 24 BBMODEL | 24 GLB | 96 recursos | {total} clipes | 144 SHA-256")
if __name__ == "__main__":
    try:
        main()
    except (ValueError, KeyError, OSError) as erro:
        sys.exit(str(erro))
