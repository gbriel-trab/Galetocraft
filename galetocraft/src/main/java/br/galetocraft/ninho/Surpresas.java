package br.galetocraft.ninho;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Os ovos que se ganham sem ter um casal: o perdido num ninho do mato e o que cada Mestre deixa uma vez. */
public final class Surpresas {
	/** Os Mestres que já deram o ovo deles a esta pessoa. */
	private static final AttachmentType<List<String>> DEIXARAM = AttachmentRegistry.create(GaletocraftMod.id("ovos_dos_mestres"),
			b -> b.persistent(Codec.STRING.listOf()).initializer(List::of).copyOnDeath());

	private Surpresas() {}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Ovos dos Mestres: {}", DEIXARAM);
	}

	// ---------------------------------------------------------------- o ovo perdido

	/** Alguém esvaziou um ninho do mato: de vez em quando, no meio da palha há um ovo de um galeto dali que ela já conhece bem. */
	public static void noMato(ServerPlayer p, BlockPos pos, boolean subsolo) {
		final ServerLevel mundo = p.level();
		if (p.getRandom().nextInt(100) >= NinhoRegras.N.achado())
			return;
		final Descobertas conhece = Descobertas.de(p);
		final Especie e = perdido(HabitatGaletos.doLugar(mundo, pos, subsolo), id -> conhece.conhecimento(id) == Conhecimento.CAPTURADA, p.getRandom());
		if (e != null)
			entregar(p, Ovo.achado(e, mundo.getBiome(pos).unwrapKey().map(k -> k.identifier().toString()).orElse("minecraft:plains")), pos.getCenter(), Textos.t("ovo.perdido", e.nome()));
	}

	/**
	 * De quem é o ovo: um dos dali, e quanto mais raro no mato, mais raro no ninho.
	 *
	 * @param dali o que cada espécie vale no sorteio
	 * @return null se nenhum deles serve
	 */
	static @Nullable Especie perdido(Map<String, Double> dali, Predicate<String> capturou, RandomSource rnd) {
		final List<Especie> podem = dali.keySet().stream().sorted().filter(capturou).map(DadosGaletocraft.get()::especie).filter(e -> e != null && NinhoRegras.fazNinho(e)).toList();
		double cai = rnd.nextDouble() * podem.stream().mapToDouble(e -> dali.get(e.id())).sum();
		for (Especie e : podem)
			if ((cai -= dali.get(e.id())) < 0)
				return e;
		return podem.isEmpty() ? null : podem.getLast();
	}

	// ---------------------------------------------------------------- o ovo do Mestre

	/** Este Mestre ainda tem um ovo para esta pessoa? */
	public static boolean temOvo(ServerPlayer p, String mestre) {
		return !p.getAttachedOrElse(DEIXARAM, List.of()).contains(mestre);
	}

	/**
	 * Ela venceu a revanche do jeito mais difícil: o Mestre deixa um ovo da criação dele, uma vez só.
	 *
	 * @param bando as espécies que ele cria
	 * @param nivel o nível dos galetos com que ele lutou
	 */
	public static void doMestre(ServerPlayer p, String mestre, Component nome, List<Especie> bando, int nivel, Vec3 onde) {
		final Ovo ovo = temOvo(p, mestre) ? doMestre(mestre, bando, nivel, p.getRandom()).orElse(null) : null;
		if (ovo == null)
			return;
		final List<String> l = new ArrayList<>(p.getAttachedOrElse(DEIXARAM, List.of()));
		l.add(mestre);
		p.setAttached(DEIXARAM, List.copyOf(l));
		entregar(p, ovo, onde, Textos.t("ovo.mestre", nome, DadosGaletocraft.get().especie(ovo.especie()).nome()));
	}

	/** Um ovo de um casal deste Bando: a mãe é dele, o pai também, e os dois são de bom Sangue. */
	static Optional<Ovo> doMestre(String mestre, List<Especie> bando, int nivel, RandomSource rnd) {
		final List<Guardado[]> casais = new ArrayList<>();
		for (Especie dela : bando)
			for (Especie dele : bando)
				if (dela.probabilidadeMacho() < 1 && dele.probabilidadeMacho() > 0 && NinhoRegras.fazNinho(dela) && NinhoRegras.fazNinho(dele) && NinhoRegras.combinam(dela, dele))
					casais.add(new Guardado[] { criado(dela, Sexo.FEMEA, nivel, rnd), criado(dele, Sexo.MACHO, nivel, rnd) });
		if (casais.isEmpty())
			return Optional.empty();
		final Guardado[] casal = casais.get(rnd.nextInt(casais.size()));
		return Optional.of(Ovo.de(casal[0], casal[1], Anilha.Posta.NENHUMA, Linhagem.DO_MESTRE + "|" + mestre));
	}

	private static Guardado criado(Especie e, Sexo sexo, int nivel, RandomSource rnd) {
		final int[] sangue = new int[Atributo.values().length];
		for (int i = 0; i < sangue.length; i++)
			sangue[i] = NinhoRegras.N.sangueDoMestre() + rnd.nextInt(Individuo.SANGUE_MAX - NinhoRegras.N.sangueDoMestre() + 1);
		final Individuo ind = Individuo.doOvo(sangue, sexo);
		ind.definirNivel(nivel);
		return new Guardado(UUID.randomUUID(), e.id(), ind);
	}

	/** Só para as cenas de teste: todos os Mestres voltam a ter um ovo para ela. */
	public static void testeEsquecer(ServerPlayer p) {
		p.removeAttached(DEIXARAM);
	}

	// ----------------------------------------------------------------

	private static void entregar(ServerPlayer p, Ovo ovo, Vec3 onde, Component aviso) {
		p.getInventory().placeItemBackInInventory(OvoItem.com(ovo, null));
		PenaDourada.soltar(p.level(), onde.add(0, 0.5, 0), 8);
		p.level().playSound(null, BlockPos.containing(onde), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.5f);
		GerenciadorRinhas.dizer(p, aviso.copy().withStyle(ChatFormatting.GOLD));
	}
}
