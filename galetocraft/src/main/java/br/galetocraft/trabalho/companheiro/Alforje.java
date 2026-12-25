package br.galetocraft.trabalho.companheiro;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Baus;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * O alforje de quem anda com a pessoa: um só, igual para qualquer galeto de Carga. O nível de quem está fora diz quantos espaços
 * aparecem; o que está num espaço que este não alcança continua guardado e aparece quando sair um maior.
 */
public final class Alforje {
	static final int ESPACOS = Medidas.de("alforje", Talentos.NIVEL_MAXIMO);
	public static final int COLUNAS = 9;

	/** O mesmo objeto o tempo todo: quem está com a tela aberta vê na hora o que o galeto guarda. */
	private static final AttachmentType<SimpleContainer> TIPO = AttachmentRegistry.create(GaletocraftMod.id("alforje"),
			b -> b.persistent(ItemStack.OPTIONAL_CODEC.listOf().xmap(Alforje::de, Alforje::pilhas)).initializer(() -> new SimpleContainer(ESPACOS)).copyOnDeath());

	public static final MenuType<Tela> MENU = new ExtendedScreenHandlerType<>((id, mochila, espacos) -> new Tela(id, mochila, new SimpleContainer(espacos), espacos), ByteBufCodecs.VAR_INT);

	private Alforje() {}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Alforje: {}", TIPO);
		Registry.register(BuiltInRegistries.MENU, GaletocraftMod.id("alforje"), MENU);
	}

	static SimpleContainer de(List<ItemStack> pilhas) {
		final SimpleContainer c = new SimpleContainer(Math.max(ESPACOS, pilhas.size()));
		for (int i = 0; i < pilhas.size(); i++)
			c.setItem(i, pilhas.get(i));
		return c;
	}

	static List<ItemStack> pilhas(SimpleContainer c) {
		return c.getItems().stream().map(ItemStack::copy).toList();
	}

	/** Quantos espaços este galeto mostra (0 = não carrega alforje). */
	public static int espacos(Guardado g) {
		final int nivel = Talentos.nivel(g, Talento.CARGA);
		return nivel == 0 ? 0 : Medidas.de("alforje", nivel);
	}

	/** Os espaços que este galeto alcança. */
	static Container aberto(Player quem, Guardado g) {
		return new Alcance(quem.getAttachedOrCreate(TIPO), espacos(g));
	}

	/** Só os primeiros espaços de um recipiente maior. */
	record Alcance(SimpleContainer todo, int espacos) implements Container {
		@Override
		public int getContainerSize() {
			return espacos;
		}

		@Override
		public boolean isEmpty() {
			for (int i = 0; i < espacos; i++)
				if (!getItem(i).isEmpty())
					return false;
			return true;
		}

		@Override
		public ItemStack getItem(int i) {
			return i < espacos ? todo.getItem(i) : ItemStack.EMPTY;
		}

		@Override
		public ItemStack removeItem(int i, int quantos) {
			return todo.removeItem(i, quantos);
		}

		@Override
		public ItemStack removeItemNoUpdate(int i) {
			return todo.removeItemNoUpdate(i);
		}

		@Override
		public void setItem(int i, ItemStack s) {
			todo.setItem(i, s);
		}

		@Override
		public void setChanged() {
			todo.setChanged();
		}

		@Override
		public boolean stillValid(Player quem) {
			return !(quem instanceof ServerPlayer p) || ColoEMontaria.guardadoFora(p) instanceof Guardado g && Alforje.espacos(g) >= espacos;
		}

		@Override
		public void clearContent() {
			for (int i = 0; i < espacos; i++)
				todo.setItem(i, ItemStack.EMPTY);
		}
	}

	/** Abre a tela do alforje de quem está fora. False = ele não carrega um. */
	public static boolean abrir(ServerPlayer quem) {
		final Guardado g = ColoEMontaria.guardadoFora(quem);
		final int espacos = g == null ? 0 : espacos(g);
		if (espacos == 0)
			return false;
		quem.level().playSound(null, quem.getX(), quem.getY(), quem.getZ(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8f, 0.8f);
		quem.openMenu(new ExtendedScreenHandlerFactory<Integer>() {
			@Override
			public Integer getScreenOpeningData(ServerPlayer p) {
				return espacos;
			}

			@Override
			public Component getDisplayName() {
				return Textos.t("companheiro.alforje", Apelidos.nome(g));
			}

			@Override
			public AbstractContainerMenu createMenu(int id, Inventory mochila, Player p) {
				return new Tela(id, mochila, aberto(p, g), espacos);
			}
		});
		return true;
	}

	/** Junta esta pilha ao que o galeto que está fora leva; o que não cabe fica nela. */
	static void guardar(ServerPlayer quem, ItemStack resto) {
		final Guardado g = ColoEMontaria.guardadoFora(quem);
		if (g != null && espacos(g) > 0 && !resto.isEmpty())
			Baus.guardar(aberto(quem, g), resto);
	}

	/** O que se vê e se mexe com o alforje aberto: os espaços dele em cima, a mochila embaixo. */
	public static final class Tela extends AbstractContainerMenu {
		/** Onde começam os espaços do alforje e os da mochila, a partir do canto da tela. */
		public static final int X = 8, Y = 24, LADO = 18, ENTRE = 18;
		private final Container dentro;
		private final int espacos;

		Tela(int id, Inventory mochila, Container dentro, int espacos) {
			super(MENU, id);
			this.dentro = dentro;
			this.espacos = espacos;
			for (int i = 0; i < espacos; i++)
				addSlot(new Slot(dentro, i, X + i % COLUNAS * LADO, Y + i / COLUNAS * LADO));
			addStandardInventorySlots(mochila, X, daMochila());
		}

		public int fileiras() {
			return espacos / COLUNAS;
		}

		/** A altura em que começa a mochila. */
		public int daMochila() {
			return Y + fileiras() * LADO + ENTRE;
		}

		@Override
		public boolean stillValid(Player quem) {
			return dentro.stillValid(quem);
		}

		@Override
		public ItemStack quickMoveStack(Player quem, int qual) {
			final Slot de = slots.get(qual);
			if (!de.hasItem())
				return ItemStack.EMPTY;
			final ItemStack s = de.getItem(), antes = s.copy();
			if (qual < espacos ? !moveItemStackTo(s, espacos, slots.size(), true) : !moveItemStackTo(s, 0, espacos, false))
				return ItemStack.EMPTY;
			if (s.isEmpty())
				de.setByPlayer(ItemStack.EMPTY);
			else
				de.setChanged();
			return antes;
		}
	}
}
