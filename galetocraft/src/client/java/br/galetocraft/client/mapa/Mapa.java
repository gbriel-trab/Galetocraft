package br.galetocraft.client.mapa;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.client.tela.TelaNota;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mapa.MapaRede;
import br.galetocraft.mapa.Notas;
import br.galetocraft.mapa.Notas.Nota;
import br.galetocraft.texto.Textos;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/** O mapa do jogador: o chão que ele já viu, os galetos por perto e os lugares que conhece. */
public final class Mapa {
	/** Tecla M: abre o mapa grande. */
	public static final KeyMapping TECLA_MAPA = tecla("mapa", InputConstants.KEY_M);
	/** Troca a distância do mapinha; segurando, esconde ou mostra. Sai sem tecla, porque as opções fazem o mesmo: quem quiser escolhe uma. */
	public static final KeyMapping TECLA_MAPINHA = tecla("mapinha", InputConstants.UNKNOWN.getValue());
	/** Marca o lugar onde a pessoa está. Sai sem tecla, porque no mapa grande é só clicar: quem quiser escolhe uma. */
	public static final KeyMapping TECLA_MARCAR = tecla("marcar", InputConstants.UNKNOWN.getValue());
	/** Quantos tiques é "segurar"; de quanto em quanto o chão vai para o disco; a que distância a tecla muda a marca que já existe. */
	private static final int SEGURAR = 10, SALVAR = 1200, MESMA_MARCA = 4;
	/** Até onde o rival anda em volta do lugar em que espera, em blocos. */
	private static final int ESPERA = 24;

	private static final Varredura VARREDURA = new Varredura();
	private static final Radar RADAR = new Radar();
	/** O nome secreto deste mundo; null até o servidor contar. */
	private static @Nullable UUID mundo;
	private static MapaRede.Conhecidos conhecidos = new MapaRede.Conhecidos(true, List.of());
	private static List<Marco> marcos = List.of();
	private static @Nullable Caderno caderno;
	/** De que mundo (e dimensão) é o caderno. */
	private static @Nullable ClientLevel nivel;
	private static int segurando, tiques;
	/** 0 dia, 1 noite; e 0 céu aberto, 1 debaixo da terra. Mudam aos poucos. */
	private static float noite, fundo;

	private Mapa() {}

	private static KeyMapping tecla(String nome, int qual) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.galetocraft." + nome, InputConstants.Type.KEYSYM, qual, GaletocraftClient.TECLA_EQUIPE.getCategory()));
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(MapaRede.Mundo.TIPO, (m, ctx) -> mundo = m.id());
		ClientPlayNetworking.registerGlobalReceiver(MapaRede.Conhecidos.TIPO, (c, ctx) -> conhecidos = c);
		ClientChunkEvents.CHUNK_LOAD.register((m, c) -> VARREDURA.chegou(c.getPos().x, c.getPos().z));
		ClientTickEvents.END_CLIENT_TICK.register(Mapa::tique);
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			fechar();
			Caderno.esperarDisco();
		});
		AoSair.registrar(() -> {
			fechar();
			mundo = null;
			conhecidos = new MapaRede.Conhecidos(true, List.of());
			Rumo.parar();
		});
		Mapinha.registrar();
	}

	/** O Apito de Taquara achou este galeto: ele aparece aceso no mapa por um tempo, mesmo com o filtro desligado. */
	public static void destacar(int entidade, int tiques) {
		final ClientLevel m = Minecraft.getInstance().level;
		if (m != null)
			RADAR.acender(entidade, m.getGameTime() + tiques);
	}

	public static void tique(Minecraft mc) {
		final ClientLevel m = mc.level;
		final LocalPlayer eu = mc.player;
		if (m == null || eu == null || mundo == null)
			return;
		if (m != nivel)
			abrir(mc, m);
		teclas(mc, eu);
		if (mc.isPaused())
			return;
		VARREDURA.tique(mc, m, eu, caderno);
		caderno.tique(mc.screen instanceof TelaMapa);
		if (++tiques % SALVAR == 0)
			caderno.salvar();
		RADAR.tique(m, eu, conhecidos.galetos() && Filtro.GALETOS.ligado(), conhecidos.galetos() ? Rumo.galeto() : -1);
		marcos = Stream.of(conhecidos.lugares().stream().map(Marco::de), Notas.de(eu).stream().map(Marco::de), Rumo.indicado()).flatMap(s -> s)
				.filter(a -> a.mundo() == m.dimension() && (Rumo.ehEste(a) || Filtro.de(a.tipo()).ligado() && !aVista(a))).toList();
		Rumo.tique(mc, eu, marcos, RADAR);
		Mapinha.tique();
		escurecer(m, eu);
	}

	/** O próprio rival já aparece ali, com o anel vermelho, ou cada um da revoada com o seu medalhão: o lugar deles não precisa aparecer também. */
	private static boolean aVista(Marco a) {
		if (a.revoada())
			return RADAR.vistos().stream().anyMatch(v -> v.quem.papel() == Papel.VIAJANTE);
		return a.tipo().equals("rival") && RADAR.vistos().stream().anyMatch(v -> v.marca == Figuras.Marca.RIVAL && a.onde().closerToCenterThan(v.onde(1), ESPERA));
	}

	private static void abrir(Minecraft mc, ClientLevel m) {
		fechar();
		nivel = m;
		caderno = new Caderno(mc.gameDirectory.toPath().resolve("galetocraft_mapa").resolve(mundo.toString()).resolve(m.dimension().identifier().toDebugFileName()), mc);
		VARREDURA.recomecar(mc);
	}

	private static void fechar() {
		if (caderno != null)
			caderno.fechar();
		caderno = null;
		nivel = null;
		marcos = List.of();
		VARREDURA.esquecer();
		RADAR.esquecer();
		Mapinha.esquecer();
	}

	private static void teclas(Minecraft mc, LocalPlayer eu) {
		boolean mapa = false, mapinha = false, marcar = false;
		while (TECLA_MAPA.consumeClick())
			mapa = true;
		while (TECLA_MAPINHA.consumeClick())
			mapinha = true;
		while (TECLA_MARCAR.consumeClick())
			marcar = true;
		if (mc.screen != null) {
			segurando = 0;
			return;
		}
		if (TECLA_MAPINHA.isDown()) {
			if (++segurando == SEGURAR)
				esconder(mc);
		} else {
			if (mapinha || segurando > 0 && segurando < SEGURAR)
				if (Opcoes.mapinha())
					Mapinha.mudarDistancia();
				else
					esconder(mc);
			segurando = 0;
		}
		if (mapa)
			mc.setScreen(new TelaMapa());
		else if (marcar)
			marcar(mc, eu);
	}

	private static void esconder(Minecraft mc) {
		Opcoes.mapinha(!Opcoes.mapinha());
		mc.gui.setOverlayMessage(Textos.t(Opcoes.mapinha() ? "mapa.apareceu" : "mapa.escondeu", TECLA_MAPINHA.getTranslatedKeyMessage()), false);
	}

	/** O mapa já tem todas as marcas que cabem? */
	public static boolean cheio(LocalPlayer eu) {
		return Notas.de(eu).size() >= DadosMapa.get().notas();
	}

	/** Marca este lugar na hora, com o nome do bioma. Em cima de uma marca, abre a marca para mudar. */
	private static void marcar(Minecraft mc, LocalPlayer eu) {
		final BlockPos aqui = eu.blockPosition();
		final Nota perto = Notas.de(eu).stream().filter(n -> n.mundo() == eu.level().dimension() && n.onde().closerThan(aqui, MESMA_MARCA + 1))
				.min(Comparator.comparingDouble(n -> n.onde().distSqr(aqui))).orElse(null);
		if (perto != null) {
			mc.gui.setOverlayMessage(Component.empty(), false);
			mc.setScreen(new TelaNota(null, perto, true));
		} else if (cheio(eu))
			mc.gui.setOverlayMessage(Textos.t("mapa.nota.cheio", DadosMapa.get().notas()), false);
		else {
			final Nota nova = nota(eu, aqui);
			ClientPlayNetworking.send(new Notas.Mexer(nova, true));
			mc.gui.setOverlayMessage(Textos.t("mapa.nota.marcou", nova.nome(), TECLA_MARCAR.getTranslatedKeyMessage()), false);
		}
	}

	/** O chão deste bloco está carregado? O {@code hasChunk} do mundo do cliente responde sempre que sim. */
	public static boolean carregado(Level mundo, int x, int z) {
		return mundo.getChunkSource().hasChunk(x >> 4, z >> 4);
	}

	/** Uma marca nova neste lugar, com o nome do bioma dali; longe, onde o jogo não sabe o bioma, sem nome. */
	public static Nota nota(LocalPlayer eu, BlockPos onde) {
		if (!carregado(eu.level(), onde.getX(), onde.getZ()))
			return new Nota(eu.level().dimension(), onde.immutable(), "", 0);
		final Holder<Biome> bioma = eu.level().getBiome(onde);
		final String nome = bioma.unwrapKey().map(b -> Component.translatable(Util.makeDescriptionId("biome", b.identifier())).getString()).orElse("");
		return new Nota(eu.level().dimension(), onde.immutable(), Apelidos.limpar(nome, Notas.NOME), 0);
	}

	private static void escurecer(ClientLevel m, LocalPlayer eu) {
		final boolean ceu = m.dimensionType().hasSkyLight();
		noite = Mth.approach(noite, ceu ? m.getSkyDarken() / 11f : 0, 0.05f);
		fundo = Mth.approach(fundo, ceu && m.getBrightness(LightLayer.SKY, BlockPos.containing(eu.getEyePosition())) == 0 ? 1 : 0, 0.05f);
	}

	/** A cor que multiplica o chão: azulada de noite e escura para quem está debaixo da terra. Os desenhos por cima não mudam. */
	public static int luz() {
		final int c = ARGB.colorFromFloat(1, 1 - 0.42f * noite, 1 - 0.36f * noite, 1 - 0.16f * noite);
		return ARGB.linearLerp(0.45f * fundo, c, 0xFF1A1208);
	}

	/** O servidor já contou que mundo é este: dá para abrir o mapa. */
	public static boolean pronto() {
		return caderno != null;
	}

	/** O chão desta dimensão; null enquanto o servidor não conta que mundo é este. */
	static @Nullable Caderno caderno() {
		return caderno;
	}

	public static Radar radar() {
		return RADAR;
	}

	/** Os lugares e as marcas desta dimensão que os filtros deixam ver, e o que a pessoa segue. */
	public static List<Marco> marcos() {
		return marcos;
	}

	/** Todos os lugares que o servidor contou, de qualquer dimensão, sem olhar os filtros. */
	public static List<Lugar> lugares() {
		return conhecidos.lugares();
	}

	/** A regra do mundo deixa os galetos aparecerem no mapa? */
	public static boolean galetosPodem() {
		return conhecidos.galetos();
	}

	/** O que está carregado em volta já foi todo para o mapa. */
	public static boolean chaoEmDia() {
		return caderno != null && VARREDURA.emDia();
	}

	/** O jogador já viu esta coluna do mundo? */
	public static boolean visto(int x, int z) {
		return cor(x, z) != 0;
	}

	/** Que parte deste quadrado do mundo ele já viu, de 0 a 1. Só vale para o que está no mapa aberto: o resto pode não estar na memória. */
	public static double visto(int x, int z, int lado) {
		int sim = 0, todos = 0;
		for (int dx = 4; dx < lado; dx += 8)
			for (int dz = 4; dz < lado; dz += 8, todos++)
				if (visto(x + dx, z + dz))
					sim++;
		return (double) sim / todos;
	}

	/** A cor desta coluna do mundo no mapa; 0 = nunca vista, ou a folha dela não está na memória. */
	public static int cor(int x, int z) {
		return caderno == null ? 0 : caderno.cor(x, z);
	}
}
