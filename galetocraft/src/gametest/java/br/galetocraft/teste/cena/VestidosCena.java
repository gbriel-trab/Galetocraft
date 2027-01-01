package br.galetocraft.teste.cena;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Itens;
import br.galetocraft.registro.ModItens;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * O que o galeto leva aparece no corpo dele. A passarela põe todas as espécies com cada tipo de item, de frente e de lado (GALETO_PARTE =
 * chapeu_de_palha, guizo..., vários com vírgula); a parte "vida" veste e tira de verdade o galeto que anda ao lado da pessoa.
 */
public final class VestidosCena implements CenaNoJogo {
	private static final Vec3 LA = new Vec3(0.5, -60, 60.5);
	private static final int POR_FOTO = 5;
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final String partes = System.getenv().getOrDefault("GALETO_PARTE", "vida");
		palco.comando("time set noon");
		palco.comando("gamemode creative @p");
		for (String parte : partes.split(","))
			if (parte.equals("vida"))
				vida();
			else
				passarela(ItemDeRinha.valueOf(parte.toUpperCase(java.util.Locale.ROOT)));
	}

	private void olhando(Vec3 daqui, Vec3 para) {
		final Vec3 d = para.subtract(daqui.add(0, 1.62, 0));
		final float giro = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90, cabeca = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			p.connection.teleport(daqui.x, daqui.y, daqui.z, giro, cabeca);
			p.setDeltaMovement(Vec3.ZERO);
		});
	}

	private void passarela(ItemDeRinha item) {
		final List<Especie> todas = new ArrayList<>();
		DadosGaletocraft.get().especies().forEach(todas::add);
		// GALETO_PASSO=8: um a cada oito, para olhar muitos itens de uma vez
		final int passoDaLista = Integer.parseInt(System.getenv().getOrDefault("GALETO_PASSO", "1"));
		for (int i = todas.size() - 1; i >= 0; i--)
			if (i % passoDaLista != 0)
				todas.remove(i);
		// GALETO_ESPECIE=ids: só estes
		final String so = System.getenv().getOrDefault("GALETO_ESPECIE", "");
		if (!so.isEmpty())
			todas.removeIf(e -> !List.of(so.split(",")).contains(e.id()));
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (int f = 0; f * POR_FOTO < todas.size(); f++) {
			final List<Especie> estas = todas.subList(f * POR_FOTO, Math.min(todas.size(), (f + 1) * POR_FOTO));
			final double[] alto = { 1 }, passo = { 1 }, pescoco = { 0 };
			final List<GaloEntity> corpos = palco.noServidor(p -> {
				final List<GaloEntity> l = new ArrayList<>();
				for (Especie e : estas) {
					final GaloEntity g = GaloEntity.criarCopia(p.level(), e.id(), Individuo.novo(e, RandomSource.create(5), 20), Papel.PLATEIA);
					alto[0] = Math.max(alto[0], g.alturaDoDesenho());
					pescoco[0] = Math.max(pescoco[0], br.galetocraft.rinha.AcessoRinha.pescoco(e.id()));
					l.add(g);
				}
				passo[0] = alto[0] * 0.95 + 0.4;
				for (int i = 0; i < l.size(); i++) {
					final GaloEntity g = l.get(i);
					final boolean atras = br.galetocraft.client.itens.ItemNoCorpo.atras(item);
					final float giro = atras ? (i % 2 == 0 ? 30 : 95) : i % 2 == 0 ? 180 : 180 + 55; // o que vai nas costas se vê de trás
					g.setNoAi(true);
					g.snapTo(LA.x + (l.size() - 1) / 2.0 * passo[0] - i * passo[0], LA.y, LA.z, giro, 0);
					g.setYHeadRot(giro);
					g.setYBodyRot(giro);
					g.vestir(item);
					p.level().addFreshEntity(g);
				}
				return l;
			});
			final double longe = Math.max(alto[0] * 0.9, passo[0] * estas.size() * 0.5 / Math.tan(Math.toRadians(70) / 2 * 1.05) / 1.6);
			olhando(LA.add(0, alto[0] * 0.75 - 1.0, -longe - 0.6 - 1.4 * pescoco[0]), LA.add(0, alto[0] * 0.5, 0));
			palco.esperar(14);
			palco.foto(item.id + "_" + f);
			palco.fazerNoServidor(p -> corpos.forEach(GaloEntity::discard));
			palco.esperar(1);
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.conferir(true, "a passarela de " + item.id + " tem " + todas.size() + " galetos");
	}

	/** O galeto que anda ao lado da pessoa: dar, trocar e tirar se vê na hora, nos dois lados do fio. */
	private void vida() {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			EquipeTreinador.gravar(p, new EquipeTreinador(List.of(Palco.galeto("esporacus:20", RandomSource.create(3))), List.of(), false, false));
			p.getInventory().add(new ItemStack(ModItens.CHAPEU_DE_PALHA));
			p.getInventory().add(new ItemStack(ModItens.GUIZO));
		});
		palco.esperar(5);
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).equipe().getFirst()));
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> corpo(mc) != null)), "ele está solto ao lado da pessoa");
		palco.conferirIgual(null, palco.noCliente(mc -> corpo(mc).vestindo()), "sem nada, não mostra nada");
		dar(new ItemStack(ModItens.CHAPEU_DE_PALHA));
		palco.conferirIgual(ItemDeRinha.CHAPEU_DE_PALHA, palco.noCliente(mc -> corpo(mc).vestindo()), "deu o chapéu: ele aparece na hora");
		palco.foto("vida_chapeu");
		dar(new ItemStack(ModItens.GUIZO));
		palco.conferirIgual(ItemDeRinha.GUIZO, palco.noCliente(mc -> corpo(mc).vestindo()), "trocou: agora é o guizo");
		palco.foto("vida_guizo");
		palco.conferir(palco.noServidor(p -> Itens.tirar(p, EquipeTreinador.de(p).equipe().getFirst().id())), "dá para tirar");
		palco.esperar(3);
		palco.conferirIgual(null, palco.noCliente(mc -> corpo(mc).vestindo()), "tirou: some");
		palco.fazerNoServidor(ColoEMontaria::recolher);
	}

	private void dar(ItemStack oque) {
		palco.conferir(palco.noServidor(p -> Itens.dar(p, EquipeTreinador.de(p).equipe().getFirst().id(), oque, 0)), "ele aceita " + oque.getHoverName().getString());
		palco.esperar(10);
	}

	private static GaloEntity corpo(net.minecraft.client.Minecraft mc) {
		for (var e : mc.level.entitiesForRendering())
			if (e instanceof GaloEntity g && g.especie().equals("esporacus"))
				return g;
		return null;
	}
}
