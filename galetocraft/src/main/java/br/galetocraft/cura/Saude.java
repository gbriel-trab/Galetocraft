package br.galetocraft.cura;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Atributo;
import br.galetocraft.rinha.EventosRinha;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * O Vigor que cada galeto do Bando traz da última luta no mato. Ele volta sozinho, devagar; o {@link CuradorBlock}, uma noite de sono
 * e a Caixa o enchem na hora. Só as lutas do mato e do rival cansam: as marcadas (Mestre, Copa, amigo) começam com todo mundo inteiro.
 *
 * <p>Guarda-se só quem está machucado, com a hora em que ele ficou assim: o que ele já recuperou é uma conta, e nada roda por tique.
 */
public final class Saude {
	/** Quantos tiques leva para voltar 1% do Vigor: do zero ao cheio são cinco minutos. */
	public static final int TICKS_POR_PONTO = 60;
	/** Abaixo disto, em %, ele está dormindo de cansaço e não entra na luta. */
	public static final int ACORDA = 20;

	/** @param vigor quanto ele tinha ao sair da luta, em % @param hora a hora do mundo em que foi isso */
	record Ferida(int vigor, long hora) {
		static final Codec<Ferida> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("vigor", 100).forGetter(Ferida::vigor),
				Codec.LONG.optionalFieldOf("hora", 0L).forGetter(Ferida::hora)).apply(i, Ferida::new));

		int agora(long hora) {
			return (int) Math.clamp(this.vigor + Math.max(0, hora - this.hora) / TICKS_POR_PONTO, 0, 100);
		}
	}

	private static final Codec<Map<UUID, Ferida>> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Ferida.CODEC);
	private static final AttachmentType<Map<UUID, Ferida>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("saude"),
			b -> b.persistent(CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodec(CODEC), AttachmentSyncPredicate.targetOnly()));

	private Saude() {}

	public static void registrar() {
		EventosRinha.TERMINOU.register(r -> {
			if (r.desafio() == null)
				anotar(r.jogador(), r.sobra().vigor());
		});
		EntitySleepEvents.STOP_SLEEPING.register((quem, onde) -> {
			// quem só deitou e levantou não descansou: a noite tem de ter passado
			if (quem instanceof ServerPlayer p && p.level().getDayTime() % 24000 < 1000)
				curar(p);
		});
	}

	/** Quanto Vigor este galeto tem agora, em %. */
	public static int agora(Player p, UUID galeto) {
		final Ferida f = p.getAttachedOrElse(TIPO, Map.<UUID, Ferida>of()).get(galeto);
		return f == null ? 100 : f.agora(p.level().getGameTime());
	}

	/** Cansado demais para lutar. */
	public static boolean dorme(Player p, UUID galeto) {
		return agora(p, galeto) < ACORDA;
	}

	/** Alguém do Bando não está inteiro. */
	public static boolean alguemFerido(Player p) {
		return EquipeTreinador.de(p).equipe().stream().anyMatch(g -> agora(p, g.id()) < 100);
	}

	/** Em quantos tiques acorda o primeiro dos que dormem; 0 se já há alguém de pé. */
	public static int acordaEm(Player p) {
		return EquipeTreinador.de(p).equipe().stream().mapToInt(g -> Math.max(0, ACORDA - agora(p, g.id())) * TICKS_POR_PONTO).min().orElse(0);
	}

	/** Todo o Bando inteiro de novo. */
	public static void curar(ServerPlayer p) {
		if (p.hasAttached(TIPO))
			p.setAttached(TIPO, null);
	}

	/** Uma luta do mato acabou: o Vigor em pontos com que cada um saiu. */
	private static void anotar(ServerPlayer p, Map<UUID, Integer> vigor) {
		final long hora = p.level().getGameTime();
		final Map<UUID, Ferida> m = new HashMap<>();
		for (Guardado g : EquipeTreinador.de(p).equipe()) {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			final Integer hp = vigor.get(g.id());
			final int fica = hp == null || e == null ? agora(p, g.id()) : porcento(hp, g.individuo().atributo(e, Atributo.HP));
			if (fica < 100)
				m.put(g.id(), new Ferida(fica, hora));
		}
		p.setAttached(TIPO, m.isEmpty() ? null : Map.copyOf(m));
	}

	/** Os pontos em %, de 0 a 100. Quem ainda está de pé tem pelo menos 1%, e um arranhão (ou um nível que subiu) não conta. */
	static int porcento(int hp, int hpMax) {
		final int p = hp <= 0 ? 0 : Math.max(1, Math.round(100f * hp / Math.max(1, hpMax)));
		return p >= 95 ? 100 : p;
	}

	/** Quem foi para a Caixa volta inteiro: aqui só fica quem está no Bando. */
	public static void soOBando(ServerPlayer p) {
		final Map<UUID, Ferida> m = p.getAttachedOrElse(TIPO, Map.of());
		final Map<UUID, Ferida> ficam = new HashMap<>(m);
		ficam.keySet().removeIf(id -> EquipeTreinador.de(p).equipe().stream().noneMatch(g -> g.id().equals(id)));
		if (ficam.size() < m.size())
			p.setAttached(TIPO, ficam.isEmpty() ? null : Map.copyOf(ficam));
	}

	/** Para as cenas: este galeto fica com este Vigor, em %. */
	public static void testeFerir(ServerPlayer p, UUID galeto, int vigor) {
		final Map<UUID, Ferida> m = new HashMap<>(p.getAttachedOrElse(TIPO, Map.of()));
		m.put(galeto, new Ferida(vigor, p.level().getGameTime()));
		p.setAttached(TIPO, Map.copyOf(m));
	}
}
