package br.galetocraft.casa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rasgado.Rasgado;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.ParticulasRinha;
import br.galetocraft.texto.Textos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * O balaio ao pé do poleiro: cada morador deixa ali um presente por dia de jogo, e um toque leva tudo. Presente que espera não
 * estraga nem acumula: quem já tem um ali não deixa outro.
 */
final class Balaio {
	/** Mais presentes que isto e a frase conta só os melhores. */
	private static final int NA_FRASE = 4;
	private static final int[] PENAS = { 0xF8F0DC, 0xE4D8BB, 0xC73A2C, 0xFFC23D };

	/** Um presente à espera do dono: de quem é (para ele não deixar outro) e o que é. Escolhido ao ser deixado, não ao ser pego. */
	record Presente(UUID galeto, Component nome, boolean femea, int degrau, ItemStack item) {
		static final Codec<Presente> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("galeto").forGetter(Presente::galeto),
				ComponentSerialization.CODEC.fieldOf("nome").forGetter(Presente::nome),
				Codec.BOOL.optionalFieldOf("femea", false).forGetter(Presente::femea),
				Codec.INT.optionalFieldOf("degrau", 1).forGetter(Presente::degrau),
				ItemStack.CODEC.fieldOf("item").forGetter(Presente::item)).apply(i, Presente::new));
	}

	/** O que está no balaio e o último dia em que cada morador passou por ele. */
	record Conta(List<Presente> presentes, Map<UUID, Long> dias) {
		static final Conta VAZIA = new Conta(List.of(), Map.of());
		static final Codec<Conta> CODEC = RecordCodecBuilder.create(i -> i.group(
				Presente.CODEC.listOf().optionalFieldOf("presentes", List.of()).forGetter(Conta::presentes),
				Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG).optionalFieldOf("dias", Map.of()).forGetter(Conta::dias)).apply(i, Conta::new));

		/** Quem se mudou hoje só começa amanhã; de quem saiu, a conta esquece (o presente que ele deixou fica). */
		Conta mudou(List<Guardado> antes, List<Guardado> agora, long hoje) {
			final Map<UUID, Long> d = new HashMap<>();
			for (Guardado g : agora) {
				final boolean morava = antes.stream().anyMatch(a -> a.id().equals(g.id()));
				if (!morava)
					d.put(g.id(), hoje);
				else if (dias.containsKey(g.id()))
					d.put(g.id(), dias.get(g.id()));
			}
			return new Conta(presentes, Map.copyOf(d));
		}

		/**
		 * O dia virou? Cada morador deixa o seu, no máximo um, não importa quantos dias passaram.
		 *
		 * @param capricho quantos degraus acima do normal eles acham (o dom de um recanto)
		 */
		Conta em(long hoje, List<Guardado> moradores, RandomSource sorte, int capricho) {
			if (moradores.stream().allMatch(g -> Long.valueOf(hoje).equals(dias.get(g.id()))))
				return this;
			final List<Presente> p = new ArrayList<>(presentes);
			final Map<UUID, Long> d = new HashMap<>(dias);
			for (Guardado g : moradores) {
				final Long ultimo = d.put(g.id(), hoje);
				final Especie e = DadosGaletocraft.get().especie(g.especie());
				if (e == null || ultimo != null && ultimo == hoje || p.stream().anyMatch(x -> x.galeto().equals(g.id())))
					continue;
				final ItemStack item = BalaioRegras.sortear(e, g.individuo(), sorte, capricho);
				if (!item.isEmpty())
					p.add(new Presente(g.id(), Apelidos.nome(g), g.individuo().sexo() == Individuo.Sexo.FEMEA,
							BalaioRegras.degrau(e.raridade(), BalaioRegras.sangue(g.individuo()), capricho), item));
			}
			return new Conta(List.copyOf(p), Map.copyOf(d));
		}

		/** Com mais estes, que vieram de longe. */
		Conta com(List<Presente> novos) {
			final List<Presente> p = new ArrayList<>(presentes);
			p.addAll(novos);
			return new Conta(List.copyOf(p), dias);
		}

		Conta semPresentes() {
			return new Conta(List.of(), dias);
		}
	}

	private Balaio() {}

	/** Um toque no balaio cheio: o dono leva tudo (o que não cabe na mochila cai aos pés dele); os outros leem de quem é. */
	static void tocar(ServerPlayer jogador, PoleiroMemoria poleiro) {
		if (!jogador.isAlive() || GerenciadorRinhas.emRinha(jogador))
			return;
		if (!poleiro.ehDe(jogador)) {
			jogador.displayClientMessage(Textos.t("balaio.de_quem", poleiro.nomeDoDono()), true);
			return;
		}
		final ServerLevel mundo = jogador.level();
		final List<Presente> presentes = poleiro.esvaziarBalaio(mundo);
		if (presentes.isEmpty())
			return;
		final Component frase = frase(presentes);
		for (Presente p : presentes) {
			final ItemStack resto = p.item().copy();
			jogador.getInventory().add(resto);
			if (!resto.isEmpty()) {
				final ItemEntity caiu = new ItemEntity(mundo, jogador.getX(), jogador.getY() + 0.1, jogador.getZ(), resto, 0, 0, 0);
				caiu.setPickUpDelay(20);
				mundo.addFreshEntity(caiu);
			}
		}
		final ItemStack ovos = ovos(presentes);
		jogador.sendSystemMessage(ovos.isEmpty() ? frase : Component.empty().append(frase).append(Textos.t("balaio.ovos", ovos.getHoverName(), ovos.getCount())));
		if (!ovos.isEmpty())
			jogador.getInventory().placeItemBackInInventory(ovos);
		final Vec3 meio = PoleiroBlock.balaio(poleiro.getBlockPos(), poleiro.getBlockState());
		mundo.playSound(null, meio.x, meio.y, meio.z, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 0.7f, 1.25f);
		mundo.playSound(null, meio.x, meio.y, meio.z, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.25f, 0.9f);
		for (int rgb : PENAS)
			mundo.sendParticles(ParticulasRinha.pena(rgb), meio.x, meio.y + 0.25, meio.z, 2, 0.12, 0.08, 0.12, 0.03);
		Rasgado.noBalaio(jogador);
	}

	/** As fêmeas deixam também um ovo cada uma: é a granja do terreiro. */
	static ItemStack ovos(List<Presente> presentes) {
		final int quantas = (int) presentes.stream().filter(Presente::femea).count();
		return quantas == 0 ? ItemStack.EMPTY : new ItemStack(Items.EGG, quantas);
	}

	/** "Do balaio: Carvão do Pirococó · Bacalhau do Cocórrego". Com muitos, só os melhores e quantos mais. */
	static Component frase(List<Presente> presentes) {
		final int cabem = presentes.size() <= NA_FRASE ? presentes.size() : NA_FRASE - 1;
		final MutableComponent lista = Component.empty();
		presentes.stream().sorted(Comparator.comparingInt(Presente::degrau).reversed()).limit(cabem).forEach(p -> {
			if (!lista.getSiblings().isEmpty())
				lista.append(" · ");
			final MutableComponent item = Component.empty().append(p.item().getStyledHoverName());
			lista.append(Textos.t("balaio.de." + (p.femea() ? "f" : "m"), p.item().getCount() == 1 ? item : item.append(" ×" + p.item().getCount()), p.nome()));
		});
		if (cabem < presentes.size())
			lista.append(" · ").append(Textos.t("balaio.mais", presentes.size() - cabem));
		return Textos.t("balaio.pegou", lista);
	}
}
