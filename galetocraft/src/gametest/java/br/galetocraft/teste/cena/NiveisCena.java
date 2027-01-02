package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.client.GaloRenderer;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.spawn.NiveisDoMato;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Os níveis do mato: quem nasce solto fica perto do nível do Bando, a Lenda é sempre 50 (também a de um mundo antigo) e o nível aparece em
 * cima de quem está na mira, em português e em inglês, de perto e a 20 blocos, e nunca atrás de parede, com F1 ou na Rinha.
 */
public final class NiveisCena implements CenaNoJogo {
	private Palco palco;

	private static GaloEntity g(ServerPlayer p, UUID id) {
		return RinhaNoPalco.achar(p, id);
	}

	/** O que está escrito em cima deste galeto agora, no desenho de verdade (null = nada). */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static String letreiro(Minecraft mc, UUID id) {
		for (Entity e : mc.level.entitiesForRendering())
			if (e.getUUID().equals(id)) {
				final var estado = ((GaloRenderer) mc.getEntityRenderDispatcher().getRenderer(e)).createRenderState(e, 1f);
				final var nome = ((net.minecraft.client.renderer.entity.state.EntityRenderState) estado).nameTag;
				return nome == null ? null : nome.getString();
			}
		return "não está no cliente";
	}

	private String letreiro(UUID id) {
		return palco.noCliente(mc -> letreiro(mc, id));
	}

	private void conhece(String... especies) {
		palco.fazerNoServidor(p -> {
			p.setAttached(Descobertas.TIPO, Descobertas.VAZIA);
			for (String e : especies)
				Descobertas.encontrar(p, DadosGaletocraft.get().especie(e));
		});
		palco.esperar(3);
	}

	/** Um galeto que não sai do lugar, para a mira não escapar. */
	private UUID parado(String especieENivel, double x, double z) {
		final UUID id = RinhaNoPalco.indomado(palco, especieENivel, x, z);
		palco.fazerNoServidor(p -> g(p, id).setNoAi(true));
		return id;
	}

	private void mirar(UUID id, double distancia) {
		RinhaNoPalco.mirar(palco, id, distancia);
		palco.esperar(6);
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		// os letreiros são comparados letra por letra em português; o inglês é visto à parte
		final String lingua = palco.lingua("pt_br");
		nascem();
		naMira();
		desconhecida();
		rival();
		naRinha();
		palco.limpar();
		conhece();
		palco.lingua(lingua);
	}

	private void nascem() {
		palco.bando("cocorrego:90");
		for (int i = 0; i < 40; i++)
			palco.comando("summon galetocraft:taturico " + (i % 8 * 2 - 7.5) + " -60 " + (6.5 + i / 8 * 2));
		palco.esperar(3);
		final List<Integer> niveis = palco.noServidor(p -> Palco.galetos(p).stream().map(g -> g.individuo().nivel()).sorted().toList());
		palco.conferir(niveis.size() == 40 && niveis.getLast() <= 44 && niveis.getFirst() >= 34,
				"com um nível 90 no Bando, 40 Caipiras do mato nascem no alto da faixa deles, de 34 a 44: " + niveis);
		palco.semNinguem();
		palco.bando("cocorrego:20");
		for (int i = 0; i < 20; i++)
			palco.comando("summon galetocraft:taturico " + (i % 8 * 2 - 7.5) + " -60 " + (6.5 + i / 8 * 2));
		palco.esperar(3);
		final List<Integer> iguais = palco.noServidor(p -> Palco.galetos(p).stream().map(g -> g.individuo().nivel()).sorted().toList());
		palco.conferir(iguais.size() == 20 && iguais.getFirst() >= 15 && iguais.getLast() <= 25, "com um nível 20, eles ficam perto do 20: " + iguais);
		palco.semNinguem();

		palco.comando("summon galetocraft:quetzalcoco 0.5 -60 8.5");
		palco.comando("summon galetocraft:quetzalcoco 6.5 -60 8.5 {galeto:{nivel:70}}");
		palco.comando("summon galetocraft:taturico 10.5 -60 8.5 {galeto:{nivel:70}}");
		palco.comando("summon galetocraft:taturico 14.5 -60 8.5 {galeto:{nivel:63},papel:DESPEDIDA}");
		palco.esperar(3);
		palco.conferirIgual(List.of(50, 50, 44, 63), palco.noServidor(p -> Palco.galetos(p).stream().sorted(java.util.Comparator.comparingDouble(Entity::getX)).map(g -> g.individuo().nivel()).toList()),
				"a Lenda nasce no 50, a de um mundo antigo desce do 70 para o 50, o Caipira cabe no 44 e quem está de partida fica como estava");
		palco.semNinguem();
	}

	private void naMira() {
		conhece("taturico");
		final UUID id = parado("taturico:12", 0.5, 12.5);
		mirar(id, 4);
		palco.conferirIgual("Taturico · Nv. 12", letreiro(id), "na mira, de perto");
		palco.foto("1_perto");
		mirar(id, 10);
		palco.foto("1_a_10_blocos");
		mirar(id, 19.5);
		palco.conferirIgual("Taturico · Nv. 12", letreiro(id), "na mira, a 20 blocos");
		palco.foto("1_a_20_blocos");
		mirar(id, 22);
		palco.conferirIgual(null, letreiro(id), "longe demais para desafiar: nada");

		mirar(id, 8);
		palco.fazerNoServidor(p -> g(p, id).individuo().definirNivel(33));
		palco.esperar(4);
		palco.conferirIgual("Taturico · Nv. 33", letreiro(id), "o nível mudou: o letreiro acompanha");
		palco.fazerNoServidor(p -> g(p, id).definirIndividuo(Individuo.novo(DadosGaletocraft.get().especie("taturico"), p.getRandom(), 12)));
		palco.esperar(4);
		palco.conferirIgual("Taturico · Nv. 12", letreiro(id), "trocou o indivíduo: também");
		palco.fazerNoServidor(p -> p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + 40, p.getXRot()));
		palco.esperar(4);
		palco.conferirIgual(null, letreiro(id), "desviou a mira: some");

		// atrás da parede e com a interface escondida
		mirar(id, 8);
		palco.comando("fill -1 -60 9 2 -57 9 minecraft:stone");
		palco.esperar(5);
		palco.conferirIgual(null, letreiro(id), "atrás da parede: nada");
		palco.foto("2_atras_da_parede");
		palco.comando("fill -1 -60 9 2 -57 9 minecraft:air");
		palco.esperar(5);
		palco.conferirIgual("Taturico · Nv. 12", letreiro(id), "sem a parede: volta");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(3);
		palco.conferirIgual(null, letreiro(id), "com a interface escondida (F1): nada");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);

		// de noite, dormindo
		palco.comando("time set midnight");
		palco.fazerNoServidor(p -> g(p, id).setDormindo(true));
		mirar(id, 8);
		palco.conferirIgual("Taturico · Nv. 12", letreiro(id), "dormindo também mostra");
		palco.foto("3_de_noite_dormindo");
		palco.comando("time set noon");

		// etiqueta de nome e cópia
		palco.fazerNoServidor(p -> g(p, id).setCustomName(net.minecraft.network.chat.Component.literal("Bidu")));
		mirar(id, 6);
		palco.conferirIgual("Bidu · Nv. 12", letreiro(id), "com etiqueta, o nome dele");
		palco.fazerNoServidor(p -> g(p, id).definirPapel(Papel.COMPANHIA));
		palco.esperar(4);
		palco.conferirIgual(null, palco.noCliente(mc -> NivelNaMira.alvo()), "cópia do galeto de alguém não mostra nível");
		palco.semNinguem();

		final String antes = palco.lingua("en_us");
		final UUID en = parado("taturico:12", 0.5, 12.5);
		mirar(en, 5);
		palco.conferirIgual("Taturico · Lv. 12", letreiro(en), "em inglês");
		palco.foto("1_en");
		palco.lingua(antes);
		palco.semNinguem();
	}

	private void desconhecida() {
		conhece();
		final UUID id = parado("cocorion:47", 0.5, 12.5);
		mirar(id, 6);
		palco.conferirIgual("??? · Nv. 47", letreiro(id), "espécie que ele ainda não encontrou: só o nível");
		palco.foto("4_desconhecida");
		palco.fazerNoServidor(p -> Descobertas.encontrar(p, DadosGaletocraft.get().especie("cocorion")));
		palco.esperar(4);
		palco.conferir(letreiro(id).endsWith(" · Nv. 47") && !letreiro(id).contains("?"), "encontrou: o nome aparece (" + letreiro(id) + ")");
		palco.semNinguem();
		final UUID lenda = palco.noServidor(p -> {
			final GaloEntity g = GaloEntity.porCopia((ServerLevel) p.level(), "quetzalcoco", Individuo.novo(DadosGaletocraft.get().especie("quetzalcoco"), p.getRandom(), 50), Papel.MATO, new Vec3(0.5, -60, 14.5), 180);
			g.setNoAi(true);
			return g.getUUID();
		});
		mirar(lenda, 9);
		palco.conferirIgual("??? · Nv. 50", letreiro(lenda), "a Lenda, nunca vista");
		palco.foto("4_lenda");
		palco.semNinguem();
	}

	private void rival() {
		conhece("taturico");
		final UUID id = parado("taturico:12", 0.5, 12.5);
		palco.fazerNoServidor(p -> EventosRinha.TERMINOU.invoker().terminou(new EventosRinha.Resultado(p, null, EventosRinha.Fim.DERROTA, List.of(),
				List.of(g(p, id).dadosEspecie()), 12, g(p, id), 5)));
		palco.esperar(4);
		for (int longe : new int[] { 4, 16, 40 }) {
			mirar(id, longe);
			palco.foto("5_rival_a_" + longe);
		}
		palco.conferir(letreiro(id).matches("Taturico, [oa] .* · Nv\\. 13"), "o rival mostra o nome e o nível, de qualquer distância: " + letreiro(id));
		final String antes = palco.lingua("en_us");
		mirar(id, 6);
		palco.conferir(letreiro(id).matches("Taturico the .* · Lv\\. 13"), "em inglês: " + letreiro(id));
		palco.foto("5_rival_en");
		palco.lingua(antes);
		palco.semNinguem();
	}

	private void naRinha() {
		conhece("taturico");
		palco.bando("cocorrego:30");
		final UUID id = parado("taturico:12", 0.5, 12.5), outro = parado("taturico:9", 3.5, 14.5);
		palco.conferir(RinhaNoPalco.lancar(palco, id), "a Rinha abre");
		palco.esperar(10);
		palco.conferir(letreiro(id) == null && letreiro(outro) == null, "na Rinha, nenhum letreiro de nível");
		palco.fazerNoServidor(br.galetocraft.rinha.GerenciadorRinhas::testeEnfraquecerAdversario);
		RinhaNoPalco.ateOFim(palco, 20);
	}
}
