"""Exporta como cada espécie aprende os golpes e quem são os Mestres Elementais.

Fontes (só leitura):
  - banco vigente Galetocraft.sqlite, view v_gc54_aprendizado_completo_v1261 (grade oficial v1261:
    'por_nivel' com o nível de cada golpe e 'treinamento_mestre', nível 0 = sentinela);
  - acervo oficial Mestres_Elementais/Galetocraft_Mestres_Elementais_OFICIAL_v1_1.json (os 7 Mestres; qualquer
    Mestre ensina qualquer golpe compartilhado, a especialidade é identidade).
Saída: galetocraft/src/main/resources/galetocraft_dados/aprendizado.json
Uso: python -I -X utf8 ferramentas/exportar_aprendizado.py
"""
import json
import sqlite3
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
BANCO = Path(r"C:/Users/rafae/Desktop/Galetocraft_Acervo/base/Galetocraft/Base_Atual/Galetocraft.sqlite")
MESTRES = Path(r"C:/Users/rafae/Desktop/Galetocraft_Acervo/acervo/Galetocraft/Mestres_Elementais/Galetocraft_Mestres_Elementais_OFICIAL_v1_1.json")
SAIDA = RAIZ / "galetocraft/src/main/resources/galetocraft_dados/aprendizado.json"

GOLPES = RAIZ / "galetocraft/src/main/resources/galetocraft_dados/golpes.json"

con = sqlite3.connect(f"file:{BANCO.as_posix()}?mode=ro", uri=True)
# dados de cada golpe: originais pelo golpes.json (com textos para iniciantes), compartilhados G001–G144 pelo catálogo
por_id = {}
for gp in json.loads(GOLPES.read_text(encoding="utf-8"))["golpes"]:
    por_id.setdefault(gp["id"], gp)
CATEGORIA = {"mágico": "magico", "magico": "magico", "físico": "fisico", "fisico": "fisico", "suporte": "suporte"}

def dados_golpe(gid):
    if gid in por_id:
        gp = por_id[gid]
        return {"elemento": gp["elemento"], "categoria": gp["categoria"], "poder": gp["poder"], "energia": gp["energia"],
                "descricao": gp.get("descricao") or gp.get("efeito"), "efeito": gp.get("efeito"),
                "estado": gp.get("estado"), "chance_estado": gp.get("chance_estado"), "efeito_nucleo": gp.get("efeito_nucleo") or {},
                "exclusivo": gp["grupo"] == "original" and gp["posicao"] == 5 and not gid.startswith("G")}
    row = con.execute("select category, element, power, energy_cost, effect_json, status_application, status_chance "
                      "from moves where id = ?", (gid,)).fetchone()
    if row is None:
        return {}
    cat, el, poder, energia, efeito, estado, chance = row
    nucleo = {}
    try:
        nucleo = json.loads(efeito or "{}")
    except ValueError:
        pass
    desc = nucleo.get("descricao_aprovada")
    return {"elemento": el or "Neutro", "categoria": CATEGORIA.get((cat or "").lower(), "suporte"), "poder": poder,
            "energia": energia, "descricao": desc, "efeito": desc, "estado": {"Tonto": "Tontura"}.get(estado, estado),
            "chance_estado": chance, "efeito_nucleo": nucleo, "exclusivo": False}

especies = {}
for num, nivel, gid, nome, metodo, status in con.execute(
        "select especie_num, nivel, move_id, nome, metodo, status from v_gc54_aprendizado_completo_v1261 "
        "where status = 'oficial' order by especie_num, metodo, nivel, nome"):
    item = {"id": gid, "nome": nome, **dados_golpe(gid)}
    if metodo == "por_nivel":
        item["metodo"] = "nivel"
        item["nivel"] = nivel
    else:
        item["metodo"] = "mestre"
    especies.setdefault(str(num), []).append(item)

m = json.loads(MESTRES.read_text(encoding="utf-8"))
mestres = [{"nome": x["name"], "titulo": x["title"], "elemento": x["specialty"]} for x in m["masters"]]

dados = {
    "_origem": "Banco vigente (v_gc54_aprendizado_completo_v1261, grade v1261) + Mestres Elementais OFICIAL v1.1. "
               "Qualquer Mestre ensina qualquer golpe compartilhado; hereditários não entram no treino.",
    "mestres": mestres,
    "especies": especies,
}
SAIDA.write_text(json.dumps(dados, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
print(len(especies), "espécies;", sum(len(v) for v in especies.values()), "vínculos;", len(mestres), "mestres:",
      ", ".join(f"{x['nome']} ({x['elemento']})" for x in mestres))
