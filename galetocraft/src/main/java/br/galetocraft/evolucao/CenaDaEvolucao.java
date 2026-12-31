package br.galetocraft.evolucao;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.trabalho.companheiro.AoLado;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A evolução acontecendo no mundo: o pequeno pula para a frente da pessoa, acende, as penas fecham em volta dele, estouram, e o adulto está
 * no lugar dele. O adulto comemora e fica andando com a pessoa, ou volta para o Bando se já havia outro solto. O desenho é de quem vê
 * ({@code client.evolucao}); aqui ficam os corpos, o relógio e a troca de verdade, que só acontece no estouro.
 */
final class CenaDaEvolucao {
	/** Quando ele acende, quando estoura e quando acaba, em ticks. */
	static final int ACENDE = 14, ESTOURA = 86, ACABA = ESTOURA + 70;
	/** Longe assim da pessoa, a cena não tem quem a veja. */
	private static final double LONGE = 32;

	private static final Map<UUID, CenaDaEvolucao> CENAS = new HashMap<>();

	private final UUID galeto;
	private final String para;
	/** Ele fica andando com a pessoa no fim? */
	private final boolean fica;
	private final float cresce;
	private GaloEntity corpo;
	private int t;
	private @Nullable Guardado adulto;

	private CenaDaEvolucao(UUID galeto, String para, GaloEntity corpo, boolean fica, float cresce) {
		this.galeto = galeto;
		this.para = para;
		this.corpo = corpo;
		this.fica = fica;
		this.cresce = cresce;
	}

	static boolean corre(ServerPlayer p) {
		return CENAS.containsKey(p.getUUID());
	}

	static boolean evoluindo(ServerPlayer p, UUID galeto) {
		final CenaDaEvolucao c = CENAS.get(p.getUUID());
		return c != null && c.galeto.equals(galeto);
	}

	/** O corpo de quem está evoluindo com esta pessoa agora (null = ninguém). */
	static @Nullable GaloEntity corpo(ServerPlayer p) {
		final CenaDaEvolucao c = CENAS.get(p.getUUID());
		return c == null ? null : c.corpo;
	}

	static void limpar() {
		CENAS.clear();
	}

	private static EntityDimensions tamanho(String especie) {
		return BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(especie)).getDimensions();
	}

	/** Devolve false se não há onde pôr nem o pequeno. */
	static boolean comecar(ServerPlayer p, Guardado g) {
		final Especie para = Evolucao.adulta(g);
		final EntityDimensions agora = tamanho(g.especie()), depois = tamanho(para.id());
		final UUID fora = ColoEMontaria.quemEstaFora(p);
		final GaloEntity solto = g.id().equals(fora) ? ColoEMontaria.corpo(p) : null;
		final Vec3 de = solto != null ? solto.position() : p.getEyePosition().add(Vec3.directionFromRotation(20, p.getYRot() + 40).scale(0.6));
		Vec3 onde = lugar(p, depois, depois.height());
		if (onde == null)
			onde = lugar(p, agora, depois.height());
		if (onde == null)
			onde = p.position();
		if (g.id().equals(fora))
			ColoEMontaria.deixou(p, g.id());
		final GaloEntity corpo = GaloEntity.porCopia(p.level(), g.especie(), g.individuo(), Papel.COMPANHIA, onde, giro(onde, p.position()));
		if (corpo == null)
			return false;
		parado(corpo);
		ColoEMontaria.pularParaArena(corpo, de);
		final CenaDaEvolucao c = new CenaDaEvolucao(g.id(), para.id(), corpo, fora == null || fora.equals(g.id()), depois.height() / agora.height());
		CENAS.put(p.getUUID(), c);
		corpo.cantar();
		return true;
	}

	private static float giro(Vec3 de, Vec3 para) {
		return (float) Math.toDegrees(Math.atan2(de.x - para.x, para.z - de.z));
	}

	private static void parado(GaloEntity corpo) {
		corpo.setInvulnerable(true);
		corpo.clearHome();
		corpo.guiar(true);
		corpo.getNavigation().stop();
	}

	/** Um chão na frente da pessoa em que este tamanho cabe, de preferência no meio da vista dela e longe o bastante para o adulto ({@code alto}) aparecer inteiro. */
	private static @Nullable Vec3 lugar(ServerPlayer p, EntityDimensions tamanho, float alto) {
		final ServerLevel mundo = p.level();
		final double perto = 2.2 + alto * 0.95;
		for (double longe : new double[] { perto, perto + 1, perto * 0.75, perto * 0.5 })
			for (int lado : new int[] { 0, 20, -20, 45, -45, 80, -80, 180 })
				for (int dy : new int[] { 0, 1, -1, 2, -2, -3 }) {
					final Vec3 q = p.position().add(Vec3.directionFromRotation(0, p.getYRot() + lado).scale(longe));
					final BlockPos b = BlockPos.containing(q.x, p.getY() + dy, q.z);
					final double chao = mundo.getBlockFloorHeight(b);
					final Vec3 onde = new Vec3(q.x, b.getY() + (Double.isFinite(chao) ? Math.max(0, chao) : 0), q.z);
					if (Double.isFinite(chao) && chao > -1e-3 && chao < 1 && mundo.getFluidState(b).isEmpty() && mundo.noCollision(tamanho.makeBoundingBox(onde).deflate(1e-3)))
						return onde;
				}
		return null;
	}

	static void tick(MinecraftServer s) {
		if (CENAS.isEmpty())
			return;
		for (Map.Entry<UUID, CenaDaEvolucao> e : new ArrayList<>(CENAS.entrySet())) {
			final ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
			if (p == null || !e.getValue().viver(p))
				CENAS.remove(e.getKey(), e.getValue());
		}
	}

	/** Saiu do mundo no meio, ou uma Rinha vai começar: ele termina de evoluir já. */
	static void apressar(ServerPlayer p) {
		final CenaDaEvolucao c = CENAS.remove(p.getUUID());
		if (c != null)
			c.jaFoi(p);
	}

	/** Um tick. Devolve false quando acabou. */
	private boolean viver(ServerPlayer p) {
		if (corpo.isRemoved() || !p.isAlive() || p.level() != corpo.level() || p.distanceToSqr(corpo) > LONGE * LONGE || GerenciadorRinhas.emRinha(p)) {
			jaFoi(p);
			return false;
		}
		t++;
		if (t == ACENDE)
			mandar(p, new Evolucao.Comecou(corpo.getId(), para, ESTOURA - ACENDE, cresce), null);
		if (t < ESTOURA) {
			corpo.getLookControl().setLookAt(p, 30, 30);
			return true;
		}
		if (t == ESTOURA)
			return estourar(p);
		if (t < ACABA) {
			corpo.getLookControl().setLookAt(p, 20, 20);
			return true;
		}
		final Guardado noBando = EquipeTreinador.de(p).equipe().stream().filter(g -> g.id().equals(galeto)).findFirst().orElse(null);
		if (fica && noBando != null && ColoEMontaria.quemEstaFora(p) == null)
			ColoEMontaria.assumirAoLado(p, noBando, corpo);
		else {
			AoLado.penas(corpo);
			corpo.discard();
		}
		return false;
	}

	/** O pequeno some e o grande está no lugar dele: é aqui que a troca vale. */
	private boolean estourar(ServerPlayer p) {
		final Guardado antes = EquipeTreinador.de(p).achar(galeto);
		final List<String> golpes = antes == null || !Evolucao.pronto(antes) ? List.of() : Evolucao.novos(antes).stream().map(Aprendizado.Item::id).toList();
		adulto = Evolucao.virar(p, galeto);
		if (adulto == null) { // trocou de dono no meio: a cena se desfaz
			AoLado.penas(corpo);
			corpo.discard();
			return false;
		}
		final GaloEntity novo = GaloEntity.porCopia(p.level(), adulto.especie(), adulto.individuo(), Papel.COMPANHIA, corpo.position(), corpo.yBodyRot);
		final int antigo = corpo.getId();
		corpo.discard();
		if (novo == null)
			return false;
		corpo = novo;
		parado(corpo);
		ColoEMontaria.comNome(corpo, adulto);
		mandar(p, new Evolucao.Virou(corpo.getId(), antigo, cresce, "", adulto.especie(), List.of()),
				new Evolucao.Virou(corpo.getId(), antigo, cresce, Apelidos.nome(antes).getString(), adulto.especie(), golpes));
		corpo.comemorarVitoria();
		Vozes.cantar(corpo);
		return true;
	}

	/** A cena parou no meio, mas a pessoa já tinha dito que sim: ele vira do mesmo jeito. */
	private void jaFoi(ServerPlayer p) {
		if (!corpo.isRemoved())
			corpo.discard();
		if (adulto == null)
			adulto = Evolucao.virar(p, galeto);
	}

	private void mandar(ServerPlayer dono, CustomPacketPayload aosOutros, @Nullable CustomPacketPayload aoDono) {
		final List<ServerPlayer> todos = new ArrayList<>(PlayerLookup.around(dono.level(), corpo.position(), 64));
		if (!todos.contains(dono))
			todos.add(dono);
		for (ServerPlayer q : todos) {
			final CustomPacketPayload este = q == dono && aoDono != null ? aoDono : aosOutros;
			if (ServerPlayNetworking.canSend(q, este.type()))
				ServerPlayNetworking.send(q, este);
		}
	}
}
