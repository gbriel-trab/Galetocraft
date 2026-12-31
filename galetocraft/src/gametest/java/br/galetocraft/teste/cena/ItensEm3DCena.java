package br.galetocraft.teste.cena;

import br.galetocraft.GaletocraftMod;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.CameraType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** Os itens que têm escultura (ferramentas/itens3d.py): na mão de quem joga, na mão dos outros, no chão e na estante. */
public final class ItensEm3DCena implements CenaNoJogo {
	private static final int POR_FILA = 9;

	private static ItemStack pilha(String nome) {
		if (!nome.startsWith("ovo/"))
			return new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(nome)));
		final ItemStack ovo = new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id("ovo_de_galeto")));
		ovo.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(nome.substring(4)), List.of()));
		return ovo;
	}

	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		palco.comando("clear @p");
		palco.comando("time set noon");
		final String so = System.getenv("GALETO_QUAIS");
		final List<String> todos = palco.noCliente(mc -> Stream.concat(
				mc.getResourceManager().listResources("models/item/em_3d", r -> r.getNamespace().equals(GaletocraftMod.MOD_ID) && r.getPath().endsWith(".json")).keySet().stream()
						.map(r -> r.getPath().substring("models/item/em_3d/".length(), r.getPath().length() - 5)).filter(n -> !n.contains("/") && !n.equals("cordel") && !n.endsWith("_aberto")).sorted(),
				Stream.of("ovo/pirococo", "ovo/quetzalcoco")).filter(n -> so == null || List.of(so.split(",")).contains(n)).toList());
		palco.conferir(so != null || todos.size() >= 60, "todos os itens de mochila têm escultura (" + todos.size() + ")");

		for (int parte = 0; parte * POR_FILA * 2 < todos.size(); parte++) {
			final List<String> estes = todos.subList(parte * POR_FILA * 2, Math.min(todos.size(), (parte + 1) * POR_FILA * 2));
			palco.fazerNoServidor(p -> {
				for (int i = 0; i < estes.size(); i++) {
					final double x = 0.5 + (i % POR_FILA - POR_FILA / 2) * 1.1, z = i < POR_FILA ? 4.5 : 6.5;
					final LivingEntity b = (LivingEntity) EntityType.MANNEQUIN.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
					b.snapTo(x, -60 + (i < POR_FILA ? 0 : 1.2), z, 180, 0);
					b.setYHeadRot(180);
					b.setYBodyRot(180);
					b.setNoGravity(true);
					b.setItemSlot(EquipmentSlot.MAINHAND, pilha(estes.get(i)));
					p.level().addFreshEntity(b);
				}
			});
			palco.comando("tp @p 0.5 -59.6 -1.2 0 4");
			palco.fazerNoCliente(mc -> mc.options.hideGui = true);
			palco.esperar(20);
			palco.foto("bonecos_" + parte);
			palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(40), e -> e != p).forEach(net.minecraft.world.entity.Entity::discard));
			palco.fazerNoServidor(p -> {
				for (int i = 0; i < estes.size(); i++) {
					final ItemEntity e = new ItemEntity(p.level(), 0.5 + (i % POR_FILA - POR_FILA / 2) * 0.62, -59.9, i < POR_FILA ? 3 : 3.9, pilha(estes.get(i)), 0, 0, 0);
					e.setNeverPickUp();
					e.setNoGravity(true);
					p.level().addFreshEntity(e);
				}
			});
			palco.comando("tp @p 0.5 -60 0.6 0 28");
			palco.esperar(12);
			palco.foto("chao_" + parte);
			palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard));
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		for (String n : todos) {
			palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, pilha(n)));
			palco.esperar(9);
			palco.foto("mao_" + n.replace('/', '_'));
		}
		palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		palco.comando("clear @p");
		palco.semNinguem();
		palco.limpar();
	}
}
