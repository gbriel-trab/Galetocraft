package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.galo.Individuo;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.minecraft.network.codec.ByteBufCodecs;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.entity.player.Player;

/**
 * Os Cocorídeos de um treinador (regras v1254/v1255): equipe principal de até 5 e reservas sem limite.
 * Toda captura entra na equipe se houver vaga; senão vai para as reservas. Nenhum é perdido.
 * Fica salva no jogador (e continua com ele ao morrer) e é enviada só para ele, para a tela da Equipe.
 */
public record EquipeTreinador(List<Guardado> equipe, List<Guardado> reservas, boolean recebeuPena, boolean escolheuInicial) {
	public static final int VAGAS_EQUIPE = 5;

	/** Um Cocorídeo guardado: espécie + indivíduo (nível, sexo, Sangue) + identidade permanente. */
	public record Guardado(UUID id, String especie, Individuo individuo) {
		public static final Codec<Guardado> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(Guardado::id),
				Codec.STRING.fieldOf("especie").forGetter(Guardado::especie),
				Individuo.CODEC.fieldOf("individuo").forGetter(Guardado::individuo))
				.apply(i, Guardado::new));
	}

	public static final Codec<EquipeTreinador> CODEC = RecordCodecBuilder.create(i -> i.group(
			Guardado.CODEC.listOf().optionalFieldOf("equipe", List.of()).forGetter(EquipeTreinador::equipe),
			Guardado.CODEC.listOf().optionalFieldOf("reservas", List.of()).forGetter(EquipeTreinador::reservas),
			Codec.BOOL.optionalFieldOf("recebeu_pena", false).forGetter(EquipeTreinador::recebeuPena),
			Codec.BOOL.optionalFieldOf("escolheu_inicial", false).forGetter(EquipeTreinador::escolheuInicial))
			.apply(i, EquipeTreinador::new));

	public static final EquipeTreinador VAZIA = new EquipeTreinador(List.of(), List.of(), false, false);

	public static final AttachmentType<EquipeTreinador> TIPO = AttachmentRegistry.create(
			GaletocraftMod.id("equipe_treinador"),
			b -> b.persistent(CODEC).initializer(() -> VAZIA).copyOnDeath()
					// só o próprio jogador recebe a equipe dele (para a tela da Equipe)
					.syncWith(ByteBufCodecs.fromCodec(CODEC), AttachmentSyncPredicate.targetOnly()));

	public static EquipeTreinador de(Player jogador) {
		return jogador.getAttachedOrCreate(TIPO);
	}

	/** Chamado na inicialização do mod para registrar o tipo antes de o mundo carregar. */
	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Equipe do treinador: {}", TIPO);
	}

	public int total() {
		return equipe.size() + reservas.size();
	}

	/** Nova equipe com o capturado (na equipe se houver vaga, senão nas reservas). */
	public EquipeTreinador comCapturado(Guardado novo) {
		final List<Guardado> e = new ArrayList<>(equipe), r = new ArrayList<>(reservas);
		if (e.size() < VAGAS_EQUIPE)
			e.add(novo);
		else
			r.add(novo);
		return new EquipeTreinador(List.copyOf(e), List.copyOf(r), recebeuPena, escolheuInicial);
	}

	public boolean foiParaEquipe(Guardado g) {
		return equipe.contains(g);
	}

	public EquipeTreinador comPenaRecebida() {
		return new EquipeTreinador(equipe, reservas, true, escolheuInicial);
	}

	/** Nova equipe com o galeto inicial escolhido (só uma vez por jogador). */
	public EquipeTreinador comInicial(Guardado inicial) {
		final EquipeTreinador e = comCapturado(inicial);
		return new EquipeTreinador(e.equipe(), e.reservas(), recebeuPena, true);
	}

	// ---- organizar bando e plantel (tela do Plantel) ----

	private static int indice(List<Guardado> l, UUID id) {
		for (int i = 0; i < l.size(); i++)
			if (l.get(i).id().equals(id))
				return i;
		return -1;
	}

	/** Troca um galeto do bando com um do plantel (cada um fica na vaga do outro). Null se não der. */
	public EquipeTreinador trocar(UUID doBando, UUID doPlantel) {
		final int b = indice(equipe, doBando), p = indice(reservas, doPlantel);
		if (b < 0 || p < 0)
			return null;
		final List<Guardado> e = new ArrayList<>(equipe), r = new ArrayList<>(reservas);
		final Guardado sai = e.get(b);
		e.set(b, r.get(p));
		r.set(p, sai);
		return new EquipeTreinador(List.copyOf(e), List.copyOf(r), recebeuPena, escolheuInicial);
	}

	/** Leva um galeto do plantel para o bando (se houver vaga). Null se não der. */
	public EquipeTreinador levarAoBando(UUID doPlantel) {
		final int p = indice(reservas, doPlantel);
		if (p < 0 || equipe.size() >= VAGAS_EQUIPE)
			return null;
		final List<Guardado> e = new ArrayList<>(equipe), r = new ArrayList<>(reservas);
		e.add(r.remove(p));
		return new EquipeTreinador(List.copyOf(e), List.copyOf(r), recebeuPena, escolheuInicial);
	}

	/** Guarda um galeto do bando no plantel (o bando nunca fica vazio). Null se não der. */
	public EquipeTreinador guardarNoPlantel(UUID doBando) {
		final int b = indice(equipe, doBando);
		if (b < 0 || equipe.size() <= 1)
			return null;
		final List<Guardado> e = new ArrayList<>(equipe), r = new ArrayList<>(reservas);
		r.add(e.remove(b));
		return new EquipeTreinador(List.copyOf(e), List.copyOf(r), recebeuPena, escolheuInicial);
	}

	/** Põe um galeto do bando na frente (é ele que entra primeiro na Rinha). Null se não der. */
	public EquipeTreinador porNaFrente(UUID doBando) {
		final int b = indice(equipe, doBando);
		if (b <= 0)
			return null;
		final List<Guardado> e = new ArrayList<>(equipe);
		e.add(0, e.remove(b));
		return new EquipeTreinador(List.copyOf(e), reservas, recebeuPena, escolheuInicial);
	}

	/** Mesma equipe, com os indivíduos atualizados (XP e níveis), para salvar e mandar ao cliente. */
	public EquipeTreinador copia() {
		return new EquipeTreinador(List.copyOf(equipe), List.copyOf(reservas), recebeuPena, escolheuInicial);
	}
}
