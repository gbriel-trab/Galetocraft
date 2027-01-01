package br.galetocraft.mestre;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.PenaEspecial;
import br.galetocraft.itens.ItemDeRinha;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * Os presentes da Noite dos Mestres. Cada um dos três vencidos traz um, e o jogador fica com o que quiser: um para a Rinha, um para o
 * mato e um para a casa (o boneco de barro de quem o traz, de preferência um que ele ainda não ganhou). Na primeira vitória a Rinha
 * vale um adereço que ele não tem e o mato, uma Pena Mestra; depois, três marmitas e duas penas especiais.
 */
final class Presentes {
	enum Tipo { CASA, RINHA, MATO }

	/** O que um Mestre traz. */
	record Presente(String mestre, Tipo tipo, String item, int quantos) {
		ItemStack pilha() {
			return new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(item)), quantos);
		}

		/** "Guizo", "3 × Rapadura". */
		Component nome() {
			final Component nome = pilha().getHoverName();
			return quantos == 1 ? nome : Component.literal(quantos + " × ").append(nome);
		}
	}

	/** O que o jogador já levou das Noites: quantas venceu e de que Mestres tem o boneco. */
	record Levados(int noites, List<String> bonecos) {
		static final Levados NENHUM = new Levados(0, List.of());
		static final Codec<Levados> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.optionalFieldOf("noites", 0).forGetter(Levados::noites),
				Codec.STRING.listOf().optionalFieldOf("bonecos", List.of()).forGetter(Levados::bonecos)).apply(i, Levados::new));

		Levados mais(Presente p) {
			final List<String> todos = new ArrayList<>(bonecos);
			if (p.tipo() == Tipo.CASA && !todos.contains(p.mestre()))
				todos.add(p.mestre());
			return new Levados(noites + 1, List.copyOf(todos));
		}
	}

	private static final AttachmentType<Levados> TIPO = AttachmentRegistry.create(GaletocraftMod.id("presentes_da_noite"), b -> b.persistent(Levados.CODEC).copyOnDeath());

	private static final int MARMITAS = 3, PENAS = 2;

	private Presentes() {}

	/** Registra o que ele já levou antes de o mundo abrir. */
	static void registrar() {
		GaletocraftMod.LOGGER.debug("Presentes da Noite dos Mestres: {}", TIPO);
	}

	static Levados de(ServerPlayer p) {
		return p.getAttachedOrElse(TIPO, Levados.NENHUM);
	}

	static void levou(ServerPlayer p, Presente presente) {
		p.setAttached(TIPO, de(p).mais(presente));
	}

	/** Só para o teste automático: o que ele já levou. */
	static void testePor(ServerPlayer p, Levados l) {
		p.setAttached(TIPO, l);
	}

	/** O que cada um destes vencidos traz para este jogador hoje. */
	static List<Presente> trazer(ServerPlayer p, List<String> vencidos, RandomSource rnd) {
		final Set<String> tem = EquipeTreinador.de(p).todos().stream().map(EquipeTreinador.Guardado::leva).filter(i -> i != null).map(i -> i.id).collect(Collectors.toCollection(HashSet::new));
		for (ItemDeRinha i : ItemDeRinha.values())
			if (p.getInventory().contains(new ItemStack(i.item())))
				tem.add(i.id);
		return sortear(vencidos, de(p), tem, rnd);
	}

	/** @param tem os adereços que ele já tem, com ele ou com um galeto */
	static List<Presente> sortear(List<String> vencidos, Levados antes, Collection<String> tem, RandomSource rnd) {
		final List<String> ordem = new ArrayList<>(vencidos);
		for (int i = ordem.size() - 1; i > 0; i--)
			Collections.swap(ordem, i, rnd.nextInt(i + 1));
		// o boneco vem de quem ele ainda não tem na estante
		ordem.sort(Comparator.comparing(m -> antes.bonecos().contains(m)));
		final boolean primeira = antes.noites() == 0;
		final List<Presente> saem = new ArrayList<>();
		for (int i = 0; i < Math.min(ordem.size(), Tipo.values().length); i++) {
			final String mestre = ordem.get(i);
			final Tipo tipo = Tipo.values()[i];
			saem.add(switch (tipo) {
				case CASA -> new Presente(mestre, tipo, BonecoBlock.id(mestre), 1);
				case RINHA -> primeira ? new Presente(mestre, tipo, algum(novos(tem), rnd), 1) : new Presente(mestre, tipo, algum(daRinha(ItemDeRinha.Uso.MARMITA), rnd), MARMITAS);
				case MATO -> primeira ? new Presente(mestre, tipo, PenaEspecial.MESTRA.id, 1)
						: new Presente(mestre, tipo, algum(Arrays.stream(PenaEspecial.values()).filter(p -> p != PenaEspecial.MESTRA).map(p -> p.id).toList(), rnd), PENAS);
			});
		}
		return List.copyOf(saem);
	}

	/** Quem não escolhe leva o que estava olhando. Se não olhou nenhum, o boneco: é o único que não se acha em outro lugar. */
	static Presente semEscolher(List<Presente> trazem, @Nullable Presente olhado) {
		return olhado != null ? olhado : trazem.stream().filter(p -> p.tipo() == Tipo.CASA).findFirst().orElseThrow();
	}

	/** Os adereços que faltam a ele, ou todos se não falta nenhum. */
	private static List<String> novos(Collection<String> tem) {
		final List<String> todos = daRinha(ItemDeRinha.Uso.ADERECO), faltam = todos.stream().filter(i -> !tem.contains(i)).toList();
		return faltam.isEmpty() ? todos : faltam;
	}

	private static List<String> daRinha(ItemDeRinha.Uso uso) {
		return Arrays.stream(ItemDeRinha.values()).filter(i -> i.uso == uso && i.deLuta() && !i.exclusivo()).map(i -> i.id).toList();
	}

	private static <T> T algum(List<T> l, RandomSource rnd) {
		return l.get(rnd.nextInt(l.size()));
	}
}
