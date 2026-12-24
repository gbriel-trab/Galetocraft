package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rival.Rivais;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Rival de topete do começo ao fim: perder cria o rival (um só, um nível a mais), os outros não mexem com ele, perder de novo
 * não muda nada, vencer faz ele baixar a crista e a Pena pega com certeza com o apelido, e a rixa acaba quando ele morre, é
 * capturado ou o prazo passa (também com o lugar descarregado).
 */
public final class RivalCena implements CenaNoJogo {
	private Palco palco;

	private static GaloEntity g(ServerPlayer p, UUID id) {
		return RinhaNoPalco.achar(p, id);
	}

	private Papel papel(UUID id) {
		return palco.noServidor(p -> g(p, id) == null ? null : g(p, id).papel());
	}

	private int nivel(UUID id) {
		return palco.noServidor(p -> g(p, id) == null ? -1 : g(p, id).individuo().nivel());
	}

	/** A Rinha contra este indomado acabou assim, sem lutar (para montar o palco depressa). */
	private void acabou(UUID id, EventosRinha.Fim fim) {
		palco.fazerNoServidor(p -> acabou(p, g(p, id), fim));
		palco.esperar(3);
	}

	private static void acabou(ServerPlayer jogador, GaloEntity g, EventosRinha.Fim fim) {
		EventosRinha.TERMINOU.invoker().terminou(new EventosRinha.Resultado(jogador, null, fim, List.of(), List.of(g.dadosEspecie()),
				g.individuo().nivel(), g, 5));
	}

	private static ServerPlayer zeca(ServerPlayer p) {
		return FakePlayer.get((net.minecraft.server.level.ServerLevel) p.level(), new GameProfile(UUID.nameUUIDFromBytes("zeca".getBytes()), "Zeca"));
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		nasce();
		revanche();
		dosOutros();
		lenda();
		prazos();
	}

	/** Perder de verdade para um indomado: ele vira o rival. */
	private void nasce() {
		palco.bando("axococo:2");
		final UUID id = RinhaNoPalco.indomado(palco, "taturico:30", 0.5, 6.5);
		palco.conferir(RinhaNoPalco.lancar(palco, id), "a Rinha contra o indomado abre");
		palco.conferir(RinhaNoPalco.ateOFim(palco, 20) >= 0, "a Rinha acaba");
		palco.esperar(5);
		palco.conferirIgual(Papel.RIVAL, papel(id), "perdeu: o indomado virou rival");
		palco.conferir(MapaCena.noMapa(palco, "rival"), "o lugar da revanche entra no mapa");
		palco.conferirIgual(31, nivel(id), "o rival subiu um nível");
		palco.conferir(palco.noServidor(p -> {
			final GaloEntity g = g(p, id);
			// qual apelido depende de quantos rivais as cenas de antes já criaram neste mundo
			return Rivais.ehRival(g, p) && g.hasCustomName() && g.isCustomNameVisible() && g.isPersistenceRequired() && g.hasHome()
					&& Rivais.apelidoDe(g).startsWith("#") && g.getCustomName().getString().matches("Taturico(, [oa] | the )\\p{Lu}.*");
		}), "tem nome à vista, não some sozinho e tem um lugar: " + palco.noServidor(p -> g(p, id).getCustomName().getString()));
		palco.foto("1_nasceu");
		RinhaNoPalco.mirar(palco, id, 4);
		palco.esperar(10);
		palco.foto("1_de_perto");

		// de longe: o nome continua legível (o jogador voa um pouco para ver por cima)
		for (int longe : new int[] { 16, 32, 50 }) {
			RinhaNoPalco.mirar(palco, id, longe);
			palco.esperar(12);
			palco.foto("1_a_" + longe + "_blocos");
		}

		// passeia, mas não sai do lugar; e canta de tempos em tempos
		RinhaNoPalco.mirar(palco, id, 6);
		final double[] casa = palco.noServidor(p -> {
			final var b = g(p, id).getHomePosition();
			return new double[] { b.getX() + 0.5, b.getZ() + 0.5 };
		});
		double maisLonge = 0;
		int falta = palco.noServidor(p -> Rivais.cantaEm(g(p, id))), cantos = 0;
		for (int i = 0; i < 1100; i += 5) {
			RinhaNoPalco.mirar(palco, id, 0); // acompanha com os olhos: fora da vista, o corpo dele não é animado
			palco.esperar(3);
			maisLonge = Math.max(maisLonge, palco.noServidor(p -> Math.hypot(g(p, id).getX() - casa[0], g(p, id).getZ() - casa[1])));
			final int agora = palco.noServidor(p -> Rivais.cantaEm(g(p, id)));
			if (agora > falta) { // acabou de cantar: o próximo canto ficou para mais tarde
				cantos++;
				palco.conferir(palco.esperarAte(5, () -> palco.noCliente(mc -> cantando(mc, id))), "o canto " + cantos + " mexe o corpo dele");
				if (cantos == 1) {
					RinhaNoPalco.mirar(palco, id, 4);
					palco.esperar(6);
					palco.foto("1_canta");
				}
			}
			falta = agora;
		}
		palco.conferir(maisLonge <= Rivais.PASSEIO + 1.5, "em 55 segundos ficou a até " + maisLonge + " blocos do lugar");
		palco.conferir(cantos >= 2 && cantos <= 4, "cantou de tempos em tempos (" + cantos + " vezes em 55 segundos)");
		this.rival = id;

		// um por jogador: perder para outro indomado não cria outro rival
		final UUID outro = RinhaNoPalco.indomado(palco, "vagalo:20", 6.5, 3.5);
		acabou(outro, EventosRinha.Fim.DERROTA);
		palco.conferirIgual(Papel.MATO, papel(outro), "enquanto o primeiro espera, o segundo indomado continua do mato");
		palco.conferirIgual(20, nivel(outro), "e não sobe de nível");
		palco.fazerNoServidor(p -> g(p, outro).discard());
	}

	private UUID rival;

	/** O canto de corpo inteiro ou o de quem anda está tocando no computador do jogador. */
	private static boolean cantando(net.minecraft.client.Minecraft mc, UUID id) {
		for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering())
			if (e.getUUID().equals(id) && e instanceof GaloEntity g)
				return g.getAnimatableInstanceCache().getManagerForId(g.getId()).getAnimationControllers().values().stream()
						.anyMatch(c -> c.isPlayingTriggeredAnimation() && c.getCurrentRawAnimation() != null
								&& c.getCurrentRawAnimation().getAnimationStages().get(0).animationName().contains(".cant"));
		return false;
	}

	/** Perder a revanche não muda nada; vencer faz ele baixar a crista, e a Pena pega na primeira. */
	private void revanche() {
		final UUID id = rival;
		palco.conferir(RinhaNoPalco.lancar(palco, id), "o dono da rixa pode desafiar o rival");
		palco.esperar(2);
		palco.foto("2_revanche_abertura");
		palco.conferir(palco.noCliente(mc -> ((br.galetocraft.client.tela.TelaRinha) mc.screen).estado().getAsJsonObject("adv").get("nomeCompleto").getAsString())
				.startsWith("Taturico"), "o cartão do adversário traz o nome completo");
		palco.conferir(RinhaNoPalco.ateOFim(palco, 20) >= 0, "a revanche perdida acaba");
		palco.esperar(5);
		palco.conferirIgual(Papel.RIVAL, papel(id), "perdeu a revanche: ele continua rival");
		palco.conferirIgual(31, nivel(id), "sem subir de novo");

		palco.bando("cocorrego:60");
		palco.comando("advancement revoke @p everything"); // a cena da caderneta, no mesmo mundo, marca todas
		palco.conferir(RinhaNoPalco.lancar(palco, id), "segunda revanche");
		RinhaNoPalco.vez(palco);
		palco.foto("2_revanche_cartao");
		palco.fazerNoServidor(br.galetocraft.rinha.GerenciadorRinhas::testeEnfraquecerAdversario);
		palco.conferir(RinhaNoPalco.ateOFim(palco, 20) >= 0, "a revanche vencida acaba");
		palco.conferirIgual(Papel.RIVAL_VENCIDO, papel(id), "venceu: o rival baixou a crista e ficou");
		palco.conferir(!MapaCena.noMapa(palco, "rival"), "não há mais revanche a marcar no mapa");
		palco.conferir(Ponteiro.feita(palco, br.galetocraft.meta.Caderneta.Meta.REVANCHE), "a caderneta marca a revanche");
		palco.foto("3_vencido_na_hora");
		palco.conferir(palco.noServidor(p -> Rivais.ehRival(g(p, id), p) && Rivais.entregue(g(p, id), p) && !g(p, id).desafiavel()), "entregue à Pena, sem mais luta");
		palco.fazerNoServidor(p -> {
			final GaloEntity g = g(p, id);
			g.setYRot(180);
			g.setYBodyRot(180);
			g.setYHeadRot(180);
		});
		RinhaNoPalco.mirar(palco, id, 3.5);
		palco.esperar(30);
		palco.foto("3_vencido");
		final var antes = palco.noServidor(p -> g(p, id).position());
		palco.contexto.getInput().pressKey(br.galetocraft.client.GaletocraftClient.TECLA_LANCAR);
		palco.esperar(5);
		palco.conferirIgual("nenhuma", palco.tela(), "desafiar de novo só dá um aviso");
		palco.foto("3_ja_baixou");

		// o nome que a Torcida gritou por ter vencido o rival
		palco.conferir(palco.esperarAte(260, () -> palco.tela().equals("TelaNome")), "vencer o rival rende um nome");
		palco.esperar(10);
		palco.foto("3_torcida_grita");
		palco.contexto.getInput().pressKey(256);
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc fecha a oferta");
		palco.conferir(palco.noServidor(p -> g(p, id).position().distanceTo(antes)) < 0.2, "não fugiu nem passeou");

		// livre para ter outro rival, mesmo com este esperando a Pena
		final UUID outro = RinhaNoPalco.indomado(palco, "vagalo:20", 8.5, 8.5);
		acabou(outro, EventosRinha.Fim.DERROTA);
		palco.conferirIgual(Papel.RIVAL, papel(outro), "a rixa acabou: outra derrota cria outro rival");
		palco.conferir(palco.noServidor(p -> !Rivais.apelidoDe(g(p, outro)).equals(Rivais.apelidoDe(g(p, id)))),
				"com outro apelido: " + palco.noServidor(p -> g(p, outro).getCustomName().getString()));

		// a Pena pega na primeira (a chance normal é de uns poucos por cento)
		final String apelido = palco.noServidor(p -> Rivais.apelidoDe(g(p, id)));
		palco.fazerNoServidor(p -> {
			g(p, id).individuo().definirNivel(100);
			p.setAttached(PenaDoJogador.TIPO, 0L);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItens.PENA_CAPTURA));
		});
		RinhaNoPalco.mirar(palco, id, 3.5);
		palco.esperar(3);
		PenaNoPalco.sorte(palco, false); // com ele de crista baixa, nem a sorte ruim atrapalha
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(20);
		palco.foto("4_na_pena");
		PenaNoPalco.resultado(palco);
		PenaNoPalco.sorte(palco, null);
		palco.foto("4_capturado");
		palco.conferir(palco.noServidor(p -> g(p, id) == null), "a Pena pegou na primeira");
		final EquipeTreinador.Guardado novo = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().filter(x -> x.especie().equals("taturico")).findFirst().orElse(null));
		palco.conferir(novo != null && apelido.startsWith("#") && novo.memoria().apelido().equals(apelido) && novo.memoria().nomeOferecido() && novo.memoria().dia() >= 0,
				"veio com o apelido de rival: " + (novo == null ? "ninguém" : novo.memoria()));
		palco.conferirIgual(Papel.RIVAL, papel(outro), "o outro rival continua à espera");
		palco.comando("kill @e[type=galetocraft:vagalo]");
		palco.esperar(30);
	}

	/** O rival de outro jogador: nem Rinha nem Pena, só um aviso. */
	private void dosOutros() {
		palco.limpar();
		palco.bando("cocorrego:60");
		final UUID id = RinhaNoPalco.indomado(palco, "axococo:12", 0.5, 6.5);
		palco.fazerNoServidor(p -> acabou(zeca(p), g(p, id), EventosRinha.Fim.DERROTA));
		palco.esperar(3);
		palco.conferirIgual(Papel.RIVAL, papel(id), "o rival de Zeca");
		palco.conferir(palco.noServidor(p -> Rivais.ehRival(g(p, id), zeca(p)) && !Rivais.ehRival(g(p, id), p)), "é rival de Zeca, não meu");
		palco.conferir(!RinhaNoPalco.lancar(palco, id), "não posso desafiar o rival de Zeca");
		palco.foto("5_de_zeca_rinha");
		palco.fazerNoServidor(p -> {
			p.setAttached(PenaDoJogador.TIPO, 10_000_000L);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItens.PENA_CAPTURA));
		});
		palco.conferir(!PenaNoPalco.usar(palco, id, true), "a Pena nem tenta o rival dos outros");
		palco.foto("5_de_zeca_pena");
		palco.conferirIgual(Papel.RIVAL, papel(id), "e ele continua lá");
		// a minha rixa é outra: posso ter o meu rival ao mesmo tempo
		final UUID meu = RinhaNoPalco.indomado(palco, "vagalo:20", 6.5, 3.5);
		acabou(meu, EventosRinha.Fim.DERROTA);
		palco.conferirIgual(Papel.RIVAL, papel(meu), "cada jogador tem o seu");
		// de crista baixa, ele espera a Pena de Zeca
		palco.fazerNoServidor(p -> acabou(zeca(p), g(p, id), EventosRinha.Fim.VITORIA));
		palco.esperar(3);
		palco.conferirIgual(Papel.RIVAL_VENCIDO, papel(id), "Zeca venceu a revanche");
		palco.conferir(palco.noServidor(p -> !Rivais.entregue(g(p, id), p) && Rivais.barrarPena(p, g(p, id)) && Rivais.barrarRinha(p, g(p, id))), "só a Pena de Zeca pega");
		// a Pena antes da revanche tem a chance normal; pegou, a rixa está resolvida
		palco.fazerNoServidor(p -> p.teleportTo(g(p, meu).getX(), g(p, meu).getY(), g(p, meu).getZ() - 3));
		palco.conferir(PenaNoPalco.usar(palco, meu, true), "a Pena tenta o meu rival, mesmo antes da revanche");
		palco.conferir(palco.noServidor(p -> g(p, meu) == null && EquipeTreinador.de(p).equipe().stream().anyMatch(x -> x.especie().equals("vagalo")
				&& !x.memoria().apelido().isEmpty())), "capturado antes da revanche, também leva o apelido");
		final UUID depois = RinhaNoPalco.indomado(palco, "taturico:20", 3.5, 3.5);
		acabou(depois, EventosRinha.Fim.DERROTA);
		palco.conferirIgual(Papel.RIVAL, papel(depois), "capturado o rival, a rixa acabou");
		// morto por fora: livre também
		palco.comando("kill @e[type=galetocraft:taturico]");
		palco.esperar(30);
		final UUID mais = RinhaNoPalco.indomado(palco, "taturico:20", 3.5, 3.5);
		acabou(mais, EventosRinha.Fim.DERROTA);
		palco.conferirIgual(Papel.RIVAL, papel(mais), "morto o rival, a rixa acabou");
	}

	/** Lenda no mato a Pena não pega; de crista baixa, vem com certeza, até com a Pena 1. Ela fica cravada no 80, e no teto do mato o rival não sobe. */
	private void lenda() {
		palco.limpar();
		palco.esperar(30);
		palco.bando("cocorrego:60");
		final UUID id = RinhaNoPalco.indomado(palco, "quetzalcoco:80", 0.5, 7.5);
		acabou(id, EventosRinha.Fim.DERROTA);
		palco.conferirIgual(80, nivel(id), "a Lenda que venceu fica cravada no 80");
		RinhaNoPalco.mirar(palco, id, 7);
		palco.esperar(20);
		palco.foto("6_lenda_rival");
		palco.fazerNoServidor(p -> {
			p.setAttached(PenaDoJogador.TIPO, 10_000_000L);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItens.PENA_CAPTURA));
		});
		palco.conferir(!PenaNoPalco.usar(palco, id, true) && papel(id) == Papel.RIVAL, "no mato, nem a Pena 5 tenta a Lenda");
		palco.fazerNoServidor(p -> p.setAttached(PenaDoJogador.TIPO, 0L));
		acabou(id, EventosRinha.Fim.VITORIA);
		RinhaNoPalco.mirar(palco, id, 6);
		palco.esperar(30);
		palco.foto("6_lenda_vencida");
		palco.conferir(PenaNoPalco.usar(palco, id, false), "de crista baixa, a Pena 1 já tenta");
		palco.conferir(palco.noServidor(p -> g(p, id) == null && EquipeTreinador.de(p).equipe().stream().anyMatch(x -> x.especie().equals("quetzalcoco"))),
				"e a Lenda vem na primeira, mesmo sem sorte");
	}

	/** Três dias à espera e um dia de crista baixa, com o lugar carregado e descarregado. */
	private void prazos() {
		palco.limpar();
		palco.bando("cocorrego:60");
		palco.comando("time set noon");
		final UUID id = RinhaNoPalco.indomado(palco, "taturico:20", 0.5, 6.5);
		acabou(id, EventosRinha.Fim.DERROTA);
		// longe e de volta antes do prazo: continua lá, com nome, lugar e papel
		viajar();
		palco.conferir(palco.noServidor(p -> g(p, id) == null), "o lugar descarregou");
		final UUID longe = RinhaNoPalco.indomado(palco, "vagalo:20", 600.5, 606.5);
		acabou(longe, EventosRinha.Fim.DERROTA);
		palco.conferirIgual(Papel.MATO, papel(longe), "mesmo descarregado, ele ainda espera: nada de outro rival");
		palco.comando("time add 48000");
		voltar(id);
		palco.conferir(palco.noServidor(p -> g(p, id) != null && g(p, id).papel() == Papel.RIVAL && Rivais.ehRival(g(p, id), p) && g(p, id).hasHome()
				&& g(p, id).hasCustomName() && g(p, id).isPersistenceRequired()), "dois dias depois, continua à espera");
		palco.foto("7_dois_dias_depois");
		palco.comando("time add 24000");
		palco.conferir(palco.esperarAte(60, () -> papel(id) == Papel.DESPEDIDA), "no terceiro dia ele desiste");
		palco.esperar(15);
		palco.foto("7_cansou");
		palco.conferir(palco.esperarAte(260, () -> palco.noServidor(p -> g(p, id) == null)), "e some no mato");

		// vencido o prazo com o lugar descarregado: some ao carregar, e a rixa já tinha acabado antes
		final UUID b = RinhaNoPalco.indomado(palco, "taturico:20", 0.5, 6.5);
		acabou(b, EventosRinha.Fim.DERROTA);
		palco.conferirIgual(Papel.RIVAL, papel(b), "novo rival depois do prazo do primeiro");
		viajar();
		palco.comando("time add 72000");
		final UUID c = RinhaNoPalco.indomado(palco, "vagalo:20", 600.5, 606.5);
		acabou(c, EventosRinha.Fim.DERROTA);
		palco.conferirIgual(Papel.RIVAL, papel(c), "prazo vencido: o jogador já pode ter outro, longe dali");
		voltar(null);
		palco.conferir(palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(40)).isEmpty()), "ao carregar, o rival vencido pelo tempo some");

		// de crista baixa, ele espera um dia
		final UUID d = RinhaNoPalco.indomado(palco, "axococo:20", 0.5, 6.5);
		palco.fazerNoServidor(p -> acabou(zeca(p), g(p, d), EventosRinha.Fim.DERROTA));
		palco.fazerNoServidor(p -> acabou(zeca(p), g(p, d), EventosRinha.Fim.VITORIA));
		palco.comando("time add 23000");
		palco.esperar(40);
		palco.conferirIgual(Papel.RIVAL_VENCIDO, papel(d), "quase um dia depois, ainda espera a Pena");
		palco.comando("time add 1000");
		palco.conferir(palco.esperarAte(60, () -> papel(d) == Papel.DESPEDIDA), "passado um dia, volta para o mato");

		// o rival que ficou à espera longe dali também sai: quem tem rixa não ganha outra, e a próxima cena conta com isso
		viajar();
		palco.esperarAte(400, () -> papel(c) != null);
		palco.fazerNoServidor(p -> g(p, c).discard());
		voltar(null);
		palco.comando("time set noon");
	}

	/** Vai para longe até o lugar do rival descarregar. */
	private void viajar() {
		palco.comando("tp @p 600.5 -60 600.5 0 0");
		palco.esperarAte(400, () -> palco.noServidor(p -> !p.level().areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(0, 0))));
		palco.esperar(20);
	}

	private void voltar(UUID id) {
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperarAte(400, () -> palco.noServidor(p -> p.level().areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(0, 0)) && (id == null || g(p, id) != null)));
		palco.esperar(20);
	}
}
