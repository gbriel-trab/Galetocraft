package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import br.galetocraft.client.tela.TelaLoja;
import br.galetocraft.comercio.Comercio;
import br.galetocraft.comercio.DadosComercio;
import br.galetocraft.comercio.DadosComercio.Banca;
import br.galetocraft.comercio.NomesDeGente;
import br.galetocraft.comercio.Papo;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A loja de cada ofício em foto: de dia, em português na janela grande e em inglês na pequena, e de noite, pela janela.
 * GALETO_LOJA=bodega,cordel só essas; GALETO_LOJA_FOTOS=dia,ingles,noite só esses jeitos.
 */
public final class LojasCena implements CenaNoJogo {
	private static final List<String> SO = pedido("GALETO_LOJA"), FOTOS = pedido("GALETO_LOJA_FOTOS");
	/** O estilo de vila em que cada uma mostra mais coisa. */
	private static final List<String> ESTILOS = List.of("praia", "fazenda", "serra", "rio", "colonia", "sertao");

	private static List<String> pedido(String nome) {
		return Arrays.stream(System.getenv().getOrDefault(nome, "").split(",")).filter(s -> !s.isEmpty()).toList();
	}

	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		palco.bando("taturico:12", "axococo:11", "sirenoco:20", "wukoco:30", "renacoco:25");
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			for (ItemStack i : List.of(new ItemStack(Items.WHEAT, 40), new ItemStack(Items.COD, 12), new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.POPPY, 9),
					new ItemStack(Items.CLAY_BALL, 40), new ItemStack(Items.EMERALD, 5), new ItemStack(Items.SALMON, 20), gasta(Items.IRON_PICKAXE, 200), gasta(Items.DIAMOND_SWORD, 300),
					gasta(Items.SHEARS, 40), gasta(Items.BOW, 200)))
				p.getInventory().add(i);
			Papo.guardar(p, 340 - Papo.de(p));
		});
		if (querem("dia"))
			Ponteiro.telaGrande(palco, () -> todas(palco, "pt", false));
		if (querem("ingles"))
			Ponteiro.emIngles(palco, x -> todas(palco, "en", false));
		if (querem("noite"))
			todas(palco, "noite", true);
		palco.limpar();
	}

	private static boolean querem(String jeito) {
		return FOTOS.isEmpty() || FOTOS.contains(jeito);
	}

	private static ItemStack gasta(net.minecraft.world.item.Item oque, int quanto) {
		final ItemStack p = new ItemStack(oque);
		p.setDamageValue(Math.min(quanto, p.getMaxDamage() - 1));
		return p;
	}

	private void todas(Palco palco, String jeito, boolean noite) {
		for (Oficio o : Oficio.values()) {
			final Banca b = DadosComercio.get().banca(o);
			if (b == null || !SO.isEmpty() && !SO.contains(o.id()) || noite && b.semHora() && o != Oficio.MASCATE && o != Oficio.REGATAO)
				continue;
			palco.comando("time set " + (noite ? o == Oficio.BOTEQUIM ? 22000 : 21000 : o == Oficio.BOTEQUIM ? 13000 : o == Oficio.CORDEL ? 8000 : 9500));
			palco.fazerNoServidor(p -> Comercio.conversar(p, chamar(p, o, noite ? 1 : jeito.equals("en") ? 1 : 0, ESTILOS.get(o.ordinal() % ESTILOS.size()),
					b.trocas().isEmpty() ? new BlockPos(9000 + o.ordinal(), 64, 0) : null)));
			if (!palco.esperarAte(100, () -> palco.tela().equals("TelaLoja"))) {
				palco.conferir(false, "a loja abre: " + o.id());
				continue;
			}
			palco.esperar(6);
			palco.fazerNoCliente(mc -> {
				((TelaLoja) mc.screen).testeParada();
				mc.getToastManager().clear();
			});
			final int[] tela = Ponteiro.tela(palco);
			Ponteiro.mover(palco, tela[0] * 0.62, tela[1] * 0.17);
			palco.esperar(2);
			palco.foto(jeito + "_" + String.format(Locale.ROOT, "%02d", o.ordinal()) + "_" + o.id());
			palco.fazerNoCliente(mc -> mc.setScreen(null));
			palco.semNinguem();
		}
	}

	/** Põe alguém deste ofício a três passos do jogador. Sem vila = de passagem. */
	static PovoEntity chamar(ServerPlayer p, Oficio o, int corpo, String estilo, @Nullable BlockPos vila) {
		final PovoEntity quem = PovoEntity.TIPO.create((ServerLevel) p.level(), EntitySpawnReason.COMMAND);
		quem.definir(o, corpo, NomesDeGente.de(o, corpo, 7L * o.ordinal() + corpo));
		if (vila != null)
			quem.morar(estilo, vila);
		quem.snapTo(p.getX(), p.getY(), p.getZ() + 3, 180, 0);
		quem.setYBodyRot(180);
		quem.setYHeadRot(180);
		quem.setNoAi(true);
		p.level().addFreshEntity(quem);
		return quem;
	}
}
