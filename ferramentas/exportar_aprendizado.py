"""Exporta como cada espécie aprende os golpes e quem são os Mestres Elementais.

Fontes (só leitura):
  - banco vigente Galetocraft.sqlite, view v_gc54_aprendizado_completo_v1261 (grade oficial v1261:
    'por_nivel' com o nível de cada golpe e 'treinamento_mestre', nível 0 = sentinela);
  - acervo oficial Mestres_Elementais/Galetocraft_Mestres_Elementais_OFICIAL_v1_1.json (os 7 Mestres; qualquer
    Mestre ensina qualquer golpe compartilhado, a especialidade é identidade).
  - golpes assinatura por raridade (banco rev. 3, decisão do criador 21/11): o campo "assinatura" dos originais 3–5
    em current_moves diz se o golpe é exclusivo da espécie (Mítico e acima: os 3; Épico: só o 5º; Comum e Raro:
    nenhum). Os que deixaram de ser exclusivos ("compartilhado_por_elemento") entram no treino com Mestre de toda
    espécie com grade que tenha o elemento do golpe (sem elemento: qualquer espécie, respeitando
    "not_assigned_to_six_initial_species").
Saída: galetocraft/src/main/resources/galetocraft_dados/aprendizado.json
Uso: python -I -X utf8 ferramentas/exportar_aprendizado.py
"""
import json
import sqlite3
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
import sys  # noqa: E402
sys.path.insert(0, str(RAIZ / "ferramentas"))
import balanceamento  # noqa: E402  (grande balanceamento de 29/11: aplicado por cima do banco)
BANCO = Path(r"C:/Users/rafae/Desktop/Galetocraft_Acervo/base/Galetocraft/Base_Atual/Galetocraft.sqlite")
MESTRES = Path(r"C:/Users/rafae/Desktop/Galetocraft_Acervo/acervo/Galetocraft/Mestres_Elementais/Galetocraft_Mestres_Elementais_OFICIAL_v1_1.json")
SAIDA = RAIZ / "galetocraft/src/main/resources/galetocraft_dados/aprendizado.json"

ELENCO = MESTRES.parent / "Galetocraft_Elenco_Provisorio_Mestres_OFICIAL_v1_0.json"
SLUG = {"ME-01": "braseiro", "ME-02": "mare", "ME-03": "verdejar", "ME-04": "cascalho", "ME-05": "ventania",
        "ME-06": "faisca", "ME-07": "terreiro"}
# habitats oficiais traduzidos em biomas do Minecraft (PROVISÓRIO: o banco descreve os lugares, não os biomas)
BIOMAS = {
    "ME-01": ["minecraft:desert", "#minecraft:is_badlands"],
    "ME-02": ["#minecraft:is_river", "#minecraft:is_beach", "minecraft:swamp", "minecraft:mangrove_swamp"],
    "ME-03": ["#minecraft:is_forest", "#minecraft:is_jungle"],
    "ME-04": ["#minecraft:is_mountain", "minecraft:stony_shore", "minecraft:windswept_gravelly_hills"],
    "ME-05": ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "#minecraft:is_hill"],
    "ME-06": ["minecraft:windswept_hills", "minecraft:savanna_plateau", "minecraft:windswept_savanna", "minecraft:stony_peaks"],
    "ME-07": ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:savanna", "minecraft:meadow"],
}
GOLPES = RAIZ / "galetocraft/src/main/resources/galetocraft_dados/golpes.json"

con = sqlite3.connect(f"file:{BANCO.as_posix()}?mode=ro", uri=True)
# dados de cada golpe: originais pelo golpes.json (com textos para iniciantes), compartilhados G001–G144 pelo catálogo
por_id = {}
for gp in json.loads(GOLPES.read_text(encoding="utf-8"))["golpes"]:
    por_id.setdefault(gp["id"], gp)
# assinatura e compartilhamento de cada golpe original (posições 3–5), pelo banco
assinatura, liberados = {}, []
for esp, gid, pl in con.execute("select especie, id_documental, payload_json from current_moves "
                                "where grupo = 'original' and posicao >= 3 order by especie, posicao"):
    d = json.loads(pl)
    assinatura[gid] = bool(d.get("assinatura"))
    if d.get("compartilhado_por_elemento"):
        liberados.append((esp, gid, d))
elementos = {n: json.loads(e) for n, e in con.execute("select numero, elementos_json from current_species")}
CATEGORIA = {"mágico": "magico", "magico": "magico", "físico": "fisico", "fisico": "fisico", "suporte": "suporte"}

def dados_golpe(gid):
    if gid in por_id:
        gp = por_id[gid]
        return {"elemento": gp["elemento"], "categoria": gp["categoria"], "poder": gp["poder"], "energia": gp["energia"],
                "descricao": gp.get("descricao") or gp.get("efeito"), "efeito": gp.get("efeito"),
                "estado": gp.get("estado"), "chance_estado": gp.get("chance_estado"), "efeito_nucleo": gp.get("efeito_nucleo") or {},
                "exclusivo": assinatura.get(gid, False), **({"banco": gp["banco"]} if gp.get("banco") else {})}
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

def limpar_nome(nome):
    """Tira a marca de revisão do banco no fim do nome ("Manto de Cinza Viva v2" -> "Manto de Cinza Viva")."""
    import re
    return re.sub(r"\s+v\d+$", "", nome or "")


especies = {}
for num, nivel, gid, nome, metodo, status in con.execute(
        "select especie_num, nivel, move_id, nome, metodo, status from v_gc54_aprendizado_completo_v1261 "
        "where status = 'oficial' order by especie_num, metodo, nivel, nome"):
    item = balanceamento.aplicar({"id": gid, "nome": limpar_nome(nome), **dados_golpe(gid)})
    if metodo == "por_nivel":
        item["metodo"] = "nivel"
        item["nivel"] = nivel
    else:
        item["metodo"] = "mestre"
    especies.setdefault(str(num), []).append(item)

# golpes que deixaram de ser assinatura: o Mestre ensina a quem tem o elemento do golpe
novos = 0
for num_txt, lista in especies.items():
    num = int(num_txt)
    ja = {i["id"] for i in lista}
    for dono, gid, payload in liberados:
        if dono == num or gid in ja:
            continue
        dg = dados_golpe(gid)
        el = dg.get("elemento")
        nucleo = str(payload.get("efeito_json_nucleo") or "")
        if el in (None, "Neutro"):
            if "not_assigned_to_six_initial_species" in nucleo and num <= 6:
                continue
        elif el not in elementos.get(num, []):
            continue
        lista.append(balanceamento.aplicar({"id": gid, "nome": limpar_nome(por_id[gid]["nome"]), **dg, "metodo": "mestre"}))
        ja.add(gid)
        novos += 1
print(novos, "vínculos de Mestre novos (golpes que deixaram de ser assinatura)")

m = json.loads(MESTRES.read_text(encoding="utf-8"))
elenco = json.loads(ELENCO.read_text(encoding="utf-8"))
parceiros = {x["master"]: [int(s["number"]) for s in x["species"]] for x in elenco["elemental_masters"]}
mestres = [{"id": x["id"], "slug": SLUG[x["id"]], "nome": x["name"], "titulo": x["title"], "elemento": x["specialty"],
            "fala": x["dialogue"], "visual": x["visual"], "estrutura": x["structure"], "habitats": x["habitats"],
            "biomas": BIOMAS[x["id"]], "parceiros": parceiros.get(x["name"], [])} for x in m["masters"]]

dados = {
    "_origem": "Banco vigente rev. 3 (v_gc54_aprendizado_completo_v1261, grade v1261; assinatura por raridade em "
               "current_moves) + Mestres Elementais OFICIAL v1.1. Cada Mestre só ensina golpes do próprio elemento, e o do Terreiro os que não têm elemento; "
               "golpes que deixaram de ser assinatura entram no treino de quem tem o elemento deles.",
    "mestres": mestres,
    "especies": especies,
}
SAIDA.write_text(json.dumps(dados, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
print(len(especies), "espécies;", sum(len(v) for v in especies.values()), "vínculos;", len(mestres), "mestres:",
      ", ".join(f"{x['nome']} ({x['elemento']})" for x in mestres))
