"""Exporta os dados de jogo do banco vigente (Galetocraft.sqlite) para o mod.

Uso:  python -I -X utf8 ferramentas/exportar_dados_jogo.py [caminho/do/Galetocraft.sqlite]

Gera JSON em galetocraft/src/main/resources/galetocraft_dados/ (lidos pelo mod ao iniciar):
  especies.json   23 espécies: número, id, nome, raridade, elementos, atributos no nível 50, peso, passiva, alas, sexo
  elementos.json  matriz 6x6 + relações do Nexo + eficácia final recebida pelo #023
  progressao.json fator de atributo por nível (1..100, frações exatas) e XP total por nível (T(N))
  golpes.json     30 vínculos por espécie (5 originais + 25 aprendíveis): poder, energia, elemento, categoria, efeito
  captura.json    fatores da Pena de Captura (v1258), raridades (v1256) e espera após falha (v1259)

Só LÊ o banco (abre em modo somente leitura). Nunca altera a fonte de verdade.
"""
import json
import sqlite3
import sys
import unicodedata
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
BANCO_PADRAO = Path.home() / "Desktop/Galetocraft_Acervo/base/Galetocraft/Base_Atual/Galetocraft.sqlite"
SAIDA = RAIZ / "galetocraft/src/main/resources/galetocraft_dados"
TEXTOS = RAIZ / "ferramentas/textos_rinha.json"
sys.path.insert(0, str(RAIZ / "ferramentas"))
import balanceamento  # noqa: E402  (grande balanceamento de 29/11: aplicado por cima do banco)
SEM_TEXTO = "Sem descrição textual"
STATUS_NOMES = {"Tonto": "Tontura"}

ATRIBUTOS = {  # nome no banco -> chave no mod
    "HP": "hp",
    "Ataque Físico": "ataque_fisico",
    "Ataque Mágico": "ataque_magico",
    "Defesa Física": "defesa_fisica",
    "Defesa Mágica": "defesa_magica",
    "Velocidade": "velocidade",
}


ELEMENTOS_VALIDOS = {"Fogo", "Água", "Planta", "Terra", "Ar", "Elétrico", "Nexo", "Neutro"}


def id_especie(nome: str) -> str:
    """'Cocórrego' -> 'cocorrego' (o mesmo id dos tipos de entidade do mod)."""
    sem_acento = unicodedata.normalize("NFKD", nome).encode("ascii", "ignore").decode()
    return sem_acento.lower().replace(" ", "_")


def json_ou_nulo(texto):
    if texto is None:
        return None
    try:
        valor = json.loads(texto)
    except (TypeError, ValueError):
        return texto
    return valor


def numero_ou_nulo(texto):
    valor = json_ou_nulo(texto)
    if isinstance(valor, (int, float)) and not isinstance(valor, bool):
        return valor
    return None


def exportar(banco: Path):
    c = sqlite3.connect(f"file:{banco.as_posix()}?mode=ro", uri=True)
    revisao = json.loads(c.execute("select value_json from current_meta where key='revision'").fetchone()[0])
    origem = {"banco": banco.name, "revisao": revisao, "aviso": "Gerado por ferramentas/exportar_dados_jogo.py. Não editar à mão."}

    textos = json.loads(TEXTOS.read_text(encoding="utf-8")) if TEXTOS.exists() else {"golpes": {}, "passivas": {}, "estados": {}}
    nucleo = {r[0]: r for r in c.execute(
        "select id, status_application, status_chance, effect_json, category, element from moves")}

    # ---- espécies ----
    galeria = {r[0]: r for r in c.execute(
        "select numero, ala_principal, ala_secundaria, probabilidade_macho, probabilidade_femea from v_current_galeria")}
    especies = []
    for numero, nome, raridade, elementos, atributos, peso, passiva in c.execute(
            "select numero, nome, raridade, elementos_json, atributos_json, peso_natural_kg, passiva_json "
            "from current_species order by numero"):
        attrs = json.loads(atributos)
        pas = json.loads(passiva)
        g = galeria.get(numero)
        especies.append({
            "numero": numero,
            "id": id_especie(nome),
            "nome": nome,
            "raridade": raridade,
            "elementos": json.loads(elementos),
            "atributos_nivel_50": {ATRIBUTOS[k]: v for k, v in attrs.items()},
            "peso_kg": peso,
            "passiva": pas.get("nome") or pas.get("name") or pas.get("nome_de_catalogo"),
            "passiva_descricao": textos["passivas"].get(str(numero)) or pas.get("efeito") or pas.get("full_rules") or "",
            "ala_principal": g[1] if g else None,
            "ala_secundaria": g[2] if g else None,
            # #023 não tem linha na Galeria (não reproduz): sexo padrão 50/50 da regra galeria_sexo
            "probabilidade_macho": g[3] if g else 0.5,
        })

    # ---- elementos ----
    matriz = {}
    for atk, dfn, mult in c.execute("select attacker_element, defender_element, multiplier from effectiveness"):
        matriz.setdefault(atk, {})[dfn] = mult
    nexo = json.loads(c.execute("select payload_json from current_rules where id='nexo_relacoes'").fetchone()[0])
    for rel in nexo:
        matriz.setdefault(rel["attacker"], {})[rel["defender"]] = rel["multiplier"]
    norma_nexo = json.loads(c.execute("select payload_json from current_rules where id='nexo'").fetchone()[0])["norma_integral"]
    elementos = {
        "_origem": origem,
        "ordem": ["Fogo", "Água", "Planta", "Terra", "Ar", "Elétrico", "Nexo"],
        "matriz": matriz,
        # o #023 tem 3 elementos; a norma do Nexo fixa a eficácia final que ele recebe (não multiplicar de novo)
        "eficacia_final_quetzalcoco": norma_nexo.get("eficacia_final_recebida_quetzacoco"),
    }

    # ---- progressão ----
    niveis = []
    for nivel, num, den, hp_ref in c.execute(
            "select nivel, numerador, denominador, hp_ref from v_gc55_curva_progressao order by nivel"):
        n = nivel - 1
        niveis.append({"nivel": nivel, "numerador": num, "denominador": den,
                       "hp_referencia": hp_ref, "xp_total": n ** 3 + 10 * n ** 2})
    fat_rar, fat_mod = {}, {}
    for rar, fr, mod, fm in c.execute("select raridade, fator_raridade, modalidade, fator_modalidade "
                                      "from v_cocorideo_xp_recompensa_parametros_v1260"):
        fat_rar[rar] = fr
        fat_mod[mod] = fm
    progressao = {
        "_origem": origem,
        "xp_rinha": {
            "formula": "floor((25 + 15*L) * M_raridade * C_desafio * M_modo); C = max(0.25, min(1.50, 1 + 0.03*(L - P))) (v1260)",
            "fator_raridade": fat_rar,
            "fator_modalidade": fat_mod,
        },
        "formula_atributo": "A(L) = A50 * numerador/denominador (curva R5.4; nível 50 = 1, nível 100 = 3/2)",
        "formula_xp_total": "T(N) = (N-1)^3 + 10*(N-1)^2 (v1260)",
        "niveis": niveis,
    }

    # ---- golpes ----
    golpes = []
    for especie, grupo, posicao, id_doc, nome, payload in c.execute(
            "select especie, grupo, posicao, id_documental, nome, payload_json from current_moves "
            "order by especie, grupo desc, posicao"):
        p = json.loads(payload)
        gid = p.get("id_canonico") or id_doc
        n = nucleo.get(gid) or nucleo.get(id_doc)
        estado = STATUS_NOMES.get(n[1], n[1]) if n and n[1] else None
        chance = n[2] if n and n[2] else (p.get("chance_status_nucleo") if estado else None)
        efeito_txt = p.get("efeito_canonico_para_integracao") or ""
        if gid in textos["golpes"]:
            descricao = textos["golpes"][gid]
        elif efeito_txt and SEM_TEXTO not in efeito_txt:
            descricao = efeito_txt
        else:
            cat = (p.get("categoria_normalizada") or "").replace("fisico", "físico").replace("magico", "mágico")
            el = p.get("elemento") if p.get("elemento") in ELEMENTOS_VALIDOS - {"Neutro"} else None
            descricao = f"Golpe {cat}" + (f" de {el}" if el else "") + "."
            if estado and chance:
                descricao += f" {round(chance * 100)}% de chance de causar {estado}."
        golpes.append({
            "especie": especie,
            "grupo": grupo,
            "posicao": posicao,
            "id": p.get("id_canonico") or id_doc,
            "nome": nome,
            # "Sem elemento" e afins viram null (suportes); "Neutro" continua Neutro (1x)
            "elemento": p.get("elemento") if p.get("elemento") in ELEMENTOS_VALIDOS else None,
            "categoria": (p.get("categoria_normalizada") or p.get("categoria_complementada") or "").replace("í", "i") or None,
            "poder": numero_ou_nulo(p.get("poder_json")),
            "energia": numero_ou_nulo(p.get("energia_efetiva_json")),
            "efeito": efeito_txt,
            "descricao": descricao,
            "estado": estado,
            "chance_estado": chance,
            "efeito_nucleo": json.loads(n[3]) if n and n[3] else {},
            "status": p.get("status_consolidacao"),
        })
        balanceamento.aplicar(golpes[-1])

    # ---- captura ----
    pena = [{"nivel": n, "fator_forca": f, "xp_evolucao": xe, "xp_total": xt, "captura_lendarios": bool(l)}
            for n, f, xe, xt, l in c.execute(
                "select nivel_pena, fator_forca, xp_evolucao, xp_total, habilita_captura_lendarios "
                "from v_captura_pena_fatores_vigentes_v1258 order by nivel_pena")]
    modelo = c.execute("select raridade_fatores_json, raridade_xp_base_json, divisor_dificuldade_nivel, "
                       "coeficiente_bonus_hp_rinha, incremento_xp_por_nivel_alvo from captura_parametros_modelo_v1256").fetchone()
    espera = {r[0]: r[1] for r in c.execute("select raridade, espera_segundos from v_current_captura where modalidade='mundo_direto'")}
    captura = {
        "_origem": origem,
        "formula": "forca = R*F (mundo) ou R*F*H*S (rinha); D = 1 + (nivel_alvo-1)/60; P(%) = 100*forca/(forca+D); Lendário exige Pena 5",
        "pena": pena,
        "fator_raridade": json.loads(modelo[0]),
        "xp_base_raridade": json.loads(modelo[1]),
        "divisor_nivel": modelo[2],
        "coeficiente_hp_rinha": modelo[3],
        "xp_por_nivel_alvo": modelo[4],
        "alcance_blocos": 12,
        "espera_falha_segundos": espera,
    }

    SAIDA.mkdir(parents=True, exist_ok=True)
    arquivos = {
        "especies.json": {"_origem": origem, "especies": especies},
        "elementos.json": elementos,
        "progressao.json": progressao,
        "golpes.json": {"_origem": origem, "estados": textos.get("estados", {}), "golpes": golpes},
        "captura.json": captura,
    }
    for nome, dados in arquivos.items():
        (SAIDA / nome).write_text(json.dumps(dados, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"{len(especies)} espécies, {len(golpes)} golpes, {len(niveis)} níveis -> {SAIDA}")


if __name__ == "__main__":
    exportar(Path(sys.argv[1]) if len(sys.argv) > 1 else BANCO_PADRAO)
